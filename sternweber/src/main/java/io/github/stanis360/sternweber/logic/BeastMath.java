package io.github.stanis360.sternweber.logic;

/** Alle Formeln der Sternentiere. */
public final class BeastMath {
    public static final int MAX_LEVEL = 15;
    /** So groß muss der Stern sein, aus dem ein Tier wird. */
    public static final int CALL_SIZE = 2;
    public static final double CALL_LIGHT = 200;
    public static final int MAX_WISHES = 9;

    private BeastMath() {}

    /** Stufe eines Tiers, das Sterne mit zusammen so viel Kraft gefressen hat. */
    public static int level(double fed) {
        return Math.min(MAX_LEVEL, StarMath.level(fed));
    }

    /** So viel Kraft muss ein Tier insgesamt gefressen haben, um diese Stufe zu erreichen. */
    public static double needed(int level) {
        return 3 * Math.pow(3.2, level - 1);
    }

    /** Fortschritt zur nächsten Stufe von 0 bis 1. */
    public static double progress(double fed) {
        int level = level(fed);
        double from = level == 1 ? 0 : needed(level);
        return level >= MAX_LEVEL ? 1 : Math.clamp((fed - from) / (needed(level + 1) - from), 0, 1);
    }

    /** Blöcke pro Tick. */
    public static double speed(int level) {
        return Math.min(1, 0.22 + 0.055 * level);
    }

    /** So viele Gegenstände trägt ein Tier auf einmal. */
    public static int load(int level) {
        return (int) Math.min(4096, Math.round(16 * Math.pow(1.6, level - 1)));
    }

    /** So weit dürfen die Plätze vom Webstuhl entfernt sein. */
    public static int reach(int level) {
        return Math.min(96, 24 + 8 * (level - 1));
    }

    public static int maxPlaces(int level) {
        return Math.min(32, 4 + 2 * level);
    }

    /** Zusätzliche Ticks pro Tick für die Maschine, bei der der Hase gerade sitzt. */
    public static int hareTicks(int level) {
        return 2 + 2 * level;
    }

    /** Millieimer Wasser pro Sekunde und Tank. */
    public static int water(int level) {
        return (int) Math.min(100_000_000, Math.round(4000 * Math.pow(1.8, level - 1)));
    }

    /** Ticks zwischen zwei Fischen. */
    public static int fishTicks(int level) {
        return Math.max(20, (int) Math.round(160 / Math.pow(1.25, level - 1)));
    }

    /** Umkreis, den der Löwe um jeden seiner Plätze bewacht. */
    public static int guardRadius(int level) {
        return Math.min(48, 12 + 4 * (level - 1));
    }

    /** So viel länger hält eine Wirkung, die der Schwan gibt. */
    public static double potionTime(int level) {
        return 1 + 0.5 * (level - 1);
    }

    /** Je drei Flaschen braut der Schwan so viele Male auf einmal. */
    public static int brews(int level) {
        return Math.min(21, 1 + level / 2);
    }

    /** Sternenlicht für einen Weg oder eine Runde Arbeit. */
    public static double cost(int level) {
        return 1 + level;
    }
}
