package io.github.stanis360.ameisenstaat.logic;

import java.util.Arrays;

/** Alle Rechenregeln des Staats, ohne Minecraft. */
public final class AntMath {
    public static final int MAX_LEVEL = 5;
    public static final int MAX_GENE = 10;
    public static final int START_ANTS = 4;
    public static final double START_FOOD = 40;
    /** So viele Ticks liegen zwischen zwei Arbeitsschritten. */
    public static final int STEP = 20;
    public static final int FLIGHT_SECONDS = 45;
    public static final int FLIGHT_ANTS = 15;
    public static final int MAX_DIGGERS = 12;
    /** Hungrige Ameisen arbeiten weiter, aber nur noch langsam. Niemand stirbt. */
    public static final double HUNGER = 0.25;

    private static final int[] CELLS = {12, 24, 40, 60, 96};
    private static final int[] CAPACITY = {8, 20, 50, 140, 400};
    private static final int[] BROOD = {12, 32, 95, 280, 850};
    private static final int[] FIELD_RANGE = {8, 12, 16, 24, 32};
    private static final int[] CHAMBER_JELLY = {0, 3, 10, 40, 150};
    private static final int[] NEST_JELLY = {0, 6, 24, 80, 250};
    private static final int BASE_ANTS = 10;

    private AntMath() {}

    private static int at(int[] table, int level) {
        return table[Math.clamp(level, 1, table.length) - 1];
    }

    public static int cells(int nestLevel) {
        return at(CELLS, nestLevel);
    }

    /** Wie viele Ameisen in einer Kammer Platz haben. */
    public static int capacity(int level, int strength) {
        return (int) Math.round(at(CAPACITY, level) * (1 + 0.05 * strength));
    }

    /** Wie viel Volk eine Brutkammer zusätzlich ermöglicht. */
    public static int brood(int level) {
        return at(BROOD, level);
    }

    public static int maxAnts(int broodSum, int fertility) {
        return (int) Math.round((BASE_ANTS + broodSum) * (1 + 0.08 * fertility));
    }

    /** Reichweite von Ernte- und Sammelkammer in Blöcken. */
    public static int range(int level) {
        return at(FIELD_RANGE, level);
    }

    /** Königinnengelee für den Ausbau auf diese Stufe. */
    public static int jelly(int targetLevel, boolean nest) {
        return at(nest ? NEST_JELLY : CHAMBER_JELLY, targetLevel);
    }

    /** Arbeitstempo durch den Fleiß der Königin. */
    public static double tempo(int speed) {
        return 1 + 0.15 * speed;
    }

    /** Neue Ameisen pro Sekunde. */
    public static double births(int ants, int fertility) {
        return (0.12 + 0.006 * ants) * (1 + 0.1 * fertility);
    }

    /** Futter, das eine neue Ameise kostet. */
    public static final double BIRTH_FOOD = 1.5;

    /** Unter diesem Anteil am vollen Vorrat gibt es keinen Nachwuchs. */
    public static final double RESERVE = 0.1;

    /** Futter pro Sekunde für das ganze Volk. */
    public static double hunger(int ants, int thrift) {
        return ants / 600.0 * (1 - 0.06 * thrift);
    }

    public static double foodLimit(int ants) {
        return 200 + ants * 12.0;
    }

    /**
     * Was eine Ameise pro Sekunde schafft, bei voller Kraft und ohne Boni: geschmolzene Teile, gebaute Rezepte,
     * getragene Teile, geerntete Pflanzen, Futter oder Gelee.
     */
    public static double rate(Chamber chamber) {
        return switch (chamber) {
            case SMELT -> 0.03;
            case CRAFT -> 0.025;
            case SORT -> 1;
            case GATHER -> 1;
            case HARVEST -> 0.06;
            case FUNGUS -> 0.012;
            case BROOD -> 1 / 1500.0;
            case QUEEN, TUNNEL -> 0;
        };
    }

    /** Sekunden Arbeit für eine einzelne Ameise. */
    public static double digWork(Chamber chamber) {
        return chamber == Chamber.TUNNEL ? 24 : 80;
    }

    /** Gelee für einen Hochzeitsflug. Je besser die Eltern, desto mehr. */
    public static int flightJelly(int geneSum) {
        return 2 + geneSum / 4;
    }

    /** Eine Eigenschaft der Tochter. Würfe zwischen 0 und 1. */
    public static int inherit(int mother, int father, double pick, double change) {
        int better = Math.max(mother, father);
        int worse = Math.min(mother, father);
        int gene = pick < 0.65 ? better : worse;
        if (change < 0.4) {
            gene++;
        } else if (change > 0.92) {
            gene--;
        }
        return Math.clamp(gene, 1, MAX_GENE);
    }

    /**
     * Verteilt das Volk. Erst bekommt jede Kammer reihum nach ihrem Gewicht, was übrig bleibt, geht an die mit
     * freien Plätzen.
     */
    public static int[] share(int ants, int[] capacity, int[] weight) {
        int[] given = new int[capacity.length];
        int left = Math.min(ants, sum(capacity, weight));
        while (left > 0) {
            long open = 0;
            for (int i = 0; i < given.length; i++) {
                if (given[i] < capacity[i]) {
                    open += weight[i];
                }
            }
            if (open == 0) {
                break;
            }
            int before = left;
            int round = left;
            for (int i = 0; i < given.length && left > 0; i++) {
                if (weight[i] > 0 && given[i] < capacity[i]) {
                    int part = (int) Math.min(Math.min(left, capacity[i] - given[i]), round * (long) weight[i] / open);
                    given[i] += part;
                    left -= part;
                }
            }
            if (before == left) {
                // Weniger Ameisen als Anteile: einzeln vergeben, die wichtigsten Kammern zuerst.
                for (int w = Arrays.stream(weight).max().orElse(0); w > 0 && left > 0; w--) {
                    for (int i = 0; i < given.length && left > 0; i++) {
                        if (weight[i] == w && given[i] < capacity[i]) {
                            given[i]++;
                            left--;
                        }
                    }
                }
            }
        }
        return given;
    }

    private static int sum(int[] capacity, int[] weight) {
        int sum = 0;
        for (int i = 0; i < capacity.length; i++) {
            sum += weight[i] > 0 ? capacity[i] : 0;
        }
        return sum;
    }
}
