package io.github.stanis360.lebendeswerk.logic;

import java.util.Locale;

/** Wie das Haus aussieht. Ändert nur Dach, Wände, Möbel und Farben, nie die Räume. Kennt nichts von Minecraft. */
public enum Style {
    MODERN(0x3B3E44, 0xE4E6E8, 0xB02418, 0xFF8038),
    WOOD(0x6B4A2E, 0xC99A5E, 0xA82A16, 0xFFA040),
    CRYSTAL(0x4A3A78, 0xDCD2F4, 0x7A2AC8, 0x66E8FF),
    CHERRY(0x8E3028, 0xF2EADA, 0xB8285A, 0xFFA0C4);

    /** Farbe der Wangen unten und oben, dazu Adern in Ruhe und im Herzschlag. */
    public final int ground;
    public final int upper;
    public final int vein;
    public final int blood;

    Style(int ground, int upper, int vein, int blood) {
        this.ground = ground;
        this.upper = upper;
        this.vein = vein;
        this.blood = blood;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Unbekanntes und Häuser aus älteren Fassungen sind modern. */
    public static Style of(String id) {
        for (Style style : values()) {
            if (style.id().equals(id)) {
                return style;
            }
        }
        return MODERN;
    }
}
