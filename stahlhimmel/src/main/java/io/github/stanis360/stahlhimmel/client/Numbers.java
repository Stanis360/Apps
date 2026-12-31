package io.github.stanis360.stahlhimmel.client;

import java.util.Locale;

/** Große Zahlen kurz: 12.500 wird 12,5k. */
public final class Numbers {
    private static final String[] UNITS = {"", "k", " Mio.", " Mrd.", " Bio."};
    private static final String[] UNITS_EN = {"", "k", "M", "G", "T"};

    private Numbers() {}

    public static String format(long value) {
        boolean german = net.minecraft.client.Minecraft.getInstance().getLanguageManager().getSelected().startsWith("de");
        double v = value;
        int unit = 0;
        while (v >= 1000 && unit < UNITS.length - 1) {
            v /= 1000;
            unit++;
        }
        String number = String.format(german ? Locale.GERMAN : Locale.ENGLISH, v >= 100 || v == Math.floor(v) ? "%.0f" : "%.1f", v);
        return number + (german ? UNITS : UNITS_EN)[unit];
    }
}
