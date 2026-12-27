package io.github.stanis360.sternweber.logic;

/** Alle Formeln der Mod an einer Stelle, ohne Minecraft, damit sie sich schnell prüfen lassen. */
public final class StarMath {
    public static final int MAX_SIZE = 15;
    /** So viele gleiche Sterne verschmelzen zu einem größeren. */
    public static final int MERGE = 3;
    public static final int START_PLACES = 6;
    public static final int MAX_PRISMS = 20;
    /** So viele Stufen stärker ist die Farbe, die am Himmel überwiegt. */
    public static final int FOCUS_BONUS = 2;

    private static final double SIZE_FACTOR = 3.2;
    private static final double NEW_SKY_LIGHT = 5e7;

    private StarMath() {}

    /** Kraft eines einzelnen Sterns, Größe 1 hat 1. Drei verschmolzene Sterne sind etwas stärker als drei einzelne. */
    public static double starPower(int size) {
        return Math.pow(SIZE_FACTOR, size - 1);
    }

    /** Dauerhafter Faktor auf Licht und Kraft aus Urlicht und Prismen. */
    public static double bonus(int origin, int prisms) {
        return 1 + 0.2 * origin + 0.1 * prisms;
    }

    public static double lightPerTick(double starPower, int glow, double bonus, boolean night) {
        return starPower * 0.05 * Math.pow(1.12, glow) * bonus * (night ? 2 : 1);
    }

    /** Große Sternbilder bekommen einen Bonus, damit sich Zeichnen lohnt. */
    public static double constellationPower(double starPower, int stars, int powerUpgrades, double bonus) {
        return starPower * (1 + 0.1 * (stars - 3)) * (1 + 0.25 * powerUpgrades) * bonus;
    }

    /** Stufe des Zaubers. Drei Sterne der Größe n ergeben ohne Bonus Stufe n. */
    public static int level(double power) {
        return Math.max(1, 1 + (int) Math.floor(Math.log(power / 3) / Math.log(SIZE_FACTOR) + 1e-9));
    }

    public static int fallInterval(int speed, int origin, boolean bait) {
        double ticks = 600 / Math.pow(1.12, speed) / (1 + 0.05 * origin) * (bait ? 0.5 : 1);
        return Math.max(8, (int) Math.round(ticks));
    }

    public static double itemsPerTick(double power) {
        return 8 * Math.sqrt(power / 3) / 1200;
    }

    public static double weavesPerTick(double power) {
        return 15 * Math.pow(power / 3, 0.62) / 1200;
    }

    /** Zusätzliche Ticks pro Tick, 0,5 heißt also anderthalbmal so schnell. */
    public static double extraTicks(int level) {
        return 0.5 * level;
    }

    /** Stufe der eigenen Zauber, sie wächst mit allen Sternen am Himmel. */
    public static int ownLevel(double starPower, double bonus) {
        return level(Math.max(starPower, 1) * bonus);
    }

    /** Reichweite der eigenen Zauber in Blöcken. */
    public static int ownReach(int level) {
        return Math.min(48, 16 + 2 * level);
    }

    /** Radius der Flächenzauber. */
    public static int ownRadius(int level, int gold) {
        return Math.min(9, 3 + Math.max(0, gold - 1) + level / 4);
    }

    /** So viele zusammenhängende Blöcke nimmt eine Krone auf einmal. */
    public static int veinSize(int level, int gold) {
        return Math.min(128, (8 + 4 * level) * Math.max(1, gold));
    }

    public static float zapDamage(int level) {
        return (float) (4 * Math.pow(1.45, level - 1));
    }

    public static int range(int upgrades) {
        return 12 + 4 * upgrades;
    }

    public static int places(int upgrades) {
        return START_PLACES + upgrades;
    }

    public static double castCost(Shape shape, int level) {
        double base = switch (shape) {
            case TRIANGLE -> 30;
            case RING -> 20;
            case CROWN -> 50;
            case HOURGLASS -> 40;
            case CHAIN -> 5;
            case KITE -> 60;
        };
        return Math.rint(base * Math.pow(1.9, level - 1));
    }

    /** Urlicht, das ein neuer Himmel nach so viel gesammeltem Licht bringt. */
    public static int originFor(double lightSinceReset) {
        return (int) Math.floor(Math.pow(lightSinceReset / NEW_SKY_LIGHT, 0.35) + 1e-9);
    }

    public static double lightForOrigin(int origin) {
        return NEW_SKY_LIGHT * Math.pow(origin, 1 / 0.35);
    }
}
