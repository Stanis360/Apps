package io.github.stanis360.wolkenweide.logic;

/** Alle Zahlen der Wolkenweide. Ohne Minecraft, damit sie sich einzeln testen lassen. */
public final class PastureMath {
    public static final int MAX_TIER = 5;
    private static final int[] PLACES = {6, 12, 24, 48, 96};
    private static final double[] SPEED = {1, 1.5, 2.25, 3.5, 5};
    private static final int[] DECOR = {1, 2, 3, 5, 7};
    private static final float[] RADIUS = {3.2f, 4.2f, 5.4f, 6.8f, 8.5f};
    private static final int[] SHOWN = {6, 12, 18, 26, 36};

    /** Ab so vielen Tieren einer Art fühlt sich keins mehr allein. */
    public static final int COMPANY = 4;
    public static final double FEED_BONUS = 2;
    public static final double DECOR_BONUS = 0.5;
    public static final double COMPANY_BONUS = 0.25;
    public static final double RAM_BONUS = 0.5;

    public static final int MIN_HEIGHT = 6;
    public static final int MAX_HEIGHT = 60;
    public static final int MAX_SHIFT = 24;

    private PastureMath() {}

    public static int places(int tier) {
        return PLACES[tier - 1];
    }

    public static double speed(int tier) {
        return SPEED[tier - 1];
    }

    public static int decorPlaces(int tier) {
        return DECOR[tier - 1];
    }

    public static float radius(int tier) {
        return RADIUS[tier - 1];
    }

    /** So viele Tiere werden höchstens gezeichnet. */
    public static int shown(int tier) {
        return SHOWN[tier - 1];
    }

    public static int feedCapacity(int tier) {
        return 500 * tier * tier;
    }

    public static int tank(int tier) {
        return 16_000 * tier;
    }

    /** Faktor auf den Ertrag einer Art. */
    public static double mood(int count, boolean fed, boolean decor, boolean ram) {
        double mood = 1 + (count >= COMPANY ? COMPANY_BONUS : 0) + (decor ? DECOR_BONUS : 0);
        return mood * (fed ? FEED_BONUS : 1) * (ram ? 1 + RAM_BONUS : 1);
    }

    /** Futter je Sekunde für die ganze Herde. */
    public static double hunger(int animals, int tier) {
        return animals * speed(tier) / 60;
    }

    /** Junge je Sekunde. Mehr Paare helfen, aber immer weniger. */
    public static double births(int count, int tier, boolean bell) {
        int pairs = count / 2;
        return Math.sqrt(pairs) / 90 * speed(tier) * (bell ? 2 : 1);
    }

    public static int birthFeed(boolean special) {
        return special ? 40 : 10;
    }

    /** Sekunden, bis eine neue Art da ist. */
    public static int projectSeconds(boolean special, boolean bell) {
        return (special ? 180 : 60) / (bell ? 2 : 1);
    }
}
