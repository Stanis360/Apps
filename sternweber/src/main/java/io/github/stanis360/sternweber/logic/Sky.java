package io.github.stanis360.sternweber.logic;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import org.jetbrains.annotations.Nullable;

/** Die Himmelskarte: Sterne auf einem Raster und die Verbindungen dazwischen. */
public final class Sky {
    public static final int WIDTH = 13;
    public static final int HEIGHT = 9;
    public static final int CELLS = WIDTH * HEIGHT;

    private final Map<Integer, Star> stars = new TreeMap<>();
    /** Jede Verbindung als kleinere Zelle * CELLS + größere Zelle. */
    private final Set<Integer> links = new HashSet<>();
    @Nullable
    private List<Constellation> constellations;

    public Collection<Star> stars() {
        return stars.values();
    }

    @Nullable
    public Star star(int cell) {
        return stars.get(cell);
    }

    public boolean put(Star star) {
        if (star.x() < 0 || star.y() < 0 || star.x() >= WIDTH || star.y() >= HEIGHT) {
            return false;
        }
        stars.put(star.cell(), star);
        constellations = null;
        return true;
    }

    @Nullable
    public Star remove(int cell) {
        Star star = stars.remove(cell);
        links.removeIf(link -> link / CELLS == cell || link % CELLS == cell);
        constellations = null;
        return star;
    }

    /** Zieht die Verbindung oder löst sie, wenn es sie schon gibt. */
    public boolean toggleLink(int a, int b) {
        if (a == b || !stars.containsKey(a) || !stars.containsKey(b)) {
            return false;
        }
        int link = Math.min(a, b) * CELLS + Math.max(a, b);
        if (!links.remove(link)) {
            links.add(link);
        }
        constellations = null;
        return true;
    }

    public void toggleConstellation(int cell) {
        for (Constellation constellation : constellations()) {
            if (constellation.stars().stream().anyMatch(s -> s.cell() == cell)) {
                boolean enabled = !constellation.enabled();
                constellation.stars().forEach(s -> stars.put(s.cell(), s.withEnabled(enabled)));
                constellations = null;
                return;
            }
        }
    }

    public void clear() {
        stars.clear();
        links.clear();
        constellations = null;
    }

    public List<int[]> links() {
        return links.stream().sorted().map(link -> new int[] {link / CELLS, link % CELLS}).toList();
    }

    /** Farbe, die mindestens die Hälfte der Kraft am Himmel stellt, sonst null. Sie macht eigene Zauber dieser Farbe stärker. */
    @Nullable
    public StarColor focus() {
        double[] power = new double[StarColor.COUNT];
        for (Star star : stars()) {
            power[star.color().ordinal()] += StarMath.starPower(star.size());
        }
        for (StarColor color : StarColor.values()) {
            if (power[color.ordinal()] > 0 && power[color.ordinal()] * 2 >= starPower()) {
                return color;
            }
        }
        return null;
    }

    public double starPower() {
        return stars.values().stream().mapToDouble(s -> StarMath.starPower(s.size())).sum();
    }

    /** Alle Gruppen aus mindestens zwei Sternen, in fester Reihenfolge. */
    public List<Constellation> constellations() {
        if (constellations == null) {
            constellations = find();
        }
        return constellations;
    }

    private List<Constellation> find() {
        List<int[]> all = links();
        List<Constellation> result = new ArrayList<>();
        Set<Integer> seen = new HashSet<>();
        for (int start : stars.keySet()) {
            if (!seen.add(start)) {
                continue;
            }
            List<Integer> group = new ArrayList<>();
            Deque<Integer> open = new ArrayDeque<>(List.of(start));
            while (!open.isEmpty()) {
                int cell = open.poll();
                group.add(cell);
                for (int[] link : all) {
                    int other = link[0] == cell ? link[1] : link[1] == cell ? link[0] : -1;
                    if (other >= 0 && seen.add(other)) {
                        open.add(other);
                    }
                }
            }
            if (group.size() > 1) {
                List<int[]> inner = all.stream().filter(link -> group.contains(link[0]))
                        .map(link -> new int[] {group.indexOf(link[0]), group.indexOf(link[1])}).toList();
                result.add(describe(group.stream().map(stars::get).toList(), inner));
            }
        }
        return List.copyOf(result);
    }

    /** Die stärkste Farbe gewinnt, Sterne anderer Farben zählen nur halb. */
    private static Constellation describe(List<Star> group, List<int[]> inner) {
        double[] byColor = new double[StarColor.COUNT];
        for (Star star : group) {
            byColor[star.color().ordinal()] += StarMath.starPower(star.size());
        }
        int best = 0;
        for (int i = 1; i < byColor.length; i++) {
            if (byColor[i] > byColor[best]) {
                best = i;
            }
        }
        double power = (byColor[best] + Arrays.stream(byColor).sum()) / 2;
        return new Constellation(group, inner, Shape.of(group.size(), inner), StarColor.byIndex(best), power,
                group.stream().allMatch(Star::enabled));
    }

    /** Vier Zahlen je Stern (Zelle, Farbe, Größe, an), das reicht für Speichern und Netzwerk. */
    public int[] starsToInts() {
        return stars.values().stream().flatMapToInt(s ->
                java.util.stream.IntStream.of(s.cell(), s.color().ordinal(), s.size(), s.enabled() ? 1 : 0)).toArray();
    }

    public int[] linksToInts() {
        return links.stream().sorted().mapToInt(Integer::intValue).toArray();
    }

    public void load(int[] starData, int[] linkData) {
        clear();
        for (int i = 0; i + 3 < starData.length; i += 4) {
            int cell = starData[i];
            put(new Star(cell % WIDTH, cell / WIDTH, StarColor.byIndex(starData[i + 1]),
                    Math.clamp(starData[i + 2], 1, StarMath.MAX_SIZE), starData[i + 3] == 1));
        }
        for (int link : linkData) {
            if (stars.containsKey(link / CELLS) && stars.containsKey(link % CELLS)) {
                links.add(link);
            }
        }
    }
}
