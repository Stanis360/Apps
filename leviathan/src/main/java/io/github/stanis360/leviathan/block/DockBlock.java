package io.github.stanis360.leviathan.block;

import io.github.stanis360.leviathan.ModContent;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.Shapes;

public final class DockBlock extends MachineBlock {
    public DockBlock(Properties properties) {
        super(properties, ModContent.DOCK_ENTITY, Shapes.or(Block.box(1, 0, 1, 15, 4, 15), Block.box(4, 4, 4, 12, 16, 12)));
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState now, boolean moved) {
        if (!state.is(now.getBlock()) && level.getBlockEntity(pos) instanceof DockEntity dock) {
            dock.letGo();
        }
        super.onRemove(state, level, pos, now, moved);
    }
}
