package io.github.stanis360.inselfang.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Das Inselherz. Es liegt in einem der Fundorte versteckt, ein Lichtfaden darüber hilft beim Suchen. */
public final class HeartBlock extends Block {
    public static final BooleanProperty CLAIMED = BooleanProperty.create("claimed");
    private static final VoxelShape SHAPE = Block.box(2, 0, 2, 14, 16, 14);

    public HeartBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(CLAIMED, false).setValue(BlockStateProperties.WATERLOGGED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(CLAIMED, BlockStateProperties.WATERLOGGED);
    }

    @Override
    protected net.minecraft.world.level.material.FluidState getFluidState(BlockState state) {
        return state.getValue(BlockStateProperties.WATERLOGGED) ? net.minecraft.world.level.material.Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel server) {
            WinchBlockEntity winch = WinchIndex.byHeart(level, pos);
            if (winch == null) {
                player.displayClientMessage(Component.translatable("message.inselfang.no_winch"), true);
            } else if (!winch.claim(server, player)) {
                player.displayClientMessage(Component.translatable("message.inselfang.already_claimed"), true);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        double x = pos.getX() + 0.5;
        double z = pos.getZ() + 0.5;
        if (state.getValue(CLAIMED)) {
            if (random.nextInt(4) == 0) {
                level.addParticle(ParticleTypes.END_ROD, x + random.nextGaussian() * 0.3, pos.getY() + 0.6, z + random.nextGaussian() * 0.3, 0, 0.02, 0);
            }
            return;
        }
        for (int i = 0; i < 4; i++) {
            level.addAlwaysVisibleParticle(ParticleTypes.END_ROD, true, x, pos.getY() + 1 + random.nextDouble() * 22, z, 0, 0.01, 0);
        }
    }
}
