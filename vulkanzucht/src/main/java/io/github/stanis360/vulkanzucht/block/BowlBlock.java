package io.github.stanis360.vulkanzucht.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Fängt Lavabomben. Nach einem Treffer steht kurz Lava darin. */
public final class BowlBlock extends TapBlock {
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    private static final MapCodec<BowlBlock> CODEC = simpleCodec(BowlBlock::new);
    private static final VoxelShape SHAPE = Shapes.or(Block.box(4, 0, 4, 12, 6, 12), Block.box(0, 6, 0, 16, 9, 16),
            Block.box(0, 9, 0, 16, 16, 2), Block.box(0, 9, 14, 16, 16, 16), Block.box(0, 9, 2, 2, 16, 14), Block.box(14, 9, 2, 16, 16, 14));

    public BowlBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(LIT, false));
    }

    @Override
    protected MapCodec<BowlBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LIT);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }
}
