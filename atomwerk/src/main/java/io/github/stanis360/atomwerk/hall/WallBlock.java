package io.github.stanis360.atomwerk.hall;

import com.mojang.serialization.MapCodec;
import io.github.stanis360.atomwerk.Content;
import io.github.stanis360.atomwerk.machine.Ticks;
import io.github.stanis360.atomwerk.ring.RingBlock;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/** Eine ganze Wand aus einem Gegenstand: Beim Setzen entstehen alle Blöcke, beim Abbauen verschwinden alle. Der Kern sitzt unten in der Mitte. */
public abstract class WallBlock extends BaseEntityBlock implements RingBlock {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    private static boolean clearing;

    protected WallBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LIT, false).setValue(column(), width() / 2).setValue(row(), 0));
    }

    protected abstract IntegerProperty column();

    protected abstract IntegerProperty row();

    public final int width() {
        return column().getPossibleValues().size();
    }

    public final int height() {
        return row().getPossibleValues().size();
    }

    public int x(BlockState state) {
        return state.getValue(column());
    }

    public int y(BlockState state) {
        return state.getValue(row());
    }

    /** Das Periodensystem. */
    public static final class Table extends WallBlock {
        public static final MapCodec<Table> CODEC = simpleCodec(Table::new);
        private static final IntegerProperty X = IntegerProperty.create("x", 0, Cell.COLUMNS - 1);
        private static final IntegerProperty Y = IntegerProperty.create("y", 0, Cell.ROWS - 1);

        public Table(Properties properties) {
            super(properties);
        }

        @Override
        protected MapCodec<Table> codec() {
            return CODEC;
        }

        @Override
        protected IntegerProperty column() {
            return X;
        }

        @Override
        protected IntegerProperty row() {
            return Y;
        }

        @Override
        protected BlockEntity heart(BlockPos pos, BlockState state) {
            return new TableEntity(pos, state);
        }

        @Override
        public boolean opens(BlockGetter level, BlockPos pos, BlockState state, Direction side) {
            return isHeart(state) && side != state.getValue(FACING);
        }
    }

    /** Die Anzeigewand der Leitzentrale. */
    public static final class Display extends WallBlock {
        public static final MapCodec<Display> CODEC = simpleCodec(Display::new);
        private static final IntegerProperty X = IntegerProperty.create("x", 0, 6);
        private static final IntegerProperty Y = IntegerProperty.create("y", 0, 3);

        public Display(Properties properties) {
            super(properties);
        }

        @Override
        protected MapCodec<Display> codec() {
            return CODEC;
        }

        @Override
        protected IntegerProperty column() {
            return X;
        }

        @Override
        protected IntegerProperty row() {
            return Y;
        }

        @Override
        protected BlockEntity heart(BlockPos pos, BlockState state) {
            return new Station(Content.DISPLAY_ENTITY.get(), pos, state);
        }

        @Override
        public boolean opens(BlockGetter level, BlockPos pos, BlockState state, Direction side) {
            return false;
        }
    }

    protected abstract BlockEntity heart(BlockPos pos, BlockState state);

    public boolean isHeart(BlockState state) {
        return x(state) == width() / 2 && y(state) == 0;
    }

    /** Ein Feld der Wand, vom Kern aus gesehen. Vor der Wand stehend zählt x nach rechts. */
    public BlockPos cell(BlockPos heart, Direction front, int x, int y) {
        return heart.relative(front.getCounterClockWise(), x - width() / 2).above(y);
    }

    public BlockPos heartOf(BlockPos pos, BlockState state) {
        return pos.below(y(state)).relative(state.getValue(FACING).getCounterClockWise(), width() / 2 - x(state));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, LIT, column(), row());
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction front = context.getHorizontalDirection().getOpposite();
        Level level = context.getLevel();
        for (int y = 0; y < height(); y++) {
            for (int x = 0; x < width(); x++) {
                BlockPos pos = cell(context.getClickedPos(), front, x, y);
                if (level.isOutsideBuildHeight(pos) || !level.getWorldBorder().isWithinBounds(pos) || !level.getBlockState(pos).canBeReplaced()) {
                    if (context.getPlayer() != null && !level.isClientSide) {
                        context.getPlayer().displayClientMessage(Component.translatable("message.atomwerk.no_room", width(), height(), pos.getX(), pos.getY(), pos.getZ()), true);
                    }
                    return null;
                }
            }
        }
        return defaultBlockState().setValue(FACING, front);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (!level.isClientSide) {
            raise(level, pos, state);
        }
    }

    public void raise(Level level, BlockPos heart, BlockState state) {
        for (int y = 0; y < height(); y++) {
            for (int x = 0; x < width(); x++) {
                BlockState part = state.setValue(column(), x).setValue(row(), y);
                if (!isHeart(part)) {
                    level.setBlock(cell(heart, state.getValue(FACING), x, y), part, 3);
                }
            }
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        super.onRemove(state, level, pos, next, moving);
        if (state.is(next.getBlock()) || clearing || level.isClientSide) {
            return;
        }
        clearing = true;
        try {
            BlockPos heart = heartOf(pos, state);
            for (int y = 0; y < height(); y++) {
                for (int x = 0; x < width(); x++) {
                    BlockPos there = cell(heart, state.getValue(FACING), x, y);
                    BlockState part = level.getBlockState(there);
                    if (part.is(this) && x(part) == x && y(part) == y && part.getValue(FACING) == state.getValue(FACING)) {
                        level.setBlock(there, Blocks.AIR.defaultBlockState(), 3);
                    }
                }
            }
        } finally {
            clearing = false;
        }
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.getItem() instanceof SampleItem sample && level.getBlockEntity(heartOf(pos, state)) instanceof TableEntity table) {
            if (!level.isClientSide && table.accept(sample.cell)) {
                stack.consume(1, player);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        BlockPos heart = heartOf(pos, state);
        if (!level.isClientSide && level.getBlockEntity(heart) instanceof Board board) {
            player.openMenu(board, heart);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(getDescriptionId().replaceFirst("^block", "tooltip")).withColor(0x9FB4C0));
        tooltip.add(Component.translatable("tooltip.atomwerk.wall", width(), height()).withColor(0x9FB4C0));
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return isHeart(state) ? heart(pos, state) : null;
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide || !isHeart(state) ? null : (l, pos, s, entity) -> ((Ticks) entity).tick();
    }
}
