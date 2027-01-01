package io.github.stanis360.atomwerk.compat;

import appeng.api.AECapabilities;
import appeng.api.stacks.AEItemKey;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/** Liest den Vorrat eines ME-Netzes. Wird nur geladen, wenn AE2 da ist. */
public final class Ae2Stock {
    private Ae2Stock() {}

    /** -1, wenn dort kein ME-Netz ist. */
    public static long count(Level level, BlockPos pos, Direction side, Item item) {
        var storage = level.getCapability(AECapabilities.ME_STORAGE, pos, side);
        return storage == null ? -1 : storage.getAvailableStacks().get(AEItemKey.of(item));
    }
}
