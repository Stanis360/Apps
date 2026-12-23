package io.github.stanis360.weltenbaum.block;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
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
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Holz, Bretter und Laternen, die sowohl am Baum wachsen als auch vom Spieler verbaut werden können. */
public class NaturalBlock extends Block implements TreePart {
    public NaturalBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(NATURAL, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(NATURAL);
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

    /** Leuchtendes Holz und Laternen locken nachts Glühwürmchen an. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getLightEmission(level, pos) > 0 && random.nextInt(5) == 0 && TreeLeavesBlock.isDusk(level)) {
            double x = pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 5;
            double y = pos.getY() + 0.5 + (random.nextDouble() - 0.5) * 3;
            double z = pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 5;
            if (level.getBlockState(BlockPos.containing(x, y, z)).isAir()) {
                level.addParticle(TreeLeavesBlock.glimmer(0xFFC24A), x, y, z, 0, 0, 0);
            }
        }
    }

    public static final class Lantern extends NaturalBlock {
        private static final VoxelShape SHAPE = Shapes.or(Block.box(4, 1, 4, 12, 11, 12), Block.box(7, 11, 7, 9, 16, 9));

        public Lantern(Properties properties) {
            super(properties);
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return SHAPE;
        }

        @Override
        protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
            return true;
        }
    }
}
