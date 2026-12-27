package io.github.stanis360.klangkraftwerk.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.phys.Vec3;

/** Feste Körper für Kristalle, Ringe und Klangsphären. */
final class Solid {
    private static final int FACETS = 6;

    private Solid() {}

    private static void quad(PoseStack.Pose pose, VertexConsumer out, Vec3[] corners, float[] uv, int argb, int light) {
        quad(pose, out, corners, uv, argb, light, normal(corners));
    }

    private static void quad(PoseStack.Pose pose, VertexConsumer out, Vec3[] corners, float[] uv, int argb, int light, Vec3 normal) {
        for (int i = 0; i < 4; i++) {
            out.addVertex(pose, (float) corners[i].x, (float) corners[i].y, (float) corners[i].z).setColor(argb)
                    .setUv(uv[i * 2], uv[i * 2 + 1]).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light)
                    .setNormal(pose, (float) normal.x, (float) normal.y, (float) normal.z);
        }
    }

    /** Der Anteil nach oben nimmt senkrechten Flächen den harten Schatten, Kristalle sollen von innen leuchten. */
    private static Vec3 normal(Vec3[] corners) {
        Vec3 along = corners[1].subtract(corners[0]);
        // Bei Dreiecken fallen zwei Ecken zusammen, dann zählt die andere Diagonale.
        Vec3 flat = along.cross(corners[3].subtract(corners[0]));
        if (flat.lengthSqr() < 1e-9) {
            flat = along.cross(corners[2].subtract(corners[0]));
        }
        return flat.normalize().add(0, 0.8, 0).normalize();
    }

    private static Vec3 rim(double angle, double radius, double y) {
        return new Vec3(Math.cos(angle) * radius, y, Math.sin(angle) * radius);
    }

    /** Sechseckiger Kristall, der auf y = 0 steht und oben spitz zuläuft. */
    static void crystal(PoseStack.Pose pose, VertexConsumer out, double radius, double height, int argb, int light) {
        double shoulder = height * 0.72;
        for (int i = 0; i < FACETS; i++) {
            double a = Math.PI * 2 * i / FACETS;
            double b = Math.PI * 2 * (i + 1) / FACETS;
            float u = (i % 2) * 0.5f;
            Vec3 tip = new Vec3(0, height, 0);
            quad(pose, out, new Vec3[]{rim(a, radius * 0.8, 0), rim(a, radius, shoulder), rim(b, radius, shoulder), rim(b, radius * 0.8, 0)},
                    new float[]{u, 1, u, 0.3f, u + 0.5f, 0.3f, u + 0.5f, 1}, argb, light);
            quad(pose, out, new Vec3[]{rim(a, radius, shoulder), tip, tip, rim(b, radius, shoulder)},
                    new float[]{u, 0.3f, u + 0.25f, 0, u + 0.25f, 0, u + 0.5f, 0.3f}, argb, light);
        }
    }

    /** Doppelspitze um den Nullpunkt. */
    static void core(PoseStack.Pose pose, VertexConsumer out, double radius, double half, int argb, int light) {
        for (int i = 0; i < FACETS; i++) {
            double a = Math.PI * 2 * i / FACETS;
            double b = Math.PI * 2 * (i + 1) / FACETS;
            float u = (i % 2) * 0.5f;
            Vec3 top = new Vec3(0, half, 0);
            Vec3 bottom = new Vec3(0, -half, 0);
            quad(pose, out, new Vec3[]{rim(a, radius, 0), top, top, rim(b, radius, 0)},
                    new float[]{u, 1, u + 0.25f, 0, u + 0.25f, 0, u + 0.5f, 1}, argb, light);
            quad(pose, out, new Vec3[]{rim(b, radius, 0), bottom, bottom, rim(a, radius, 0)},
                    new float[]{u, 1, u + 0.25f, 0, u + 0.25f, 0, u + 0.5f, 1}, argb, light);
        }
    }

    /** Reif mit viereckigem Querschnitt, liegt flach um die y-Achse. */
    static void hoop(PoseStack.Pose pose, VertexConsumer out, double radius, double thickness, int argb, int light) {
        int parts = 20 + (int) (radius * 12);
        double in = radius - thickness;
        for (int i = 0; i < parts; i++) {
            double a = Math.PI * 2 * i / parts;
            double b = Math.PI * 2 * (i + 1) / parts;
            float u = (i % 4) * 0.25f;
            float[] uv = {u, 0, u + 0.25f, 0, u + 0.25f, 0.25f, u, 0.25f};
            quad(pose, out, new Vec3[]{rim(b, in, thickness), rim(b, radius, thickness), rim(a, radius, thickness), rim(a, in, thickness)}, uv, argb, light);
            quad(pose, out, new Vec3[]{rim(a, in, -thickness), rim(a, radius, -thickness), rim(b, radius, -thickness), rim(b, in, -thickness)}, uv, argb, light);
            quad(pose, out, new Vec3[]{rim(a, radius, -thickness), rim(a, radius, thickness), rim(b, radius, thickness), rim(b, radius, -thickness)}, uv, argb, light);
            quad(pose, out, new Vec3[]{rim(b, in, -thickness), rim(b, in, thickness), rim(a, in, thickness), rim(a, in, -thickness)}, uv, argb, light);
        }
    }

    /** Leuchtet rundum gleich hell, denn man sieht sie meist von unten. */
    static void sphere(PoseStack.Pose pose, VertexConsumer out, Vec3 center, double radius, int argb, int light) {
        int rows = 7;
        int columns = 10;
        for (int row = 0; row < rows; row++) {
            double top = Math.PI * row / rows;
            double bottom = Math.PI * (row + 1) / rows;
            for (int column = 0; column < columns; column++) {
                double a = Math.PI * 2 * column / columns;
                double b = Math.PI * 2 * (column + 1) / columns;
                float u0 = column / (float) columns;
                float u1 = (column + 1) / (float) columns;
                float v0 = row / (float) rows;
                float v1 = (row + 1) / (float) rows;
                quad(pose, out, new Vec3[]{onSphere(center, radius, bottom, a), onSphere(center, radius, top, a),
                        onSphere(center, radius, top, b), onSphere(center, radius, bottom, b)},
                        new float[]{u0, v1, u0, v0, u1, v0, u1, v1}, argb, light, new Vec3(0, 1, 0));
            }
        }
    }

    private static Vec3 onSphere(Vec3 center, double radius, double down, double around) {
        return center.add(rim(around, Math.sin(down) * radius, Math.cos(down) * radius));
    }
}
