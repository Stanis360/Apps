package io.github.stanis360.wolkenweide.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.stanis360.wolkenweide.Wolkenweide;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.joml.Vector3f;

/** Zeichnet einfarbige Quader. */
final class Boxes {
    static final RenderType TYPE = RenderType.entityCutoutNoCull(Wolkenweide.id("textures/entity/white.png"));

    private Boxes() {}

    static void quad(PoseStack.Pose pose, VertexConsumer out, int color, int light, Vector3f a, Vector3f b, Vector3f c, Vector3f d, float nx, float ny, float nz) {
        vertex(pose, out, a.x, a.y, a.z, color, light, 0, 1, nx, ny, nz);
        vertex(pose, out, b.x, b.y, b.z, color, light, 1, 1, nx, ny, nz);
        vertex(pose, out, c.x, c.y, c.z, color, light, 1, 0, nx, ny, nz);
        vertex(pose, out, d.x, d.y, d.z, color, light, 0, 0, nx, ny, nz);
    }

    static void vertex(PoseStack.Pose pose, VertexConsumer out, float x, float y, float z, int color, int light, float u, float v, float nx, float ny, float nz) {
        out.addVertex(pose, x, y, z).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
    }

    /** Maße in Blöcken. */
    static void box(PoseStack.Pose pose, VertexConsumer out, int rgb, int light, float x0, float y0, float z0, float x1, float y1, float z1) {
        int color = 0xFF000000 | rgb;
        Vector3f[] p = new Vector3f[8];
        for (int i = 0; i < 8; i++) {
            p[i] = new Vector3f((i & 1) == 0 ? x0 : x1, (i & 2) == 0 ? y0 : y1, (i & 4) == 0 ? z0 : z1);
        }
        quad(pose, out, color, light, p[4], p[5], p[7], p[6], 0, 0, 1);
        quad(pose, out, color, light, p[1], p[0], p[2], p[3], 0, 0, -1);
        quad(pose, out, color, light, p[5], p[1], p[3], p[7], 1, 0, 0);
        quad(pose, out, color, light, p[0], p[4], p[6], p[2], -1, 0, 0);
        quad(pose, out, color, light, p[6], p[7], p[3], p[2], 0, 1, 0);
        quad(pose, out, color, light, p[0], p[1], p[5], p[4], 0, -1, 0);
    }

    /** Quader mit Mitte und halber Breite, unten bei {@code y}. */
    static void post(PoseStack.Pose pose, VertexConsumer out, int rgb, int light, float x, float y, float z, float half, float height) {
        box(pose, out, rgb, light, x - half, y, z - half, x + half, y + height, z + half);
    }

    static int mix(int a, int b, float t) {
        int r = (int) ((a >> 16 & 255) * (1 - t) + (b >> 16 & 255) * t);
        int g = (int) ((a >> 8 & 255) * (1 - t) + (b >> 8 & 255) * t);
        int l = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return r << 16 | g << 8 | l;
    }
}
