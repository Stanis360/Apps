package io.github.stanis360.sternweber.beast;

import io.github.stanis360.sternweber.block.LoomBlockEntity;
import io.github.stanis360.sternweber.logic.BeastKind;
import io.github.stanis360.sternweber.logic.BeastMath;
import io.github.stanis360.sternweber.logic.BeastRole;
import io.github.stanis360.sternweber.logic.StarColor;
import io.github.stanis360.sternweber.net.FxPayload;
import io.github.stanis360.sternweber.magic.Progress;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionBrewing;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

/** Braut gewünschte Tränke aus einer Zutatenkiste und hält gewählte Wirkungen auf seinem Besitzer. */
final class Swan extends Beast {
    private static final int BOTTLES = 3;
    private static final int MAX_STEPS = 6;
    private static final int EFFECT_TICKS = 40;
    private static final int RENEW_BELOW = 220;

    /** Ein Brauweg: die Zutaten der Reihe nach. */
    private record Recipe(List<ItemStack> ingredients) {}

    private record Node(ItemStack potion, List<ItemStack> used) {}

    private int time;
    @Nullable
    private Place source;
    @Nullable
    private Place target;
    @Nullable
    private Wish wish;

    Swan() {
        super(BeastKind.SWAN);
    }

    @Override
    Gait gait() {
        return Gait.FLY;
    }

    @Nullable
    private static Vec3 fly(MinecraftServer server, @Nullable Place place) {
        ServerLevel level = place == null ? null : place.level(server);
        return level == null ? null : onTop(level, place);
    }

    @Override
    Vec3 plan(ServerLevel level, LoomBlockEntity loom) {
        MinecraftServer server = level.getServer();
        if (!cargo.isEmpty()) {
            target = places(BeastRole.GIVE).stream().filter(p -> accepts(p.items(server), cargo.getFirst())).findFirst().orElse(null);
            status = "full";
            return fly(server, target);
        }
        if (places(BeastRole.TAKE).isEmpty() || places(BeastRole.GIVE).isEmpty()) {
            status = "no_places";
            return null;
        }
        status = wishes().isEmpty() ? "no_wishes" : "waits";
        for (Wish each : wishes()) {
            int have = 0;
            boolean space = false;
            for (Place place : places(BeastRole.GIVE)) {
                IItemHandler items = place.items(server);
                have += items == null ? 0 : count(items, each::matches);
                space |= accepts(items, each.stack());
            }
            if (have >= each.count() || !space) {
                continue;
            }
            status = "no_ingredients";
            for (Place place : places(BeastRole.TAKE)) {
                IItemHandler items = place.items(server);
                if (items != null && count(items, stack -> stack.is(Items.GLASS_BOTTLE)) >= BOTTLES && find(level.potionBrewing(), items, each.stack()) != null) {
                    source = place;
                    wish = each;
                    return fly(server, place);
                }
            }
        }
        return null;
    }

    @Override
    boolean arrived(ServerLevel level, LoomBlockEntity loom) {
        MinecraftServer server = level.getServer();
        if (!cargo.isEmpty()) {
            if (target != null && unload(target.items(server))) {
                sparkle(level, onTop(level, target));
            }
            return true;
        }
        IItemHandler items = source == null ? null : source.items(server);
        if (items == null || wish == null) {
            return true;
        }
        int brews = Math.min(BeastMath.brews(level()), Math.ceilDiv(wish.count(), BOTTLES));
        for (int i = 0; i < brews; i++) {
            Recipe recipe = count(items, stack -> stack.is(Items.GLASS_BOTTLE)) < BOTTLES ? null : find(level.potionBrewing(), items, wish.stack());
            if (recipe == null || !pay(loom)) {
                break;
            }
            remove(items, new ItemStack(Items.GLASS_BOTTLE), BOTTLES);
            recipe.ingredients.forEach(ingredient -> remove(items, ingredient, 1));
            load(wish.stack().copyWithCount(BOTTLES));
        }
        if (!cargo.isEmpty()) {
            sparkle(level, onTop(level, source));
        }
        return true;
    }

    private static void remove(IItemHandler items, ItemStack wanted, int amount) {
        for (int slot = 0; slot < items.getSlots() && amount > 0; slot++) {
            if (ItemStack.isSameItemSameComponents(items.getStackInSlot(slot), wanted)) {
                amount -= items.extractItem(slot, amount, false).getCount();
            }
        }
    }

    /** Sucht von der Wasserflasche aus den kürzesten Brauweg mit dem, was in der Kiste liegt. */
    @Nullable
    private static Recipe find(PotionBrewing brewing, IItemHandler items, ItemStack wanted) {
        List<ItemStack> available = new ArrayList<>();
        for (int slot = 0; slot < items.getSlots(); slot++) {
            ItemStack stack = items.getStackInSlot(slot);
            if (!stack.isEmpty() && brewing.isIngredient(stack) && available.stream().noneMatch(a -> ItemStack.isSameItemSameComponents(a, stack))) {
                available.add(stack.copyWithCount(1));
            }
        }
        Set<String> seen = new HashSet<>();
        Deque<Node> open = new ArrayDeque<>(List.of(new Node(PotionContents.createItemStack(Items.POTION, Potions.WATER), List.of())));
        while (!open.isEmpty()) {
            Node node = open.poll();
            if (same(node.potion, wanted)) {
                return new Recipe(node.used);
            }
            if (node.used.size() >= MAX_STEPS) {
                continue;
            }
            for (ItemStack ingredient : available) {
                if (!brewing.hasMix(node.potion, ingredient)) {
                    continue;
                }
                ItemStack result = brewing.mix(ingredient, node.potion);
                List<ItemStack> used = new ArrayList<>(node.used);
                used.add(ingredient);
                long needed = used.stream().filter(u -> ItemStack.isSameItemSameComponents(u, ingredient)).count();
                if (count(items, stack -> ItemStack.isSameItemSameComponents(stack, ingredient)) >= needed && seen.add(key(result))) {
                    open.add(new Node(result, used));
                }
            }
        }
        return null;
    }

    private static boolean same(ItemStack a, ItemStack b) {
        return a.is(b.getItem()) && key(a).equals(key(b));
    }

    private static String key(ItemStack stack) {
        Item item = stack.getItem();
        String potion = stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).potion().map(Holder::getRegisteredName).orElse("");
        return item + "/" + potion;
    }

    // ---- Wirkungen

    @Override
    void always(ServerLevel level, LoomBlockEntity loom) {
        if (++time % EFFECT_TICKS != 0 || owner() == null || wishes().stream().noneMatch(Wish::hold)) {
            return;
        }
        ServerPlayer player = level.getServer().getPlayerList().getPlayer(owner());
        if (player == null || !player.isAlive()) {
            return;
        }
        for (Wish each : wishes()) {
            PotionContents contents = each.stack().getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);
            if (each.hold() && needs(player, contents) && drink(level.getServer(), each)) {
                double longer = BeastMath.potionTime(level());
                contents.forEachEffect(effect -> player.addEffect(new MobEffectInstance(effect.getEffect(),
                        (int) (effect.getDuration() * longer), effect.getAmplifier(), true, false, true)));
                Vec3 at = player.position().add(0, 1, 0);
                FxPayload.send(player.serverLevel(), FxPayload.Kind.NOVA, StarColor.WHITE, at, at.add(0, 0.2, 0), 10);
                Progress.award(player, "swan_effect");
            }
        }
    }

    /** Nur Wirkungen mit Dauer, sonst würde ein Heiltrank ständig neu getrunken. */
    private static boolean needs(ServerPlayer player, PotionContents contents) {
        boolean needed = false;
        for (MobEffectInstance effect : contents.getAllEffects()) {
            if (effect.getEffect().value().isInstantenous()) {
                return false;
            }
            MobEffectInstance active = player.getEffect(effect.getEffect());
            needed |= active == null || active.getAmplifier() <= effect.getAmplifier() && active.endsWithin(RENEW_BELOW);
        }
        return needed;
    }

    /** Verbraucht eine Flasche aus dem Vorrat und legt das leere Glas zurück. */
    private boolean drink(MinecraftServer server, Wish each) {
        for (Place place : places(BeastRole.GIVE)) {
            IItemHandler items = place.items(server);
            if (items != null && count(items, each::matches) > 0) {
                remove(items, each.stack(), 1);
                for (Place back : places(BeastRole.TAKE)) {
                    IItemHandler glass = back.items(server);
                    if (glass != null && put(glass, new ItemStack(Items.GLASS_BOTTLE)).isEmpty()) {
                        break;
                    }
                }
                return true;
            }
        }
        return false;
    }
}
