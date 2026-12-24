package io.github.stanis360.himmelszentrale.logic;

import java.util.Locale;

public final class Numbers {
    private static final String[] GERMAN = {"", " Tsd", " Mio", " Mrd", " Bio", " Brd", " Trill"};
    private static final String[] ENGLISH = {"", "k", "M", "B", "T", "Qa", "Qi"};

    private Numbers() {}

    /** Kurz und lesbar: 9.999, 12,3 Tsd, 290 Tsd, 1,5 Mio. */
    public static String shorten(long value, boolean german) {
        if (value < 0) {
            return value == Long.MIN_VALUE ? shorten(value + 1, german) : "-" + shorten(-value, german);
        }
        Locale locale = german ? Locale.GERMANY : Locale.ENGLISH;
        if (value < 10_000) {
            return String.format(locale, "%,d", value);
        }
        double rest = value;
        int step = 0;
        while (rest >= 999.5 && step < GERMAN.length - 1) {
            rest /= 1000;
            step++;
        }
        String unit = (german ? GERMAN : ENGLISH)[step];
        // Glatte Werte ohne Nachkommastelle, sonst eine, solange sie etwas aussagt.
        boolean whole = rest >= 99.95 || Math.abs(rest - Math.rint(rest)) < 0.05;
        return String.format(locale, whole ? "%.0f" : "%.1f", rest) + unit;
    }
}
