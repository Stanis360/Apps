package io.github.stanis360.miniplanet.data;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public final class OreDrops {
    private OreDrops() {}

    public static List<ItemStack> of(BlockState state, ServerLevel level, BlockPos pos, ItemStack tool) {
        List<ItemStack> drops = Block.getDrops(state, level, pos, null, null, tool);
        // Packeis und Ähnliches gibt es sonst nur mit Behutsamkeit. Vom Planeten kommt dann der Block selbst.
        ItemStack self = new ItemStack(state.getBlock());
        return drops.isEmpty() && !self.isEmpty() ? List.of(self) : drops;
    }
}
