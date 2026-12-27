package io.github.stanis360.leerenwerk.maschine;

import net.minecraft.core.Direction;

/** Was eine Seite der Maschine von sich aus tut. */
public enum Seite {
    PASSIV, ZIEHEN, AUSWERFEN, ZU;

    /** Seiten zählen aus Sicht der Maschine: unten, oben, vorne, hinten, links, rechts. */
    public static int platz(Direction vorne, Direction welt) {
        if (welt.getAxis() == Direction.Axis.Y) {
            return welt == Direction.DOWN ? 0 : 1;
        }
        return welt == vorne ? 2 : welt == vorne.getOpposite() ? 3 : welt == vorne.getClockWise() ? 4 : 5;
    }

    public static Direction richtung(Direction vorne, int platz) {
        return switch (platz) {
            case 0 -> Direction.DOWN;
            case 1 -> Direction.UP;
            case 2 -> vorne;
            case 3 -> vorne.getOpposite();
            case 4 -> vorne.getClockWise();
            default -> vorne.getCounterClockWise();
        };
    }
}
