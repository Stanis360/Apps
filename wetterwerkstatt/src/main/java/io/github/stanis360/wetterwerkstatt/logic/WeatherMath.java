package io.github.stanis360.wetterwerkstatt.logic;

/** Alle Rechenregeln an einer Stelle, ohne Minecraft. */
public final class WeatherMath {
    public static final int SECOND = 20;
    public static final int MINUTE = 60 * SECOND;
    public static final int MAX_GRADE = 3;
    public static final int MAX_UPGRADES = 4;
    public static final int MAX_VANE = 3;

    public static final int HAND_RADIUS = 16;
    public static final int HAND_TICKS = 3 * MINUTE;
    private static final int CANNON_RADIUS = 24;
    private static final int CANNON_TICKS = 6 * MINUTE;
    public static final int MIN_RADIUS = 8;
    public static final int RADIUS_STEP = 4;
    /** So oft passt die Dauer einer Flasche höchstens übereinander, wenn dasselbe Wetter noch einmal kommt. */
    public static final int MAX_STACKED = 3;

    public static final int CATCH_TICKS = 90 * SECOND;
    /** Zieht das Wetter wirklich gerade über den Fänger, geht es viermal so schnell. */
    public static final int LIVE_CATCH = 4;

    private WeatherMath() {}

    public static int cannonRadius(int upgrades) {
        return CANNON_RADIUS + 12 * upgrades;
    }

    public static int cannonTicks(int upgrades) {
        return CANNON_TICKS + CANNON_TICKS / 2 * upgrades;
    }

    /** Chance, dass die Kanone eine Flasche nicht verbraucht. */
    public static double saving(int upgrades) {
        return 0.15 * upgrades;
    }

    /** Fangpunkte pro Tick, eine Flasche braucht {@link #CATCH_TICKS}. */
    public static int catchSpeed(int vane, boolean live) {
        return (1 << vane) * (live ? LIVE_CATCH : 1);
    }

    /** Zusätzliche Ticks pro Tick für Anlagen, die dieses Wetter mögen. */
    public static double boost(int tier, int grade) {
        return 0.25 * grade * (1 + 0.5 * (tier - 1));
    }

    /** So viel Mal zusätzlich wachsen Pflanzen. 1 heißt doppelt so schnell. */
    public static int growth(int tier, int grade) {
        return grade * tier;
    }

    /** Strom pro Tick, den ein Gewitter in einen Akku lädt. */
    public static int charge(boolean solar, int grade) {
        int base = switch (grade) {
            case 1 -> 20;
            case 2 -> 200;
            default -> 2000;
        };
        return solar ? base * 10 : base;
    }

    public static int meteorInterval(int grade) {
        return switch (grade) {
            case 1 -> 9 * SECOND;
            case 2 -> 6 * SECOND;
            default -> 3 * SECOND;
        };
    }

    /** Wie viel Mal schneller die Wetterschale arbeitet. */
    public static int traySpeed(int tier, int grade) {
        return grade + tier - 1;
    }

    public static double luckyChance(int grade) {
        return Math.min(1, 0.25 * (1 << (grade - 1)));
    }

    public static double ghostChance(int grade) {
        return 0.25 + 0.25 * grade;
    }

    public static int mixTicks(int level) {
        return 10 * SECOND * Math.max(1, level - 1);
    }

    public static String clock(int ticks) {
        int seconds = Math.max(0, ticks) / SECOND;
        return seconds / 60 + ":" + (seconds % 60 < 10 ? "0" : "") + seconds % 60;
    }
}
