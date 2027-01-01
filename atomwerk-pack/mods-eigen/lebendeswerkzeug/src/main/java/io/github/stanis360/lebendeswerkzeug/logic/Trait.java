package io.github.stanis360.lebendeswerkzeug.logic;

import java.util.Locale;

/** Fähigkeiten zur Wahl: je Wachstumsstufe eine von dreien. */
public enum Trait {
    SPARK, MAGNET, QUICK,
    SMELT, SILK, FORTUNE,
    SIGHT, HOME, LEAP,
    WIDE, SOUL, BLINK,
    TUNNEL, DOUBLE, EVERGREEN;

    public static final int PER_STAGE = 3;

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Wachstumsstufe 1 bis 5. */
    public int stage() {
        return ordinal() / PER_STAGE + 1;
    }

    /** Wirkt per Rechtsklick in die Luft. Davon kann nur eine an sein. */
    public boolean active() {
        return this == SIGHT || this == LEAP || this == BLINK;
    }

    /** Stelle im Schalterfeld, die ersten sechs gehören den Talenten. */
    public int bit() {
        return Talent.values().length + ordinal();
    }
}
