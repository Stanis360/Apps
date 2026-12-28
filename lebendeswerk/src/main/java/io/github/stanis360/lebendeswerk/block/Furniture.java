package io.github.stanis360.lebendeswerk.block;

import static io.github.stanis360.lebendeswerk.block.HousePart.STYLE;

import com.mojang.serialization.MapCodec;
import io.github.stanis360.lebendeswerk.Content;
import io.github.stanis360.lebendeswerk.logic.Fitting;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.StonecutterMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/** Alle Möbel der Wohnräume. {@code FACING} zeigt zur Vorderseite. Auf manche kann man sich setzen, an der Werkbank kann man werken. */
public final class Furniture extends HorizontalDirectionalBlock implements Socket.Holder {
    public enum Kind implements StringRepresentable {
        NIGHTSTAND, WARDROBE, LAMP, PLANT, FRIDGE, STOVE, COUNTER, SINK, CHAIR, TABLE, LOW_TABLE, SOFA_LEFT, SOFA_RIGHT, SHELF, FIREPLACE, DESK, TOILET, BASIN, TUB, WORKBENCH, SAW, CRATE,
        PLANTER, TREE, RACK;

        public final Fitting fitting = Fitting.valueOf(name());

        static Kind of(Fitting fitting) {
            return valueOf(fitting.name());
        }

        @Override
        public String getSerializedName() {
            return fitting.id();
        }
    }

    public static final MapCodec<Furniture> CODEC = simpleCodec(Furniture::new);
    public static final EnumProperty<Kind> KIND = EnumProperty.create("kind", Kind.class);
    private static final Map<Kind, VoxelShape> SHAPES = new EnumMap<>(Kind.class);

    static {
        for (Kind kind : Kind.values()) {
            boolean slim = kind == Kind.LAMP || kind == Kind.PLANT || kind == Kind.CHAIR;
            SHAPES.put(kind, slim ? Block.box(3, 0, 3, 13, kind.fitting.height, 13) : Block.box(0, 0, 0, 16, kind.fitting.height, 16));
        }
    }

    public Furniture(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(KIND, Kind.CHAIR).setValue(STYLE, HousePart.Skin.MODERN));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, KIND, STYLE);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES.get(state.getValue(KIND));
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
        return HousePart.progress(player, level, pos);
    }

    @Override
    public ItemStack getCloneItemStack(BlockState state, HitResult target, LevelReader level, BlockPos pos, Player player) {
        return Content.NEST.toStack();
    }

    @Override
    public SoundType getSoundType(BlockState state, LevelReader level, BlockPos pos, @Nullable Entity entity) {
        return switch (state.getValue(KIND)) {
            case SOFA_LEFT, SOFA_RIGHT -> SoundType.WOOL;
            case PLANT, PLANTER, TREE -> SoundType.GRASS;
            case TOILET, BASIN, TUB, FIREPLACE -> SoundType.STONE;
            default -> super.getSoundType(state, level, pos, entity);
        };
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        Kind kind = state.getValue(KIND);
        if (kind == Kind.RACK) {
            NestBlockEntity nest = Creatures.at(level, pos);
            if (nest != null && !level.isClientSide) {
                if (player.isSecondaryUseActive()) {
                    nest.openStore(player);
                } else {
                    nest.fetch(player, pos);
                }
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (player.isSecondaryUseActive()) {
            return HousePart.use(level, pos, player);
        }
        if (kind.fitting.seat > 0) {
            if (!level.isClientSide) {
                Seat.sit(player, pos, kind.fitting.seat, state.getValue(FACING).toYRot());
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (kind == Kind.WORKBENCH || kind == Kind.SAW) {
            if (!level.isClientSide) {
                ContainerLevelAccess access = ContainerLevelAccess.create(level, pos);
                player.openMenu(kind == Kind.WORKBENCH ? new SimpleMenuProvider((id, inventory, p) -> new Bench(id, inventory, access), Component.translatable("container.crafting"))
                        : new SimpleMenuProvider((id, inventory, p) -> new Cutter(id, inventory, access), Component.translatable("container.stonecutter")));
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        return HousePart.use(level, pos, player);
    }

    /** Am Regal legt man ab, was man in der Hand hat. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        NestBlockEntity nest = state.getValue(KIND) == Kind.RACK && !player.isSecondaryUseActive() ? Creatures.at(level, pos) : null;
        if (nest == null || stack.isEmpty()) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide) {
            nest.stow(player, stack);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    private static boolean near(ContainerLevelAccess access, Player player) {
        return access.evaluate((level, pos) -> level.getBlockState(pos).is(Content.FURNITURE) && player.canInteractWithBlock(pos, 4), true);
    }

    private static final class Bench extends CraftingMenu {
        private final ContainerLevelAccess where;

        Bench(int id, Inventory inventory, ContainerLevelAccess where) {
            super(id, inventory, where);
            this.where = where;
        }

        @Override
        public boolean stillValid(Player player) {
            return near(where, player);
        }
    }

    private static final class Cutter extends StonecutterMenu {
        private final ContainerLevelAccess where;

        Cutter(int id, Inventory inventory, ContainerLevelAccess where) {
            super(id, inventory, where);
            this.where = where;
        }

        @Override
        public boolean stillValid(Player player) {
            return near(where, player);
        }
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(KIND) == Kind.FIREPLACE) {
            Vec3 at = Vec3.atBottomCenterOf(pos).add(random.nextDouble() * 0.4 - 0.2, 0.35, random.nextDouble() * 0.4 - 0.2);
            level.addParticle(random.nextInt(3) == 0 ? ParticleTypes.FLAME : ParticleTypes.SMALL_FLAME, at.x, at.y, at.z, 0, 0.012, 0);
            if (random.nextInt(12) == 0) {
                level.playLocalSound(pos, SoundEvents.CAMPFIRE_CRACKLE, SoundSource.BLOCKS, 0.5f, 0.8f + random.nextFloat() * 0.4f, false);
            }
        }
    }
}
