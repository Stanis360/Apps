package io.github.stanis360.waldriese.block;

import io.github.stanis360.waldriese.WaldContent;
import it.unimi.dsi.fastutil.longs.Long2IntLinkedOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Der zusammenhängende Waldboden um ein Nest. Je Spalte zählt nur ein Feld. */
final class Forest {
    private static final int NONE = Integer.MIN_VALUE;
    /** So viel Platz bleibt beim Abkürzen neben den Füßen. */
    private static final double ROOM = 0.2;

    private final Long2IntLinkedOpenHashMap heights = new Long2IntLinkedOpenHashMap();
    private final List<BlockPos> tiles = new ArrayList<>();
    /** Es läge noch mehr Waldboden da, als die Herde schafft. */
    boolean more;

    Forest() {
        heights.defaultReturnValue(NONE);
    }

    List<BlockPos> tiles() {
        return tiles;
    }

    boolean has(int x, int z) {
        return heights.containsKey(ChunkPos.asLong(x, z));
    }

    /** Das Feld in dieser Spalte oder null. */
    @Nullable
    BlockPos at(int x, int z) {
        int y = heights.get(ChunkPos.asLong(x, z));
        return y == NONE ? null : new BlockPos(x, y, z);
    }

    boolean contains(BlockPos tile) {
        return heights.get(ChunkPos.asLong(tile.getX(), tile.getZ())) == tile.getY();
    }

    static boolean walkable(Level level, BlockPos pos) {
        if (!level.isLoaded(pos) || !level.getBlockState(pos).is(WaldContent.SOIL.get())) {
            return false;
        }
        BlockPos above = pos.above();
        BlockState state = level.getBlockState(above);
        return state.isAir() || state.getCollisionShape(level, above).isEmpty() || Plants.isPlant(state) || state.is(WaldContent.TRUNK) || state.is(WaldContent.CANOPY)
                || Plants.isFruit(level, above);
    }

    void explore(Level level, BlockPos nest, int limit) {
        heights.clear();
        tiles.clear();
        more = false;
        Deque<BlockPos> open = new ArrayDeque<>();
        for (int dy = -1; dy <= 0; dy++) {
            for (Direction side : Direction.Plane.HORIZONTAL) {
                open.add(nest.relative(side).above(dy));
            }
        }
        while (!open.isEmpty()) {
            BlockPos pos = open.poll();
            if (has(pos.getX(), pos.getZ()) || !walkable(level, pos)) {
                continue;
            }
            if (tiles.size() >= limit) {
                more = true;
                break;
            }
            heights.put(ChunkPos.asLong(pos.getX(), pos.getZ()), pos.getY());
            tiles.add(pos);
            for (Direction side : Direction.Plane.HORIZONTAL) {
                for (int dy = 0; dy >= -1; dy--) {
                    open.add(pos.relative(side).above(dy));
                }
                open.add(pos.relative(side).above());
            }
        }
    }

    @Nullable
    BlockPos nearest(Vec3 from) {
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;
        for (BlockPos tile : tiles) {
            double distance = tile.distToCenterSqr(from.x, from.y - 0.5, from.z);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = tile;
            }
        }
        return best;
    }

    /** Der Weg über Waldboden, ohne Umwege geglättet. Leer, wenn es keinen gibt. {@code stand} liegt irgendwo auf dem Feld {@code from}. */
    List<BlockPos> path(Vec3 stand, BlockPos from, BlockPos to) {
        long start = ChunkPos.asLong(from.getX(), from.getZ());
        long goal = ChunkPos.asLong(to.getX(), to.getZ());
        if (start == goal) {
            return List.of(to);
        }
        // Rückwärts gesucht, damit der Weg gleich in der richtigen Reihenfolge herauskommt.
        Long2LongOpenHashMap next = new Long2LongOpenHashMap();
        LongArrayFIFOQueue open = new LongArrayFIFOQueue();
        next.put(goal, goal);
        open.enqueue(goal);
        while (!open.isEmpty() && !next.containsKey(start)) {
            long here = open.dequeueLong();
            int x = ChunkPos.getX(here);
            int z = ChunkPos.getZ(here);
            for (int i = 0; i < 8; i++) {
                int dx = i < 4 ? (i - 1) % 2 : (i & 1) * 2 - 1;
                int dz = i < 4 ? (i - 2) % 2 : (i & 2) - 1;
                long there = ChunkPos.asLong(x + dx, z + dz);
                if (!next.containsKey(there) && step(x, z, x + dx, z + dz) && (i < 4 || step(x, z, x + dx, z) && step(x, z, x, z + dz))) {
                    next.put(there, here);
                    open.enqueue(there);
                }
            }
        }
        if (!next.containsKey(start)) {
            return List.of();
        }
        List<BlockPos> path = new ArrayList<>();
        for (long at = start; at != goal; at = next.get(at)) {
            path.add(at(ChunkPos.getX(at), ChunkPos.getZ(at)));
        }
        path.add(to);
        List<BlockPos> smooth = new ArrayList<>();
        int at = 0;
        while (at < path.size() - 1) {
            int far = path.size() - 1;
            Vec3 here = at == 0 ? stand : path.get(at).getCenter();
            while (far > at + 1 && !straight(here, path.get(at).getY(), path.get(far))) {
                far--;
            }
            if (at == 0 && far == 1 && !straight(stand, from.getY(), path.get(1))) {
                // Er steht am Rand seines Feldes und würde über eine Ecke laufen: erst in die Mitte.
                smooth.add(from);
            }
            smooth.add(path.get(far));
            at = far;
        }
        return smooth;
    }

    private boolean step(int x0, int z0, int x1, int z1) {
        int from = heights.get(ChunkPos.asLong(x0, z0));
        int to = heights.get(ChunkPos.asLong(x1, z1));
        return to != NONE && Math.abs(to - from) <= 1;
    }

    /** Ob er geradeaus gehen kann, ohne über eine fremde Ecke zu treten. */
    private boolean straight(Vec3 a, int y, BlockPos b) {
        double dx = b.getX() + 0.5 - a.x;
        double dz = b.getZ() + 0.5 - a.z;
        int steps = Math.max(1, (int) Math.ceil(Math.hypot(dx, dz) * 4));
        for (int i = 0; i <= steps; i++) {
            double x = a.x + dx * i / steps;
            double z = a.z + dz * i / steps;
            for (int corner = 0; corner < 4; corner++) {
                double cx = x + (corner % 2 == 0 ? -ROOM : ROOM);
                double cz = z + (corner < 2 ? -ROOM : ROOM);
                if (heights.get(ChunkPos.asLong((int) Math.floor(cx), (int) Math.floor(cz))) != y) {
                    return false;
                }
            }
        }
        return b.getY() == y;
    }
}
