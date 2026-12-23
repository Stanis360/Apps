package io.github.stanis360.albtraumfaenger.logic;

/** Alle Zahlen der Mod an einer Stelle, ohne Minecraft, damit sie sich testen lassen. */
public final class DreamMath {
    public static final int MAX_TIER = 5;
    public static final int MAX_FEARS = 3;
    public static final int MAX_PLUSH = 3;
    public static final int BASE_COURAGE = 5;
    /** Ab dieser Tiefe wird aus einer besiegten Angst eine Gabe. */
    public static final int GIFT_DEPTH = 10;
    /** Ab dieser Tiefe hinterlässt ein Albtraum Perlen. */
    public static final int PEARL_DEPTH = 20;
    /** So lange braucht die Nachtwache für einen Traum. */
    public static final int WATCH_TICKS = 2400;
    private static final int[] DEPTHS = {5, 12, 25, 50, 100};
    private static final int[] SLOTS = {1, 1, 2, 2, 3};
    private static final float[] RINGS = {1.3f, 1.9f, 2.7f, 3.7f, 5};

    private DreamMath() {}

    public static int maxDepth(int tier) {
        return DEPTHS[tier - 1];
    }

    public static int fearSlots(int tier) {
        return SLOTS[tier - 1];
    }

    /** Halbmesser des Reifens in Blöcken. */
    public static float ringRadius(int tier) {
        return RINGS[tier - 1];
    }

    /** So viele Stück jeder Angst kostet ein Traum. */
    public static int fearCost(int depth) {
        return 1 + depth / 8;
    }

    /** So oft muss man einen Schatten zurückschlagen. */
    public static int health(int depth, int fears) {
        return 4 + Math.min(12, depth / 6) + 2 * (fears - 1);
    }

    /** Pause zwischen zwei Angriffen in Ticks. */
    public static int pause(int depth) {
        return Math.max(20, 46 - depth * 26 / 100);
    }

    public static int volley(int depth) {
        return 1 + Math.min(4, depth / 14);
    }

    public static double orbSpeed(int depth) {
        return 0.28 + Math.min(100, depth) * 0.0035;
    }

    /** Je Nacht ohne Schlaf ein Fünftel mehr Splitter, höchstens das Doppelte. */
    public static double tired(long ticksAwake) {
        return 1 + 0.2 * Math.min(5, ticksAwake / 24000);
    }

    public static int shards(int depth, int fears, double tired) {
        return (int) Math.round((2 + depth * 0.6) * (1 + 0.5 * (fears - 1)) * tired);
    }

    public static int pearls(int depth, int fears) {
        return depth < PEARL_DEPTH ? 0 : depth / PEARL_DEPTH + fears - 1;
    }

    // ---------------------------------------------------------------- Arbeit gezähmter Albträume

    /** Umkreis, in dem keine Monster entstehen. */
    public static int guardRadius(int depth) {
        return Math.min(128, 24 + depth);
    }

    public static int collectRadius(int depth) {
        return Math.min(24, 5 + depth / 4);
    }

    public static int workRadius(int depth) {
        return Math.min(16, 4 + depth / 6);
    }

    /** So viele Öfen heizt er. */
    public static int furnaces(int depth) {
        return 2 + depth / 3;
    }

    /** So oft arbeitet ein geheizter Ofen zusätzlich in jedem Tick. */
    public static int furnaceBoost(int depth) {
        return Math.min(9, depth / 10);
    }

    /** Gegenstände, die der Träger je Sekunde schafft. */
    public static int carried(int depth) {
        return 4 + depth * 3;
    }

    public static int carryRange(int depth) {
        return Math.min(256, 24 + depth * 3);
    }

    /** Ticks zwischen zwei Fütterungen. */
    public static int feedPause(int depth) {
        return Math.max(60, 600 - depth * 6);
    }

    /** Pflanzen, die je Durchgang geerntet werden. */
    public static int harvests(int depth) {
        return 1 + depth / 4;
    }
}
