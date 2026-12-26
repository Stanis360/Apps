package io.github.stanis360.lagerkrake.block;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import org.jetbrains.annotations.Nullable;

/** Merkt sich alle geladenen Kraken, damit der Zeigestock die nächste findet. */
public final class Krakens {
    private static final Map<LevelAccessor, Set<BlockPos>> KNOWN = new WeakHashMap<>();

    private Krakens() {}

    static synchronized void add(Level level, BlockPos pos) {
        KNOWN.computeIfAbsent(level, l -> new HashSet<>()).add(pos.immutable());
    }

    static synchronized void remove(Level level, BlockPos pos) {
        Set<BlockPos> known = KNOWN.get(level);
        if (known != null) {
            known.remove(pos);
        }
    }

    public static synchronized void forget(LevelAccessor level) {
        KNOWN.remove(level);
    }

    /** Die nächste Krake, die bis hierher greifen kann. */
    @Nullable
    public static synchronized KrakenBlockEntity nearest(Level level, BlockPos pos) {
        KrakenBlockEntity best = null;
        for (BlockPos at : KNOWN.getOrDefault(level, Set.of())) {
            if (level.isLoaded(at) && level.getBlockEntity(at) instanceof KrakenBlockEntity kraken && kraken.reaches(pos)
                    && (best == null || at.distSqr(pos) < best.getBlockPos().distSqr(pos))) {
                best = kraken;
            }
        }
        return best;
    }
}
