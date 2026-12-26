package io.github.stanis360.lebendeswerkzeug.offshoot;

/** Die drei Sorten Ableger. */
public enum Kind {
    NIBBLER, SETTER, TAPPER;

    public String id() {
        return name().toLowerCase(java.util.Locale.ROOT);
    }

    /** Fächer 0 bis {@code inputs - 1} nehmen Material auf, der Rest ist Ertrag. */
    public int inputs() {
        return this == NIBBLER ? 0 : this == SETTER ? OffshootBlockEntity.SLOTS : 3;
    }
}
