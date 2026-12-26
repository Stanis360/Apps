package io.github.stanis360.schleimlabor.logic;

/** Alle Zahlen des Labors an einer Stelle. */
public final class SlimeMath {
    public static final int MAX_SIZE = 5;
    /** Chance in Prozent, dass eine Anlage beim Kind um eins steigt. */
    public static final int MUTATION = 40;
    /** Chance in Prozent auf die neue Art, wenn die Eltern eine ergeben. */
    public static final int NEW_SPECIES = 35;
    public static final int CROSS_GEL = 4;
    public static final int CROSS_TICKS = 200;
    public static final int HATCH_TICKS = 300;
    /** Der König arbeitet so viel schneller als jeder Spezialist. */
    public static final int KING_SPEED = 4;

    private static final int[] GROW_GEL = {8, 16, 32, 64};
    private static final int[] GROW_PLASTIC = {0, 8, 32, 64};

    private SlimeMath() {}

    /** Wie viele Arbeiten eine Größe auf einmal schafft. */
    public static int bulk(int size) {
        return 1 << 2 * (size - 1);
    }

    public static double speed(Species species, Genes genes, boolean fed) {
        return bulk(genes.size()) * (1 + 0.15 * (genes.tempo() - 1)) * (genes.pure() ? 1.5 : 1) * (fed ? 2 : 1) * (species == Species.KING ? KING_SPEED : 1);
    }

    /** Anteil, der bei Arbeiten mit Ertrag obendrauf kommt. */
    public static double bonus(Genes genes) {
        return 0.05 * (genes.yield() - 1) + (genes.pure() ? 0.15 : 0);
    }

    /** Wie lange ein Nährgel satt hält. */
    public static int snack(Genes genes) {
        return (int) (1200 * (1 + 0.25 * (genes.thrift() - 1)) / genes.size());
    }

    public static int itemRoom(int size) {
        return 64 * bulk(size);
    }

    public static int fluidRoom(int size) {
        return 16000 * bulk(size);
    }

    /** Nährgel, um von dieser Größe zur nächsten zu wachsen. */
    public static int growGel(int size) {
        return GROW_GEL[size - 1];
    }

    public static int growPlastic(int size) {
        return GROW_PLASTIC[size - 1];
    }

    /** So weit reicht der Gärtnerschleim in jede Richtung. */
    public static int reach(int size) {
        return size == MAX_SIZE ? 9 : 2 + size;
    }
}
