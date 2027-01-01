package io.github.stanis360.himmelsfluegel.logic;

import java.util.List;
import java.util.Locale;

/** Was die Flügel können. Die Reihenfolge ist gespeichert (Schalter als Bits) und bleibt deshalb so. */
public enum Trick {
    FREE(2), CATCH(2), BOOST(3), HOVER(3),
    /** Kein eigener Schalter mehr: Der Dash zur Seite wird ab dieser Stufe zur Rolle. */
    ROLL(4),
    DIVE(4), HOME(5), DASH(2);

    /** Was man im Menü schalten kann, nach Stufen. */
    public static final List<Trick> SHOWN = List.of(FREE, CATCH, DASH, BOOST, HOVER, DIVE, HOME);

    private final int stage;

    Trick(int stage) {
        this.stage = stage;
    }

    public int stage() {
        return stage;
    }

    public int bit() {
        return 1 << ordinal();
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}
