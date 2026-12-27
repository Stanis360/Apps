package io.github.stanis360.himmelsfluegel.client;

import io.github.stanis360.himmelsfluegel.logic.Look;
import io.github.stanis360.himmelsfluegel.logic.Mode;
import io.github.stanis360.himmelsfluegel.logic.WingMath;
import io.github.stanis360.himmelsfluegel.wings.Flight;
import io.github.stanis360.himmelsfluegel.wings.Wings;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Bewegt Flügel und Körper eines Spielers weich von einer Haltung in die nächste. */
final class Motion {
    private static final Map<AbstractClientPlayer, Motion> ALL = new WeakHashMap<>();
    private static final int[][] TRAIL = {{0xFFC65A, 0xFFF0C0}, {0x7AF7FF, 0xFF8BDC}, {0xFF7414, 0xFFB43A}};
    private static final Pose FOLDED = new Pose(0.4f, 0.5f, -0.25f, 0.3f);
    private static final Pose FLYING = new Pose(1, 0.12f, 0.12f, 0.1f);
    private static final Pose FAST = new Pose(0.96f, 0.05f, 0.08f, -0.35f);
    private static final Pose DIVING = new Pose(0.7f, 0.25f, 0.05f, -1);

    private Pose pose = FOLDED;
    private Pose before = FOLDED;
    private float beat;
    private float beatBefore;
    private float strength;
    private float strengthBefore;
    private float tilt;
    private float tiltBefore;
    private float spin;
    private float spinBefore;
    int ticks;

    static Motion of(AbstractClientPlayer player) {
        return ALL.computeIfAbsent(player, p -> new Motion());
    }

    /** In der Luft und nicht nur kurz gesprungen. */
    static boolean airborne(AbstractClientPlayer player) {
        return player.getAbilities().flying || Flight.of(player).mode != Mode.NONE || !player.onGround() && player.level().noCollision(player, player.getBoundingBox().move(0, -1.6, 0)) && !player.isInWater() && !player.onClimbable();
    }

    void tick(AbstractClientPlayer player) {
        ticks++;
        before = pose;
        beatBefore = beat;
        strengthBefore = strength;
        tiltBefore = tilt;
        spinBefore = spin;
        Mode mode = Flight.of(player).mode;
        Vec3 step = player.position().subtract(player.xo, player.yo, player.zo);
        double speed = step.length();
        boolean air = airborne(player) && !player.isPassenger();
        Pose wanted = !air ? FOLDED : mode == Mode.DIVE ? DIVING : mode == Mode.BOOST ? FAST : FLYING;
        pose = pose.toward(wanted, 0.22f);

        float wantedStrength = !air || mode == Mode.DIVE ? 0 : mode == Mode.BOOST ? 0.08f : mode == Mode.GLIDE ? 0.05f : mode == Mode.HOVER ? 0.32f : 0.42f;
        strength += (wantedStrength - strength) * 0.15f;
        int stage = Math.max(1, Wings.of(player).stage());
        beat += air ? 0.62f - stage * 0.06f + (step.y > 0.1 ? 0.14f : 0) : 0.05f;

        // Je schneller, desto waagerechter liegt der Körper.
        float wantedTilt = 0;
        if (air && mode != Mode.HOVER && speed > 0.12) {
            double flat = Math.hypot(step.x, step.z);
            float full = (float) Math.toDegrees(Math.atan2(flat, step.y));
            boolean forward = step.x * -Mth.sin(player.yBodyRot * Mth.DEG_TO_RAD) + step.z * Mth.cos(player.yBodyRot * Mth.DEG_TO_RAD) > -0.05;
            float part = mode.usesWind() ? 1 : (float) Mth.clamp(flat / 1.1, 0, 1) * 0.72f;
            wantedTilt = forward ? Mth.clamp(full, 20, 165) * part : -14;
        }
        tilt += (wantedTilt - tilt) * 0.2f;

        if (mode.rolls()) {
            spin += (mode == Mode.ROLL_RIGHT ? 360f : -360f) / WingMath.ROLL_TICKS;
        } else {
            float rest = Math.round(spin / 360) * 360;
            spin += (rest - spin) * 0.5f;
            if (Math.abs(rest - spin) < 0.5f) {
                spin = spinBefore = 0;
            }
        }
        if (mode.usesWind() || mode.rolls()) {
            trail(player, step);
        }
    }

    Pose pose(float partial) {
        Pose now = before.toward(pose, partial);
        float phase = Mth.lerp(partial, beatBefore, beat);
        float amount = Mth.lerp(partial, strengthBefore, strength);
        float breath = 0.03f * Mth.sin((ticks + partial) * 0.06f);
        return new Pose(now.open(), now.sweep() + breath + amount * Mth.sin(phase), now.curl() - amount * 0.45f * Mth.cos(phase), now.lift());
    }

    float tilt(float partial) {
        return Mth.lerp(partial, tiltBefore, tilt);
    }

    float spin(float partial) {
        return Mth.lerp(partial, spinBefore, spin);
    }

    /** Funken an den Flügelspitzen, dicht genug für eine durchgehende Spur. */
    private void trail(AbstractClientPlayer player, Vec3 step) {
        Wings wings = Wings.of(player);
        Look look = wings.style();
        float reach = Shape.of(look, Math.max(1, wings.stage())).span() / 16 * 0.85f;
        float yaw = -player.yBodyRot * Mth.DEG_TO_RAD;
        for (int side = -1; side <= 1; side += 2) {
            Vector3f tip = new Vector3f(side * reach, 0.5f, -0.2f).rotateY(spin * Mth.DEG_TO_RAD).rotateX(tilt * Mth.DEG_TO_RAD).rotateY(yaw);
            int count = Mth.clamp((int) (step.length() * 2.5), 2, 12);
            for (int i = 0; i < count; i++) {
                double t = i / (double) count;
                int color = TRAIL[look.ordinal()][player.getRandom().nextInt(2)];
                player.level().addParticle(new DustParticleOptions(Vec3.fromRGB24(color).toVector3f(), 0.9f), player.getX() - step.x * t + tip.x, player.getY() + 0.9 - step.y * t + tip.y,
                        player.getZ() - step.z * t + tip.z, 0, 0, 0);
            }
        }
    }
}
