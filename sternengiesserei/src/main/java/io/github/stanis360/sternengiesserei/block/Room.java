package io.github.stanis360.sternengiesserei.block;

import io.github.stanis360.sternengiesserei.Content;
import io.github.stanis360.sternengiesserei.logic.FoundryMath;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

/** Der Hohlraum eines Tiegels, beide Ecken gehören dazu. */
public record Room(BlockPos min, BlockPos max) {
    public int width() {
        return max.getX() - min.getX() + 1;
    }

    public int depth() {
        return max.getZ() - min.getZ() + 1;
    }

    public int height() {
        return max.getY() - min.getY() + 1;
    }

    public int columns() {
        return width() * depth();
    }

    public int blocks() {
        return columns() * height();
    }

    public AABB box() {
        return AABB.encapsulatingFullBlocks(min, max);
    }

    /** Boden und Wände ohne die senkrechten Ecken, denn die dürfen offen bleiben. */
    public List<BlockPos> shell() {
        List<BlockPos> out = new ArrayList<>();
        for (int x = min.getX(); x <= max.getX(); x++) {
            for (int z = min.getZ(); z <= max.getZ(); z++) {
                out.add(new BlockPos(x, min.getY() - 1, z));
            }
        }
        for (int y = min.getY(); y <= max.getY(); y++) {
            ring(out, y);
        }
        return out;
    }

    private void ring(List<BlockPos> out, int y) {
        for (int x = min.getX(); x <= max.getX(); x++) {
            out.add(new BlockPos(x, y, min.getZ() - 1));
            out.add(new BlockPos(x, y, max.getZ() + 1));
        }
        for (int z = min.getZ(); z <= max.getZ(); z++) {
            out.add(new BlockPos(min.getX() - 1, y, z));
            out.add(new BlockPos(max.getX() + 1, y, z));
        }
    }

    /** Sucht den Hohlraum hinter dem Tiegelherz. Null, wenn noch etwas fehlt. */
    @Nullable
    static Room find(Level level, BlockPos heart, Direction facing, Predicate<BlockPos> free) {
        Room floor = outline(level, heart, facing);
        if (floor == null) {
            return null;
        }
        Predicate<BlockPos> wall = pos -> pos.equals(heart) || isWall(level, pos) && free.test(pos);
        for (BlockPos pos : BlockPos.betweenClosed(floor.min.below(), floor.max.below())) {
            if (!isFloor(level, pos)) {
                return null;
            }
        }
        int height = 0;
        while (height < FoundryMath.MAX_HEIGHT && floor.layer(level, height, wall)) {
            height++;
        }
        return height == 0 ? null : new Room(floor.min, floor.max.above(height - 1));
    }

    private boolean layer(Level level, int up, Predicate<BlockPos> wall) {
        List<BlockPos> ring = new ArrayList<>();
        ring(ring, min.getY() + up);
        for (BlockPos pos : BlockPos.betweenClosed(min.above(up), max.above(up))) {
            if (!level.getBlockState(pos).isAir()) {
                return false;
            }
        }
        return ring.stream().allMatch(wall);
    }

    /** Als Boden reicht jeder feste Block, damit niemand die Insel aufgraben muss. */
    static boolean isFloor(Level level, BlockPos pos) {
        return isWall(level, pos) || level.getBlockState(pos).isFaceSturdy(level, pos, Direction.UP);
    }

    static boolean isWall(Level level, BlockPos pos) {
        return level.getBlockState(pos).is(Content.WALLS);
    }

    /** Misst die Breite und Tiefe an den Wänden, die schon stehen. */
    @Nullable
    private static Room outline(Level level, BlockPos heart, Direction facing) {
        Direction back = facing.getOpposite();
        Direction right = facing.getClockWise();
        BlockPos start = heart.relative(back);
        int deep = reach(level, start, back);
        int r = reach(level, start, right);
        int l = reach(level, start, right.getOpposite());
        if (deep < 0 || r < 0 || l < 0 || r + l + 1 > FoundryMath.MAX_WIDTH) {
            return null;
        }
        return of(start.relative(right, r), start.relative(right, -l).relative(back, deep));
    }

    /** So viele freie Blöcke liegen bis zur Wand noch dahinter, -1 wenn keine Wand kommt. */
    private static int reach(Level level, BlockPos start, Direction dir) {
        for (int i = 0; i < FoundryMath.MAX_WIDTH; i++) {
            BlockPos pos = start.relative(dir, i);
            if (isWall(level, pos)) {
                return i - 1;
            }
            if (!level.getBlockState(pos).isAir()) {
                return -1;
            }
        }
        return isWall(level, start.relative(dir, FoundryMath.MAX_WIDTH)) ? FoundryMath.MAX_WIDTH - 1 : -1;
    }

    private static Room of(BlockPos a, BlockPos b) {
        return new Room(BlockPos.min(a, b), BlockPos.max(a, b));
    }

    /** Der Bauplan, solange der Tiegel noch nicht steht: angefangene Wände zählen, sonst innen 3 x 3 und zwei hoch. */
    static Room plan(Level level, BlockPos heart, Direction facing) {
        Room begun = outline(level, heart, facing);
        if (begun != null) {
            return new Room(begun.min, begun.max.above());
        }
        Direction back = facing.getOpposite();
        Direction right = facing.getClockWise();
        BlockPos start = heart.relative(back);
        return of(start.relative(right, 1), start.relative(right, -1).relative(back, 2).above());
    }
}
