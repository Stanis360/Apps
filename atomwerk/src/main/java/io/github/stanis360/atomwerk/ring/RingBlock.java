package io.github.stanis360.atomwerk.ring;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;

/** Ein Block, an den sich die Leitung anschließt. */
public interface RingBlock {
    boolean opens(BlockGetter level, BlockPos pos, BlockState state, Direction side);

    static boolean linked(BlockGetter level, BlockPos pos, BlockState state, Direction side) {
        BlockPos other = pos.relative(side);
        BlockState there = level.getBlockState(other);
        return state.getBlock() instanceof RingBlock a && there.getBlock() instanceof RingBlock b
                && a.opens(level, pos, state, side) && b.opens(level, other, there, side.getOpposite());
    }
}
