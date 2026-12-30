package io.github.stanis360.stahlhimmel.cable;

import com.mojang.serialization.MapCodec;
import io.github.stanis360.stahlhimmel.ModContent;
import io.github.stanis360.stahlhimmel.cable.CableMenu;
import io.github.stanis360.stahlhimmel.cable.WrenchItem;
import io.github.stanis360.stahlhimmel.cable.CableLook.Box;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/** Rohre an den Seiten eines Blocks. Mit {@link #COVERED} stecken sie in einem Wandblock und sehen genau so aus wie er. */
public final class CableBlock extends BaseEntityBlock {
    public static final BooleanProperty COVERED = BooleanProperty.create("covered");
    private static final MapCodec<CableBlock> CODEC = simpleCodec(CableBlock::new);
    private static final VoxelShape UNKNOWN = box(6, 6, 6, 10, 10, 10);

    public CableBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(COVERED, false));
    }

    @Override
    protected MapCodec<CableBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(COVERED);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CableBlockEntity(pos, state);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    public static CableBlockEntity at(BlockGetter level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof CableBlockEntity pipe ? pipe : null;
    }

    @Nullable
    private static BlockState cover(BlockGetter level, BlockPos pos) {
        CableBlockEntity pipe = at(level, pos);
        return pipe == null ? null : pipe.cover();
    }

    // ------------------------------------------------------------------ Form

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (state.getValue(COVERED)) {
            return Shapes.block();
        }
        CableBlockEntity pipe = at(level, pos);
        VoxelShape shape = pipe == null ? Shapes.empty() : pipe.shape();
        return shape.isEmpty() ? UNKNOWN : shape;
    }

    /** Freie Rohre halten niemanden auf. */
    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(COVERED) ? Shapes.block() : Shapes.empty();
    }

    @Override
    protected VoxelShape getOcclusionShape(BlockState state, BlockGetter level, BlockPos pos) {
        return state.getValue(COVERED) ? Shapes.block() : Shapes.empty();
    }

    @Override
    protected VoxelShape getBlockSupportShape(BlockState state, BlockGetter level, BlockPos pos) {
        return state.getValue(COVERED) ? Shapes.block() : Shapes.empty();
    }

    @Override
    protected VoxelShape getVisualShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(COVERED) ? Shapes.block() : Shapes.empty();
    }

    @Override
    protected boolean useShapeForLightOcclusion(BlockState state) {
        return !state.getValue(COVERED);
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return !state.getValue(COVERED);
    }

    @Override
    protected int getLightBlock(BlockState state, BlockGetter level, BlockPos pos) {
        return state.getValue(COVERED) ? level.getMaxLightLevel() : 0;
    }

    @Override
    protected float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
        return state.getValue(COVERED) ? 0.2f : 1;
    }

    // ------------------------------------------------------------------ Wie der Wandblock

    @Override
    public BlockState getAppearance(BlockState state, BlockAndTintGetter level, BlockPos pos, Direction side, @Nullable BlockState queryState, @Nullable BlockPos queryPos) {
        BlockState cover = state.getValue(COVERED) ? cover(level, pos) : null;
        return cover == null ? state : cover;
    }

    @Override
    public SoundType getSoundType(BlockState state, LevelReader level, BlockPos pos, @Nullable Entity entity) {
        BlockState cover = state.getValue(COVERED) ? cover(level, pos) : null;
        return cover == null ? super.getSoundType(state, level, pos, entity) : cover.getSoundType(level, pos, entity);
    }

    @Override
    public float getExplosionResistance(BlockState state, BlockGetter level, BlockPos pos, Explosion explosion) {
        BlockState cover = state.getValue(COVERED) ? cover(level, pos) : null;
        return cover == null ? super.getExplosionResistance(state, level, pos, explosion) : cover.getExplosionResistance(level, pos, explosion);
    }

    @Override
    protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        BlockState cover = state.getValue(COVERED) ? cover(level, pos) : null;
        return cover == null ? super.getDestroyProgress(state, player, level, pos) : cover.getDestroyProgress(player, level, pos);
    }

    @Override
    public ItemStack getCloneItemStack(BlockState state, HitResult target, LevelReader level, BlockPos pos, Player player) {
        CableBlockEntity pipe = at(level, pos);
        if (pipe != null && pipe.cover() != null) {
            return pipe.cover().getCloneItemStack(target, level, pos, player);
        }
        Box hit = pipe == null ? null : pipe.hit(target.getLocation());
        int lane = hit == null ? 0 : hit.lane();
        return CableItem.of(Lane.ALL[lane], pipe == null ? 1 : pipe.tier(lane));
    }

    // ------------------------------------------------------------------ Abbauen

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        List<ItemStack> drops = new ArrayList<>();
        if (params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof CableBlockEntity pipe) {
            pipe.drops(drops);
            BlockState cover = pipe.cover();
            if (cover != null) {
                ItemStack tool = params.getOptionalParameter(LootContextParams.TOOL);
                if (!cover.requiresCorrectToolForDrops() || tool != null && tool.isCorrectToolForDrops(cover)) {
                    drops.addAll(cover.getDrops(params));
                }
            }
        }
        return drops;
    }

    /** Abbauen nimmt nur das Rohr weg, auf das man schaut. */
    @Override
    public boolean onDestroyedByPlayer(BlockState state, Level level, BlockPos pos, Player player, boolean willHarvest, FluidState fluid) {
        CableBlockEntity pipe = at(level, pos);
        if (pipe != null && pipe.cover() == null && pipe.parts() > 1) {
            Vec3 eye = player.getEyePosition();
            Vec3 to = eye.add(player.getViewVector(1).scale(player.blockInteractionRange() + 2));
            BlockHitResult hit = pipe.shape().clip(eye, to, pos);
            Box part = hit == null ? null : pipe.hit(hit.getLocation());
            if (part != null) {
                if (!level.isClientSide) {
                    List<ItemStack> drops = pipe.remove(part.lane(), part.face());
                    if (!player.isCreative()) {
                        drops.forEach(stack -> popResource(level, pos, stack));
                    }
                }
                return false;
            }
        }
        return super.onDestroyedByPlayer(state, level, pos, player, willHarvest, fluid);
    }

    // ------------------------------------------------------------------ Benutzen

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.is(ModContent.WRENCHES) && !(stack.getItem() instanceof WrenchItem)) {
            return open(level, pos, player, hit, true) ? ItemInteractionResult.sidedSuccess(level.isClientSide) : ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }
        // Mit etwas in der Hand wird gebaut, mit leerer Hand geöffnet.
        return stack.isEmpty() ? ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION : ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        return open(level, pos, player, hit, false) ? InteractionResult.sidedSuccess(level.isClientSide) : InteractionResult.PASS;
    }

    /** {@code any}: auch ohne ein Ende genau zu treffen, dann das nächste derselben Leitung. */
    public static boolean open(Level level, BlockPos pos, Player player, BlockHitResult hit, boolean any) {
        CableBlockEntity pipe = at(level, pos);
        if (pipe == null || pipe.cover() != null && !any) {
            return false;
        }
        Box part = pipe.cover() == null ? pipe.hit(hit.getLocation()) : null;
        if (!any && (part == null || part.dir() == null)) {
            return false;
        }
        if (player instanceof ServerPlayer server) {
            CableMenu.open(server, pipe, part == null ? -1 : part.lane(), part == null || part.dir() == null ? hit.getDirection() : part.dir());
        }
        return true;
    }

    // ------------------------------------------------------------------ Nachbarn

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbor, BlockPos from, boolean moved) {
        CableBlockEntity pipe = level.isClientSide ? null : at(level, pos);
        if (pipe != null) {
            pipe.refreshLater();
            pipe.wake(null);
        }
    }

    /** Kommt, sobald sich der Inhalt eines Nachbarn ändert. */
    @Override
    public void onNeighborChange(BlockState state, LevelReader level, BlockPos pos, BlockPos neighbor) {
        CableBlockEntity pipe = level.isClientSide() ? null : at(level, pos);
        if (pipe != null) {
            pipe.wake(neighbor);
        }
    }
}
