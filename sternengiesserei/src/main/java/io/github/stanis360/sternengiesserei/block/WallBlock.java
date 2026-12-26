package io.github.stanis360.sternengiesserei.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Schmelzziegel. Gehört er zu einem fertigen Tiegel, öffnet er dessen Menü. */
public class WallBlock extends Block {
    public WallBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        CrucibleBlockEntity crucible = Crucibles.at(level, pos);
        if (crucible != null && crucible.useByHand(stack, player, hand)) {
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return stack.getItem() instanceof BlockItem ? ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION
                : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        CrucibleBlockEntity crucible = Crucibles.at(level, pos);
        if (crucible == null) {
            return InteractionResult.PASS;
        }
        crucible.open(player);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        super.onRemove(state, level, pos, newState, moved);
        CrucibleBlockEntity crucible = Crucibles.at(level, pos);
        if (crucible != null && !newState.is(this)) {
            crucible.recheck();
        }
    }
}
