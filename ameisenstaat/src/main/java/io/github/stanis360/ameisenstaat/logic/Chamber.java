package io.github.stanis360.ameisenstaat.logic;

import java.util.Locale;

/** Was in einer Zelle der Glaswand gegraben ist. Die Reihenfolge steht in Spielständen, Neues nur hinten anhängen. */
public enum Chamber {
    QUEEN, TUNNEL, HARVEST, GATHER, SORT, SMELT, CRAFT, FUNGUS, BROOD;

    /** Was man selbst graben lassen kann. */
    public static final Chamber[] DIGGABLE = {TUNNEL, BROOD, FUNGUS, SMELT, SORT, CRAFT, HARVEST, GATHER};

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Ob hier Ameisen eingeteilt werden. */
    public boolean works() {
        return this != QUEEN && this != TUNNEL;
    }

    /** Ob die Kammer eine Liste mit Gegenständen hat. */
    public boolean hasList() {
        return this == SMELT || this == CRAFT || this == GATHER || this == SORT;
    }

    public static Chamber byIndex(int index) {
        return values()[Math.clamp(index, 0, values().length - 1)];
    }
}
