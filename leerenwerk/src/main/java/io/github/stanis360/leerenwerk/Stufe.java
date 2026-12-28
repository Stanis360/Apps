package io.github.stanis360.leerenwerk;

/** Was die fünf Ausbaustufen bedeuten. Stufen zählen ab 1. */
public final class Stufe {
    public static final int HOECHSTE = 5;
    private static final int[] GLEICHZEITIG = {1, 4, 16, 64, 256};
    private static final double[] TEMPO = {1, 1.25, 1.5, 1.75, 2};
    private static final double[] VERBRAUCH = {1, 0.9, 0.8, 0.7, 0.6};

    private Stufe() {}

    public static int gleichzeitig(int stufe) {
        return GLEICHZEITIG[stufe - 1];
    }

    public static double tempo(int stufe) {
        return TEMPO[stufe - 1];
    }

    public static double verbrauch(int stufe) {
        return VERBRAUCH[stufe - 1];
    }

    /** So viel passt von einer Sorte in ein Fach. */
    public static int fach(int stufe) {
        return 64 * GLEICHZEITIG[stufe - 1];
    }

    public static int tank(int stufe) {
        return 8000 * GLEICHZEITIG[stufe - 1];
    }
}
