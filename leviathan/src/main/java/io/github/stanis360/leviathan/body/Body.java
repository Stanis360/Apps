package io.github.stanis360.leviathan.body;

import java.util.List;

/** Fertiger Körper in Ruhehaltung: Kopf bei positivem z, Rücken bei positivem y, Maße in Würfeln. */
public final class Body {
    /** Quader zum Anfassen und Draufstehen. */
    public record Box(float x0, float y0, float z0, float x1, float y1, float z1) {}

    public static final int BOXES = 7;

    public final Form form;
    public final List<Part> parts;
    public final List<Box> boxes;
    public final int nodeCount;
    /** Halbe Breite des Rumpfs ohne Flossen. */
    public final float halfWidth;
    /** Halbe Breite mit Flossen. */
    public final float span;
    public final float top;
    public final float bottom;
    /** Unterkante samt Flossen und Fangarmen. */
    public final float low;
    public final float front;
    public final float back;
    /** Hier sitzt das Halsband mit der Kette. */
    public final float collarY;
    public final float collarZ;
    /** Hier sitzt der Reiter, über allem, was dort wächst. */
    public final float seatY;
    public final float seatZ;

    Body(Form form, List<Part> parts, List<Box> boxes, int nodeCount, float halfWidth, float span, float top, float bottom, float low,
         float front, float back, float collarY, float collarZ,
         float seatY, float seatZ) {
        this.form = form;
        this.parts = parts;
        this.boxes = boxes;
        this.nodeCount = nodeCount;
        this.halfWidth = halfWidth;
        this.span = span;
        this.top = top;
        this.bottom = bottom;
        this.low = low;
        this.front = front;
        this.back = back;
        this.collarY = collarY;
        this.collarZ = collarZ;
        this.seatY = seatY;
        this.seatZ = seatZ;
    }

    public float length() {
        return front - back;
    }

    /** Schwingt die Wirbelsäule auf und ab (Wale) statt seitlich (Fische)? */
    public boolean vertical() {
        return form == Form.WHALE || form == Form.RAY;
    }

    /** Größter Ausschlag am Schwanz, als Anteil der Länge. */
    public float swing() {
        return switch (form) {
            case SERPENT -> 0.075f;
            case FISH -> 0.085f;
            case WHALE -> 0.05f;
            case RAY -> 0.045f;
            case ANGLER -> 0.05f;
            default -> 0;
        };
    }

    /** So viele Wellen passen auf den Körper. */
    public float waves() {
        return form == Form.SERPENT ? 1.6f : 0.75f;
    }

    /** Auslenkung an der Stelle {@code u} (0 = Kopf, 1 = Schwanz) in Würfeln. */
    public float bend(float u, float time) {
        float grow = form == Form.SERPENT ? 0.35f + 0.65f * u : 0.12f + 0.88f * u * u;
        return swing() * length() * grow * (float) Math.sin(u * waves() * 2 * Math.PI - time);
    }
}
