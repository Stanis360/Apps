package io.github.stanis360.atomwerk.machine;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.stanis360.atomwerk.Content;
import io.github.stanis360.atomwerk.hall.Board;
import io.github.stanis360.atomwerk.hall.CoreEntity;
import io.github.stanis360.atomwerk.hall.SampleItem;
import io.github.stanis360.atomwerk.hall.Station;
import io.github.stanis360.atomwerk.ring.RingBlock;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class MachineBlock extends BaseEntityBlock implements RingBlock {
    public static final MapCodec<MachineBlock> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(propertiesCodec(),
            StringRepresentable.fromEnum(Kind::values).fieldOf("kind").forGetter(b -> b.kind)).apply(i, MachineBlock::new));
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    private static final VoxelShape LOW = Block.box(0, 0, 0, 16, 12, 16);
    public final Kind kind;

    public MachineBlock(Properties properties, Kind kind) {
        super(properties);
        this.kind = kind;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<MachineBlock> codec() {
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
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    public boolean opens(BlockGetter level, BlockPos pos, BlockState state, Direction side) {
        Direction front = state.getValue(FACING);
        return switch (kind) {
            case HANDSPALTER, LEITSTAND -> false;
            case SPALTER -> side.getAxis().isHorizontal() && side.getAxis() != front.getAxis();
            case LUFTSAMMLER, URKNALL -> true;
            case FAENGER, FUEGEKAMMER, KERNSCHMIEDE, SOLEPUMPE -> side != Direction.DOWN;
        };
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return kind == Kind.HANDSPALTER ? LOW : Shapes.block();
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.getBlockEntity(pos) instanceof HandSplitter hand2 && stack.is(Content.HAND_INPUT)) {
            hand2.crank(player, stack);
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        if (level.getBlockEntity(pos) instanceof CoreEntity core && (stack.is(Content.MAGNET.get().asItem()) || stack.getItem() instanceof SampleItem)) {
            if (!level.isClientSide) {
                if (!(stack.getItem() instanceof SampleItem sample)) {
                    core.build(player, stack);
                } else if (core.accept(sample.cell)) {
                    stack.consume(1, player);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        BlockEntity entity = level.getBlockEntity(pos);
        if (!level.isClientSide) {
            if (entity instanceof HandSplitter hand) {
                hand.turn(player);
            } else if (entity instanceof Panel panel) {
                player.openMenu(panel, pos);
            } else if (entity instanceof Board board) {
                player.openMenu(board, pos);
            } else if (entity instanceof Collector collector) {
                player.displayClientMessage(collector.status().text(), true);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock()) && level.getBlockEntity(pos) instanceof Panel panel) {
            for (int i = 0; i < panel.slots().getSlots(); i++) {
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), panel.slots().getStackInSlot(i));
            }
        }
        super.onRemove(state, level, pos, next, moving);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.atomwerk." + kind.getSerializedName()).withColor(0x9FB4C0));
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return switch (kind) {
            case HANDSPALTER -> new HandSplitter(pos, state);
            case SPALTER -> new Splitter(pos, state);
            case FAENGER -> new Catcher(pos, state);
            case FUEGEKAMMER, KERNSCHMIEDE -> new Fuser(pos, state);
            case LUFTSAMMLER, SOLEPUMPE -> new Collector(pos, state);
            case LEITSTAND -> new Station(Content.DESK_ENTITY.get(), pos, state);
            case URKNALL -> new CoreEntity(pos, state);
        };
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide || kind == Kind.HANDSPALTER || kind == Kind.LEITSTAND ? null : (l, pos, s, entity) -> ((Ticks) entity).tick();
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        List<ItemStack> drops = super.getDrops(state, params);
        if (params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof CoreEntity core) {
            drops.forEach(core::pack);
        }
        return drops;
    }
}
