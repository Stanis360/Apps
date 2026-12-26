package io.github.stanis360.schleimlabor.logic;

import java.util.function.IntUnaryOperator;

/** Was ein einzelner Schleim mitbringt: drei Anlagen von 1 bis 10 und seine Größe von 1 bis 5. */
public record Genes(int tempo, int yield, int thrift, int size) {
    public static final int BEST = 10;
    public static final Genes START = new Genes(1, 1, 1, 1);

    public int sum() {
        return tempo + yield + thrift;
    }

    /** Reinrassig: alle drei Anlagen am Anschlag. */
    public boolean pure() {
        return sum() == 3 * BEST;
    }

    public Genes withSize(int newSize) {
        return new Genes(tempo, yield, thrift, newSize);
    }

    /** Anlagen eines Kindes. Es ist immer klein. {@code random} liefert für n eine Zahl von 0 bis n - 1. */
    public static Genes child(Genes a, Genes b, IntUnaryOperator random) {
        return new Genes(inherit(a.tempo, b.tempo, random), inherit(a.yield, b.yield, random), inherit(a.thrift, b.thrift, random), 1);
    }

    private static int inherit(int a, int b, IntUnaryOperator random) {
        int value = switch (random.applyAsInt(4)) {
            case 0 -> a;
            case 1 -> b;
            default -> Math.max(a, b);
        };
        return Math.min(BEST, value + (random.applyAsInt(100) < SlimeMath.MUTATION ? 1 : 0));
    }
}
