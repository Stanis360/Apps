package io.github.stanis360.lebendeswerkzeug.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.joml.Vector3f;

/** Zeichnet Quader mit der Textur {@code entity/skin.png}: acht graue Felder zu 16 Pixeln nebeneinander. */
final class Boxes {
    static final int METAL = 0;
    static final int ROOT = 1;
    static final int GLOW = 2;
    static final int TOOTH = 3;
    static final int PLAIN = 4;
    static final int BELLY = 5;
    static final int GUM = 6;

    private Boxes() {}

    static void quad(PoseStack.Pose pose, VertexConsumer out, int tile, int color, int light, Vector3f a, Vector3f b, Vector3f c, Vector3f d, Vector3f n,
            float u, float v) {
        float u0 = tile / 8f + 0.001f;
        float u1 = tile / 8f + Math.min(1, u) / 8f - 0.001f;
        float v1 = Math.min(1, v);
        vertex(pose, out, a, color, light, n, u0, v1);
        vertex(pose, out, b, color, light, n, u1, v1);
        vertex(pose, out, c, color, light, n, u1, 0);
        vertex(pose, out, d, color, light, n, u0, 0);
    }

    private static void vertex(PoseStack.Pose pose, VertexConsumer out, Vector3f p, int color, int light, Vector3f n, float u, float v) {
        out.addVertex(pose, p.x, p.y, p.z).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, n.x, n.y, n.z);
    }

    /** Maße in Pixeln, 16 Pixel sind ein Block. */
    static void box(PoseStack.Pose pose, VertexConsumer out, int tile, int color, int light, float x0, float y0, float z0, float x1, float y1, float z1) {
        float s = 1 / 16f;
        Vector3f[] p = new Vector3f[8];
        for (int i = 0; i < 8; i++) {
            p[i] = new Vector3f(((i & 1) == 0 ? x0 : x1) * s, ((i & 2) == 0 ? y0 : y1) * s, ((i & 4) == 0 ? z0 : z1) * s);
        }
        float w = (x1 - x0) * s;
        float h = (y1 - y0) * s;
        float d = (z1 - z0) * s;
        quad(pose, out, tile, color, light, p[4], p[5], p[7], p[6], new Vector3f(0, 0, 1), w, h);
        quad(pose, out, tile, color, light, p[1], p[0], p[2], p[3], new Vector3f(0, 0, -1), w, h);
        quad(pose, out, tile, color, light, p[5], p[1], p[3], p[7], new Vector3f(1, 0, 0), d, h);
        quad(pose, out, tile, color, light, p[0], p[4], p[6], p[2], new Vector3f(-1, 0, 0), d, h);
        quad(pose, out, tile, color, light, p[6], p[7], p[3], p[2], new Vector3f(0, 1, 0), w, d);
        quad(pose, out, tile, color, light, p[0], p[1], p[5], p[4], new Vector3f(0, -1, 0), w, d);
    }

    static int shade(int rgb, float factor) {
        int r = Math.clamp((int) ((rgb >> 16 & 255) * factor), 0, 255);
        int g = Math.clamp((int) ((rgb >> 8 & 255) * factor), 0, 255);
        int b = Math.clamp((int) ((rgb & 255) * factor), 0, 255);
        return 0xFF000000 | r << 16 | g << 8 | b;
    }

    static int mix(int a, int b, float t) {
        int r = (int) ((a >> 16 & 255) * (1 - t) + (b >> 16 & 255) * t);
        int g = (int) ((a >> 8 & 255) * (1 - t) + (b >> 8 & 255) * t);
        int l = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return 0xFF000000 | r << 16 | g << 8 | l;
    }
}
