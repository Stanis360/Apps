package io.github.stanis360.klangkraftwerk.logic;

import java.util.Locale;

/**
 * Alle Klänge, die sich entdecken lassen. Gezählt wird in Halbtönen über dem Grundton.
 * Die Reihenfolge ist die Nummer im Spielstand, neue Klänge gehören deshalb ans Ende.
 */
public enum Chord {
    FIFTH(1.3, 0, 7),
    MAJOR_THIRD(1.25, 0, 4),
    MINOR_THIRD(1.2, 0, 3),
    TRITONE(1.1, 0, 6),
    MAJOR(1.9, 0, 4, 7),
    MINOR(1.85, 0, 3, 7),
    SUSPENDED(1.75, 0, 2, 7),
    DIMINISHED(1.65, 0, 3, 6),
    AUGMENTED(1.7, 0, 4, 8),
    MAJOR_7(2.5, 0, 4, 7, 11),
    MINOR_7(2.45, 0, 3, 7, 10),
    DOMINANT_7(2.4, 0, 4, 7, 10),
    ADD_9(2.35, 0, 2, 4, 7),
    HALF_DIMINISHED(2.25, 0, 3, 6, 10),
    DIMINISHED_7(2.3, 0, 3, 6, 9),
    PENTATONIC(3.2, 0, 2, 4, 7, 9),
    MAJOR_9(3.1, 0, 2, 4, 7, 11),
    MINOR_9(3.05, 0, 2, 3, 7, 10),
    DOMINANT_9(3.0, 0, 2, 4, 7, 10),
    BLUES(3.6, 0, 3, 5, 6, 7, 10),
    MINOR_11(3.55, 0, 2, 3, 5, 7, 10),
    WHOLE_TONE(3.5, 0, 2, 4, 6, 8, 10),
    MAJOR_SCALE(4.2, 0, 2, 4, 5, 7, 9, 11),
    HARMONIC_MINOR(4.1, 0, 2, 3, 5, 7, 8, 11);

    /** Stromfaktor. */
    public final double power;
    /** Töne auf dem Grundton C, ein Bit je Halbton. */
    public final int mask;

    Chord(double power, int... tones) {
        this.power = power;
        int bits = 0;
        for (int tone : tones) {
            bits |= 1 << tone;
        }
        mask = bits;
    }

    public int size() {
        return Integer.bitCount(mask);
    }

    /** Sieht der Klang nach einer Drehung wieder gleich aus, hat er keinen eindeutigen Grundton. */
    public boolean symmetric() {
        for (int halftones = 1; halftones < Harmony.TONES; halftones++) {
            if (Harmony.transpose(mask, halftones) == mask) {
                return true;
            }
        }
        return false;
    }

    public int bit() {
        return 1 << ordinal();
    }

    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }
}
