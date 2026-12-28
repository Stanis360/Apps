package io.github.stanis360.lebendeswerk.logic;

import java.util.Locale;

/** Alles, was man dem Werk einsetzen kann. */
public enum Organ {
    HEART(0xFF4A3A, false),
    STOMACH(0xFF9E8A, true),
    EMBER(0xFFA032, true),
    GALL(0x9BE83C, true),
    LIVER(0xE0694A, true),
    KIDNEY(0x58B8FF, true),
    MARROW(0xFFF0C8, true),
    FAT(0xFFD75A, false),
    NERVE(0xC48BFF, false),
    LUNG(0xBFE6FF, true),
    ACID(0xE8E03A, true),
    ARMS(0xFF8038, true);

    /** Farbe, in der das Organ leuchtet. */
    public final int glow;
    /** Ob das Organ selbst etwas verarbeitet. */
    public final boolean works;

    Organ(int glow, boolean works) {
        this.glow = glow;
        this.works = works;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Null, wenn es das Organ nicht gibt. */
    public static Organ byId(String id) {
        for (Organ organ : values()) {
            if (organ.id().equals(id)) {
                return organ;
            }
        }
        return null;
    }

    /** Wie viel Prozent schneller oder langsamer dieses Organ durch einen Nachbarn wird. */
    public int influence(Organ neighbour, int neighbourLevel) {
        if (!works) {
            return 0;
        }
        if (neighbour == NERVE) {
            return 50 + 25 * (neighbourLevel - 1);
        }
        if (neighbour == this) {
            return 20;
        }
        return switch (neighbour) {
            case EMBER -> this == ARMS ? 0 : this == STOMACH || this == LIVER ? 30 : -30;
            case KIDNEY -> this == MARROW || this == GALL ? 30 : this == EMBER ? -30 : 0;
            case LUNG -> this == EMBER || this == ACID ? 30 : 0;
            case ACID -> this == KIDNEY || this == MARROW ? -30 : 0;
            default -> 0;
        };
    }
}
