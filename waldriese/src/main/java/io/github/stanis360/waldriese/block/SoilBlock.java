package io.github.stanis360.waldriese.block;

import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration;
import net.neoforged.neoforge.common.util.TriState;

/** Der einzige Boden, auf dem die Riesen laufen. Jede Pflanze wächst darauf, ganz ohne Wasser. */
public final class SoilBlock extends Block {
    public SoilBlock(Properties properties) {
        super(properties);
    }

    @Override
    public TriState canSustainPlant(BlockState state, BlockGetter level, BlockPos soil, Direction facing, BlockState plant) {
        return facing == Direction.UP ? TriState.TRUE : TriState.DEFAULT;
    }

    @Override
    public boolean isFertile(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }

    /** Ein wachsender Baum soll den Waldboden nicht in Erde verwandeln. */
    @Override
    public boolean onTreeGrow(BlockState state, LevelReader level, BiConsumer<BlockPos, BlockState> place, RandomSource random, BlockPos pos, TreeConfiguration config) {
        return true;
    }
}
