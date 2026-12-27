package io.github.stanis360.himmelsfluegel.logic;

/** Was jemand gerade in der Luft tut. */
public enum Mode {
    NONE(null), GLIDE(null), BOOST(Trick.BOOST), HOVER(Trick.HOVER), DIVE(Trick.DIVE), ROLL_LEFT(Trick.ROLL), ROLL_RIGHT(Trick.ROLL);

    private final Trick trick;

    Mode(Trick trick) {
        this.trick = trick;
    }

    /** Die Fähigkeit, die dafür nötig ist, oder null. */
    public Trick trick() {
        return trick;
    }

    public boolean usesWind() {
        return this == BOOST || this == DIVE;
    }

    public boolean rolls() {
        return this == ROLL_LEFT || this == ROLL_RIGHT;
    }

    public static Mode of(int number) {
        return values()[Math.clamp(number, 0, values().length - 1)];
    }
}
