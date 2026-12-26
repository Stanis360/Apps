package io.github.stanis360.flickwerk.compat;

import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.CuriosApi;

/** Nur laden, wenn Curios da ist. */
public final class CuriosCompat {
    private CuriosCompat() {}

    public static void collect(ServerPlayer player, List<ItemStack> carried) {
        CuriosApi.getCuriosInventory(player).ifPresent(curios -> {
            var equipped = curios.getEquippedCurios();
            for (int slot = 0; slot < equipped.getSlots(); slot++) {
                ItemStack stack = equipped.getStackInSlot(slot);
                if (!stack.isEmpty()) {
                    carried.add(stack);
                }
            }
        });
    }
}
