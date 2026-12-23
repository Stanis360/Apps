package io.github.stanis360.leviathan.block;

import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** Alle geladenen Maschinen einer Welt, damit niemand die Umgebung Block für Block absuchen muss. */
public final class MachineIndex {
    private static final Map<Level, Set<MachineEntity>> LOADED = Collections.synchronizedMap(new WeakHashMap<>());

    private MachineIndex() {}

    private static Set<MachineEntity> in(Level level) {
        return LOADED.computeIfAbsent(level, l -> ConcurrentHashMap.newKeySet());
    }

    static void add(Level level, MachineEntity machine) {
        in(level).add(machine);
    }

    static void remove(Level level, MachineEntity machine) {
        in(level).remove(machine);
    }

    public static <T extends MachineEntity> List<T> near(Level level, BlockPos pos, double range, Class<T> type) {
        return in(level).stream().filter(type::isInstance).map(type::cast)
                .filter(m -> !m.isRemoved() && m.getBlockPos().closerThan(pos, range))
                .sorted(Comparator.comparingDouble((T m) -> m.getBlockPos().distSqr(pos)).thenComparing(m -> m.getBlockPos().asLong())).toList();
    }

    @Nullable
    public static <T extends MachineEntity> T nearest(Level level, BlockPos pos, double range, Class<T> type) {
        List<T> found = near(level, pos, range, type);
        return found.isEmpty() ? null : found.getFirst();
    }
}
