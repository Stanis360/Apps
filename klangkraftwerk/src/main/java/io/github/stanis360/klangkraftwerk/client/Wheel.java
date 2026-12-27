package io.github.stanis360.klangkraftwerk.client;

import io.github.stanis360.klangkraftwerk.logic.Harmony;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import org.joml.Matrix4f;

/** Zeichnet Klänge als Vieleck auf einem Kreis aus zwölf Tönen, C steht oben. */
final class Wheel {
    private Wheel() {}

    static double x(int tone, double radius) {
        return Math.sin(Math.PI * 2 * tone / Harmony.TONES) * radius;
    }

    static double y(int tone, double radius) {
        return -Math.cos(Math.PI * 2 * tone / Harmony.TONES) * radius;
    }

    static void disc(GuiGraphics g, double cx, double cy, double radius, int argb) {
        VertexConsumer out = g.bufferSource().getBuffer(RenderType.gui());
        Matrix4f pose = g.pose().last().pose();
        int edges = Math.max(8, (int) (radius * 2)) & ~1;
        for (int i = 0; i < edges; i += 2) {
            point(out, pose, cx, cy, argb);
            for (int j = i; j <= i + 2; j++) {
                double angle = Math.PI * 2 * j / edges;
                point(out, pose, cx + Math.sin(angle) * radius, cy + Math.cos(angle) * radius, argb);
            }
        }
        g.flush();
    }

    static void line(GuiGraphics g, double x0, double y0, double x1, double y1, double width, int from, int to) {
        VertexConsumer out = g.bufferSource().getBuffer(RenderType.gui());
        Matrix4f pose = g.pose().last().pose();
        double length = Math.max(1e-3, Math.hypot(x1 - x0, y1 - y0));
        double sx = -(y1 - y0) / length * width / 2;
        double sy = (x1 - x0) / length * width / 2;
        point(out, pose, x0 - sx, y0 - sy, from);
        point(out, pose, x0 + sx, y0 + sy, from);
        point(out, pose, x1 + sx, y1 + sy, to);
        point(out, pose, x1 - sx, y1 - sy, to);
        // Die Drehrichtung hängt von der Lage ab, darum liegt die Rückseite gleich dabei.
        point(out, pose, x1 - sx, y1 - sy, to);
        point(out, pose, x1 + sx, y1 + sy, to);
        point(out, pose, x0 + sx, y0 + sy, from);
        point(out, pose, x0 - sx, y0 - sy, from);
        g.flush();
    }

    private static void point(VertexConsumer out, Matrix4f pose, double x, double y, int argb) {
        out.addVertex(pose, (float) x, (float) y, 0).setColor(argb);
    }

    /** Fläche und Kanten des Klangs. */
    static void shape(GuiGraphics g, double cx, double cy, double radius, int mask, double width, float alpha) {
        int[] tones = Score.tones(mask);
        if (tones.length > 2) {
            VertexConsumer out = g.bufferSource().getBuffer(RenderType.gui());
            Matrix4f pose = g.pose().last().pose();
            for (int i = 1; i < tones.length - 1; i++) {
                corner(out, pose, cx, cy, radius, tones[0], alpha);
                corner(out, pose, cx, cy, radius, tones[i + 1], alpha);
                corner(out, pose, cx, cy, radius, tones[i], alpha);
                corner(out, pose, cx, cy, radius, tones[i], alpha);
            }
            g.flush();
        }
        for (int i = 0; i < tones.length && tones.length > 1; i++) {
            int a = tones[i];
            int b = tones[(i + 1) % tones.length];
            line(g, cx + x(a, radius), cy + y(a, radius), cx + x(b, radius), cy + y(b, radius), width,
                    ToneColors.argb(ToneColors.of(a), alpha), ToneColors.argb(ToneColors.of(b), alpha));
        }
    }

    private static void corner(VertexConsumer out, Matrix4f pose, double cx, double cy, double radius, int tone, float alpha) {
        point(out, pose, cx + x(tone, radius), cy + y(tone, radius), ToneColors.argb(ToneColors.of(tone), alpha * 0.22f));
    }

    /** Kleines Rad für Takte und Klangbuch. */
    static void small(GuiGraphics g, double cx, double cy, double radius, int mask, float alpha) {
        for (int tone = 0; tone < Harmony.TONES; tone++) {
            if ((mask >> tone & 1) == 0) {
                double x = cx + x(tone, radius);
                double y = cy + y(tone, radius);
                disc(g, x, y, 0.7, ToneColors.argb(0x5A628A, alpha));
            }
        }
        shape(g, cx, cy, radius, mask, 1.1, alpha);
        for (int tone : Score.tones(mask)) {
            disc(g, cx + x(tone, radius), cy + y(tone, radius), 1.7, ToneColors.argb(ToneColors.of(tone), alpha));
        }
    }
}
