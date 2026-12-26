package io.github.stanis360.flickwerk;

import io.github.stanis360.flickwerk.compat.CuriosCompat;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;

/** Der beste getragene Talisman repariert alles, was der Spieler dabeihat. */
public final class Mending {
    private static final int STEP = 4;
    /** Jede Änderung am Gegenstand in der Hand lässt ihn kurz wippen, darum kommt er seltener dran und bekommt alles auf einmal. */
    private static final int HAND_STEP = 100;

    private Mending() {}

    public static void tick(ServerPlayer player, long time) {
        if (time % STEP != 0 || player.isSpectator() || !player.isAlive()) {
            return;
        }
        List<ItemStack> carried = carried(player);
        int tier = 0;
        for (ItemStack stack : carried) {
            if (stack.getItem() instanceof TalismanItem talisman) {
                tier = Math.max(tier, talisman.tier);
            }
        }
        if (tier == 0) {
            return;
        }
        double rate = FlickConfig.rate(tier);
        int amount = due(time, STEP, rate);
        int handAmount = time % HAND_STEP == 0 ? due(time, HAND_STEP, rate) : 0;
        ItemStack hand = player.getMainHandItem();
        for (ItemStack stack : carried) {
            if (stack == hand) {
                if (!player.isUsingItem() && (!player.swinging || nearlyBroken(stack))) {
                    repair(stack, handAmount);
                }
            } else if (stack != player.getUseItem()) {
                repair(stack, amount);
            }
        }
    }

    /** Verteilt auch krumme Werte gleichmäßig, ohne sich je Spieler etwas merken zu müssen. */
    static int due(long time, int step, double perSecond) {
        return (int) (Math.floor((time + step) / 20.0 * perSecond) - Math.floor(time / 20.0 * perSecond));
    }

    public static boolean canRepair(ItemStack stack) {
        return stack.isDamaged() && stack.isRepairable() && !stack.is(Content.NOT_PATCHED);
    }

    private static void repair(ItemStack stack, int amount) {
        if (amount > 0 && canRepair(stack)) {
            stack.setDamageValue(Math.max(0, stack.getDamageValue() - amount));
        }
    }

    private static boolean nearlyBroken(ItemStack stack) {
        return stack.isDamaged() && stack.getDamageValue() > stack.getMaxDamage() * 0.9;
    }

    private static List<ItemStack> carried(ServerPlayer player) {
        List<ItemStack> carried = new ArrayList<>();
        var inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (!stack.isEmpty()) {
                carried.add(stack);
            }
        }
        if (ModList.get().isLoaded("curios")) {
            CuriosCompat.collect(player, carried);
        }
        return carried;
    }
}
