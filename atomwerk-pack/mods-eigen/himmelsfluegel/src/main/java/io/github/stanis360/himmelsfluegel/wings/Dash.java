package io.github.stanis360.himmelsfluegel.wings;

import io.github.stanis360.himmelsfluegel.logic.Mode;
import io.github.stanis360.himmelsfluegel.logic.WingMath;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Wohin ein Dash geht und wie weit er in jedem Tick trägt. */
public final class Dash {
    private Dash() {}

    /** Vorwärts geht es dorthin, wohin man schaut, sonst waagerecht. {@code side} 1 heißt links, alle drei Werte gehen von -1 bis 1. */
    public static Vec3 way(float yaw, float pitch, int forward, int side, int up) {
        float angle = yaw * Mth.DEG_TO_RAD;
        Vec3 way = new Vec3(Mth.cos(angle) * side, up, Mth.sin(angle) * side);
        if (forward > 0 || forward == 0 && side == 0 && up == 0) {
            way = way.add(Vec3.directionFromRotation(pitch, yaw));
        } else if (forward < 0) {
            way = way.subtract(Vec3.directionFromRotation(0, yaw));
        }
        return way.normalize();
    }

    public static Mode mode(int forward, int side) {
        return side > 0 ? Mode.DASH_LEFT : side < 0 ? Mode.DASH_RIGHT : forward < 0 ? Mode.DASH_BACK : Mode.DASH_FORWARD;
    }

    /** Bewegung in diesem Tick: der alte Schwung, soweit er nicht gegen den Dash arbeitet, und der Schub. */
    public static Vec3 step(Vec3 momentum, Vec3 way, int stage, int tick) {
        double against = Math.min(0, momentum.dot(way));
        return momentum.subtract(way.scale(against)).add(way.scale(WingMath.dashStep(stage, tick)));
    }
}
