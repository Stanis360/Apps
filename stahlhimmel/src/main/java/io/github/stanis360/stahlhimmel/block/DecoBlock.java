package io.github.stanis360.stahlhimmel.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Industrie zum Anschauen: Förderband, Schornstein, Gitter. Tut nichts, außer gut auszusehen. */
public final class DecoBlock {
    private DecoBlock() {}

    public static Block create(String name, BlockBehaviour.Properties properties) {
        return switch (name) {
            case "belt" -> new Belt(properties.noOcclusion());
            case "chimney" -> new Chimney(properties.noOcclusion());
            case "girder" -> new RotatedPillarBlock(properties);
            case "grating", "factory_glass" -> new TransparentBlock(properties.noOcclusion().isViewBlocking((s, l, p) -> false).isSuffocating((s, l, p) -> false));
            default -> new Block(properties);
        };
    }

    /** Das Band läuft in die Richtung, in die man beim Setzen schaut. */
    static final class Belt extends HorizontalDirectionalBlock {
        private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 6, 16);

        Belt(Properties properties) {
            super(properties);
        }

        @Override
        protected MapCodec<Belt> codec() {
            return simpleCodec(Belt::new);
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(FACING);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext context) {
            return defaultBlockState().setValue(FACING, context.getHorizontalDirection());
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return SHAPE;
        }
    }

    /** Raucht oben heraus, solange kein Block darauf steht. Mit Redstone geht der Rauch aus. */
    static final class Chimney extends Block {
        private static final VoxelShape SHAPE = Block.box(2, 0, 2, 14, 16, 14);

        Chimney(Properties properties) {
            super(properties);
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return SHAPE;
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            if (!level.getBlockState(pos.above()).isAir() || level.hasNeighborSignal(pos)) {
                return;
            }
            for (int i = 0; i < 3; i++) {
                level.addAlwaysVisibleParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, true, pos.getX() + 0.35 + random.nextDouble() * 0.3, pos.getY() + 1.05, pos.getZ() + 0.35 + random.nextDouble() * 0.3,
                        0, 0.05 + random.nextDouble() * 0.03, 0);
            }
        }
    }
}
