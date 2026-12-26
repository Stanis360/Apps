package io.github.stanis360.lebendeswerk.logic;

import java.util.HashMap;
import java.util.Map;

/**
 * Was das Haus vom Überfluss gefressen hat und wie es dadurch besser wird. Jede Sorte sättigt: Das Tausendfache einer Sorte zählt nur zehnmal so viel
 * wie das Einfache. Viele Sorten bringen darum mehr als viel von einer. Ein Ende gibt es nicht. Kennt nichts von Minecraft.
 */
public final class Growth {
    /** Wofür man eine Stufe ausgeben kann. */
    public enum Branch { PACE, YIELD, SUIT, HOUSE }

    /** Was davon jeder im Menü sieht. */
    public record View(int limit, int level, double progress, int sorts, int[] spent) {
        public static final View NONE = new View(0, 0, 0, 0, new int[Branch.values().length]);

        public int free() {
            int sum = level;
            for (int n : spent) {
                sum -= n;
            }
            return sum;
        }
    }

    /** So viel von jeder Sorte bleibt mindestens im Lager. 0 heißt, das Haus frisst nichts. */
    private static final long[] LIMITS = {0, 10_000, 100_000, 1_000_000, 10_000_000, 100_000_000};
    private static final int BITE = 1000;
    /** Weniger lohnt sich nicht, dann wartet das Haus, bis mehr übrig ist. */
    private static final double CRUMB = 0.01;

    public final Map<String, Long> eaten = new HashMap<>();
    private final int[] spent = new int[Branch.values().length];
    private int limit;
    private double food;

    // ---------------------------------------------------------------- Fressen

    public long limit() {
        return LIMITS[limit];
    }

    public static long limit(int step) {
        return LIMITS[step];
    }

    public void nextLimit() {
        limit = (limit + 1) % LIMITS.length;
    }

    static double worth(long eaten) {
        return 10 * Math.log1p(eaten / 1000.0) / Math.log(2);
    }

    /** Wie viel das Haus auf einmal nimmt, wenn {@code stored} im Lager liegen. */
    public long bite(long stored) {
        long surplus = limit == 0 ? 0 : stored - limit();
        return surplus <= 0 ? 0 : Math.min(surplus, Math.max(BITE, surplus / 4));
    }

    /** Was ein Bissen davon bringt. 0, wenn er sich nicht lohnt. */
    public double gain(String sort, long stored) {
        long bite = bite(stored);
        if (bite == 0) {
            return 0;
        }
        long before = eaten.getOrDefault(sort, 0L);
        double gain = worth(before + bite) - worth(before);
        return gain < CRUMB ? 0 : gain;
    }

    public void eat(String sort, long count) {
        long before = eaten.getOrDefault(sort, 0L);
        eaten.put(sort, before + count);
        food += worth(before + count) - worth(before);
    }

    // ---------------------------------------------------------------- Stufen

    /** Nahrung, die alle Stufen bis zu dieser zusammen kosten. */
    static double price(int level) {
        return 10.0 * level + 2.0 * level * (level - 1);
    }

    public int level() {
        // Umkehrung von price, danach gegen Rundungsfehler gesichert.
        int level = (int) ((-8 + Math.sqrt(64 + 8 * food)) / 4);
        while (price(level + 1) <= food) {
            level++;
        }
        while (level > 0 && price(level) > food) {
            level--;
        }
        return level;
    }

    public View view() {
        int level = level();
        return new View(limit, level, (food - price(level)) / (price(level + 1) - price(level)), eaten.size(), spent.clone());
    }

    public int spent(Branch branch) {
        return spent[branch.ordinal()];
    }

    /** Gibt eine freie Stufe aus oder nimmt eine zurück. Umlernen kostet nichts. */
    public boolean spend(Branch branch, boolean more) {
        if (more ? view().free() <= 0 : spent(branch) <= 0) {
            return false;
        }
        spent[branch.ordinal()] += more ? 1 : -1;
        return true;
    }

    // ---------------------------------------------------------------- Wirkung

    /** Tempo aller Organe. */
    public static double pace(int level) {
        return 1 + 0.05 * level;
    }

    /** Zusätzliche Ausbeute. Nähert sich dem Doppelten. */
    public static double yield(int level) {
        return level / (level + 50.0);
    }

    /** Bei Erz geht nur ein wenig mehr, sonst lohnte es sich, aus dem Staub wieder Erz zu bauen. */
    public static double oreYield(int level) {
        return 0.06 * level / (level + 10.0);
    }

    /** Wie viel mehr hineinpasst, ins Haus oder in den Akku vom Anzug. */
    public static double room(int level) {
        return 1 + 0.1 * level;
    }

    /** Wie viel Strom noch nötig ist. */
    public static double thrift(int level) {
        return 1 / (1 + 0.05 * level);
    }

    // ---------------------------------------------------------------- Speichern

    public int[] saved() {
        return new int[] {limit, spent[0], spent[1], spent[2], spent[3]};
    }

    public void load(Map<String, Long> sorts, int[] saved) {
        eaten.clear();
        eaten.putAll(sorts);
        food = 0;
        eaten.values().forEach(n -> food += worth(n));
        limit = saved.length > 0 ? Math.clamp(saved[0], 0, LIMITS.length - 1) : 0;
        for (int i = 0; i < spent.length; i++) {
            spent[i] = saved.length > i + 1 ? Math.max(0, saved[i + 1]) : 0;
        }
    }
}
