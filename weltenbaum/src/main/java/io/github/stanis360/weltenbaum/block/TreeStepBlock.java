package io.github.stanis360.weltenbaum.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Stufe der Wendeltreppe im Stamm. Wächst nur, bauen lässt sich damit nicht. */
public final class TreeStepBlock extends Block implements TreePart {
    public static final EnumProperty<Half> HALF = BlockStateProperties.HALF;
    private static final VoxelShape LOW = Block.box(0, 0, 0, 16, 8, 16);
    private static final VoxelShape HIGH = Block.box(0, 8, 0, 16, 16, 16);

    public TreeStepBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(HALF, Half.BOTTOM));
    }

    @Override
    public boolean isNatural(BlockState state) {
        return true;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(HALF);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(HALF) == Half.BOTTOM ? LOW : HIGH;
    }

    @Override
    protected boolean useShapeForLightOcclusion(BlockState state) {
        return true;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        return TreePart.use(state, level, pos, player);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        return TreePart.useItem(stack, state, level, pos, player, hand);
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        TreePart.onPlayerBreak(level, pos, state);
        return super.playerWillDestroy(level, pos, state, player);
    }
}
