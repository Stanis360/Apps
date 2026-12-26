package io.github.stanis360.schwarzesloch.logic;

/** Alle Zahlen zur Balance, ohne Minecraft-Klassen, damit sie sich schnell testen lassen. */
public final class HoleMath {
    public static final int MAX_STAGE = 5;
    public static final int MAX_ORBITS = 9;
    public static final int MAX_LEVEL = 10;
    public static final int MAX_NEARNESS = 100;
    /** So lange braucht ein Schatten vom Rand bis ins Loch. */
    public static final int CYCLE_TICKS = 180;
    /** So viel verschluckte Masse ergibt ab Stufe 3 eine Dunkle Materie. */
    public static final int MASS_PER_DARK_MATTER = 2500;
    public static final int DARK_MATTER_STAGE = 3;

    private static final long[] THRESHOLD = {64, 1_500, 15_000, 120_000, 1_000_000};
    private static final long[] ENERGY = {200_000, 2_000_000, 40_000_000, 600_000_000L, 12_000_000_000L};
    private static final long[] LOOT_LIMIT = {1_024, 8_192, 131_072, 2_000_000, 100_000_000};
    private static final int[] ORBITS = {1, 2, 4, 6, MAX_ORBITS};
    private static final int[] KILLS = {1, 4, 20, 100, 600};
    private static final int[] APPETITE = {1, 2, 5, 12, 30};
    private static final double[] STAGE_COST = {1, 1.25, 1.5, 1.75, 2};
    private static final double[] MAX_HEALTH = {20, 40, 100, 300};
    private static final double ENERGY_PER_HEALTH = 40;
    private static final double NORMAL_HEALTH = 20;
    private static final double BOSS_EFFORT = 10;

    private HoleMath() {}

    /** Stufe, die die Masse hergibt. 0 heißt, es ist noch kein Loch da. */
    public static int stage(long mass, int ringTier) {
        int stage = 0;
        while (stage < ringTier && mass >= THRESHOLD[stage]) {
            stage++;
        }
        return stage;
    }

    public static long threshold(int stage) {
        return THRESHOLD[stage - 1];
    }

    /** Vier Mal die Schwelle der höchsten erlaubten Stufe, damit ein Vorrat bleibt. */
    public static long massCapacity(int ringTier) {
        return THRESHOLD[ringTier - 1] * 4;
    }

    public static long energyCapacity(int ringTier) {
        return ENERGY[ringTier - 1];
    }

    /** So viele Stück jeder Beutesorte passen hinein. */
    public static long lootLimit(int ringTier) {
        return LOOT_LIMIT[ringTier - 1];
    }

    public static int orbits(int stage) {
        return stage == 0 ? 0 : ORBITS[stage - 1];
    }

    /** Ab dieser Stufe hält das Loch einen Mob mit so viel Leben fest. */
    public static int stageFor(double maxHealth) {
        int stage = 1;
        while (stage < MAX_STAGE && maxHealth > MAX_HEALTH[stage - 1]) {
            stage++;
        }
        return stage;
    }

    private static double speed(int nearness) {
        return 1 + 3.0 * nearness / MAX_NEARNESS;
    }

    /** Wie viel Arbeit ein Mob macht, gemessen an einem Zombie. Bosse sind zehnmal so zäh, sonst regnet es Nethersterne. */
    public static double effort(double maxHealth, boolean boss) {
        return Math.clamp(maxHealth, NORMAL_HEALTH, 1000) / NORMAL_HEALTH * (boss ? BOSS_EFFORT : 1);
    }

    /** Zombies pro Tick und Umlaufbahn. Andere Mobs dauern um {@link #effort} länger. */
    public static double killsPerTick(int stage, int nearness, int pull, int twins) {
        if (stage == 0) {
            return 0;
        }
        return KILLS[stage - 1] * speed(nearness) * (1 + 0.25 * pull) * (1 + 0.5 * twins) / CYCLE_TICKS;
    }

    /** Näher am Loch geht es schneller, kostet aber pro Mob entsprechend mehr. */
    public static double energyPerKill(int stage, double maxHealth, boolean boss, int nearness, int saving) {
        return ENERGY_PER_HEALTH * Math.clamp(maxHealth, 4, 1000) * (boss ? BOSS_EFFORT : 1) * STAGE_COST[Math.max(0, stage - 1)] * speed(nearness)
                * (1 - 0.12 * saving);
    }

    /** Masse, die eine Umlaufbahn pro Tick verbraucht. */
    public static double massPerTick(int stage, int saving) {
        return stage == 0 ? 0 : APPETITE[stage - 1] * (1 - 0.12 * saving) / CYCLE_TICKS;
    }

    /** Mobs, die ein Schatten für diese Stufe insgesamt braucht: 0, 10, 40, 160 und so weiter. */
    public static long killsForLevel(int level) {
        return level <= 1 ? 0 : 10L << 2 * (level - 2);
    }

    public static int level(long kills) {
        int level = 1;
        while (level < MAX_LEVEL && kills >= killsForLevel(level + 1)) {
            level++;
        }
        return level;
    }

    public static double lootFactor(int level) {
        return 1 + 0.2 * (level - 1);
    }

    /** Hochzahl für seltene Beute. Bei 2 wird aus 1 % Chance 10 %. */
    public static double luckExponent(int luck) {
        return 1 + 0.15 * luck;
    }
}
