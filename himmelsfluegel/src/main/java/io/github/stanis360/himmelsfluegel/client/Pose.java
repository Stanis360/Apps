package io.github.stanis360.himmelsfluegel.client;

import net.minecraft.util.Mth;

/**
 * Haltung der Flügel. Alle Winkel im Bogenmaß.
 *
 * @param open  1 ganz offen, kleiner heißt zusammengelegt
 * @param sweep nach hinten vom Rücken weg
 * @param curl  Biegung entlang der Spannweite, je Block
 * @param lift  Spitzen hoch, negativ heißt nach unten angelegt
 */
record Pose(float open, float sweep, float curl, float lift) {
    static final Pose SPREAD = new Pose(1, 0.12f, 0.12f, 0.12f);

    Pose toward(Pose other, float t) {
        return new Pose(Mth.lerp(t, open, other.open), Mth.lerp(t, sweep, other.sweep), Mth.lerp(t, curl, other.curl), Mth.lerp(t, lift, other.lift));
    }
}
