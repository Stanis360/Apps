package io.github.stanis360.stahlhimmel.compat;

import appeng.api.AECapabilities;
import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEItemKey;
import io.github.stanis360.stahlhimmel.data.Stock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.Item;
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

    public static int take(Level level, BlockPos pos, Direction side, Item item, int count) {
        var storage = level.getCapability(AECapabilities.ME_STORAGE, pos, side);
        return storage == null ? 0 : (int) storage.extract(AEItemKey.of(item), count, Actionable.MODULATE, IActionSource.empty());
    }
}
