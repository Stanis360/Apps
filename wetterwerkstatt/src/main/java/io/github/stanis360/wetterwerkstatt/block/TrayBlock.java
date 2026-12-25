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

public final class TrayBlock extends MachineBlock<TrayBlockEntity> {
    private static final MapCodec<TrayBlock> CODEC = simpleCodec(TrayBlock::new);

    public TrayBlock(Properties properties) {
        super(properties, () -> ModContent.TRAY_ENTITY.get(), (l, p, s, be) -> be.serverTick(), null, box(1, 0, 1, 15, 8, 15));
    }

    @Override
    protected MapCodec<TrayBlock> codec() {
        return CODEC;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || !(level.getBlockEntity(pos) instanceof TrayBlockEntity tray) || !tray.accepts(stack)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide) {
            tray.give(player, stack);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof TrayBlockEntity tray) {
            tray.takeOrTell(player);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
