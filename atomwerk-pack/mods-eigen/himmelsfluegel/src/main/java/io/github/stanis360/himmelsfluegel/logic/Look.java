package io.github.stanis360.himmelsfluegel.logic;

import java.util.List;
import java.util.Locale;

/** Die Arten von Flügeln. Sie unterscheiden sich nur im Aussehen. Die Nummern sind gespeichert, Neues kommt deshalb ans Ende. */
public enum Look {
    FEATHER, STAR, LIVING, TECH;

    /** So tragen sich neue Flügel. */
    public static final Look FIRST = TECH;
    /** Reihenfolge im Menü und im Kreativmodus. */
    public static final List<Look> SHOWN = List.of(TECH, FEATHER, STAR, LIVING);

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static Look of(int number) {
        return values()[Math.clamp(number, 0, values().length - 1)];
    }
}
