package io.github.stanis360.himmelszentrale.screen;

import io.github.stanis360.himmelszentrale.logic.Tiling;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Klickt man mit einer Tafel auf einen fertigen Bildschirm, wächst er zur angeklickten Seite hin weiter. */
public final class ScreenItem extends BlockItem {
    public ScreenItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Nullable
    @Override
    public BlockPlaceContext updatePlacementContext(BlockPlaceContext context) {
        Level level = context.getLevel();
        Direction face = context.getClickedFace();
        BlockPos clicked = context.replacingClickedOnBlock() ? context.getClickedPos() : context.getClickedPos().relative(face.getOpposite());
        BlockState state = level.getBlockState(clicked);
        if (!state.is(getBlock()) || state.getValue(ScreenBlock.FACING) != face) {
            return context;
        }
        Direction right = ScreenWall.right(face);
        Vec3 offset = context.getClickLocation().subtract(Vec3.atCenterOf(clicked));
        double sideways = offset.x * right.getStepX() + offset.z * right.getStepZ();
        Direction toward = Math.abs(sideways) > Math.abs(offset.y) ? sideways > 0 ? right : right.getOpposite()
                : offset.y > 0 ? Direction.UP : Direction.DOWN;
        BlockPos free = clicked;
        for (int i = 0; i < Tiling.MAX_WIDTH; i++) {
            free = free.relative(toward);
            BlockState there = level.getBlockState(free);
            if (!there.is(getBlock()) || there.getValue(ScreenBlock.FACING) != face) {
                // Zeigt auf die Tafel daneben, damit die neue dieselbe Richtung übernimmt.
                BlockPlaceContext moved = BlockPlaceContext.at(context, free, toward);
                return moved.canPlace() && moved.getClickedPos().equals(free) ? moved : null;
            }
        }
        return null;
    }
}
