package io.github.stanis360.himmelsfluegel.client;

import net.minecraft.util.Mth;

/**
 * Haltung der Flügel. Alle Winkel im Bogenmaß.
 *
 * @param open  1 ganz offen, kleiner heißt zusammengelegt
 * @param sweep nach hinten vom Rücken weg
 * @param curl  Biegung entlang der Spannweite, je Block
 * @param lift  Spitzen hoch, negativ heißt nach unten angelegt
 * @param turn  Drehung in der Flügelebene, die Spitzen gehen nach unten
 * @param size  zusammengefaltete große Flügel werden kleiner, sonst stünden sie im Boden
 */
record Pose(float open, float sweep, float curl, float lift, float turn, float size) {
    static final Pose SPREAD = flat(1, 0.12f, 0.12f, 0.12f);

    private static final float[] FOLDED_SIZE = {1, 1, 0.88f, 0.68f, 0.58f};

    static Pose flat(float open, float sweep, float curl, float lift) {
        return new Pose(open, sweep, curl, lift, 0, 1);
    }

    /** Am Boden liegen die Flügel am Rücken an. */
    static Pose folded(int stage) {
        return new Pose(0.55f, 0.62f, -0.1f, 0, 0.62f, FOLDED_SIZE[Math.clamp(stage, 1, FOLDED_SIZE.length) - 1]);
    }

    Pose toward(Pose other, float t) {
        return new Pose(Mth.lerp(t, open, other.open), Mth.lerp(t, sweep, other.sweep), Mth.lerp(t, curl, other.curl), Mth.lerp(t, lift, other.lift), Mth.lerp(t, turn, other.turn), Mth.lerp(t, size, other.size));
    }
}
