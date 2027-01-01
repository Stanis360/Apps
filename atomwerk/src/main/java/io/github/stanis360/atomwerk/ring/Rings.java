package io.github.stanis360.atomwerk.ring;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import org.jetbrains.annotations.Nullable;

/** Alle Ringe einer Welt. */
public final class Rings {
    private static final Map<ServerLevel, Rings> ALL = new WeakHashMap<>();
    private final Set<RingNode> loose = new LinkedHashSet<>();
    final Set<Ring> rings = new LinkedHashSet<>();

    public static Rings of(ServerLevel level) {
        return ALL.computeIfAbsent(level, l -> new Rings());
    }

    public static void clear() {
        ALL.clear();
    }

    /** Alle Ringe in geladenen Welten dieses Servers. */
    public static List<Ring> loaded(MinecraftServer server) {
        List<Ring> found = new ArrayList<>();
        ALL.forEach((level, rings) -> {
            if (level.getServer() == server) {
                found.addAll(rings.rings);
            }
        });
        return found;
    }

    void add(RingNode node) {
        loose.add(node);
    }

    void remove(RingNode node) {
        loose.remove(node);
    }

    /** Die Nachbarn haben sich geändert: angrenzende Ringe neu bilden. */
    public static void touch(ServerLevel level, BlockPos pos) {
        if (at(level, pos) instanceof RingNode self && self.ring != null) {
            self.ring.dissolve();
        }
        for (Direction side : Direction.values()) {
            RingNode node = at(level, pos.relative(side));
            if (node != null && node.ring != null) {
                node.ring.dissolve();
            }
        }
    }

    @Nullable
    static RingNode at(ServerLevel level, BlockPos pos) {
        return level.isLoaded(pos) && level.getBlockEntity(pos) instanceof RingNode node && !node.isRemoved() ? node : null;
    }

    /** Der Ring hinter dieser Seite eines Spalters oder Sammlers. */
    @Nullable
    public static Ring beside(ServerLevel level, BlockPos pos, Direction side) {
        if (!level.isLoaded(pos.relative(side)) || !RingBlock.linked(level, pos, level.getBlockState(pos), side)) {
            return null;
        }
        RingNode node = at(level, pos.relative(side));
        return node == null ? null : node.ring;
    }

    public static void tick(ServerLevel level) {
        Rings all = ALL.get(level);
        if (all == null) {
            return;
        }
        while (!all.loose.isEmpty()) {
            RingNode start = all.loose.iterator().next();
            all.loose.remove(start);
            if (start.ring == null && !start.isRemoved()) {
                all.rings.add(new Ring(level, all, start));
            }
        }
        List<Ring> now = new ArrayList<>(all.rings);
        now.forEach(ring -> ring.tick(level));
    }
}
