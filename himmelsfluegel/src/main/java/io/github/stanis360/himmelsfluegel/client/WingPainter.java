package io.github.stanis360.himmelsfluegel.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.stanis360.himmelsfluegel.Himmelsfluegel;
import io.github.stanis360.himmelsfluegel.logic.Look;
import io.github.stanis360.himmelsfluegel.logic.WingMath;
import java.util.List;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/** Zeichnet ein Flügelpaar. Ursprung ist die Mitte zwischen den Schulterblättern, y zeigt nach oben, z vom Rücken weg. */
final class WingPainter {
    private static final float P = 1 / 16f;
    private static final ResourceLocation PLAIN = Himmelsfluegel.id("textures/entity/plain.png");
    private static final RenderType SOLID = RenderType.entityCutoutNoCull(PLAIN);
    private static final RenderType GLOW = RenderType.entityTranslucentEmissive(PLAIN);
    private static final RenderType EYE = RenderType.entityCutoutNoCull(Himmelsfluegel.id("textures/entity/eye.png"));
    private static final RenderType[] SKIN = new RenderType[WingMath.STAGES];
    private static final RenderType[] VEINS = new RenderType[WingMath.STAGES];
    private static final int CELLS = 8;
    /** Angelegte Flügel hängen sonst zu tief am Rücken. */
    private static final float RAISE = 0.75f;

    static {
        for (int i = 0; i < WingMath.STAGES; i++) {
            SKIN[i] = RenderType.entityCutoutNoCull(Himmelsfluegel.id("textures/entity/skin_" + (i + 1) + ".png"));
            VEINS[i] = RenderType.entityTranslucentEmissive(Himmelsfluegel.id("textures/entity/veins_" + (i + 1) + ".png"));
        }
    }

    private final PoseStack stack;
    private final MultiBufferSource buffers;
    private final int light;
    /** Menüs zeichnet Minecraft weit weg von der Kamera, daran erkennt man sie. */
    private final boolean menu = RenderSystem.getModelViewMatrix().m32() < -1000;
    private float open;
    private float curl;
    private float lift;
    private float sinSweep;
    private float cosSweep;
    private float sinTurn;
    private float cosTurn;
    private float size;
    private float pulse;
    private boolean white;

    private WingPainter(PoseStack stack, MultiBufferSource buffers, int light) {
        this.stack = stack;
        this.buffers = buffers;
        this.light = light;
    }

    static void draw(PoseStack stack, MultiBufferSource buffers, int light, Look look, int stage, Pose pose, float time, float thrust) {
        Shape shape = Shape.of(look, stage);
        WingPainter painter = new WingPainter(stack, buffers, light);
        painter.set(pose);
        painter.white = look == Look.TECH;
        float beat = time % 32 / 32;
        painter.pulse = look == Look.LIVING ? 0.7f + 0.3f * (float) (Math.exp(-Math.pow((beat - 0.1f) / 0.07, 2)) + 0.7 * Math.exp(-Math.pow((beat - 0.32f) / 0.07, 2))) : 0.93f + 0.07f * Mth.sin(time * 0.12f);
        for (int side = -1; side <= 1; side += 2) {
            stack.pushPose();
            stack.scale(side, 1, 1);
            // Erst alles Feste, dann alles Leuchtende: Der Zwischenspeicher hält immer nur eine Sorte offen.
            if (shape.membrane() != null) {
                painter.membrane(buffers.getBuffer(SKIN[stage - 1]), shape.membrane(), light, 255);
            }
            painter.bars(shape.bars(), SOLID, false, look == Look.STAR ? time : -1);
            painter.bars(shape.bars(), SOLID, true, look == Look.STAR ? time : -1);
            if (shape.membrane() != null) {
                painter.membrane(buffers.getBuffer(VEINS[stage - 1]), shape.membrane(), LightTexture.FULL_BRIGHT, (int) (255 * Math.min(1, painter.pulse)));
            }
            painter.bars(shape.bars(), GLOW, true, look == Look.STAR ? time : -1);
            painter.jets(shape.jets(), thrust, time);
            stack.popPose();
        }
        painter.set(new Pose(1, 0, 0, 0, 0, (1 + pose.size()) / 2));
        painter.bars(shape.middle(), SOLID, false, -1);
        painter.bars(shape.middle(), SOLID, true, -1);
        painter.bars(shape.middle(), GLOW, true, -1);
        if (look == Look.LIVING) {
            painter.eye(stage > 1 ? 5.4f : 4, time);
        }
    }

    private void set(Pose pose) {
        open = pose.open();
        curl = pose.curl();
        lift = Mth.sin(pose.lift());
        sinSweep = Mth.sin(pose.sweep());
        cosSweep = Mth.cos(pose.sweep());
        sinTurn = Mth.sin(pose.turn());
        cosTurn = Mth.cos(pose.turn());
        size = pose.size();
    }

    /** Biegt einen Punkt der Flügelebene in den Raum. */
    private Vector3f bend(float x, float y, float z) {
        float along = (x * cosTurn + y * sinTurn) * P * open;
        float up = (y * cosTurn - x * sinTurn) * P + along * lift + sinTurn * RAISE;
        float out = along;
        float back = 0;
        if (Math.abs(curl) > 0.001f) {
            out = Mth.sin(curl * along) / curl;
            back = -(1 - Mth.cos(curl * along)) / curl;
        }
        back += z * P;
        return new Vector3f(out * cosSweep - back * sinSweep, up, out * sinSweep + back * cosSweep).mul(size);
    }

    /** Leuchtendes kommt zweimal: einmal fest, damit Wolken und Wasser dahinter bleiben, einmal so, dass Shader es leuchten lassen. */
    private void bars(List<Shape.Bar> bars, RenderType type, boolean glow, float shimmer) {
        VertexConsumer out = null;
        for (Shape.Bar bar : bars) {
            if (bar.glow() != glow) {
                continue;
            }
            if (out == null) {
                out = buffers.getBuffer(type);
            }
            float shift = shimmer < 0 ? 0 : 0.35f * Mth.sin(shimmer * 0.09f + bar.x0() * 0.25f + bar.y0() * 0.4f);
            box(out, bar, shift, glow ? LightTexture.FULL_BRIGHT : light, 255);
        }
    }

    /** Schubfeuer aus den Düsen: außen ein weicher blauer Kegel, innen ein heller Kern. */
    private void jets(List<float[]> jets, float thrust, float time) {
        if (jets.isEmpty() || thrust < 0.03f) {
            return;
        }
        VertexConsumer out = buffers.getBuffer(GLOW);
        for (float[] jet : jets) {
            float length = jet[3] * (0.6f + 7.5f * thrust) * (1 + 0.12f * Mth.sin(time * 2.9f + jet[0]));
            for (int i = 0; i < 4; i++) {
                float from = jet[1] - length * i / 4;
                float to = jet[1] - length * (i + 1) / 4;
                float width = jet[3] * (0.95f - 0.2f * i);
                int fade = 170 - 40 * i;
                box(out, new Shape.Bar(jet[0], from, jet[0], to, width, width, jet[2], jet[2], 0x2FD8F5, false), 0, LightTexture.FULL_BRIGHT, fade);
                if (i < 3) {
                    box(out, new Shape.Bar(jet[0], from, jet[0], to, width * 0.45f, width * 0.45f, jet[2], jet[2], 0xEAFDFF, false), 0, LightTexture.FULL_BRIGHT, Math.min(255, fade + 70));
                }
            }
        }
    }

    private void box(VertexConsumer out, Shape.Bar bar, float shift, int light, int alpha) {
        Vector3f a = bend(bar.x0(), bar.y0(), bar.z0() + shift);
        Vector3f b = bend(bar.x1(), bar.y1(), bar.z1() + shift);
        Vector3f along = new Vector3f(b).sub(a);
        if (along.lengthSquared() < 1e-10f) {
            return;
        }
        along.normalize();
        float cx = (bar.x0() + bar.x1()) / 2;
        float cy = (bar.y0() + bar.y1()) / 2;
        Vector3f normal = normal(cx, cy);
        Vector3f side = new Vector3f(along).cross(normal).normalize();
        normal.set(side).cross(along).normalize();
        Vector3f w = new Vector3f(side).mul(bar.width() * P * size / 2);
        Vector3f d = new Vector3f(normal).mul(bar.depth() * P * size / 2);
        int color = bar.color();
        if (bar.glow()) {
            color = Shape.mix(0, color, pulse);
        }
        color |= alpha << 24;
        Vector3f[] p = new Vector3f[8];
        for (int i = 0; i < 8; i++) {
            p[i] = new Vector3f((i & 1) == 0 ? a : b);
            p[i].add((i & 2) == 0 ? -w.x : w.x, (i & 2) == 0 ? -w.y : w.y, (i & 2) == 0 ? -w.z : w.z);
            p[i].add((i & 4) == 0 ? -d.x : d.x, (i & 4) == 0 ? -d.y : d.y, (i & 4) == 0 ? -d.z : d.z);
        }
        quad(out, p[4], p[5], p[7], p[6], normal, color, light);
        quad(out, p[1], p[0], p[2], p[3], new Vector3f(normal).negate(), color, light);
        quad(out, p[6], p[7], p[3], p[2], side, color, light);
        quad(out, p[0], p[1], p[5], p[4], new Vector3f(side).negate(), color, light);
        quad(out, p[5], p[1], p[3], p[7], along, color, light);
        quad(out, p[0], p[4], p[6], p[2], new Vector3f(along).negate(), color, light);
    }

    private Vector3f normal(float x, float y) {
        Vector3f right = bend(x + 0.5f, y, 0).sub(bend(x - 0.5f, y, 0));
        Vector3f up = bend(x, y + 0.5f, 0).sub(bend(x, y - 0.5f, 0));
        return right.cross(up).normalize();
    }

    private void quad(VertexConsumer out, Vector3f a, Vector3f b, Vector3f c, Vector3f d, Vector3f n, int color, int light) {
        vertex(out, a, n, color, light, 0, 1);
        vertex(out, b, n, color, light, 1, 1);
        vertex(out, c, n, color, light, 1, 0);
        vertex(out, d, n, color, light, 0, 0);
    }

    private void vertex(VertexConsumer out, Vector3f p, Vector3f n, int color, int light, float u, float v) {
        PoseStack.Pose pose = stack.last();
        out.addVertex(pose, p.x, p.y, p.z).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light);
        if (light == LightTexture.FULL_BRIGHT) {
            // So bekommt Leuchtendes auf allen Seiten die volle Farbe: In der Welt kommt das Licht von oben, in Menüs steht es kopf.
            out.setNormal(0, menu ? -1 : 1, 0);
        } else if (white) {
            // Weiße Platten bekommen mehr Licht von oben, senkrecht stehend wären sie sonst grau.
            Vector3f lit = pose.transformNormal(n.x, n.y, n.z, new Vector3f()).add(0, menu ? -0.9f : 0.9f, 0).normalize();
            out.setNormal(lit.x, lit.y, lit.z);
        } else {
            out.setNormal(pose, n.x, n.y, n.z);
        }
    }

    private void membrane(VertexConsumer out, float[] size, int light, int brightness) {
        int color = 0xFF000000 | brightness << 16 | brightness << 8 | brightness;
        for (int i = 0; i < CELLS; i++) {
            float u0 = i / (float) CELLS;
            float u1 = (i + 1) / (float) CELLS;
            float x0 = 2 + u0 * size[0];
            float x1 = 2 + u1 * size[0];
            float top = size[1] - size[2];
            float bottom = -size[2];
            // Die leuchtenden Adern liegen auf beiden Seiten eine Spur über der Haut.
            for (int face = -1; face <= 1; face += 2) {
                float z = 0.5f + face * (light == LightTexture.FULL_BRIGHT ? 0.09f : 0.04f);
                Vector3f n = normal((x0 + x1) / 2, 0).mul(face);
                Vector3f a = bend(x0, bottom, z);
                Vector3f b = bend(x1, bottom, z);
                Vector3f c = bend(x1, top, z);
                Vector3f d = bend(x0, top, z);
                vertex(out, a, n, color, light, u0, 1);
                vertex(out, b, n, color, light, u1, 1);
                vertex(out, c, n, color, light, u1, 0);
                vertex(out, d, n, color, light, u0, 0);
            }
        }
    }

    /** Wo die Flügelspitze ist, x nach außen und z vom Rücken weg. */
    static Vector3f tip(Look look, int stage, Pose pose) {
        WingPainter painter = new WingPainter(new PoseStack(), type -> null, 0);
        painter.set(pose);
        float span = Shape.of(look, stage).span();
        return painter.bend(span * 0.94f, span * 0.28f, 0);
    }

    /** Das Auge am Rücken blinzelt ab und zu. */
    private void eye(float size, float time) {
        float open = time % 97 < 4 ? 0.12f : 1;
        float half = size * P / 2;
        float z = 1.3f * P;
        VertexConsumer out = buffers.getBuffer(EYE);
        quad(out, new Vector3f(-half, -half * open, z), new Vector3f(half, -half * open, z), new Vector3f(half, half * open, z), new Vector3f(-half, half * open, z), new Vector3f(0, 0, 1), -1,
                LightTexture.FULL_BRIGHT);
    }
}
