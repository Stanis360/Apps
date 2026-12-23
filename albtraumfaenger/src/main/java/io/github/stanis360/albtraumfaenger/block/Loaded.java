package io.github.stanis360.albtraumfaenger.block;

import java.util.Collections;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

/** Merkt sich die geladenen Blöcke einer Art je Welt, damit niemand die Umgebung absuchen muss. Nur auf dem Server. */
public final class Loaded<T extends BlockEntity> {
    private final Map<Level, Set<T>> all = new WeakHashMap<>();

    void add(T entity) {
        if (entity.getLevel() != null && !entity.getLevel().isClientSide) {
            all.computeIfAbsent(entity.getLevel(), level -> new HashSet<>()).add(entity);
        }
    }

    void remove(T entity) {
        Set<T> set = all.get(entity.getLevel());
        if (set != null) {
            set.remove(entity);
        }
    }

    public Set<T> in(Level level) {
        return all.getOrDefault(level, Collections.emptySet());
    }
}
