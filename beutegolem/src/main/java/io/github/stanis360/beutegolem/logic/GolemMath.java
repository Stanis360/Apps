package io.github.stanis360.beutegolem.logic;

/** Alle Formeln der Mod ohne Minecraft, damit sie sich einzeln prüfen lassen. */
public final class GolemMath {
    public static final int MAX_LEVEL = 100;
    public static final int MAX_STAGE = 10;
    public static final int MAX_BODY = 4;
    public static final int RUNE_SLOTS = 4;
    public static final int MAX_RUNE = 5;
    /** Kämpfe pro Reise, der letzte ist der Anführer. */
    public static final int FIGHTS = 9;
    public static final int WALK_TICKS = 90;
    public static final double LEADER_HEALTH = 4;
    public static final double LEADER_DAMAGE = 1.5;
    public static final double LEADER_LOOT = 3;
    public static final double HAZARD_DAMAGE = 1.5;
    public static final double COMPLETE_BONUS = 1.25;
    /** Ein Schild fängt jeden dritten Treffer ab. */
    public static final int SHIELD_EVERY = 3;

    private static final int[] RUNE_LEVELS = {1, 10, 25, 50};

    private GolemMath() {}

    /** Erfahrung, die insgesamt für eine Stufe nötig ist. */
    public static long experienceFor(int level) {
        return level <= 1 ? 0 : Math.round(12 * Math.pow(level - 1, 2.2)) + 13;
    }

    public static int level(long experience) {
        int level = 1;
        while (level < MAX_LEVEL && experience >= experienceFor(level + 1)) {
            level++;
        }
        return level;
    }

    /** Fortschritt zur nächsten Stufe von 0 bis 1. */
    public static double levelProgress(long experience) {
        int level = level(experience);
        if (level >= MAX_LEVEL) {
            return 1;
        }
        long from = experienceFor(level);
        return (experience - from) / (double) (experienceFor(level + 1) - from);
    }

    public static int runeSlots(int level) {
        int open = 0;
        while (open < RUNE_LEVELS.length && level >= RUNE_LEVELS[open]) {
            open++;
        }
        return open;
    }

    public static int runeSlotLevel(int slot) {
        return RUNE_LEVELS[slot];
    }

    public static double baseHealth(int level) {
        return 40 + 2.0 * (level - 1);
    }

    public static double baseDamage(int level) {
        return 3 + 0.25 * (level - 1);
    }

    public static double bodyFactor(int body) {
        return Math.pow(1.3, body);
    }

    public static double wrath(int runes) {
        return 1 + 0.12 * runes;
    }

    public static double bulwark(int runes) {
        return 1 + 0.12 * runes;
    }

    public static double ward(int runes) {
        return Math.pow(0.93, runes);
    }

    /** Anteil des Lebens, den ein Sieg zurückgibt. */
    public static double leech(int runes) {
        return 0.02 * runes;
    }

    public static int walkTicks(int haste) {
        return (int) Math.round(WALK_TICKS * Math.pow(0.82, haste));
    }

    public static double hoard(int runes) {
        return 1 + 0.2 * runes;
    }

    public static double luck(int runes) {
        return 1 + 0.2 * runes;
    }

    public static double mobHealth(int stage) {
        return Math.pow(1.3, stage - 1);
    }

    public static double mobDamage(int stage) {
        return Math.pow(1.2, stage - 1);
    }

    public static double stageLoot(int stage) {
        return 1 + 0.5 * (stage - 1);
    }

    public static double stageFinds(int stage) {
        return 1 + 0.25 * (stage - 1);
    }

    public static double experience(double mobHealth, int stage, boolean leader) {
        return Math.max(1, mobHealth / 4) * (1 + 0.6 * (stage - 1)) * (leader ? 4 : 1);
    }

    /** Ticks zwischen zwei Schlägen bei dieser Angriffsgeschwindigkeit. */
    public static int attackTicks(double speed) {
        return (int) Math.round(20 / Math.clamp(speed, 0.5, 5));
    }

    /** Rundet zufällig, sodass der Durchschnitt stimmt. {@code random} liegt zwischen 0 und 1. */
    public static long roundRandomly(double amount, double random) {
        long whole = (long) amount;
        return random < amount - whole ? whole + 1 : whole;
    }

    public enum Outlook { SAFE, RISKY, DEADLY }

    /**
     * Schätzt eine Reise ab: Wie viel Leben kostet sie im Schnitt im Vergleich zu dem, was der Golem hat?
     * Damit Pech eingerechnet ist, gilt sie schon deutlich vor dem Ende als riskant.
     */
    public static Outlook outlook(double lostPerFight, double leaderLoss, double healPerFight, double health) {
        double lost = Math.max(0, lostPerFight - healPerFight) * (FIGHTS - 1) + leaderLoss;
        if (lost < health * 0.6) {
            return Outlook.SAFE;
        }
        return lost < health ? Outlook.RISKY : Outlook.DEADLY;
    }
}
