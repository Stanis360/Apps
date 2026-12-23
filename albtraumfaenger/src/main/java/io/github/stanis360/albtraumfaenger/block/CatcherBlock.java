package io.github.stanis360.albtraumfaenger.block;

import com.mojang.serialization.MapCodec;
import io.github.stanis360.albtraumfaenger.ModContent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/** Der Nachttisch. Über ihm schwebt der gezeichnete Traumfänger. */
public final class CatcherBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    private static final MapCodec<CatcherBlock> CODEC = simpleCodec(CatcherBlock::new);
    private static final VoxelShape SHAPE = Shapes.or(Block.box(1, 3, 1, 15, 11, 15), Block.box(0, 11, 0, 16, 13, 16),
            Block.box(1, 0, 1, 4, 3, 4), Block.box(12, 0, 1, 15, 3, 4), Block.box(1, 0, 12, 4, 3, 15), Block.box(12, 0, 12, 15, 3, 15));

    public CatcherBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<CatcherBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CatcherBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null
                : createTickerHelper(type, ModContent.CATCHER_ENTITY.get(), (l, p, s, catcher) -> catcher.serverTick());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof CatcherBlockEntity catcher) {
            player.openMenu(catcher, pos);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moved) {
        if (!state.is(next.getBlock()) && level.getBlockEntity(pos) instanceof CatcherBlockEntity catcher) {
            catcher.dropItems();
        }
        super.onRemove(state, level, pos, next, moved);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        // Kleine Kerze hinten links auf dem Nachttisch.
        double[] flame = candle(state);
        level.addParticle(ParticleTypes.SMALL_FLAME, pos.getX() + flame[0], pos.getY() + 1.1, pos.getZ() + flame[1], 0, 0, 0);
    }

    private static double[] candle(BlockState state) {
        double x = 0.21875;
        double z = 0.75;
        return switch (state.getValue(FACING)) {
            case EAST -> new double[] {1 - z, x};
            case SOUTH -> new double[] {1 - x, 1 - z};
            case WEST -> new double[] {z, 1 - x};
            default -> new double[] {x, z};
        };
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    /** Komparator: 15, wenn ein Albtraum im Netz hängt, sonst der Fortschritt der Nachtwache. */
    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof CatcherBlockEntity catcher ? catcher.dream() != null ? 15 : (int) (catcher.watchShare() * 14) : 0;
    }
}
