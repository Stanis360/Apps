package io.github.stanis360.sternweber.logic;

import java.util.List;
import java.util.Locale;
import org.jetbrains.annotations.Nullable;

/**
 * Die Form eines Sternbilds bestimmt die Art des Zaubers. Es zählt nur, wie die Sterne verbunden sind,
 * nicht wo sie stehen. Darum sieht jeder Himmel anders aus.
 */
public enum Shape {
    /** Drei Sterne im Kreis: Segen für Spieler. */
    TRIANGLE,
    /** Ein Kreis aus vier oder mehr Sternen: verwandelt Gegenstände. */
    RING,
    /** Ein Stern in der Mitte, drei oder mehr Strahlen: lässt Gegenstände regnen. */
    CROWN,
    /** Zwei Kreise, die sich einen Stern teilen: beschleunigt die Zeit. */
    HOURGLASS,
    /** Eine Linie aus drei oder mehr Sternen: trifft Monster. */
    CHAIN,
    /** Ein Kreis mit einem Schweif: erschafft Land. */
    KITE;

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Erkennt die Form einer zusammenhängenden Gruppe. Die Verbindungen nennen Sterne von 0 bis stars - 1. */
    @Nullable
    public static Shape of(int stars, List<int[]> links) {
        if (stars < 3) {
            return null;
        }
        int[] degree = new int[stars];
        for (int[] link : links) {
            degree[link[0]]++;
            degree[link[1]]++;
        }
        int[] byDegree = new int[stars];
        for (int d : degree) {
            byDegree[d]++;
        }
        int cycles = links.size() - stars + 1;
        if (cycles == 0) {
            if (byDegree[1] == 2) {
                return CHAIN;
            }
            return byDegree[stars - 1] == 1 ? CROWN : null;
        }
        if (cycles == 1) {
            if (byDegree[2] == stars) {
                return stars == 3 ? TRIANGLE : RING;
            }
            return byDegree[1] == 1 && byDegree[3] == 1 ? KITE : null;
        }
        return cycles == 2 && stars >= 5 && byDegree[4] == 1 && byDegree[2] == stars - 1 ? HOURGLASS : null;
    }
}
