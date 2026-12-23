package io.github.stanis360.stadtimglas.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.OverlayTexture;

/** Die Glaskuppel: in der Mitte fast unsichtbar, zum Rand hin heller, mit einem Fensterspiegel wie auf einer Murmel. */
final class GlassDome {
    private static final int TINT = 0xDDF1FA;
    // Mitte der weißen Kachel im Atlas
    private static final float U = (Architect.PLAIN % 8 + 0.5f) / 8;
    private static final float V = (Architect.PLAIN / 8 + 0.5f) / 8;

    private GlassDome() {}

    static void draw(PoseStack.Pose pose, VertexConsumer out, float radius, float camX, float camY, float camZ, int light, float night) {
        int around = 64;
        int up = around / 4;
        float r = radius - 0.02f;
        for (int i = 0; i < up; i++) {
            for (int j = 0; j < around; j++) {
                corner(pose, out, r, i, j, up, around, camX, camY, camZ, light);
                corner(pose, out, r, i + 1, j, up, around, camX, camY, camZ, light);
                corner(pose, out, r, i + 1, j + 1, up, around, camX, camY, camZ, light);
                corner(pose, out, r, i, j + 1, up, around, camX, camY, camZ, light);
            }
        }
        double yaw = Math.atan2(camZ, camX) - 0.62;
        reflection(pose, out, r * 1.006f, yaw, 0.72, 0.2, 0.26, (int) (0x78 * (1 - 0.6f * night)), light);
        reflection(pose, out, r * 1.006f, yaw - 0.42, 0.62, 0.045, 0.17, (int) (0x58 * (1 - 0.6f * night)), light);
    }

    private static void corner(PoseStack.Pose pose, VertexConsumer out, float r, int ring, int step, int up, int around,
                               float camX, float camY, float camZ, int light) {
        double pitch = Math.PI / 2 * ring / up;
        double yaw = Math.PI * 2 * step / around;
        float nx = (float) (Math.cos(pitch) * Math.cos(yaw));
        float ny = (float) Math.sin(pitch);
        float nz = (float) (Math.cos(pitch) * Math.sin(yaw));
        float vx = camX - nx * r;
        float vy = camY - ny * r;
        float vz = camZ - nz * r;
        float facing = Math.abs(nx * vx + ny * vy + nz * vz) / Math.max(1e-4f, (float) Math.sqrt(vx * vx + vy * vy + vz * vz));
        float edge = 1 - facing;
        int alpha = (int) (255 * (0.045f + 0.5f * edge * edge * edge));
        vertex(pose, out, nx * r, ny * r, nz * r, alpha, TINT, light);
    }

    /** Abgerundetes Rechteck auf der Kugel. */
    private static void reflection(PoseStack.Pose pose, VertexConsumer out, float r, double yaw, double pitch, double width, double height, int alpha, int light) {
        int rows = 24;
        for (int i = 0; i < rows; i++) {
            double t0 = -1 + 2.0 * i / rows;
            double t1 = -1 + 2.0 * (i + 1) / rows;
            double w0 = width * Math.pow(1 - Math.pow(Math.abs(t0), 3), 0.5);
            double w1 = width * Math.pow(1 - Math.pow(Math.abs(t1), 3), 0.5);
            // In schmalen Streifen, denn ein breites flaches Viereck würde in die gewölbte Kuppel schneiden.
            int strips = 8;
            for (int j = 0; j < strips; j++) {
                double s0 = -1 + 2.0 * j / strips;
                double s1 = -1 + 2.0 * (j + 1) / strips;
                // Nach unten läuft die Spiegelung weich aus.
                int a0 = (int) (alpha * (t0 + 1) / 2);
                int a1 = (int) (alpha * (t1 + 1) / 2);
                point(pose, out, r, yaw + w0 * s0, pitch + t0 * height, a0, light);
                point(pose, out, r, yaw + w1 * s0, pitch + t1 * height, a1, light);
                point(pose, out, r, yaw + w1 * s1, pitch + t1 * height, a1, light);
                point(pose, out, r, yaw + w0 * s1, pitch + t0 * height, a0, light);
            }
        }
    }

    private static void point(PoseStack.Pose pose, VertexConsumer out, float r, double yaw, double pitch, int alpha, int light) {
        vertex(pose, out, (float) (Math.cos(pitch) * Math.cos(yaw)) * r, (float) Math.sin(pitch) * r,
                (float) (Math.cos(pitch) * Math.sin(yaw)) * r, alpha, 0xFFFFFF, light);
    }

    private static void vertex(PoseStack.Pose pose, VertexConsumer out, float x, float y, float z, int alpha, int rgb, int light) {
        out.addVertex(pose, x, y, z).setColor(alpha << 24 | rgb).setUv(U, V).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light)
                .setNormal(pose, 0, 1, 0);
    }
}
