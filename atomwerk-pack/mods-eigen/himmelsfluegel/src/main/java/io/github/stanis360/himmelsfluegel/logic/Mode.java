package io.github.stanis360.himmelsfluegel.logic;

/** Was jemand gerade in der Luft tut. */
public enum Mode {
    NONE(null), GLIDE(null), BOOST(Trick.BOOST), HOVER(Trick.HOVER), DIVE(Trick.DIVE),
    DASH_FORWARD(Trick.DASH), DASH_BACK(Trick.DASH), DASH_LEFT(Trick.DASH), DASH_RIGHT(Trick.DASH);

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

    public boolean dashes() {
        return trick == Trick.DASH;
    }

    /** Ab Stufe 4 rollt man dabei, und nichts trifft einen. */
    public boolean sideways() {
        return this == DASH_LEFT || this == DASH_RIGHT;
    }

    public static Mode of(int number) {
        return values()[Math.clamp(number, 0, values().length - 1)];
    }
}
