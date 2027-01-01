package io.github.stanis360.luftschloss.build;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;

/** Gräbt unter ein fertiges Gebäude einen Keller, so groß wie das Erdgeschoss, fünf Blöcke hoch. */
final class Cellar {
    static final int DEPTH = 6;

    private Cellar() {}

    static void dig(Canvas c, Palette p) {
        Set<Long> ground = new HashSet<>();
        c.blocks.long2ObjectEntrySet().forEach(e -> {
            BlockPos pos = BlockPos.of(e.getLongKey());
            BlockState state = e.getValue();
            if (pos.getY() == 0 && !state.is(Blocks.GRASS_BLOCK) && !state.is(Blocks.DIRT) && !state.is(Blocks.DIRT_PATH) && full(state)) {
                ground.add(key(pos.getX(), pos.getZ()));
            }
        });
        // Zwei Felder nach innen: Wand unter Wand, und Vordächer oder Stufen bekommen keinen Keller
        Set<Long> walls = shrink(ground);
        Set<Long> room = shrink(walls);
        if (room.size() < 6) {
            return;
        }
        Block light = p.modern ? Blocks.SEA_LANTERN : Blocks.SHROOMLIGHT;
        for (long cell : walls) {
            int x = BlockPos.getX(cell);
            int z = BlockPos.getZ(cell);
            boolean inside = room.contains(cell);
            c.set(x, -DEPTH, z, inside ? p.deck : p.plinth.full());
            for (int y = 1 - DEPTH; y < 0; y++) {
                if (inside) {
                    c.set(x, y, z, Canvas.AIR);
                } else {
                    c.set(x, y, z, y == -2 ? p.accent : p.base);
                }
            }
        }
        List<Long> cells = new ArrayList<>(room);
        cells.sort(Long::compare);
        List<Long> lit = new ArrayList<>();
        for (long cell : cells) {
            int x = BlockPos.getX(cell);
            int z = BlockPos.getZ(cell);
            if (lit.stream().noneMatch(o -> Math.abs(BlockPos.getX(o) - x) + Math.abs(BlockPos.getZ(o) - z) < 7)) {
                lit.add(cell);
                c.set(x, -DEPTH, z, light);
            }
        }
        if (!stairs(c, p, cells, room)) {
            ladder(c, p, cells, room);
        }
    }

    /** Sucht im Erdgeschoss einen freien Streifen für eine richtige Treppe, am liebsten hinten. */
    private static boolean stairs(Canvas c, Palette p, List<Long> cells, Set<Long> room) {
        long best = Long.MIN_VALUE;
        int depth = Integer.MAX_VALUE;
        for (long cell : cells) {
            int x = BlockPos.getX(cell);
            int z = BlockPos.getZ(cell);
            if (z >= depth) {
                continue;
            }
            boolean ok = true;
            for (int a = -1; a <= DEPTH + 1 && ok; a++) {
                for (int b = -1; b <= 2 && ok; b++) {
                    ok = room.contains(key(x + a, z + b)) && c.empty(x + a, 1, z + b) && c.empty(x + a, 2, z + b) && c.empty(x + a, 3, z + b);
                }
            }
            // Dahinter muss man vorbeikommen
            if (ok && (free(c, x + 3, z - 2) || free(c, x + 3, z + 3))) {
                best = cell;
                depth = z;
            }
        }
        if (best == Long.MIN_VALUE) {
            return false;
        }
        Industry.stairs(c, p, BlockPos.getX(best), BlockPos.getZ(best), -DEPTH, DEPTH, 1, 1, true);
        return true;
    }

    private static boolean free(Canvas c, int x, int z) {
        return c.empty(x, 1, z) && c.empty(x, 2, z);
    }

    private static void ladder(Canvas c, Palette p, List<Long> cells, Set<Long> room) {
        for (int need = 4; need >= 1; need--) { // erst eine Stelle, an die man gut herankommt
            for (long cell : cells) {
                int x = BlockPos.getX(cell);
                int z = BlockPos.getZ(cell);
                int open = 0;
                for (Direction side : Direction.Plane.HORIZONTAL) {
                    open += free(c, x + side.getStepX(), z + side.getStepZ()) ? 1 : 0;
                }
                if (!free(c, x, z) || open < Math.min(need, 3)) {
                    continue;
                }
                for (Direction side : Direction.Plane.HORIZONTAL) {
                    if (room.contains(key(x + side.getStepX(), z + side.getStepZ()))) {
                        continue;
                    }
                    for (int y = 1 - DEPTH; y < 0; y++) {
                        c.set(x + side.getStepX(), y, z + side.getStepZ(), p.base);
                        c.set(x, y, z, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, side.getOpposite()));
                    }
                    c.set(x, 0, z, p.style.trapdoor.defaultBlockState().setValue(TrapDoorBlock.FACING, side.getOpposite()).setValue(TrapDoorBlock.HALF, Half.TOP));
                    return;
                }
            }
        }
    }

    private static boolean full(BlockState state) {
        return state.isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
    }

    private static long key(int x, int z) {
        return BlockPos.asLong(x, 0, z);
    }

    private static Set<Long> shrink(Set<Long> cells) {
        Set<Long> inner = new HashSet<>();
        for (long cell : cells) {
            boolean all = true;
            for (int a = -1; a <= 1 && all; a++) {
                for (int b = -1; b <= 1 && all; b++) {
                    all = cells.contains(key(BlockPos.getX(cell) + a, BlockPos.getZ(cell) + b));
                }
            }
            if (all) {
                inner.add(cell);
            }
        }
        return inner;
    }
}
