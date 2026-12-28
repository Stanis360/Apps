package io.github.stanis360.bunkerwerk;

/** Die fünf Ausbaustufen. */
public final class Stufe {
    public static final int HOECHSTE = 5;
    private static final int[] FARBE = {0xB8BEC6, 0x58D05A, 0x3FA4FF, 0xC565FF, 0xFFB52E};

    private Stufe() {}

    public static int gleichzeitig(int stufe) {
        return 1 << 2 * (Math.clamp(stufe, 1, HOECHSTE) - 1);
    }

    public static int farbe(int stufe) {
        return FARBE[Math.clamp(stufe, 1, HOECHSTE) - 1];
    }
}
