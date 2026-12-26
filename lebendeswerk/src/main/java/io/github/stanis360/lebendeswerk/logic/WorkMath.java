package io.github.stanis360.lebendeswerk.logic;

/** Alle Zahlen an einer Stelle. Kennt nichts von Minecraft. */
public final class WorkMath {
    public static final int MAX_STAGE = 4;
    public static final int MAX_LEVEL = 4;
    /** Raster der Kammern. Der Platz einer Kammer bleibt beim Wachsen gleich. */
    public static final int COLUMNS = 9;
    public static final int ROWS = 4;
    public static final int CHAMBERS = COLUMNS * ROWS;
    /** So viele verschiedene Dinge passen in den Vorrat. Die letzten Plätze sind nur für Fertiges. */
    public static final int KINDS = 45;
    public static final int KINDS_IN = 36;
    /** So viel lässt das Werk von etwas zurück, das es selbst noch für eine eingeschaltete Mischung braucht. */
    public static final int RESERVE = 64;
    public static final int JUICE_RESERVE = 1000;

    private static final int[] COLS = {3, 4, 5, 7};
    private static final int[] HIGH = {2, 3, 3, 4};
    private static final int[] GROW = {32, 48, 64};
    private static final int[] UPGRADE = {4, 8, 16};

    private WorkMath() {}

    public static int columns(int stage) {
        return COLS[stage - 1];
    }

    public static int rows(int stage) {
        return HIGH[stage - 1];
    }

    /** Kantenlänge einer Kammer in Blöcken. */
    public static int scale(int stage, boolean small) {
        return stage >= 3 && !small ? 2 : 1;
    }

    public static boolean open(int stage, int chamber) {
        return chamber >= 0 && chamber < CHAMBERS && chamber % COLUMNS < columns(stage) && chamber / COLUMNS < rows(stage);
    }

    public static int chamber(int column, int row) {
        return row * COLUMNS + column;
    }

    /** Die bis zu vier Kammern daneben, -1 wo keine ist. */
    public static int[] neighbours(int stage, int chamber) {
        int c = chamber % COLUMNS;
        int r = chamber / COLUMNS;
        return new int[] {
                c > 0 ? chamber - 1 : -1,
                c < columns(stage) - 1 ? chamber + 1 : -1,
                r > 0 ? chamber - COLUMNS : -1,
                r < rows(stage) - 1 ? chamber + COLUMNS : -1,
        };
    }

    public static int distance(int a, int b) {
        return Math.abs(a % COLUMNS - b % COLUMNS) + Math.abs(a / COLUMNS - b / COLUMNS);
    }

    /** Wie stark der Herzschlag noch ankommt, von 0 bis 1. Jede Stufe reicht eine Kammer weiter. */
    public static double pulse(int distance, int heartLevel) {
        return Math.max(0, 1 - 0.15 * Math.max(0, distance - heartLevel));
    }

    /** Vorgänge pro Sekunde ohne Puls und Nachbarn. */
    public static double speed(int level) {
        return Math.pow(4, level - 1);
    }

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
