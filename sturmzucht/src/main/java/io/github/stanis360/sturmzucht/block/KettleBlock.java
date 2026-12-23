package io.github.stanis360.sturmzucht.block;

import com.mojang.serialization.MapCodec;
import io.github.stanis360.sturmzucht.ModContent;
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
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.fluids.FluidUtil;
import org.jetbrains.annotations.Nullable;

public final class KettleBlock extends BaseEntityBlock {
    private static final MapCodec<KettleBlock> CODEC = simpleCodec(KettleBlock::new);
    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 14, 16);

    public KettleBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<KettleBlock> codec() {
        return CODEC;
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
        return new KettleBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null
                : createTickerHelper(type, ModContent.KETTLE_ENTITY.get(), (l, p, s, kettle) -> kettle.serverTick());
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        return FluidUtil.interactWithFluidHandler(player, hand, level, pos, hit.getDirection())
                ? ItemInteractionResult.sidedSuccess(level.isClientSide)
                : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof KettleBlockEntity kettle) {
            player.openMenu(kettle, pos);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Dampf steigt auf, solange der Sturm noch keinen Rüssel hat. Danach wirbelt der Rüssel Staub um den Kessel. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!(level.getBlockEntity(pos) instanceof KettleBlockEntity kettle) || kettle.size() <= 0) {
            return;
        }
        double x = pos.getX() + 0.5;
        double z = pos.getZ() + 0.5;
        level.addParticle(ParticleTypes.BUBBLE_POP, x + (random.nextDouble() - 0.5) * 0.6, pos.getY() + 0.85,
                z + (random.nextDouble() - 0.5) * 0.6, 0, 0.02, 0);
        for (int i = 0; i < 3; i++) {
            if (kettle.stage() < 3) {
                level.addAlwaysVisibleParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, true, x + (random.nextDouble() - 0.5) * 0.4, pos.getY() + 0.9,
                        z + (random.nextDouble() - 0.5) * 0.4, 0, 0.09, 0);
            } else {
                double angle = random.nextDouble() * Math.PI * 2;
                double radius = 0.9 + random.nextDouble() * 1.2;
                level.addParticle(ParticleTypes.POOF, x + Math.cos(angle) * radius, pos.getY() + 0.1, z + Math.sin(angle) * radius,
                        -Math.sin(angle) * 0.12, 0.03, Math.cos(angle) * 0.12);
            }
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof KettleBlockEntity kettle) {
            kettle.dropContents();
        }
        super.onRemove(state, level, pos, newState, moved);
    }
}
