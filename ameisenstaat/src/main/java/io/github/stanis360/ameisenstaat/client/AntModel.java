package io.github.stanis360.ameisenstaat.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.stanis360.ameisenstaat.logic.Queen;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;

/** Eine Ameise aus kleinen Kästen. Sie schaut nach +x, ihr Rücken zeigt nach +z. Maße sind Pixel. */
final class AntModel {
    private static final float U = 66 / 128f;
    private static final float V = 34 / 128f;
    private static final float UV = 3 / 128f;
    private static final int LEG = 0xFF2A1A12;

    private AntModel() {}

    static void ant(PoseStack.Pose pose, VertexConsumer out, int light, int body, int belly, float walked, float swell) {
        box(pose, out, light, belly, -2.35f - swell, -0.75f - swell * 0.45f, 0.35f, -0.55f, 0.75f + swell * 0.45f, 1.65f + swell * 0.6f);
        box(pose, out, light, WallMesh.shade(belly, 0.72f), -1.75f - swell * 0.7f, -0.78f - swell * 0.46f, 0.32f, -1.4f - swell * 0.6f, 0.78f + swell * 0.46f, 1.68f + swell * 0.61f);
        front(pose, out, light, body, walked);
    }

    /** Brust, Kopf, Augen, Beine und Fühler. */
    private static void front(PoseStack.Pose pose, VertexConsumer out, int light, int body, float walked) {
        box(pose, out, light, body, -0.55f, -0.4f, 0.45f, 0.55f, 0.4f, 1.25f);
        box(pose, out, light, body, 0.55f, -0.6f, 0.4f, 1.6f, 0.6f, 1.45f);
        box(pose, out, light, 0xFF101010, 1.2f, 0.42f, 0.95f, 1.45f, 0.64f, 1.3f);
        box(pose, out, light, 0xFF101010, 1.2f, -0.64f, 0.95f, 1.45f, -0.42f, 1.3f);
        for (int side = -1; side <= 1; side += 2) {
            for (int i = -1; i <= 1; i++) {
                float swing = Mth.sin(walked * 1.9f + (i + (side > 0 ? 0 : 1)) * Mth.PI) * 0.4f;
                float x = i * 0.42f;
                leg(pose, out, light, x, side * 0.35f, 0.85f, x + i * 0.75f + swing, side * 1.75f, 0.05f);
            }
            leg(pose, out, light, 1.5f, side * 0.25f, 1.2f, 2.45f, side * (0.75f + 0.12f * Mth.sin(walked * 0.7f + side)), 1.5f);
        }
    }

    /** Die Königin: dieselbe Ameise, aber mit einem runden, geringelten Hinterleib, der mit {@code swell} atmet. */
    static void queen(PoseStack.Pose pose, VertexConsumer out, int light, int body, int belly, float walked, float swell) {
        float length = 2.6f + swell * 1.6f;
        float[] half = {0.62f, 0.92f, 1.08f, 1.1f, 1.0f, 0.78f, 0.42f};
        float step = length / half.length;
        int ring = WallMesh.shade(belly, 0.66f);
        int shine = WallMesh.shade(belly, 1.22f);
        for (int i = 0; i < half.length; i++) {
            float r = half[i] * (0.9f + swell * 0.5f);
            float x1 = -0.5f - i * step;
            float x0 = x1 - step;
            int color = i % 2 == 0 ? belly : ring;
            // Zwei gekreuzte Kästen, damit der Querschnitt rund wirkt.
            box(pose, out, light, color, x0, -r, 0.95f - r * 0.6f, x1, r, 0.95f + r * 0.6f);
            box(pose, out, light, color, x0, -r * 0.66f, 0.95f - r * 0.6f, x1, r * 0.66f, 0.95f + r * 0.95f);
            if (i > 0 && i % 2 == 0 && i < half.length - 1) {
                box(pose, out, light, shine, x0 + step * 0.2f, r * 0.12f, 0.95f, x1 - step * 0.2f, r * 0.5f, 0.97f + r * 0.95f);
            }
        }
        front(pose, out, light, body, walked);
    }

    static void crown(PoseStack.Pose pose, VertexConsumer out, int light) {
        int gold = 0xFFFFD24A;
        box(pose, out, light, gold, 0.75f, -0.5f, 1.45f, 1.45f, 0.5f, 1.7f);
        for (int i = 0; i < 4; i++) {
            float x = i < 2 ? 0.75f : 1.25f;
            float y = i % 2 == 0 ? -0.5f : 0.3f;
            box(pose, out, light, i == 1 ? 0xFFFF6A5A : gold, x, y, 1.7f, x + 0.2f, y + 0.2f, 2.1f);
        }
    }

    static int body(Queen queen) {
        return 0xFF000000 | (queen == null ? 0x6B3F24 : queen.species().body);
    }

    static int belly(Queen queen) {
        return 0xFF000000 | (queen == null ? 0x9A6238 : queen.second().belly);
    }

    /** Flaches Band, das von oben und unten zu sehen ist. */
    private static void leg(PoseStack.Pose pose, VertexConsumer out, int light, float x0, float y0, float z0, float x1, float y1, float z1) {
        float dx = x1 - x0;
        float dy = y1 - y0;
        float length = Mth.sqrt(dx * dx + dy * dy);
        float wx = -dy / length * 0.13f;
        float wy = dx / length * 0.13f;
        if (wx * dy - wy * dx > 0) {
            wx = -wx;
            wy = -wy;
        }
        corner(pose, out, light, LEG, x0 - wx, y0 - wy, z0, 0, 0, 0, 0, 1);
        corner(pose, out, light, LEG, x1 - wx, y1 - wy, z1, 1, 0, 0, 0, 1);
        corner(pose, out, light, LEG, x1 + wx, y1 + wy, z1, 1, 1, 0, 0, 1);
        corner(pose, out, light, LEG, x0 + wx, y0 + wy, z0, 0, 1, 0, 0, 1);
    }

    static void box(PoseStack.Pose p, VertexConsumer out, int light, int c, float x0, float y0, float z0, float x1, float y1, float z1) {
        quad(p, out, light, c, 0, 0, 1, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1);
        quad(p, out, light, c, 1, 0, 0, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1);
        quad(p, out, light, c, -1, 0, 0, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0);
        quad(p, out, light, c, 0, 1, 0, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0);
        quad(p, out, light, c, 0, -1, 0, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1);
    }

    private static void quad(PoseStack.Pose p, VertexConsumer out, int light, int color, float nx, float ny, float nz, float... c) {
        for (int i = 0; i < 4; i++) {
            corner(p, out, light, color, c[i * 3], c[i * 3 + 1], c[i * 3 + 2], i == 1 || i == 2 ? 1 : 0, i / 2, nx, ny, nz);
        }
    }

    private static void corner(PoseStack.Pose p, VertexConsumer out, int light, int color, float x, float y, float z, int u, int v, float nx, float ny, float nz) {
        out.addVertex(p, x, y, z).setColor(color).setUv(U + u * UV, V + v * UV).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(p, nx, ny, nz);
    }
}
