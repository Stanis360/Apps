package io.github.stanis360.ameisenstaat.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;

/** Ein Stück Glaswand. Was darin gegraben ist, weiß das Nest. */
public final class AntGlassBlock extends Block {
    public AntGlassBlock(Properties properties) {
        super(properties);
        registerDefaultState(GlassShape.start(stateDefinition.any()));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        GlassShape.add(builder);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return GlassShape.place(defaultBlockState(), context);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState neighbour, LevelAccessor level, BlockPos pos, BlockPos neighbourPos) {
        return GlassShape.connect(state, level, pos);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(GlassShape.FACING, rotation.rotate(state.getValue(GlassShape.FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(GlassShape.FACING)));
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return use(stack, state, level, pos, player, hit);
    }

    static ItemInteractionResult use(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        // Mit Glas in der Hand soll man an der Wand weiterbauen können, statt das Menü zu öffnen.
        if (stack.is(state.getBlock().asItem()) && hit.getDirection() != state.getValue(GlassShape.FACING)) {
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }
        NestBlockEntity nest = Nests.at(level, pos);
        if (nest != null && nest.useByHand(stack, player)) {
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        NestBlockEntity nest = Nests.at(level, pos);
        if (nest == null) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            nest.open(player, pos);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
