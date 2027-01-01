package io.github.stanis360.lebendeswerkzeug.tool;

import io.github.stanis360.lebendeswerkzeug.Content;
import io.github.stanis360.lebendeswerkzeug.LebendesWerkzeug;
import io.github.stanis360.lebendeswerkzeug.ToolConfig;
import io.github.stanis360.lebendeswerkzeug.logic.LifeMath;
import io.github.stanis360.lebendeswerkzeug.logic.Talent;
import io.github.stanis360.lebendeswerkzeug.logic.Trait;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;

/** Üben, fressen, wachsen und wählen. */
public final class Growth {
    private Growth() {}

    // ---------------------------------------------------------------- Üben

    /** Zählt eine Tätigkeit: macht hungrig, übt das Talent und lässt Werkzeug und Ableger wachsen. */
    public static void use(ItemStack stack, ServerPlayer player, @org.jetbrains.annotations.Nullable Talent talent, int points, int hunger) {
        Life before = Life.of(stack);
        Life.Edit life = before.edit();
        if (hunger > 0 && !before.uses(Trait.EVERGREEN)) {
            life.food = Math.max(0, life.food - ToolConfig.scaled(hunger * ToolConfig.HUNGER.get()));
        }
        life.boost = Math.max(0, life.boost - 1);
        int learned = ToolConfig.scaled(points * ToolConfig.LEARNING.get());
        if (talent != null) {
            life.practice[talent.ordinal()] = (int) Math.min(100_000_000L, (long) life.practice[talent.ordinal()] + learned);
        }
        life.growth = Math.min(LifeMath.growthNeeded(life.stage), life.growth + learned);
        int room = LifeMath.maxBuds(life.stage) - life.buds;
        if (room > 0) {
            life.sap += ToolConfig.scaled(learned * ToolConfig.OFFSHOOTS.get());
            int grown = Math.min(room, life.sap / LifeMath.BUD_COST);
            life.buds += grown;
            life.sap = life.buds >= LifeMath.maxBuds(life.stage) ? 0 : life.sap - grown * LifeMath.BUD_COST;
        }
        Life after = life.done();
        stack.set(Content.LIFE.get(), after);
        announce(player, stack, before, after, talent);
    }

    private static void announce(ServerPlayer player, ItemStack stack, Life before, Life after, @org.jetbrains.annotations.Nullable Talent talent) {
        if (talent != null && after.level(talent) > before.level(talent)) {
            int level = after.level(talent);
            say(player, Component.translatable("message.lebendeswerkzeug.learned", talentName(talent),
                    Component.translatable("gui.lebendeswerkzeug.talent." + talent.id() + "." + level)).withStyle(ChatFormatting.GOLD));
            sound(player, SoundEvents.PLAYER_LEVELUP, 1.5f);
            Goals.give(player, "learned");
            Goals.give(player, "talent_" + talent.id());
            if (level == 3) {
                Goals.give(player, "master");
            }
            boolean all = true;
            for (Talent t : Talent.values()) {
                all &= after.level(t) > 0;
            }
            if (all) {
                Goals.give(player, "all_talents");
            }
        } else if (after.readyToGrow() && !before.readyToGrow()) {
            say(player, Component.translatable("message.lebendeswerkzeug.wants_to_grow", LifeMath.metalNeeded(after.stage()), metalName(after.stage() + 1))
                    .withStyle(ChatFormatting.AQUA));
            sound(player, SoundEvents.AMETHYST_BLOCK_CHIME, 0.7f);
        } else if (after.buds() > before.buds()) {
            say(player, Component.translatable("message.lebendeswerkzeug.bud", after.buds()).withStyle(ChatFormatting.GREEN));
            sound(player, SoundEvents.CHICKEN_EGG, 1.4f);
        } else if (after.hungry() && !before.hungry()) {
            say(player, Component.translatable("message.lebendeswerkzeug.hungry").withStyle(ChatFormatting.RED));
            sound(player, SoundEvents.WOLF_WHINE, 1.5f);
        }
    }

    public static Component talentName(Talent talent) {
        return Component.translatable("gui.lebendeswerkzeug.talent." + talent.id());
    }

    public static void say(Player player, Component text) {
        player.displayClientMessage(text, true);
    }

    public static void sound(Player player, SoundEvent sound, float pitch) {
        player.level().playSound(null, player.blockPosition(), sound, SoundSource.PLAYERS, 0.7f, pitch);
    }

    // ---------------------------------------------------------------- Fressen

    /** Frisst von diesem Stapel und gibt zurück, wie viele Stücke weg sind. */
    public static int eat(ItemStack tool, ItemStack metal, int limit, ServerPlayer player) {
        Food food = Food.of(metal);
        if (food == null) {
            return 0;
        }
        Life life = Life.of(tool);
        int bites = LifeMath.bites(life.food(), life.maxFood(), food.food(), Math.min(limit, metal.getCount()));
        if (bites == 0) {
            say(player, Component.translatable("message.lebendeswerkzeug.full"));
            return 0;
        }
        Life.Edit edit = life.edit();
        edit.food = (int) Math.min(life.maxFood(), life.food() + (long) bites * food.food());
        edit.boost = (int) Math.min(1_000_000, life.boost() + (long) bites * food.boost());
        edit.save(tool);
        metal.shrink(bites);
        sound(player, SoundEvents.GENERIC_EAT, 0.7f + 0.1f * player.getRandom().nextInt(4));
        Goals.give(player, "fed");
        return bites;
    }

    /** Knabbert von selbst, das am wenigsten Wertvolle zuerst. */
    /** Holt sich Metall aus dem Inventar, sobald im Beutel nichts mehr ist. */
    static void snack(ItemStack tool, ServerPlayer player) {
        ItemStack best = ItemStack.EMPTY;
        int value = Integer.MAX_VALUE;
        for (ItemStack stack : player.getInventory().items) {
            Food food = Food.of(stack);
            if (food != null && food.food() < value) {
                value = food.food();
                best = stack;
            }
        }
        if (!best.isEmpty()) {
            eat(tool, best, 64, player);
        }
    }

    // ---------------------------------------------------------------- Wachsen

    /** Was es frisst, um die Stufe {@code to} zu erreichen. Fehlt das Metall in diesem Spiel, tut es ein Netherstern. */
    public static Ingredient metal(int to) {
        TagKey<Item> tag = TagKey.create(Registries.ITEM, LebendesWerkzeug.id("growth_" + to));
        return BuiltInRegistries.ITEM.getTag(tag).filter(set -> set.size() > 0).isPresent() ? Ingredient.of(tag) : Ingredient.of(Items.NETHER_STAR);
    }

    public static Component metalName(int to) {
        ItemStack[] items = metal(to).getItems();
        return items.length == 0 ? Component.literal("?") : items[0].getHoverName();
    }

    public static int count(Inventory inventory, Ingredient wanted) {
        int count = 0;
        for (ItemStack stack : inventory.items) {
            if (wanted.test(stack)) {
                count += stack.getCount();
            }
        }
        return count;
    }

    private static boolean pay(ServerPlayer player, int stage, int amount) {
        if (player.getAbilities().instabuild) {
            return true;
        }
        Ingredient wanted = metal(stage);
        if (count(player.getInventory(), wanted) < amount) {
            say(player, Component.translatable("message.lebendeswerkzeug.needs", amount, metalName(stage)).withStyle(ChatFormatting.RED));
            return false;
        }
        player.getInventory().clearOrCountMatchingItems(wanted, amount, player.inventoryMenu.getCraftSlots());
        return true;
    }

    public static void grow(ItemStack stack, ServerPlayer player) {
        Life life = Life.of(stack);
        if (!life.readyToGrow() || !pay(player, life.stage() + 1, LifeMath.metalNeeded(life.stage()))) {
            return;
        }
        Life.Edit edit = life.edit();
        edit.stage++;
        edit.growth = 0;
        edit.food = LifeMath.maxFood(edit.stage);
        edit.save(stack);
        player.serverLevel().sendParticles(ParticleTypes.TOTEM_OF_UNDYING, player.getX(), player.getY(0.6), player.getZ(), 60, 0.5, 0.6, 0.5, 0.3);
        sound(player, SoundEvents.TOTEM_USE, 1.4f);
        say(player, Component.translatable("message.lebendeswerkzeug.grown", Component.translatable("gui.lebendeswerkzeug.stage." + edit.stage)).withStyle(ChatFormatting.LIGHT_PURPLE));
        Goals.give(player, "stage_" + edit.stage);
    }

    // ---------------------------------------------------------------- Wählen

    public static void choose(ItemStack stack, ServerPlayer player, Trait trait) {
        Life life = Life.of(stack);
        if (trait.stage() > life.stage() || life.has(trait)) {
            return;
        }
        if (life.chosen(trait.stage()) >= 0 && !pay(player, relearnStage(trait), LifeMath.RELEARN)) {
            return;
        }
        Life.Edit edit = life.edit();
        edit.traits[trait.stage() - 1] = trait.ordinal();
        edit.off &= ~(1 << trait.bit());
        silence(edit, trait);
        edit.save(stack);
        enchant(stack, player.registryAccess().lookupOrThrow(Registries.ENCHANTMENT)::getOrThrow);
        sound(player, SoundEvents.ENCHANTMENT_TABLE_USE, 1.3f);
        Goals.give(player, "chosen");
    }

    /** Für die erste Stufe gibt es kein eigenes Wachstumsmetall, dort kostet Umlernen das der zweiten. */
    public static int relearnStage(Trait trait) {
        return Math.max(2, trait.stage());
    }

    /** Nur eine Fähigkeit kann auf dem Rechtsklick liegen. */
    private static void silence(Life.Edit edit, Trait keep) {
        if (keep.active()) {
            for (Trait other : Trait.values()) {
                if (other.active() && other != keep) {
                    edit.off |= 1 << other.bit();
                }
            }
        }
    }

    public static void toggle(ItemStack stack, ServerPlayer player, int bit) {
        int talents = Talent.values().length;
        if (bit < 0 || bit >= talents + Trait.values().length) {
            return;
        }
        Life.Edit edit = Life.of(stack).edit();
        edit.off ^= 1 << bit;
        if (bit >= talents && (edit.off >> bit & 1) == 0) {
            silence(edit, Trait.values()[bit - talents]);
        }
        edit.save(stack);
        enchant(stack, player.registryAccess().lookupOrThrow(Registries.ENCHANTMENT)::getOrThrow);
    }

    /** Behutsamkeit, Glück und Plünderung liegen als echte Verzauberungen auf dem Werkzeug, sonst sehen Beutetabellen sie nicht. */
    public static void enchant(ItemStack stack, java.util.function.Function<ResourceKey<Enchantment>, ? extends net.minecraft.core.Holder<Enchantment>> find) {
        Life life = Life.of(stack);
        net.minecraft.world.item.enchantment.EnchantmentHelper.updateEnchantments(stack, all -> {
            for (var key : List.of(Enchantments.SILK_TOUCH, Enchantments.FORTUNE, Enchantments.LOOTING)) {
                boolean silk = key == Enchantments.SILK_TOUCH;
                all.set(find.apply(key), life.uses(silk ? Trait.SILK : Trait.FORTUNE) ? silk ? 1 : 3 : 0);
            }
        });
    }
}
