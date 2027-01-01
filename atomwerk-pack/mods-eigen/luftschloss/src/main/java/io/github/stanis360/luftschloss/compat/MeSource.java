package io.github.stanis360.luftschloss.compat;

import appeng.api.config.Actionable;
import appeng.api.networking.GridHelper;
import appeng.api.networking.IGrid;
import appeng.api.networking.IGridNode;
import appeng.api.networking.IInWorldGridNodeHost;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEItemKey;
import io.github.stanis360.luftschloss.job.Source;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** Holt Material direkt aus einem ME-Netz. Es reicht, irgendein Gerät des Netzes zu verbinden. */
public record MeSource(IGrid grid) implements Source {
    @Nullable
    public static Source find(Level level, BlockPos pos) {
        IInWorldGridNodeHost host = GridHelper.getNodeHost(level, pos);
        if (host == null) {
            return null;
        }
        for (Direction side : Direction.values()) {
            IGridNode node = host.getGridNode(side);
            if (node != null && node.isActive()) {
                return new MeSource(node.getGrid());
            }
        }
        return null;
    }

    @Override
    public boolean take(Item item) {
        return grid.getStorageService().getInventory().extract(AEItemKey.of(item), 1, Actionable.MODULATE, IActionSource.empty()) == 1;
    }

    @Override
    public ItemStack give(ItemStack stack) {
        long done = grid.getStorageService().getInventory().insert(AEItemKey.of(stack), stack.getCount(), Actionable.MODULATE, IActionSource.empty());
        return stack.copyWithCount((int) (stack.getCount() - done));
    }

    @Override
    public long count(Item item) {
        return grid.getStorageService().getCachedInventory().get(AEItemKey.of(item));
    }
}
