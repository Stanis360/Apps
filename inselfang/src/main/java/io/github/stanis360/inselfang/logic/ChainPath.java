package io.github.stanis360.inselfang.logic;

import net.minecraft.world.phys.Vec3;

/** Durchhängende Kette zwischen zwei Punkten. Zeichnung und Seilfahrt benutzen dieselbe Kurve. */
public final class ChainPath {
    private ChainPath() {}

    public static double sag(double length, double tension) {
        return Math.min(3.5, length * 0.05) * (1 - tension);
    }

    public static Vec3 point(Vec3 from, Vec3 to, double t, double sag) {
        return from.lerp(to, t).add(0, -sag * 4 * t * (1 - t), 0);
    }
}
