package io.github.stanis360.himmelsfluegel.logic;

import java.util.Locale;

/** Die drei Arten von Flügeln. Sie unterscheiden sich nur im Aussehen. */
public enum Look {
    FEATHER, STAR, LIVING;

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static Look of(int number) {
        return values()[Math.clamp(number, 0, values().length - 1)];
    }
}
