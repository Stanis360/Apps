package io.github.stanis360.wurmloch.compat;

import appeng.api.AECapabilities;
import appeng.api.stacks.AEItemKey;
import io.github.stanis360.wurmloch.data.Stock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/** Liest den Bestand eines ME-Netzes. Wird nur geladen, wenn AE2 da ist. */
public final class Ae2Stock {
    private Ae2Stock() {}

    public static boolean read(Level level, BlockPos pos, Direction side, Stock stock) {
        var storage = level.getCapability(AECapabilities.ME_STORAGE, pos, side);
        if (storage == null) {
            return false;
        }
        for (var entry : storage.getAvailableStacks()) {
            if (entry.getKey() instanceof AEItemKey key) {
                stock.add(key.getItem(), entry.getLongValue());
            }
        }
        return true;
    }
}
