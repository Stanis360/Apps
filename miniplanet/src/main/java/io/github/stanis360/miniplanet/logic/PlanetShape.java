package io.github.stanis360.miniplanet.logic;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Die Blockpositionen einer Kugel, von innen nach außen sortiert. Kleinere Kugeln sind immer ein Anfangsstück der
 * größeren, darum bleiben die Indizes gültig, wenn der Planet durch eine höhere Kernstufe wächst.
 */
public final class PlanetShape {
    public record Cell(int x, int y, int z, double distance) {}

    private static final int MAX_RADIUS = PlanetMath.radius(PlanetMath.MAX_TIER);
    private static final List<Cell> CELLS = build();
    private static final int[] COUNT_BY_RADIUS = countByRadius();

    private PlanetShape() {}

    private static List<Cell> build() {
        List<Cell> cells = new ArrayList<>();
        for (int x = -MAX_RADIUS; x <= MAX_RADIUS; x++) {
            for (int y = -MAX_RADIUS; y <= MAX_RADIUS; y++) {
                for (int z = -MAX_RADIUS; z <= MAX_RADIUS; z++) {
                    double d = Math.sqrt(x * x + y * y + z * z);
                    if (d <= MAX_RADIUS + 0.4) {
                        cells.add(new Cell(x, y, z, d));
                    }
                }
            }
        }
        // Der gestreute zweite Schlüssel verteilt gleich weit entfernte Blöcke, sonst wächst eine Schicht streifenweise.
        cells.sort(Comparator.comparingDouble(Cell::distance)
                .thenComparingInt(c -> scatter(c.x(), c.y(), c.z()))
                .thenComparingInt(Cell::x).thenComparingInt(Cell::y).thenComparingInt(Cell::z));
        return List.copyOf(cells);
    }

    private static int scatter(int x, int y, int z) {
        int h = x * 73856093 ^ y * 19349663 ^ z * 83492791;
        return (h ^ (h >>> 13)) * 0x5bd1e995;
    }

    private static int[] countByRadius() {
        int[] counts = new int[MAX_RADIUS + 1];
        for (int r = 0; r <= MAX_RADIUS; r++) {
            int n = 0;
            while (n < CELLS.size() && CELLS.get(n).distance() <= r + 0.4) {
                n++;
            }
            counts[r] = n;
        }
        return counts;
    }

    public static Cell cell(int index) {
        return CELLS.get(index);
    }

    public static int count(int radius) {
        return COUNT_BY_RADIUS[radius];
    }

    public static boolean isInside(int x, int y, int z, int radius) {
        return Math.sqrt(x * x + y * y + z * z) <= radius + 0.4;
    }

    /** Laser lassen die innere Hälfte des Radius stehen, damit der Planet sichtbar bleibt. */
    public static int firstHarvestable(int radius) {
        return count(radius / 2);
    }
}
