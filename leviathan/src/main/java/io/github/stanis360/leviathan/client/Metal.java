package io.github.stanis360.leviathan.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.stanis360.leviathan.Leviathan;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.phys.Vec3;

/** Kästen, Ketten und Balken für bewegliche Teile der Maschinen. */
final class Metal {
    static final RenderType TYPE = RenderType.entityCutout(Leviathan.id("textures/entity/metal.png"));
    /** Kacheln im Bild, 8 nebeneinander. */
    static final int LINK = 0;
    static final int BRASS = 1;
    static final int COIL = 2;
    static final int TIP = 3;
    static final int WOOD = 4;
    static final int STEEL = 5;
    static final int GLOW = 6;
    static final int LEATHER = 7;
    private static final int TILES = 8;
    private static final float LINK_SPACING = 0.44f;

    private Metal() {}

    /** Kette zwischen zwei Punkten, mit etwas Durchhang. */
    static void chain(PoseStack pose, VertexConsumer out, Vec3 from, Vec3 to, double sag, int light) {
        double length = from.distanceTo(to);
        int links = Math.max(1, (int) (length / LINK_SPACING));
        Vec3 last = from;
        for (int i = 1; i <= links; i++) {
            double k = i / (double) links;
            Vec3 next = from.lerp(to, k).add(0, -sag * 4 * k * (1 - k), 0);
            Vec3 mid = last.lerp(next, 0.5);
            Vec3 dir = next.subtract(last);
            pose.pushPose();
            pose.translate(mid.x, mid.y, mid.z);
            aim(pose, dir);
            pose.mulPose(Axis.ZP.rotationDegrees(i % 2 * 90 + 45));
            float half = (float) dir.length() / 2 + 0.075f;
            PoseStack.Pose p = pose.last();
            box(p, out, LINK, 0.035f, 0.035f, half, -0.1f, 0, 0, light);
            box(p, out, LINK, 0.035f, 0.035f, half, 0.1f, 0, 0, light);
            box(p, out, LINK, 0.1f, 0.035f, 0.035f, 0, 0, half - 0.035f, light);
            box(p, out, LINK, 0.1f, 0.035f, 0.035f, 0, 0, -half + 0.035f, light);
            pose.popPose();
            last = next;
        }
    }

    static void beam(PoseStack pose, VertexConsumer out, int tile, Vec3 from, Vec3 to, float half, int light) {
        // In Stücken, damit das Muster nicht gestreckt wird.
        double length = from.distanceTo(to);
        int pieces = Math.max(1, (int) Math.ceil(length));
        for (int i = 0; i < pieces; i++) {
            Vec3 a = from.lerp(to, i / (double) pieces);
            Vec3 b = from.lerp(to, (i + 1) / (double) pieces);
            pose.pushPose();
            pose.translate((a.x + b.x) / 2, (a.y + b.y) / 2, (a.z + b.z) / 2);
            aim(pose, b.subtract(a));
            box(pose.last(), out, tile, half, half, (float) (length / pieces / 2), 0, 0, 0, light);
            pose.popPose();
        }
    }

    /** Harpune mit der Spitze am Ursprung, zeigt nach vorn (z). */
    static void harpoon(PoseStack pose, VertexConsumer out, int light) {
        box(pose.last(), out, WOOD, 0.05f, 0.05f, 0.7f, 0, 0, -0.8f, light);
        box(pose.last(), out, TIP, 0.09f, 0.09f, 0.14f, 0, 0, -0.2f, light);
        box(pose.last(), out, TIP, 0.045f, 0.045f, 0.12f, 0, 0, 0, light);
        box(pose.last(), out, BRASS, 0.09f, 0.09f, 0.06f, 0, 0, -1.45f, light);
        for (int i = 0; i < 4; i++) {
            pose.pushPose();
            pose.mulPose(Axis.ZP.rotationDegrees(i * 90));
            pose.translate(0, 0.14, -0.32);
            pose.mulPose(Axis.XP.rotationDegrees(35));
            box(pose.last(), out, TIP, 0.035f, 0.035f, 0.16f, 0, 0, 0, light);
            pose.popPose();
        }
    }

    /** Achteckige Walze entlang der x-Achse. */
    static void drum(PoseStack pose, VertexConsumer out, float half, float radius, float angle, int light) {
        pose.pushPose();
        pose.mulPose(Axis.XP.rotationDegrees(angle % 360));
        float side = radius * 0.72f;
        for (int i = 0; i < 2; i++) {
            box(pose.last(), out, COIL, half, side, side, 0, 0, 0, light);
            box(pose.last(), out, BRASS, 0.05f, side * 1.35f, side * 1.35f, -half - 0.03f, 0, 0, light);
            box(pose.last(), out, BRASS, 0.05f, side * 1.35f, side * 1.35f, half + 0.03f, 0, 0, light);
            pose.mulPose(Axis.XP.rotationDegrees(45));
        }
        pose.popPose();
    }

    /** Ring, an dem mehrere Gurte zusammenlaufen. */
    static void knot(PoseStack pose, VertexConsumer out, Vec3 at, int light) {
        box(pose.last(), out, BRASS, 0.13f, 0.13f, 0.13f, (float) at.x, (float) at.y, (float) at.z, light);
    }

    /** Dreht z in Richtung des Vektors. */
    static void aim(PoseStack pose, Vec3 dir) {
        pose.mulPose(Axis.YP.rotation((float) Math.atan2(dir.x, dir.z)));
        pose.mulPose(Axis.XP.rotation((float) -Math.atan2(dir.y, Math.hypot(dir.x, dir.z))));
    }

    static void box(PoseStack.Pose pose, VertexConsumer out, int tile, float hx, float hy, float hz, float x, float y, float z, int light) {
        float x0 = x - hx;
        float x1 = x + hx;
        float y0 = y - hy;
        float y1 = y + hy;
        float z0 = z - hz;
        float z1 = z + hz;
        face(pose, out, tile, light, hx, hy, 0, 0, 1, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1);
        face(pose, out, tile, light, hx, hy, 0, 0, -1, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0);
        face(pose, out, tile, light, hz, hy, 1, 0, 0, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1);
        face(pose, out, tile, light, hz, hy, -1, 0, 0, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0);
        face(pose, out, tile, light, hx, hz, 0, 1, 0, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0);
        face(pose, out, tile, light, hx, hz, 0, -1, 0, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1);
    }

    private static void face(PoseStack.Pose pose, VertexConsumer out, int tile, int light, float halfU, float halfV, float nx, float ny, float nz, float... c) {
        // Ein Pixel im Bild ist so groß wie ein Pixel auf einem Block, höchstens eine ganze Kachel.
        float u0 = tile / (float) TILES + 0.001f;
        float du = Math.min(1, halfU * 2) / TILES - 0.002f;
        float dv = Math.min(1, halfV * 2) - 0.02f;
        for (int i = 0; i < 4; i++) {
            out.addVertex(pose, c[i * 3], c[i * 3 + 1], c[i * 3 + 2]).setColor(-1).setUv(u0 + (i == 1 || i == 2 ? du : 0), 0.01f + (i < 2 ? dv : 0))
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
        }
    }
}
