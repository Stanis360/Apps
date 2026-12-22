package io.github.stanis360.weltenbaum.block;

import java.util.Collection;
import java.util.Comparator;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import org.jetbrains.annotations.Nullable;

/** Alle geladenen Bäume je Welt. Darüber findet ein angeklickter Block zu seinem Wurzelherz. */
public final class TreeIndex {
    private static final Map<ServerLevel, Set<HeartBlockEntity>> TREES = new WeakHashMap<>();

    private TreeIndex() {}

    static synchronized void add(ServerLevel level, HeartBlockEntity heart) {
        TREES.computeIfAbsent(level, l -> ConcurrentHashMap.newKeySet()).add(heart);
    }

    static synchronized void remove(ServerLevel level, HeartBlockEntity heart) {
        Set<HeartBlockEntity> trees = TREES.get(level);
        if (trees != null) {
            trees.remove(heart);
        }
    }

    public static synchronized Collection<HeartBlockEntity> all(ServerLevel level) {
        return TREES.getOrDefault(level, Set.of());
    }

    /** Der Baum, zu dessen Bauplan diese Stelle gehört. */
    @Nullable
    public static HeartBlockEntity find(ServerLevel level, BlockPos pos) {
        for (HeartBlockEntity heart : all(level)) {
            if (!heart.isRemoved() && heart.cellAt(pos) != null) {
                return heart;
            }
        }
        return null;
    }

    @Nullable
    public static HeartBlockEntity nearest(ServerLevel level, BlockPos pos, int range) {
        return all(level).stream()
                .filter(heart -> !heart.isRemoved() && horizontal(heart.getBlockPos(), pos) <= range
                        && Math.abs(heart.getBlockPos().getY() - pos.getY()) <= 128)
                .min(Comparator.comparingDouble(heart -> heart.getBlockPos().distSqr(pos))).orElse(null);
    }

    private static int horizontal(BlockPos a, BlockPos b) {
        return Math.max(Math.abs(a.getX() - b.getX()), Math.abs(a.getZ() - b.getZ()));
    }
}
