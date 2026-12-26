package io.github.stanis360.waldriese;

import java.util.Locale;

/** Ausbauten fürs Riesennest, jeder bis zu viermal. */
public enum Upgrade {
    SWIFT, RAIN, BASKET, WIDE;

    public String id() {
        return "upgrade_" + name().toLowerCase(Locale.ROOT);
    }
}
