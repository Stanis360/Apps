package io.github.stanis360.himmelsherz.block;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Eine der sechs Säulen, die das Herz im Ritual halten. Was sie gerade tut, weiß nur der Sockel. */
public final class PillarBlock extends Block {
    private static final VoxelShape SHAPE = Shapes.or(Block.box(1, 0, 1, 15, 4, 15), Block.box(4, 4, 4, 12, 13, 12), Block.box(2, 13, 2, 14, 16, 14));

    public PillarBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide) {
            PedestalBlockEntity pedestal = PedestalBlockEntity.findFor(level, pos);
            String message = pedestal == null ? "alone" : pedestal.touch(pos) ? "caught" : "calm";
            player.displayClientMessage(Component.translatable("message.himmelsherz.pillar." + message), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
