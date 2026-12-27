package io.github.stanis360.himmelszentrale.logic;

/** Wie es einer Anlage geht. Je weiter hinten, desto dringender. */
public enum State {
    /** Ihr Chunk ist nicht geladen, darum steht sie still. */
    ASLEEP(0x7A84AD),
    /** Wartet auf den Spieler, ohne dass etwas kaputt ist. */
    IDLE(0x8FB4FF),
    GOOD(0x7BE495),
    /** Läuft, aber nicht so gut, wie es könnte, oder nicht mehr lange. */
    WARN(0xFFC24D),
    /** Steht still. */
    ALARM(0xFF6B6B);

    public final int color;

    State(int color) {
        this.color = color;
    }

    public boolean isProblem() {
        return this == WARN || this == ALARM;
    }

    /** Reihenfolge in Listen: Probleme zuerst, Schlafendes zuletzt. */
    public int rank() {
        return switch (this) {
            case ALARM -> 0;
            case WARN -> 1;
            case GOOD -> 2;
            case IDLE -> 3;
            case ASLEEP -> 4;
        };
    }

    public static State byId(int id) {
        return values()[Math.clamp(id, 0, values().length - 1)];
    }
}
