package io.github.stanis360.schleimlabor.block;

import java.util.Locale;

/** Was der Schleim mit dem Block auf einer Seite macht. */
public enum SideMode {
    /** Entscheidet selbst: Nachbarschleime beliefern, Kisten leeren und füllen, alles andere in Ruhe lassen. */
    AUTO, BOTH, TAKE, GIVE, OFF;

    public boolean takes() {
        return this == BOTH || this == TAKE;
    }

    public boolean gives() {
        return this == BOTH || this == GIVE;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public SideMode next(boolean back) {
        return values()[Math.floorMod(ordinal() + (back ? -1 : 1), values().length)];
    }
}
