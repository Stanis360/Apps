package io.github.stanis360.sternweber.logic;

/**
 * Wo ein Punkt der Himmelskarte in der Welt steht. Die Karte liegt als gewölbtes Tuch schräg vor dem Webstuhl,
 * darum sieht man vom Webstuhl aus genau das gezeichnete Bild.
 */
public final class SkyDome {
    public static final double RADIUS = 56;
    /** Halbe Breite des Rasters auf der Kugel und Abstand zweier Zellen. */
    public static final double STEP = 0.145;
    private static final double TILT = Math.toRadians(47);

    private SkyDome() {}

    /** Punkt relativ zum Webstuhl, wenn der Himmel in Richtung (fx, fz) hängt. */
    public static double[] point(double gridX, double gridY, int fx, int fz, double radius) {
        double u = (gridX - (Sky.WIDTH - 1) / 2.0) * STEP;
        double v = ((Sky.HEIGHT - 1) / 2.0 - gridY) * STEP;
        double cos = Math.cos(TILT);
        double sin = Math.sin(TILT);
        double forward = cos - v * sin;
        double up = sin + v * cos;
        double scale = radius / Math.sqrt(1 + u * u + v * v);
        // Rechts vom Betrachter aus: Blick nach Norden (0, -1) ergibt Osten (1, 0).
        return new double[] {(fx * forward - fz * u) * scale, up * scale, (fz * forward + fx * u) * scale};
    }
}
