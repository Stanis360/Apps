package io.github.stanis360.sternengiesserei.block;

import com.mojang.serialization.MapCodec;
import io.github.stanis360.sternengiesserei.Content;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/** Gießtisch (mit Form) oder Gießbecken (immer ganze Blöcke). */
public final class CasterBlock extends BaseEntityBlock {
    private static final MapCodec<CasterBlock> TABLE_CODEC = simpleCodec(p -> new CasterBlock(p, false));
    private static final MapCodec<CasterBlock> BASIN_CODEC = simpleCodec(p -> new CasterBlock(p, true));
    private static final VoxelShape TABLE = Shapes.or(Block.box(0, 6, 0, 16, 11, 16), Block.box(2, 0, 2, 14, 6, 14));
    private static final VoxelShape BASIN = Shapes.or(Block.box(0, 0, 0, 16, 3, 16), Block.box(0, 3, 0, 2, 11, 16), Block.box(14, 3, 0, 16, 11, 16),
            Block.box(2, 3, 0, 14, 11, 2), Block.box(2, 3, 14, 14, 11, 16));

    public final boolean basin;

    public CasterBlock(Properties properties, boolean basin) {
        super(properties);
        this.basin = basin;
    }

    @Override
    protected MapCodec<CasterBlock> codec() {
        return basin ? BASIN_CODEC : TABLE_CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return basin ? BASIN : TABLE;
    }

    @Override
    protected VoxelShape getInteractionShape(BlockState state, BlockGetter level, BlockPos pos) {
        return Block.box(0, 0, 0, 16, 11, 16);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CasterBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, Content.CASTER_ENTITY.get(), level.isClientSide ? (l, p, s, caster) -> caster.clientTick() : (l, p, s, caster) -> caster.serverTick());
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.getBlockEntity(pos) instanceof CasterBlockEntity caster && caster.useByHand(stack, player)) {
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof CasterBlockEntity caster) {
            caster.click(player);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof CasterBlockEntity caster) {
            Block.popResource(level, pos, caster.mold());
            Block.popResource(level, pos, caster.output());
        }
        super.onRemove(state, level, pos, newState, moved);
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    /** 15, wenn etwas fertig ist. */
    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof CasterBlockEntity caster && !caster.output().isEmpty() ? 15 : 0;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (level.getBlockEntity(pos) instanceof CasterBlockEntity caster && caster.cooling() && random.nextInt(2) == 0) {
            level.addParticle(ParticleTypes.SMOKE, pos.getX() + 0.3 + random.nextDouble() * 0.4, pos.getY() + 0.75, pos.getZ() + 0.3 + random.nextDouble() * 0.4, 0, 0.02, 0);
        }
    }
}
