package io.github.stanis360.stahlhimmel.cable;

import io.github.stanis360.stahlhimmel.cable.EndConfig.Mode;
import io.github.stanis360.stahlhimmel.cable.EndConfig.Order;
import io.github.stanis360.stahlhimmel.cable.CableBlockEntity;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Alles, was über Kabel einer Sorte zusammenhängt. */
public final class Line {
    private record Ask(End from, int kind) {}

    final Map<Node, List<Node>> links = new LinkedHashMap<>();
    private final List<End> ends = new ArrayList<>();
    private final Map<Ask, List<List<End>>> receivers = new HashMap<>();
    private final Map<Node, Map<Node, Integer>> distances = new HashMap<>();

    /** So gut wie das schwächste Stück. */
    int tier = Stage.MAX;

    public int tier() {
        return tier;
    }

    void add(End end) {
        ends.add(end);
    }

    public List<End> ends() {
        return ends;
    }

    public Collection<Node> nodes() {
        return links.keySet();
    }

    /** Nach einer neuen Einstellung stimmen die gemerkten Ziele nicht mehr. */
    public void settingsChanged() {
        receivers.clear();
        ends.forEach(End::reset);
    }

    void tick(long time) {
        for (End end : ends) {
            end.tick(this, time);
        }
    }

    /** Ziele nach Vorrang gruppiert, bei „Nächstes zuerst“ in jeder Gruppe nach Entfernung. */
    List<List<End>> receivers(End from, int kind) {
        return receivers.computeIfAbsent(new Ask(from, kind), ask -> {
            TreeMap<Integer, List<End>> groups = new TreeMap<>(Comparator.reverseOrder());
            for (End end : ends) {
                boolean same = end.pipe.getLevel() == from.pipe.getLevel() && end.target().equals(from.target());
                if (end.config.mode == Mode.PUT && !same) {
                    groups.computeIfAbsent(end.config.priority, p -> new ArrayList<>()).add(end);
                }
            }
            if (from.config.order == Order.NEAREST) {
                Map<Node, Integer> steps = distances(from.node());
                groups.values().forEach(group -> group.sort(Comparator.comparingInt(end -> steps.getOrDefault(end.node(), Integer.MAX_VALUE))));
            }
            return List.copyOf(groups.values());
        }).stream().map(group -> group.stream().allMatch(End::powered) ? group : group.stream().filter(End::powered).toList())
                .filter(group -> !group.isEmpty()).toList();
    }

    public Map<Node, Integer> distances(Node from) {
        return distances.computeIfAbsent(from, start -> {
            Map<Node, Integer> steps = new HashMap<>();
            List<Node> open = new ArrayList<>(List.of(start));
            steps.put(start, 0);
            for (int i = 0; i < open.size(); i++) {
                Node node = open.get(i);
                for (Node next : links.getOrDefault(node, List.of())) {
                    if (steps.putIfAbsent(next, steps.get(node) + 1) == null) {
                        open.add(next);
                    }
                }
            }
            return steps;
        });
    }

    static void collect(Line line, CableBlockEntity pipe, int lane) {
        pipe.ends(lane).forEach(line::add);
    }
}
