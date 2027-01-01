package io.github.stanis360.atomwerk.ring;

import io.github.stanis360.atomwerk.Element;
import io.github.stanis360.atomwerk.machine.Splitter;
import io.github.stanis360.atomwerk.recipe.Atoms;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;

/**
 * Alle verbundenen Rohre, Fänger und Fügekammern mit einem gemeinsamen Inhalt.
 * Was kein Fänger braucht, gilt als Überschuss und darf zurück in den Spalter.
 */
public final class Ring {
    public static final int PER_NODE = 1000;
    private static final int MIX = 12;
    private final Rings all;
    private final List<RingNode> nodes = new ArrayList<>();
    private final List<Taker> takers = new ArrayList<>();
    private final int[] amounts = new int[Element.COUNT];
    private final boolean[] wanted = new boolean[Element.COUNT];
    private final boolean[] missing = new boolean[Element.COUNT];
    private final Map<RingNode, int[]> ways = new HashMap<>();
    private int total;
    private boolean anyWanted;
    private long lastFlow = -1000;

    Ring(ServerLevel level, Rings all, RingNode start) {
        this.all = all;
        ArrayDeque<RingNode> open = new ArrayDeque<>();
        start.ring = this;
        open.add(start);
        while (!open.isEmpty()) {
            RingNode node = open.poll();
            nodes.add(node);
            for (Element e : Element.ALL) {
                amounts[e.ordinal()] += node.share[e.ordinal()];
                total += node.share[e.ordinal()];
            }
            node.share = new int[Element.COUNT];
            if (node instanceof Taker taker) {
                takers.add(taker);
            }
            for (RingNode next : neighbours(level, node).values()) {
                if (next.ring == null) {
                    next.ring = this;
                    all.remove(next);
                    open.add(next);
                }
            }
        }
        route(level);
        check();
    }

    private static Map<Direction, RingNode> neighbours(ServerLevel level, RingNode node) {
        Map<Direction, RingNode> map = new java.util.EnumMap<>(Direction.class);
        BlockPos pos = node.getBlockPos();
        for (Direction side : Direction.values()) {
            RingNode other = Rings.at(level, pos.relative(side));
            if (other != null && RingBlock.linked(level, pos, node.getBlockState(), side)) {
                map.put(side, other);
            }
        }
        return map;
    }

    /** Legt fest, wohin die Atome laufen: vom Ausgang des Spalters zu seinem Rücklauf, sonst vom Ausgang weg. */
    private void route(ServerLevel level) {
        Map<RingNode, Direction> sources = new HashMap<>();
        Map<RingNode, Direction> sinks = new HashMap<>();
        for (RingNode node : nodes) {
            for (Direction side : Direction.values()) {
                BlockPos there = node.getBlockPos().relative(side);
                if (level.isLoaded(there) && level.getBlockEntity(there) instanceof Splitter splitter && RingBlock.linked(level, node.getBlockPos(), node.getBlockState(), side)) {
                    (splitter.out() == side.getOpposite() ? sources : sinks).put(node, side);
                }
            }
        }
        boolean closed = !sources.isEmpty() && !sinks.isEmpty();
        Map<RingNode, Integer> start = distances(level, sources.isEmpty() ? List.of(nodes.getFirst()) : sources.keySet());
        Map<RingNode, Integer> goal = closed ? distances(level, sinks.keySet()) : start;
        for (RingNode node : nodes) {
            int from = sources.containsKey(node) ? sources.get(node).ordinal() : -1;
            int to = closed && sinks.containsKey(node) ? sinks.get(node).ordinal() : -1;
            for (var next : neighbours(level, node).entrySet()) {
                int step = goal.get(next.getValue()) - goal.get(node);
                if (to < 0 && step == (closed ? -1 : 1)) {
                    to = next.getKey().ordinal();
                } else if (from < 0 && step == (closed ? 1 : -1)) {
                    from = next.getKey().ordinal();
                }
            }
            ways.put(node, new int[] {from, to, start.get(node)});
        }
    }

    private static Map<RingNode, Integer> distances(ServerLevel level, Iterable<RingNode> starts) {
        Map<RingNode, Integer> found = new HashMap<>();
        ArrayDeque<RingNode> open = new ArrayDeque<>();
        for (RingNode node : starts) {
            found.put(node, 0);
            open.add(node);
        }
        while (!open.isEmpty()) {
            RingNode node = open.poll();
            for (RingNode next : neighbours(level, node).values()) {
                if (!found.containsKey(next)) {
                    found.put(next, found.get(node) + 1);
                    open.add(next);
                }
            }
        }
        return found;
    }

    int[] shareOf(RingNode node) {
        int[] part = new int[Element.COUNT];
        int i = nodes.indexOf(node);
        for (int e = 0; e < part.length && i >= 0; e++) {
            part[e] = amounts[e] / nodes.size() + (i < amounts[e] % nodes.size() ? 1 : 0);
        }
        return part;
    }

    void dissolve() {
        if (!all.rings.remove(this)) {
            return;
        }
        int n = nodes.size();
        for (int i = 0; i < n; i++) {
            RingNode node = nodes.get(i);
            for (int e = 0; e < amounts.length; e++) {
                node.share[e] = amounts[e] / n + (i < amounts[e] % n ? 1 : 0);
            }
            node.ring = null;
            if (!node.isRemoved()) {
                all.add(node);
            }
        }
        Arrays.fill(amounts, 0);
        total = 0;
    }

    void tick(ServerLevel level) {
        for (Element e : Element.ALL) {
            int i = e.ordinal();
            if (amounts[i] == 0) {
                continue;
            }
            List<Taker> asking = takers.stream().filter(t -> t.wants(e) > 0).toList();
            int left = asking.size();
            for (Taker taker : asking) {
                int n = Math.min(taker.wants(e), Math.max(1, amounts[i] / left--));
                n = Math.min(n, amounts[i]);
                if (n > 0) {
                    taker.take(e, n);
                    amounts[i] -= n;
                    total -= n;
                    lastFlow = level.getGameTime();
                }
            }
        }
        check();
        if (level.getGameTime() % 20 == 0) {
            byte[] mix = mix();
            boolean moving = total > 0 && level.getGameTime() - lastFlow < 100;
            ways.forEach((node, way) -> node.look(way[0], way[1], way[2], moving, mix));
        }
    }

    private void check() {
        anyWanted = false;
        for (Element e : Element.ALL) {
            boolean some = false;
            boolean lack = false;
            for (Taker taker : takers) {
                some |= taker.wants(e) > 0;
                lack |= taker.misses(e);
            }
            wanted[e.ordinal()] = some;
            missing[e.ordinal()] = lack;
            anyWanted |= some;
        }
    }

    /** Zwölf Atome, die zeigen, was im Ring ist, gut gemischt. */
    private byte[] mix() {
        if (total == 0) {
            return new byte[0];
        }
        byte[] mix = new byte[MIX];
        int sum = 0;
        int e = 0;
        for (int k = 0; k < MIX; k++) {
            long mark = (2L * k + 1) * total / (2 * MIX);
            while (sum + amounts[e] <= mark) {
                sum += amounts[e++];
            }
            mix[k * 5 % MIX] = (byte) e;
        }
        return mix;
    }

    public int get(Element e) {
        return amounts[e.ordinal()];
    }

    public int[] amounts() {
        return amounts;
    }

    public boolean wanted(Element e) {
        return wanted[e.ordinal()];
    }

    /** Fehlt jemandem, auch wenn der Ring gerade nichts davon hat. */
    public boolean missing(Element e) {
        return missing[e.ordinal()];
    }

    public boolean anyWanted() {
        return anyWanted;
    }

    public int total() {
        return total;
    }

    public int capacity() {
        return nodes.size() * PER_NODE;
    }

    public int size() {
        return nodes.size();
    }

    public int room() {
        return capacity() - total;
    }

    /** Was gerade niemand braucht. */
    public int excess() {
        int sum = 0;
        for (Element e : Element.ALL) {
            sum += wanted[e.ordinal()] ? 0 : amounts[e.ordinal()];
        }
        return sum;
    }

    public void add(Atoms atoms, long time) {
        atoms.map().forEach(this::put);
        lastFlow = time;
    }

    public void put(Element e, int n) {
        amounts[e.ordinal()] += n;
        total += n;
    }

    /** Holt Überschuss zurück, von jedem Element gleich viel Anteil. Gibt zurück, wie viel es war. */
    public int takeExcess(int wish) {
        int excess = excess();
        int goal = Math.min(wish, excess);
        int left = goal;
        for (Element e : Element.ALL) {
            int i = e.ordinal();
            if (!wanted[i] && amounts[i] > 0) {
                int n = Math.min(left, (int) ((long) amounts[i] * goal / excess));
                amounts[i] -= n;
                left -= n;
            }
        }
        for (Element e : Element.ALL) {
            int i = e.ordinal();
            if (!wanted[i]) {
                int n = Math.min(left, amounts[i]);
                amounts[i] -= n;
                left -= n;
            }
        }
        total -= goal;
        return goal;
    }
}
