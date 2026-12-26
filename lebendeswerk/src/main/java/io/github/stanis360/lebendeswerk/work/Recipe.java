package io.github.stanis360.lebendeswerk.work;

import java.util.ArrayList;
import java.util.List;
import org.jetbrains.annotations.Nullable;

/**
 * Ein Auftrag von außen, zum Beispiel aus AE2: ein Weg oder mehrere hintereinander, bei denen der Saft des einen der Hauptsaft des nächsten ist.
 * {@code times} sagt, wie oft jeder Weg für eine Portion läuft. Nur der erste Weg braucht Gegenstände, nur der letzte macht welche.
 */
public record Recipe(String id, List<Way> ways, int[] times) {
    private static final int LARGEST = 64;
    private static final String THEN = ">";

    /** Sucht die kleinste Portion, die glatt aufgeht. */
    @Nullable
    public static Recipe of(List<Way> ways) {
        if (ways.isEmpty() || ways.getFirst().items().isEmpty() || ways.getLast().makes().isEmpty()) {
            return null;
        }
        for (int first = 1; first <= LARGEST; first++) {
            int[] times = new int[ways.size()];
            times[0] = first;
            boolean even = true;
            for (int i = 1; i < times.length && even; i++) {
                String juice = ways.get(i).mainJuice();
                int amount = times[i - 1] * ways.get(i - 1).juices().getOrDefault(juice, 0);
                int need = ways.get(i).drinks().get(juice);
                even = amount > 0 && amount % need == 0;
                times[i] = amount / need;
            }
            if (even) {
                return new Recipe(String.join(THEN, ways.stream().map(Way::id).toList()), List.copyOf(ways), times);
            }
        }
        return null;
    }

    /** Das Gegenstück zu {@link #id}. */
    @Nullable
    public static Recipe find(Ways all, String id) {
        List<Way> ways = new ArrayList<>();
        for (String part : id.split(THEN)) {
            Way way = all.byId(part);
            if (way == null) {
                return null;
            }
            ways.add(way);
        }
        return of(ways);
    }

    /** Der Saft, den Schritt {@code i} vom vorigen bekommt. */
    @Nullable
    String handed(int i) {
        return i == 0 ? null : ways.get(i).mainJuice();
    }
}
