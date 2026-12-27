package io.github.stanis360.sternweber.logic;

import java.util.Locale;

/** Die Farbe der Sterne bestimmt, worauf ein Sternbild wirkt. */
public enum StarColor {
    RED(0xFF5A48), GOLD(0xFFC83C), GREEN(0x5CE070), BLUE(0x48A8FF), VIOLET(0xB868FF), WHITE(0xDCEBFF);

    public static final int COUNT = values().length;
    private static final StarColor[] ALL = values();

    public final int rgb;

    StarColor(int rgb) {
        this.rgb = rgb;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static StarColor byIndex(int index) {
        return ALL[Math.floorMod(index, COUNT)];
    }
}
