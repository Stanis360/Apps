package io.github.stanis360.himmelsfluegel.wings;

import io.github.stanis360.himmelsfluegel.Himmelsfluegel;
import io.github.stanis360.himmelsfluegel.logic.Look;
import io.github.stanis360.himmelsfluegel.logic.Trick;
import io.github.stanis360.himmelsfluegel.logic.WingMath;
import java.util.Optional;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/** Anlegen, ablegen, wachsen und alles, was man im Menü einstellt. */
public final class Growth {
    private Growth() {}

    /** Womit die Flügel auf diese Stufe wachsen. Gibt es keines der Metalle, weil die Mod allein läuft, gilt das von Minecraft. */
    public static Ingredient metal(int stage) {
        TagKey<Item> metal = tag("growth_" + stage);
        boolean there = BuiltInRegistries.ITEM.getTag(metal).filter(items -> items.size() > 0).isPresent();
        return Ingredient.of(there ? metal : tag("growth_" + stage + "_vanilla"));
    }

    private static TagKey<Item> tag(String name) {
        return TagKey.create(Registries.ITEM, Himmelsfluegel.id(name));
    }

    public static int count(Inventory inventory, Ingredient metal) {
        return inventory.items.stream().filter(metal).mapToInt(ItemStack::getCount).sum();
    }

    /** Meter, ab einem Kilometer mit einer Nachkommastelle. */
    public static String length(double metres) {
        return metres < 1000 ? (int) metres + " m" : String.format(java.util.Locale.ROOT, "%.1f km", metres / 1000);
    }

    public static void wear(Player player, Wings wings) {
        Wings.set(player, wings.withLook(wings.look()));
        Wearing.allowFlight(player);
        player.level().playSound(null, player.blockPosition(), SoundEvents.ARMOR_EQUIP_ELYTRA.value(), SoundSource.PLAYERS, 1, 1.1f);
        player.displayClientMessage(Component.translatable("message.himmelsfluegel.worn", Component.keybind("key.himmelsfluegel.menu")), true);
        Goals.give(player, "worn");
    }

    public static void takeOff(Player player) {
        Wings wings = Wings.of(player);
        if (!wings.worn()) {
            return;
        }
        Wings.set(player, Wings.NONE);
        Wearing.allowFlight(player);
        ItemHandlerHelper.giveItemToPlayer(player, wings.toStack());
    }

    public static void grow(Player player) {
        Wings wings = Wings.of(player);
        if (!wings.readyToGrow()) {
            return;
        }
        int next = wings.stage() + 1;
        int count = WingMath.metalNeeded(wings.stage());
        Ingredient metal = metal(next);
        if (!player.getAbilities().instabuild) {
            if (count(player.getInventory(), metal) < count) {
                return;
            }
            int left = count;
            for (ItemStack stack : player.getInventory().items) {
                if (left > 0 && metal.test(stack)) {
                    int taken = Math.min(left, stack.getCount());
                    stack.shrink(taken);
                    left -= taken;
                }
            }
        }
        Wings.set(player, wings.withStage(next));
        Wearing.allowFlight(player);
        if (player.level() instanceof ServerLevel level) {
            level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1, 0.8f + next * 0.1f);
            level.playSound(null, player.blockPosition(), SoundEvents.ENDER_DRAGON_FLAP, SoundSource.PLAYERS, 0.5f, 1.4f);
            level.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.2, player.getZ(), 60, 1.2, 0.6, 1.2, 0.08);
        }
        player.displayClientMessage(Component.translatable("message.himmelsfluegel.grown", Component.translatable("gui.himmelsfluegel.stage." + next)), true);
        Goals.give(player, "stage_" + next);
    }

    public static void toggle(Player player, int number) {
        Wings wings = Wings.of(player);
        if (number >= 0 && number < Trick.values().length && Trick.SHOWN.contains(Trick.values()[number]) && wings.knows(Trick.values()[number])) {
            Wings.set(player, wings.toggled(Trick.values()[number]));
            Wearing.allowFlight(player);
        }
    }

    public static void look(Player player, int number) {
        Wings wings = Wings.of(player);
        if (wings.worn()) {
            wings = wings.withLook(number);
            Wings.set(player, wings);
            if (wings.tried() == (1 << Look.values().length) - 1) {
                Goals.give(player, "all_looks");
            }
        }
    }

    public static void hide(Player player) {
        Wings wings = Wings.of(player);
        if (wings.worn()) {
            Wings.set(player, wings.withHidden(!wings.hidden()));
        }
    }

    /** Merkt sich diesen Ort für den Heimflug oder vergisst ihn wieder. */
    public static void home(Player player) {
        Wings wings = Wings.of(player);
        if (wings.knows(Trick.HOME)) {
            Wings.set(player, wings.withHome(wings.home().isPresent() ? Optional.empty() : Optional.of(GlobalPos.of(player.level().dimension(), player.blockPosition()))));
        }
    }
}
