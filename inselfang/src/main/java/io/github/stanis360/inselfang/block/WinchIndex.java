package io.github.stanis360.inselfang.block;

import java.util.Collection;
import java.util.Comparator;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** Alle geladenen Winden je Welt, auf Server- und Spielerseite getrennt. */
public final class WinchIndex {
    private static final Map<Level, Set<WinchBlockEntity>> WINCHES = new WeakHashMap<>();

    private WinchIndex() {}

    static synchronized void add(Level level, WinchBlockEntity winch) {
        WINCHES.computeIfAbsent(level, l -> ConcurrentHashMap.newKeySet()).add(winch);
    }

    static synchronized void remove(Level level, WinchBlockEntity winch) {
        Set<WinchBlockEntity> winches = WINCHES.get(level);
        if (winches != null) {
            winches.remove(winch);
        }
    }

    public static synchronized Collection<WinchBlockEntity> all(Level level) {
        return WINCHES.getOrDefault(level, Set.of());
    }

    @Nullable
    public static WinchBlockEntity byHeart(Level level, BlockPos pos) {
        return all(level).stream().filter(w -> pos.equals(w.heartPos())).findFirst().orElse(null);
    }

    @Nullable
    public static WinchBlockEntity byAnchor(Level level, BlockPos pos) {
        return all(level).stream().filter(w -> pos.equals(w.anchorPos())).findFirst().orElse(null);
    }

    @Nullable
    public static WinchBlockEntity nearest(Level level, BlockPos pos, int range) {
        return all(level).stream().filter(w -> !w.isRemoved() && w.getBlockPos().closerThan(pos, range))
                .min(Comparator.comparingDouble(w -> w.getBlockPos().distSqr(pos))).orElse(null);
    }
}
