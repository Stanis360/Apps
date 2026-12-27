package io.github.stanis360.lebendeswerk.logic;

/** Alle Zahlen an einer Stelle. Kennt nichts von Minecraft. */
public final class WorkMath {
    public static final int MAX_STAGE = 6;
    public static final int MAX_LEVEL = 5;
    /** Raster der Räume: Stockwerke, Reihen von vorn nach hinten, Spalten von links nach rechts. Ein Raum behält beim Wachsen seinen Platz. */
    public static final int FLOORS = 3;
    public static final int ROWS = 3;
    public static final int COLUMNS = 4;
    public static final int CHAMBERS = FLOORS * ROWS * COLUMNS;
    /** So viele verschiedene Dinge passen in den Vorrat. Die letzten Plätze sind nur für Fertiges. */
    public static final int KINDS = 45;
    public static final int KINDS_IN = 36;
    /** So viel lässt das Werk von etwas zurück, das es selbst noch für eine eingeschaltete Mischung braucht. */
    public static final int RESERVE = 64;
    public static final int JUICE_RESERVE = 1000;

    private static final int[] GROW = {32, 48, 64, 32, 64};
    private static final int[] UPGRADE = {4, 8, 16, 8};

    private WorkMath() {}

    public static int floor(int chamber) {
        return chamber / (ROWS * COLUMNS);
    }

    /** 0 ist die Reihe an der Straße. */
    public static int row(int chamber) {
        return chamber / COLUMNS % ROWS;
    }

    public static int column(int chamber) {
        return chamber % COLUMNS;
    }

    public static int chamber(int floor, int row, int column) {
        return (floor * ROWS + row) * COLUMNS + column;
    }

    /** Hütte: ein Stockwerk. Haus: ein zweites darauf. Großes Haus: unten breiter und tiefer. Villa: oben alles und ein drittes hinten. Residenz: der Anbau wächst mit, oben ist alles voll. Mit der Halle darüber kommen keine Räume dazu. */
    public static boolean open(int stage, int floor, int row, int column) {
        if (floor < 0 || row < 0 || column < 0 || floor >= FLOORS || row >= ROWS || column >= COLUMNS) {
            return false;
        }
        return switch (floor) {
            case 0 -> stage >= 3 || row < 2 && column < 3;
            case 1 -> stage >= 5 || column < 3 && (stage >= 4 || stage >= 2 && row < 2);
            default -> stage >= 4 && column < 3 && (stage >= 5 || row >= 1);
        };
    }

    public static boolean open(int stage, int chamber) {
        return chamber >= 0 && chamber < CHAMBERS && open(stage, floor(chamber), row(chamber), column(chamber));
    }

    public static int rooms(int stage) {
        int n = 0;
        for (int c = 0; c < CHAMBERS; c++) {
            n += open(stage, c) ? 1 : 0;
        }
        return n;
    }

    /** Links, rechts, vorn, hinten, darunter, darüber. -1, wo kein Raum ist. */
    public static int[] neighbours(int stage, int chamber) {
        int f = floor(chamber);
        int r = row(chamber);
        int c = column(chamber);
        int[][] at = {{f, r, c - 1}, {f, r, c + 1}, {f, r - 1, c}, {f, r + 1, c}, {f - 1, r, c}, {f + 1, r, c}};
        int[] out = new int[at.length];
        for (int i = 0; i < at.length; i++) {
            out[i] = open(stage, at[i][0], at[i][1], at[i][2]) ? chamber(at[i][0], at[i][1], at[i][2]) : -1;
        }
        return out;
    }

    public static int distance(int a, int b) {
        return Math.abs(floor(a) - floor(b)) + Math.abs(row(a) - row(b)) + Math.abs(column(a) - column(b));
    }

    /** Wie stark der Herzschlag noch ankommt, von 0 bis 1. Jede Stufe reicht einen Raum weiter. */
    public static double pulse(int distance, int heartLevel) {
        return Math.max(0, 1 - 0.15 * Math.max(0, distance - heartLevel));
    }

    /** Vorgänge pro Sekunde ohne Puls und Nachbarn. */
    public static double speed(int level) {
        return Math.pow(4, level - 1);
    }

    /** So viel lebendes Eisen kostet der Anbau für AE2. */
    public static final int WING_COST = 16;

    /** Material zum Wachsen auf die nächste Stufe. Welches, entscheidet dieselbe Stufe. */
    public static int growCost(int stage) {
        return GROW[stage - 1];
    }

    public static int upgradeCost(int level) {
        return UPGRADE[level - 1];
    }

    public static int itemCap(double fat) {
        return (int) Math.min(1_000_000, 256 + 768 * fat);
    }

    public static int juiceCap(double fat) {
        return (int) Math.min(100_000_000, 4000 + 16000 * fat);
    }

    public static long energyCap(double fat) {
        return (long) (200_000 + 2_000_000 * fat);
    }
}
