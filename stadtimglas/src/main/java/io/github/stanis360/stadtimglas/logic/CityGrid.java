package io.github.stanis360.stadtimglas.logic;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Der Stadtplan: ein Gitter aus Bauplätzen mit dem Rathaus in der Mitte und einer Straße nach jedem zweiten Platz.
 * Ein Platz behält beim Ausbau der Kuppel seine Nummer, die Stadt wird nur größer gezeichnet.
 */
public final class CityGrid {
    public static final int MAX_TIER = 5;
    public static final int HALF = 8;
    public static final int WIDTH = HALF * 2 + 1;
    public static final int SIZE = WIDTH * WIDTH;
    public static final int CENTER = index(0, 0);
    public static final double ROAD = 0.15;
    /** Freier Rand zwischen den Häusern und dem Glas. */
    private static final double MARGIN = 0.16;
    private static final double[] RADIUS = {1.45, 2.45, 3.45, 4.45, 6.45};
    private static final double[] CELL = {0.5, 0.55, 0.6, 0.65, 0.75};
    private static final List<List<Integer>> LOTS = new ArrayList<>();
    private static final boolean[][] VALID = new boolean[MAX_TIER][SIZE];

    static {
        for (int tier = 1; tier <= MAX_TIER; tier++) {
            List<Integer> lots = new ArrayList<>();
            for (int lot = 0; lot < SIZE; lot++) {
                double edge = cell(tier) / 2;
                double corner = Math.hypot(Math.abs(center(tier, column(lot))) + edge, Math.abs(center(tier, row(lot))) + edge);
                if (lot != CENTER && corner <= radius(tier) - MARGIN) {
                    lots.add(lot);
                    VALID[tier - 1][lot] = true;
                }
            }
            final int t = tier;
            lots.sort(Comparator.comparingDouble(lot -> distance(t, lot)));
            LOTS.add(List.copyOf(lots));
        }
    }

    private CityGrid() {}

    public static int index(int column, int row) {
        return (row + HALF) * WIDTH + column + HALF;
    }

    public static int column(int lot) {
        return lot % WIDTH - HALF;
    }

    public static int row(int lot) {
        return lot / WIDTH - HALF;
    }

    public static double radius(int tier) {
        return RADIUS[tier - 1];
    }

    public static double cell(int tier) {
        return CELL[tier - 1];
    }

    /** Mitte einer Spalte oder Zeile, gemessen in Blöcken vom Rathaus. */
    public static double center(int tier, int line) {
        int n = Math.abs(line);
        return Math.signum(line) * (n * cell(tier) + (n + 1) / 2 * ROAD);
    }

    public static double distance(int tier, int lot) {
        return Math.hypot(center(tier, column(lot)), center(tier, row(lot)));
    }

    /** Alle Bauplätze einer Stufe, die innersten zuerst. */
    public static List<Integer> lots(int tier) {
        return LOTS.get(tier - 1);
    }

    public static boolean isLot(int tier, int lot) {
        return lot >= 0 && lot < SIZE && VALID[tier - 1][lot];
    }

    /** So hoch darf ein Haus auf diesem Platz werden, ohne an das Glas zu stoßen. */
    public static double headroom(int tier, int lot) {
        double edge = cell(tier) / 2 - 0.05;
        double x = Math.abs(center(tier, column(lot))) + edge;
        double z = Math.abs(center(tier, row(lot))) + edge;
        double r = radius(tier) - 0.1;
        return Math.sqrt(Math.max(0, r * r - x * x - z * z));
    }

    /** Wie viele Blöcke die Kuppel zu jeder Seite reicht. */
    public static int reach(int tier) {
        return (int) radius(tier);
    }

    /** Höhe des Glases über dem Stadtboden, negativ außerhalb der Kuppel. */
    public static double domeHeight(int tier, double x, double z) {
        double rest = radius(tier) * radius(tier) - x * x - z * z;
        return rest < 0 ? -1 : Math.sqrt(rest);
    }
}
