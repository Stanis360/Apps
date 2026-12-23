package io.github.stanis360.stadtimglas.logic;

import java.util.Locale;

/** Was auf einem Bauplatz stehen kann. Auf dem Plan steht 0 für leer und sonst Ordnungszahl + 1. */
public enum BuildingType {
    HOME, WORKSHOP, SMELTER, FARM, PARK, MARKET, POWER;

    private static final BuildingType[] ALL = values();

    public byte code() {
        return (byte) (ordinal() + 1);
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Null, wenn der Platz leer oder die Zahl unbekannt ist. */
    public static BuildingType of(int code) {
        return code > 0 && code <= ALL.length ? ALL[code - 1] : null;
    }

    public boolean makesSoot() {
        return this == SMELTER || this == POWER;
    }
}
