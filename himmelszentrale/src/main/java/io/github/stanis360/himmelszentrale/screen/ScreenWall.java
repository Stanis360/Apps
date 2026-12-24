package io.github.stanis360.himmelszentrale.screen;

import io.github.stanis360.himmelszentrale.ModContent;
import io.github.stanis360.himmelszentrale.logic.Tiling;
import io.github.stanis360.himmelszentrale.logic.Tiling.Cell;
import io.github.stanis360.himmelszentrale.logic.Tiling.Rect;
import io.github.stanis360.himmelszentrale.world.Milestones;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Setzt Tafeln, die nebeneinander an derselben Wand hängen, zu großen Bildschirmen zusammen. */
final class ScreenWall {
    /** Reicht für jeden vernünftigen Bildschirm und hält das Zusammensetzen billig. */
    private static final int MAX_PARTS = 400;
    private static final int BIG = 6;

    private ScreenWall() {}

    /** Rechts, so wie man vor dem Bildschirm steht. */
    static Direction right(Direction facing) {
        return facing.getCounterClockWise();
    }

    private static BlockPos at(BlockPos origin, Direction right, Cell cell) {
        return origin.relative(right, cell.x()).below(cell.y());
    }

    private static boolean isPart(Level level, BlockPos pos, Direction facing) {
        return level.isLoaded(pos) && level.getBlockState(pos).is(ModContent.SCREEN) && level.getBlockState(pos).getValue(ScreenBlock.FACING) == facing;
    }

    static void rebuildAround(Level level, BlockPos removed, Direction facing) {
        for (BlockPos pos : new BlockPos[] {removed.above(), removed.below(), removed.relative(right(facing)), removed.relative(right(facing).getOpposite())}) {
            if (isPart(level, pos, facing)) {
                rebuild(level, pos);
            }
        }
    }

    static void rebuild(Level level, BlockPos origin) {
        Direction facing = level.getBlockState(origin).getValue(ScreenBlock.FACING);
        Direction right = right(facing);
        Set<Cell> cells = new HashSet<>();
        ArrayDeque<Cell> open = new ArrayDeque<>();
        open.add(new Cell(0, 0));
        cells.add(open.peek());
        while (!open.isEmpty() && cells.size() < MAX_PARTS) {
            Cell cell = open.poll();
            for (Cell next : new Cell[] {new Cell(cell.x() + 1, cell.y()), new Cell(cell.x() - 1, cell.y()),
                    new Cell(cell.x(), cell.y() + 1), new Cell(cell.x(), cell.y() - 1)}) {
                if (!cells.contains(next) && isPart(level, at(origin, right, next), facing)) {
                    cells.add(next);
                    open.add(next);
                }
            }
        }
        for (Rect rect : Tiling.tile(cells)) {
            for (int y = 0; y < rect.height(); y++) {
                for (int x = 0; x < rect.width(); x++) {
                    BlockPos pos = at(origin, right, new Cell(rect.x() + x, rect.y() + y));
                    BlockState state = level.getBlockState(pos);
                    BlockState framed = state.setValue(ScreenBlock.UP, y == 0).setValue(ScreenBlock.DOWN, y == rect.height() - 1)
                            .setValue(ScreenBlock.LEFT, x == 0).setValue(ScreenBlock.RIGHT, x == rect.width() - 1);
                    if (framed != state) {
                        level.setBlock(pos, framed, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                    }
                    if (level.getBlockEntity(pos) instanceof ScreenBlockEntity screen) {
                        boolean corner = x == 0 && y == 0;
                        screen.setSize(corner ? rect.width() : 0, corner ? rect.height() : 0);
                    }
                }
            }
            if (rect.area() >= BIG && level.getNearestPlayer(origin.getX(), origin.getY(), origin.getZ(), 8, false) instanceof ServerPlayer player) {
                Milestones.award(player, Milestones.BIG_SCREEN);
            }
        }
    }
}
