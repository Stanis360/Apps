package io.github.stanis360.atomwerk.ring;

import com.mojang.serialization.MapCodec;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.Tags;

/** Das Glasrohr. Verbindet sich von selbst, mit Schraubenschlüssel oder geduckt mit leerer Hand lässt sich eine Seite schließen. */
public final class TubeBlock extends BaseEntityBlock implements RingBlock {
    public static final MapCodec<TubeBlock> CODEC = simpleCodec(TubeBlock::new);
    public static final Map<Direction, BooleanProperty> SIDES = PipeBlock.PROPERTY_BY_DIRECTION;
    private static final VoxelShape[] SHAPES = new VoxelShape[64];

    static {
        for (int i = 0; i < 64; i++) {
            VoxelShape shape = Block.box(4, 4, 4, 12, 12, 12);
            for (Direction side : Direction.values()) {
                if ((i >> side.ordinal() & 1) != 0) {
                    shape = Shapes.or(shape, switch (side) {
                        case DOWN -> Block.box(5, 0, 5, 11, 5, 11);
                        case UP -> Block.box(5, 11, 5, 11, 16, 11);
                        case NORTH -> Block.box(5, 5, 0, 11, 11, 5);
                        case SOUTH -> Block.box(5, 5, 11, 11, 11, 16);
                        case WEST -> Block.box(0, 5, 5, 5, 11, 11);
                        case EAST -> Block.box(11, 5, 5, 16, 11, 11);
                    });
                }
            }
            SHAPES[i] = shape;
        }
    }

    public TubeBlock(Properties properties) {
        super(properties);
        BlockState state = stateDefinition.any();
        for (BooleanProperty side : SIDES.values()) {
            state = state.setValue(side, false);
        }
        registerDefaultState(state);
    }

    @Override
    protected MapCodec<TubeBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        SIDES.values().forEach(builder::add);
    }

    @Override
    public boolean opens(BlockGetter level, BlockPos pos, BlockState state, Direction side) {
        return !(level.getBlockEntity(pos) instanceof TubeEntity tube && tube.shut(side));
    }

    private static BlockState connect(BlockGetter level, BlockPos pos, BlockState state) {
        for (Direction side : Direction.values()) {
            state = state.setValue(SIDES.get(side), RingBlock.linked(level, pos, state, side));
        }
        return state;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return connect(context.getLevel(), context.getClickedPos(), defaultBlockState());
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState other, LevelAccessor level, BlockPos pos, BlockPos there) {
        return state.setValue(SIDES.get(side), RingBlock.linked(level, pos, state, side));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        int i = 0;
        for (Direction side : Direction.values()) {
            i |= state.getValue(SIDES.get(side)) ? 1 << side.ordinal() : 0;
        }
        return SHAPES[i];
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.is(Tags.Items.TOOLS_WRENCH)) {
            toggle(level, pos, player, hit);
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!player.isSecondaryUseActive()) {
            return InteractionResult.PASS;
        }
        toggle(level, pos, player, hit);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private static void toggle(Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level instanceof ServerLevel server) || !(level.getBlockEntity(pos) instanceof TubeEntity tube)) {
            return;
        }
        Vec3 at = hit.getLocation().subtract(Vec3.atCenterOf(pos));
        Direction side = Math.max(Math.abs(at.x), Math.max(Math.abs(at.y), Math.abs(at.z))) > 0.26 ? Direction.getNearest(at.x, at.y, at.z) : hit.getDirection();
        set(server, pos, side, !tube.shut(side));
        player.displayClientMessage(Component.translatable(tube.shut(side) ? "message.atomwerk.shut" : "message.atomwerk.open"), true);
    }

    /** Schließt oder öffnet eine Seite. Beim Öffnen auch beim Nachbarrohr. */
    public static void set(ServerLevel level, BlockPos pos, Direction side, boolean shut) {
        BlockPos other = pos.relative(side);
        Rings.touch(level, pos);
        if (level.getBlockEntity(pos) instanceof TubeEntity tube) {
            tube.shut(side, shut);
        }
        if (!shut && level.getBlockEntity(other) instanceof TubeEntity tube) {
            tube.shut(side.getOpposite(), false);
        }
        for (BlockPos p : new BlockPos[] {pos, other}) {
            BlockState state = level.getBlockState(p);
            if (state.getBlock() instanceof TubeBlock) {
                level.setBlock(p, connect(level, p, state), 3);
            }
        }
        Rings.touch(level, pos);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TubeEntity(pos, state);
    }
}
