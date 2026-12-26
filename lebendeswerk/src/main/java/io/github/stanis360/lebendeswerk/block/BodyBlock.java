package io.github.stanis360.lebendeswerk.block;

import com.mojang.serialization.MapCodec;
import io.github.stanis360.lebendeswerk.Content;
import io.github.stanis360.lebendeswerk.logic.Body;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/** Ein unsichtbarer Block, der den Körper anfassbar macht. Gezeichnet wird das ganze Werk vom Nest aus. */
public final class BodyBlock extends Block {
    public static final MapCodec<BodyBlock> CODEC = simpleCodec(BodyBlock::new);

    public BodyBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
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
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        NestBlockEntity nest = Creatures.at(level, pos);
        return nest == null ? ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION
                : nest.useItem(stack, player, hand, nest.body().chamberAt(pos, hit.getLocation()));
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        NestBlockEntity nest = Creatures.at(level, pos);
        if (nest == null) {
            return InteractionResult.PASS;
        }
        int chamber = nest.body().chamberAt(pos, hit.getLocation());
        if (chamber == Body.HEAD && player.isSecondaryUseActive()) {
            nest.pet(player);
        } else {
            nest.open(player, chamber);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moved) {
        if (!next.is(this) && !level.isClientSide) {
            NestBlockEntity nest = Creatures.at(level, pos);
            // Wer ein Stück Körper herausbricht, packt das ganze Werk ein.
            if (nest != null && !nest.shifting() && nest.body().blocks().contains(pos)) {
                level.destroyBlock(nest.getBlockPos(), true);
            }
        }
        super.onRemove(state, level, pos, next, moved);
    }

    @Override
    public ItemStack getCloneItemStack(BlockState state, HitResult target, LevelReader level, BlockPos pos, Player player) {
        return Content.NEST.toStack();
    }
}
