package io.github.stanis360.lebendeswerk.block;

import com.mojang.serialization.MapCodec;
import io.github.stanis360.lebendeswerk.Content;
import io.github.stanis360.lebendeswerk.logic.Body;
import io.github.stanis360.lebendeswerk.logic.Plan;
import io.github.stanis360.lebendeswerk.logic.Style;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.StairsShape;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/** Die Blöcke, aus denen das Haus besteht. Sie lassen sich nicht einzeln abbauen, solange ihr Grundstein liegt. */
public final class HousePart {
    private HousePart() {}

    /** Der Block zu einem Stück aus dem Bauplan. */
    public static BlockState state(Plan.Piece piece, Direction facing, boolean filled, Style style) {
        Direction side = switch (piece.side()) {
            case BACK -> facing;
            case FRONT -> facing.getOpposite();
            case LEFT -> facing.getCounterClockWise();
            case RIGHT -> facing.getClockWise();
        };
        return switch (piece.look()) {
            case GLASS, SMOKED -> Content.GLASS.get().defaultBlockState().setValue(Glass.SMOKED, piece.look() == Plan.Look.SMOKED).setValue(STYLE, style(style));
            case ROOM -> Content.ROOM.get().defaultBlockState().setValue(Room.FILLED, filled);
            case STEP, ROOF_STEP -> Content.STEP.get().defaultBlockState().setValue(StairBlock.HALF, piece.top() ? Half.TOP : Half.BOTTOM).setValue(StairBlock.FACING, side)
                    .setValue(StairBlock.SHAPE, piece.corner() == 0 ? StairsShape.STRAIGHT : piece.corner() < 0 ? StairsShape.OUTER_LEFT : StairsShape.OUTER_RIGHT)
                    .setValue(Step.ROOF, piece.look() == Plan.Look.ROOF_STEP).setValue(STYLE, style(style));
            case FITTING -> Content.FURNITURE.get().defaultBlockState().setValue(Furniture.KIND, Furniture.Kind.of(piece.fitting())).setValue(Furniture.FACING, side).setValue(STYLE, style(style));
            case BED_HEAD, BED_FOOT -> Content.BED.get().defaultBlockState().setValue(BedBlock.PART, piece.look() == Plan.Look.BED_HEAD ? BedPart.HEAD : BedPart.FOOT)
                    .setValue(BedBlock.FACING, side).setValue(STYLE, style(style));
            default -> Content.WALL.get().defaultBlockState().setValue(Wall.LOOK, Paint.valueOf(piece.look().name())).setValue(STYLE, style(style));
        };
    }

    public static boolean is(BlockState state) {
        return state.is(Content.WALL) || state.is(Content.GLASS) || state.is(Content.STEP) || state.is(Content.ROOM) || state.is(Content.FURNITURE) || state.is(Content.BED);
    }

    /** Ohne Grundstein bleibt nichts Unzerstörbares in der Welt zurück. */
    static float progress(Player player, BlockGetter getter, BlockPos pos) {
        return getter instanceof Level level && Creatures.at(level, pos) == null ? 0.1f : 0;
    }

    static InteractionResult use(Level level, BlockPos pos, Player player) {
        NestBlockEntity nest = Creatures.at(level, pos);
        int chamber = nest == null ? Body.NONE : nest.body().chamberAt(pos);
        if (chamber == Body.NONE) {
            // Jede Wand ist auch ein Terminal, sobald das Haus am ME-Netz hängt.
            if (nest == null || !nest.linked() || !player.isSecondaryUseActive()) {
                return InteractionResult.PASS;
            }
            if (!level.isClientSide) {
                nest.openStore(player);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (chamber == Body.FACE && player.isSecondaryUseActive()) {
            nest.pet(player);
        } else {
            nest.open(player, chamber);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Der Stil als Eigenschaft eines Blocks. Häuser aus älteren Fassungen haben sie nicht und werden modern. */
    public enum Skin implements StringRepresentable {
        MODERN, WOOD, CRYSTAL, CHERRY;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public static final EnumProperty<Skin> STYLE = EnumProperty.create("style", Skin.class);

    static Skin style(Style style) {
        return Skin.valueOf(style.name());
    }

    /** Holz klingt nach Holz, Kristall nach Kristall. */
    static SoundType sound(BlockState state, SoundType modern) {
        return switch (state.getValue(STYLE)) {
            case MODERN -> modern;
            case WOOD -> SoundType.WOOD;
            case CRYSTAL -> SoundType.AMETHYST;
            case CHERRY -> SoundType.CHERRY_WOOD;
        };
    }

    public enum Paint implements StringRepresentable {
        DARK, WHITE, BLACK, STONE, FLOOR, LAMP, GREEN, ROOF;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public static final class Wall extends Block implements Socket.Holder {
        public static final MapCodec<Wall> CODEC = simpleCodec(Wall::new);
        public static final EnumProperty<Paint> LOOK = EnumProperty.create("look", Paint.class);

        public Wall(Properties properties) {
            super(properties);
            registerDefaultState(stateDefinition.any().setValue(LOOK, Paint.WHITE).setValue(STYLE, Skin.MODERN));
        }

        @Override
        protected MapCodec<? extends Block> codec() {
            return CODEC;
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(LOOK, STYLE);
        }

        @Override
        public SoundType getSoundType(BlockState state, LevelReader level, BlockPos pos, @Nullable Entity entity) {
            return sound(state, super.getSoundType(state, level, pos, entity));
        }

        @Override
        protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moved) {
            NestBlockEntity nest = level.isClientSide ? null : Creatures.at(level, pos);
            if (nest != null) {
                nest.touched();
            }
        }

        @Override
        protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
            return progress(player, level, pos);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            return use(level, pos, player);
        }

        @Override
        public ItemStack getCloneItemStack(BlockState state, HitResult target, LevelReader level, BlockPos pos, Player player) {
            return Content.NEST.toStack();
        }
    }

    public static final class Glass extends Block implements Socket.Holder {
        public static final MapCodec<Glass> CODEC = simpleCodec(Glass::new);
        public static final BooleanProperty SMOKED = BooleanProperty.create("smoked");

        public Glass(Properties properties) {
            super(properties);
            registerDefaultState(stateDefinition.any().setValue(SMOKED, false).setValue(STYLE, Skin.MODERN));
        }

        @Override
        protected MapCodec<? extends Block> codec() {
            return CODEC;
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(SMOKED, STYLE);
        }

        @Override
        protected boolean skipRendering(BlockState state, BlockState next, Direction side) {
            return next.is(this) || super.skipRendering(state, next, side);
        }

        @Override
        protected VoxelShape getVisualShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return Shapes.empty();
        }

        @Override
        protected float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
            return 1;
        }

        @Override
        protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
            return true;
        }

        @Override
        protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
            return progress(player, level, pos);
        }

        @Override
        public ItemStack getCloneItemStack(BlockState state, HitResult target, LevelReader level, BlockPos pos, Player player) {
            return Content.NEST.toStack();
        }
    }

    public static final class Step extends StairBlock implements Socket.Holder {
        public static final BooleanProperty ROOF = BooleanProperty.create("roof");

        public Step(Properties properties) {
            super(Blocks.QUARTZ_BLOCK.defaultBlockState(), properties);
            registerDefaultState(defaultBlockState().setValue(ROOF, false).setValue(STYLE, Skin.MODERN));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(ROOF, STYLE);
        }

        @Override
        public SoundType getSoundType(BlockState state, LevelReader level, BlockPos pos, @Nullable Entity entity) {
            return sound(state, super.getSoundType(state, level, pos, entity));
        }

        @Override
        protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
            return progress(player, level, pos);
        }

        @Override
        public ItemStack getCloneItemStack(BlockState state, HitResult target, LevelReader level, BlockPos pos, Player player) {
            return Content.NEST.toStack();
        }
    }

    /** Der Platz in der Mitte eines Raums, zwei mal zwei mal zwei. Unsichtbar, denn Sockel und Organ zeichnet das Haus selbst. */
    public static final class Room extends Block implements Socket.Holder {
        public static final MapCodec<Room> CODEC = simpleCodec(Room::new);
        public static final BooleanProperty FILLED = BooleanProperty.create("filled");
        private static final VoxelShape PLINTH = Block.box(0, 0, 0, 16, 3.5, 16);

        public Room(Properties properties) {
            super(properties);
            registerDefaultState(stateDefinition.any().setValue(FILLED, false));
        }

        @Override
        protected MapCodec<? extends Block> codec() {
            return CODEC;
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(FILLED);
        }

        private static boolean upper(BlockGetter getter, BlockPos pos) {
            return getter.getBlockState(pos.below()).is(Content.ROOM);
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return state.getValue(FILLED) ? Shapes.block() : upper(level, pos) ? Shapes.empty() : PLINTH;
        }

        @Override
        protected VoxelShape getVisualShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return Shapes.empty();
        }

        @Override
        protected RenderShape getRenderShape(BlockState state) {
            return RenderShape.INVISIBLE;
        }

        @Override
        protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
            return true;
        }

        @Override
        protected float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
            return 1;
        }

        @Override
        protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
            return progress(player, level, pos);
        }

        @Override
        protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            NestBlockEntity nest = Creatures.at(level, pos);
            return nest == null ? ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION : nest.useItem(stack, player, hand, nest.body().chamberAt(pos));
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            return use(level, pos, player);
        }

        @Override
        public ItemStack getCloneItemStack(BlockState state, HitResult target, LevelReader level, BlockPos pos, Player player) {
            NestBlockEntity nest = level instanceof Level world ? Creatures.at(world, pos) : null;
            int chamber = nest == null ? -1 : nest.body().chamberAt(pos);
            ItemStack organ = chamber < 0 ? ItemStack.EMPTY : nest.organs.getStackInSlot(chamber);
            return organ.isEmpty() ? Content.NEST.toStack() : organ.copy();
        }
    }
}
