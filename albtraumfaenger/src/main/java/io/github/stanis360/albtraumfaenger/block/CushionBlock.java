package io.github.stanis360.albtraumfaenger.block;

import com.mojang.serialization.MapCodec;
import io.github.stanis360.albtraumfaenger.ModContent;
import io.github.stanis360.albtraumfaenger.logic.Nightmare;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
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
import net.neoforged.neoforge.items.ItemHandlerHelper;
import org.jetbrains.annotations.Nullable;

/** Kissen, auf dem ein gezähmter Albtraum wohnt und arbeitet. */
public final class CushionBlock extends BaseEntityBlock {
    private static final MapCodec<CushionBlock> CODEC = simpleCodec(CushionBlock::new);
    private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 6, 15);

    public CushionBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<CushionBlock> codec() {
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
        return new CushionBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null
                : createTickerHelper(type, ModContent.CUSHION_ENTITY.get(), (l, p, s, cushion) -> cushion.serverTick());
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        if (!stack.has(ModContent.NIGHTMARE.get()) || !(level.getBlockEntity(pos) instanceof CushionBlockEntity cushion)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide) {
            ItemStack old = cushion.item();
            cushion.setItem(stack.split(1));
            ItemHandlerHelper.giveItemToPlayer(player, old);
            level.playSound(null, pos, SoundEvents.ALLAY_ITEM_GIVEN, SoundSource.BLOCKS, 0.8f, 0.8f);
            cushion.greet(player);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Leere Hand streichelt und zeigt, was er tut. Geduckt nimmt man ihn mit. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof CushionBlockEntity cushion)) {
            return InteractionResult.PASS;
        }
        Nightmare nightmare = cushion.nightmare();
        if (!level.isClientSide) {
            if (nightmare != null && player.isShiftKeyDown()) {
                ItemHandlerHelper.giveItemToPlayer(player, cushion.item());
                cushion.setItem(ItemStack.EMPTY);
            } else {
                cushion.greet(player);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moved) {
        if (!state.is(next.getBlock()) && level.getBlockEntity(pos) instanceof CushionBlockEntity cushion) {
            popResource(level, pos, cushion.item());
        }
        super.onRemove(state, level, pos, next, moved);
    }
}
