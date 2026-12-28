package io.github.stanis360.himmelsfluegel.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.stanis360.himmelsfluegel.logic.Look;
import io.github.stanis360.himmelsfluegel.logic.Mode;
import io.github.stanis360.himmelsfluegel.logic.WingMath;
import io.github.stanis360.himmelsfluegel.wings.Flight;
import io.github.stanis360.himmelsfluegel.wings.Wings;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Bewegt Flügel und Körper eines Spielers weich von einer Haltung in die nächste. */
final class Motion {
    private static final Map<AbstractClientPlayer, Motion> ALL = new WeakHashMap<>();
    private static final int[][] TRAIL = {{0xFFC65A, 0xFFF0C0}, {0x7AF7FF, 0xFF8BDC}, {0xFF7414, 0xFFB43A}, {0x2FD8F5, 0xEAFDFF}};
    private static final Pose FLYING = Pose.flat(1, 0.12f, 0.12f, 0.1f);
    private static final Pose FAST = Pose.flat(0.96f, 0.05f, 0.08f, -0.35f);
    private static final Pose DIVING = Pose.flat(0.7f, 0.25f, 0.05f, -1);

    /** So viele Ticks hängt die Spur in der Luft. */
    private static final int TRAIL_LENGTH = 11;

    private Pose pose = Pose.folded(1);
    private Pose before = pose;
    private float beat;
    private float beatBefore;
    private float strength;
    private float strengthBefore;
    private float tilt;
    private float tiltBefore;
    private float spin;
    private float spinBefore;
    private float thrust;
    private float thrustBefore;
    private Mode modeBefore = Mode.NONE;
    private boolean drawing;
    private final List<Deque<Vec3>> trails = List.of(new ArrayDeque<>(), new ArrayDeque<>());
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
        thrustBefore = thrust;
        Mode mode = Flight.of(player).mode;
        boolean rolls = Flight.of(player).rolls(Wings.of(player));
        Vec3 step = player.position().subtract(player.xo, player.yo, player.zo);
        double speed = step.length();
        if (mode != modeBefore && mode.dashes()) {
            burst(player, mode, step);
        }
        modeBefore = mode;
        boolean air = airborne(player) && !player.isPassenger();
        Pose wanted = !air ? Pose.folded(Wings.of(player).stage()) : mode == Mode.DIVE ? DIVING : mode == Mode.BOOST || mode == Mode.DASH_FORWARD ? FAST : FLYING;
        pose = pose.toward(wanted, 0.22f);

        float wantedStrength = !air || mode == Mode.DIVE ? 0 : mode == Mode.BOOST ? 0.08f : mode == Mode.GLIDE ? 0.05f : mode == Mode.HOVER ? 0.32f : 0.42f;
        if (Wings.of(player).style() == Look.TECH) {
            // Platten schlagen nicht, sie richten sich nur aus.
            wantedStrength *= 0.3f;
        }
        float wantedThrust = mode.dashes() ? 1 : mode.usesWind() ? 0.7f : air ? 0.2f + (float) Math.min(0.2, speed * 0.2) : 0;
        thrust += (wantedThrust - thrust) * (wantedThrust > thrust ? 0.6f : 0.25f);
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
        tilt += (wantedTilt - tilt) * (mode.usesWind() ? 0.38f : 0.2f);

        if (rolls) {
            spin += (mode == Mode.DASH_RIGHT ? 360f : -360f) / WingMath.DASH_TICKS;
        } else {
            float rest = Math.round(spin / 360) * 360;
            spin += (rest - spin) * 0.5f;
            if (Math.abs(rest - spin) < 0.5f) {
                spin = spinBefore = 0;
            }
        }
        boolean trailing = mode.usesWind() && speed > 0.6 || mode.dashes();
        for (int side = 0; side < 2; side++) {
            Deque<Vec3> trail = trails.get(side);
            if (trailing) {
                if (!drawing) {
                    trail.clear();
                }
                trail.addFirst(tip(player, side == 0 ? -1 : 1));
                if (trail.size() > TRAIL_LENGTH) {
                    trail.removeLast();
                }
            } else {
                trail.pollLast();
            }
        }
        drawing = trailing;
        if (trailing) {
            sparkle(player, step);
        }
    }

    Pose pose(float partial) {
        Pose now = before.toward(pose, partial);
        float phase = Mth.lerp(partial, beatBefore, beat);
        float amount = Mth.lerp(partial, strengthBefore, strength);
        float breath = 0.03f * Mth.sin((ticks + partial) * 0.06f);
        return new Pose(now.open(), now.sweep() + breath + amount * Mth.sin(phase), now.curl() - amount * 0.45f * Mth.cos(phase), now.lift(), now.turn(), now.size());
    }

    float thrust(float partial) {
        return Mth.lerp(partial, thrustBefore, thrust);
    }

    float tilt(float partial) {
        return Mth.lerp(partial, tiltBefore, tilt);
    }

    float spin(float partial) {
        return Mth.lerp(partial, spinBefore, spin);
    }

    /** Eine Flügelspitze in der Welt, mit Neigung und Rolle des Körpers. */
    private Vec3 tip(AbstractClientPlayer player, int side) {
        Wings wings = Wings.of(player);
        Vector3f tip = WingPainter.tip(wings.style(), Math.max(1, wings.stage()), pose(1));
        tip.set(side * tip.x, tip.y + 0.35f, -tip.z - 0.13f).rotateY(spin * Mth.DEG_TO_RAD).rotateX(tilt * Mth.DEG_TO_RAD).rotateY(-player.yBodyRot * Mth.DEG_TO_RAD);
        return player.position().add(tip.x, tip.y + 0.9, tip.z);
    }

    /** Der Anstoß: ein Ring quer zur Richtung und ein Strahl nach hinten. */
    private static void burst(AbstractClientPlayer player, Mode mode, Vec3 step) {
        var random = player.getRandom();
        float yaw = player.getYRot() * Mth.DEG_TO_RAD;
        Vec3 side = new Vec3(Mth.cos(yaw), 0, Mth.sin(yaw));
        // Bei anderen Spielern ist die Bewegung noch nicht angekommen, dann hilft die Art des Dashs.
        Vec3 way = step.length() > 0.8 ? step.normalize() : switch (mode) {
            case DASH_LEFT -> side;
            case DASH_RIGHT -> side.reverse();
            case DASH_BACK -> Vec3.directionFromRotation(0, player.getYRot()).reverse();
            default -> player.getLookAngle();
        };
        Vec3 a = way.cross(Math.abs(way.y) > 0.9 ? side : new Vec3(0, 1, 0)).normalize();
        Vec3 b = way.cross(a);
        Vec3 center = player.position().add(0, 1, 0).subtract(way.scale(0.6));
        int[] colors = TRAIL[Wings.of(player).look()];
        for (int i = 0; i < 36; i++) {
            double angle = Math.PI * 2 * i / 36;
            Vec3 out = a.scale(Math.cos(angle)).add(b.scale(Math.sin(angle)));
            Vec3 at = center.add(out.scale(1.1));
            player.level().addParticle(new DustParticleOptions(Vec3.fromRGB24(colors[i % 2]).toVector3f(), 0.9f), at.x, at.y, at.z, out.x, out.y, out.z);
        }
        for (int i = 0; i < 10; i++) {
            Vec3 push = way.scale(-0.25 - random.nextDouble() * 0.35).add(a.scale((random.nextDouble() - 0.5) * 0.15)).add(b.scale((random.nextDouble() - 0.5) * 0.15));
            player.level().addParticle(i < 4 ? ParticleTypes.CLOUD : ParticleTypes.END_ROD, center.x, center.y, center.z, push.x, push.y, push.z);
        }
    }

    /** Ein paar Funken in der Spur. */
    private void sparkle(AbstractClientPlayer player, Vec3 step) {
        for (Deque<Vec3> trail : trails) {
            Vec3 at = trail.getFirst().subtract(step.scale(player.getRandom().nextDouble()));
            int color = TRAIL[Wings.of(player).look()][player.getRandom().nextInt(2)];
            player.level().addParticle(new DustParticleOptions(Vec3.fromRGB24(color).toVector3f(), 0.6f), at.x, at.y, at.z, 0, 0, 0);
        }
    }

    /** Malt die Lichtbänder hinter beiden Flügelspitzen. */
    void ribbons(AbstractClientPlayer player, PoseStack stack, VertexConsumer out, Vec3 camera, float partial) {
        int[] colors = TRAIL[Wings.of(player).look()];
        for (Deque<Vec3> trail : trails) {
            List<Vec3> points = new ArrayList<>(trail);
            if (points.size() < 2) {
                continue;
            }
            if (drawing) {
                points.set(0, points.get(1).lerp(points.get(0), partial));
            }
            ribbon(stack.last(), out, points, camera, 0.13f, colors[0], 110, 1);
            // Der helle Kern liegt ein wenig näher an der Kamera, sonst flimmern die Bänder ineinander.
            ribbon(stack.last(), out, points, camera, 0.05f, colors[1], 230, 0.995);
        }
    }

    private static void ribbon(PoseStack.Pose pose, VertexConsumer out, List<Vec3> points, Vec3 camera, float width, int color, int alpha, double closer) {
        Vec3 left = null;
        Vec3 right = null;
        int shade = 0;
        for (int i = 0; i < points.size(); i++) {
            Vec3 along = i + 1 < points.size() ? points.get(i).subtract(points.get(i + 1)) : points.get(i - 1).subtract(points.get(i));
            Vec3 at = points.get(i).subtract(camera).scale(closer);
            float fade = 1 - i / (float) TRAIL_LENGTH;
            Vec3 side = along.cross(at).normalize().scale(width * (0.35 + 0.65 * fade));
            Vec3 nextLeft = at.add(side);
            Vec3 nextRight = at.subtract(side);
            int nextShade = (int) (alpha * Math.max(0, fade)) << 24 | color;
            if (left != null) {
                out.addVertex(pose, left.toVector3f()).setColor(shade);
                out.addVertex(pose, right.toVector3f()).setColor(shade);
                out.addVertex(pose, nextRight.toVector3f()).setColor(nextShade);
                out.addVertex(pose, nextLeft.toVector3f()).setColor(nextShade);
            }
            left = nextLeft;
            right = nextRight;
            shade = nextShade;
        }
    }
}
