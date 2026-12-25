package io.github.stanis360.wetterwerkstatt.block;

import com.mojang.serialization.MapCodec;
import io.github.stanis360.wetterwerkstatt.ModContent;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public final class CatcherBlock extends MachineBlock<CatcherBlockEntity> {
    private static final MapCodec<CatcherBlock> CODEC = simpleCodec(CatcherBlock::new);

    public CatcherBlock(Properties properties) {
        super(properties, () -> ModContent.CATCHER_ENTITY.get(), (l, p, s, be) -> be.serverTick(), (l, p, s, be) -> be.clientTick(), box(2, 0, 2, 14, 16, 14));
    }

    @Override
    protected MapCodec<CatcherBlock> codec() {
        return CODEC;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.getBlockEntity(pos) instanceof CatcherBlockEntity catcher && catcher.accepts(stack)) {
            if (!level.isClientSide) {
                catcher.give(player, stack);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof CatcherBlockEntity catcher) {
            catcher.takeOrTell(player);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
