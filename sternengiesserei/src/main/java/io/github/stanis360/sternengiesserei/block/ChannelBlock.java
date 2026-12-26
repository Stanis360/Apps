package io.github.stanis360.sternengiesserei.block;

import com.mojang.serialization.MapCodec;
import io.github.stanis360.sternengiesserei.Content;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/** Rinne. Verbindet sich mit Rinnen und Gießplätzen daneben und läuft nach unten über. */
public final class ChannelBlock extends BaseEntityBlock {
    static final Map<Direction, BooleanProperty> SIDES = PipeBlock.PROPERTY_BY_DIRECTION;
    /** Steht auf etwas Festem und bekommt darum einen Fuß. */
    public static final BooleanProperty FOOT = BooleanProperty.create("foot");
    private static final MapCodec<ChannelBlock> CODEC = simpleCodec(ChannelBlock::new);
    private static final VoxelShape TROUGH = Block.box(3, 11, 3, 13, 16, 13);
    private static final VoxelShape[] ARMS = {Block.box(3, 11, 0, 13, 16, 3), Block.box(3, 11, 13, 13, 16, 16), Block.box(0, 11, 3, 3, 16, 13), Block.box(13, 11, 3, 16, 16, 13)};

    public ChannelBlock(Properties properties) {
        super(properties);
        BlockState state = stateDefinition.any().setValue(FOOT, false);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            state = state.setValue(SIDES.get(side), false);
        }
        registerDefaultState(state);
    }

    @Override
    protected MapCodec<ChannelBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FOOT);
        Direction.Plane.HORIZONTAL.forEach(side -> builder.add(SIDES.get(side)));
    }

    private BlockState connect(BlockState state, LevelAccessor level, BlockPos pos, Direction side) {
        BlockPos at = pos.relative(side);
        BlockState neighbour = level.getBlockState(at);
        return side == Direction.DOWN ? state.setValue(FOOT, neighbour.isFaceSturdy(level, at, Direction.UP))
                : side == Direction.UP ? state
                : state.setValue(SIDES.get(side), neighbour.is(this) || neighbour.is(Content.TABLE) || neighbour.is(Content.BASIN) || neighbour.is(Content.WHEEL));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = defaultBlockState();
        for (Direction side : Direction.values()) {
            state = connect(state, context.getLevel(), context.getClickedPos(), side);
        }
        return state;
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState neighbour, LevelAccessor level, BlockPos pos, BlockPos neighbourPos) {
        return connect(state, level, pos, side);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        VoxelShape shape = TROUGH;
        int i = 0;
        for (Direction side : new Direction[] {Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST}) {
            shape = state.getValue(SIDES.get(side)) ? Shapes.or(shape, ARMS[i]) : shape;
            i++;
        }
        return shape;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ChannelBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, Content.CHANNEL_ENTITY.get(), (l, p, s, channel) -> channel.serverTick());
    }
}
