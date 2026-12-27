package io.github.stanis360.schleichrohre.line;

import io.github.stanis360.schleichrohre.part.RelayBlockEntity;
import io.github.stanis360.schleichrohre.pipe.PipeBlockEntity;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;

/** Alle Leitungen eines Servers. Sie entstehen aus den geladenen Rohren und werden nicht gespeichert. */
public final class Lines {
    @Nullable
    private static Lines current;

    private final MinecraftServer server;
    private final Map<Node, Line> byNode = new HashMap<>();
    private final Set<Line> lines = new LinkedHashSet<>();
    private final Set<Node> pending = new LinkedHashSet<>();
    private final Set<PipeBlockEntity> stale = new LinkedHashSet<>();
    private long time;

    private Lines(MinecraftServer server) {
        this.server = server;
    }

    public static Lines of(Level level) {
        MinecraftServer server = level.getServer();
        if (current == null || current.server != server) {
            current = new Lines(server);
        }
        return current;
    }

    public static void stop() {
        current = null;
    }

    public static void tick(MinecraftServer server) {
        if (current != null && current.server == server) {
            current.tick();
        }
    }

    public long time() {
        return time;
    }

    /** Verbindungen eines Rohrs beim nächsten Tick neu ansehen. */
    public void refreshLater(PipeBlockEntity pipe) {
        stale.add(pipe);
    }

    /** Die Leitung an dieser Stelle stimmt nicht mehr. */
    public void changed(Node node) {
        pending.add(node);
        Line line = byNode.get(node);
        if (line != null) {
            lines.remove(line);
            line.nodes().forEach(byNode::remove);
            line.ends().forEach(end -> pending.add(end.node()));
        }
    }

    public void forget(PipeBlockEntity pipe) {
        stale.remove(pipe);
    }

    private void freshen() {
        for (int round = 0; round < 4 && !stale.isEmpty(); round++) {
            List<PipeBlockEntity> now = new ArrayList<>(stale);
            stale.clear();
            now.forEach(pipe -> {
                if (!pipe.isRemoved()) {
                    pipe.refresh();
                }
            });
        }
    }

    private void tick() {
        time++;
        freshen();
        if (!pending.isEmpty()) {
            List<Node> now = new ArrayList<>(pending);
            pending.clear();
            now.forEach(this::lineOf);
        }
        // Beim Bewegen können Geräte Blöcke ändern, darum über eine Kopie.
        for (Line line : List.copyOf(lines)) {
            if (lines.contains(line)) {
                line.tick(time);
            }
        }
    }

    @Nullable
    private BlockEntity at(Node node) {
        ServerLevel level = server.getLevel(node.level());
        return level != null && level.isLoaded(node.pos()) ? level.getBlockEntity(node.pos()) : null;
    }

    /** Die Leitung an dieser Stelle, bei Bedarf neu gesucht. */
    @Nullable
    public Line lineOf(Node start) {
        Line known = byNode.get(start);
        if (known != null) {
            return known;
        }
        freshen();
        if (links(start) == null) {
            return null;
        }
        Line line = new Line();
        Deque<Node> open = new ArrayDeque<>(List.of(start));
        while (!open.isEmpty()) {
            Node node = open.poll();
            if (line.links.containsKey(node)) {
                continue;
            }
            List<Node> next = links(node);
            if (next == null) {
                continue;
            }
            line.links.put(node, next);
            Line old = byNode.put(node, line);
            if (old != null) {
                lines.remove(old);
            }
            if (at(node) instanceof PipeBlockEntity pipe) {
                Line.collect(line, pipe, node.lane());
            }
            open.addAll(next);
        }
        line.ends().forEach(End::reset);
        if (!line.ends().isEmpty()) {
            lines.add(line);
        }
        return line;
    }

    @Nullable
    private List<Node> links(Node node) {
        BlockEntity there = at(node);
        List<Node> out = new ArrayList<>();
        if (there instanceof PipeBlockEntity pipe && pipe.has(node.lane())) {
            for (BlockPos pos : pipe.links(node.lane())) {
                out.add(new Node(node.level(), pos, node.lane()));
            }
            return out;
        }
        if (there instanceof RelayBlockEntity relay) {
            relay.around(node.lane()).forEach(pos -> out.add(new Node(node.level(), pos, node.lane())));
            RelayBlockEntity partner = relay.partner();
            if (partner != null) {
                out.add(new Node(partner.getLevel().dimension(), partner.getBlockPos(), node.lane()));
            }
            return out;
        }
        return null;
    }
}
