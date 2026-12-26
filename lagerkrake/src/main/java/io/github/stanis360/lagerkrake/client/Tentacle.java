package io.github.stanis360.lagerkrake.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/** Ein Arm: eine Kurve durch vier Punkte, nach vorn hin dünner, unten mit Saugnäpfen. */
final class Tentacle {
    interface Light {
        int at(float x, float y, float z);
    }

    final Vector3f a;
    final Vector3f b;
    final Vector3f c;
    final Vector3f d;
    private final Vector3f side = new Vector3f();
    private float sway;
    private float phase;

    Tentacle(Vector3f a, Vector3f b, Vector3f c, Vector3f d) {
        this.a = a;
        this.b = b;
        this.c = c;
        this.d = d;
        Vector3f way = new Vector3f(d).sub(a);
        side.set(-way.z, 0, way.x);
        if (side.lengthSquared() < 1e-4f) {
            side.set(1, 0, 0);
        }
        side.normalize();
    }

    Tentacle swaying(float amount, float phase) {
        this.sway = amount;
        this.phase = phase;
        return this;
    }

    Vector3f at(float t) {
        float u = 1 - t;
        Vector3f p = new Vector3f(a).mul(u * u * u).add(new Vector3f(b).mul(3 * u * u * t)).add(new Vector3f(c).mul(3 * u * t * t)).add(new Vector3f(d).mul(t * t * t));
        float free = 4 * t * u * sway;
        p.add(side.x * free * Mth.sin(phase + t * 7), free * 0.6f * Mth.sin(phase * 0.8f + t * 5), side.z * free * Mth.sin(phase + t * 7));
        return p;
    }

    /** Länge in Blöcken, grob. */
    float length() {
        float length = 0;
        Vector3f last = at(0);
        for (int i = 1; i <= 8; i++) {
            Vector3f next = at(i / 8f);
            length += next.distance(last);
            last = next;
        }
        return length;
    }

    /** {@code bulge} ist die Stelle, an der gerade etwas durchgereicht wird, unter 0 keine. */
    void draw(PoseStack.Pose pose, VertexConsumer out, int color, Light light, float thick, float thin, float bulge) {
        int parts = Mth.clamp((int) (length() * 5), 8, 40);
        int belly = Boxes.mix(color, 0xFFE9D6, 0.62f);
        Vector3f[] before = null;
        Vector3f here = at(0);
        for (int i = 0; i <= parts; i++) {
            float t = i / (float) parts;
            Vector3f ahead = at(Math.min(1, t + 0.01f)).sub(at(Math.max(0, t - 0.01f)));
            if (ahead.lengthSquared() < 1e-8f) {
                ahead.set(0, 1, 0);
            }
            ahead.normalize();
            Vector3f across = new Vector3f(ahead).cross(0, 1, 0);
            if (across.lengthSquared() < 0.02f) {
                across.set(side);
            }
            across.normalize();
            Vector3f over = new Vector3f(across).cross(ahead).normalize();
            Vector3f middle = i == 0 ? here : at(t);
            float r = Mth.lerp(t, thick, thin) / 32;
            if (bulge >= 0) {
                r *= 1 + 0.55f * Math.max(0, 1 - Math.abs(t - bulge) * 7);
            }
            Vector3f x = new Vector3f(across).mul(r);
            Vector3f y = new Vector3f(over).mul(r * 0.85f);
            Vector3f[] ring = {
                new Vector3f(middle).sub(x).sub(y), new Vector3f(middle).add(x).sub(y), new Vector3f(middle).add(x).add(y), new Vector3f(middle).sub(x).add(y)};
            if (before != null) {
                int lit = light.at(middle.x, middle.y, middle.z);
                // Abwechselnd etwas heller und dunkler, so sieht man die Ringe.
                int skin = Boxes.shade(color, i % 2 == 0 ? 1 : 0.9f);
                Boxes.quad(pose, out, Boxes.SKIN, skin, lit, before[3], before[2], ring[2], ring[3], over, 0.35f, 0.35f);
                Boxes.quad(pose, out, Boxes.SKIN, Boxes.shade(skin, 0.88f), lit, before[2], before[1], ring[1], ring[2], across, 0.35f, 0.35f);
                Boxes.quad(pose, out, Boxes.SKIN, Boxes.shade(skin, 0.88f), lit, before[0], before[3], ring[3], ring[0], new Vector3f(across).negate(), 0.35f, 0.35f);
                Boxes.quad(pose, out, Boxes.CUP, belly, lit, before[1], before[0], ring[0], ring[1], new Vector3f(over).negate(), 1, 1);
            }
            if (i == parts) {
                Boxes.quad(pose, out, Boxes.SKIN, color, light.at(middle.x, middle.y, middle.z), ring[0], ring[1], ring[2], ring[3], ahead, 0.2f, 0.2f);
            }
            before = ring;
        }
    }
}
