package io.github.stanis360.himmelsherz.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Der Kern des Sterns und seine Schale, beide aus Dreiecken wie ein geschliffener Edelstein. */
final class Crystal {
    /** Zwanzig gleiche Dreiecke, zugleich die Scherben der Schale. */
    static final List<Vector3f[]> SHARDS = icosahedron();
    private static final List<Vector3f[]> CORE = split(split(SHARDS));

    private Crystal() {}

    private static List<Vector3f[]> icosahedron() {
        float g = (float) ((1 + Math.sqrt(5)) / 2);
        float[][] c = {{-1, g, 0}, {1, g, 0}, {-1, -g, 0}, {1, -g, 0}, {0, -1, g}, {0, 1, g}, {0, -1, -g}, {0, 1, -g}, {g, 0, -1}, {g, 0, 1}, {-g, 0, -1}, {-g, 0, 1}};
        int[][] f = {{0, 11, 5}, {0, 5, 1}, {0, 1, 7}, {0, 7, 10}, {0, 10, 11}, {1, 5, 9}, {5, 11, 4}, {11, 10, 2}, {10, 7, 6}, {7, 1, 8},
                {3, 9, 4}, {3, 4, 2}, {3, 2, 6}, {3, 6, 8}, {3, 8, 9}, {4, 9, 5}, {2, 4, 11}, {6, 2, 10}, {8, 6, 7}, {9, 8, 1}};
        List<Vector3f[]> faces = new ArrayList<>();
        for (int[] face : f) {
            Vector3f[] corners = new Vector3f[3];
            for (int i = 0; i < 3; i++) {
                corners[i] = new Vector3f(c[face[i]]).normalize();
            }
            faces.add(corners);
        }
        return faces;
    }

    private static List<Vector3f[]> split(List<Vector3f[]> faces) {
        List<Vector3f[]> finer = new ArrayList<>();
        for (Vector3f[] f : faces) {
            Vector3f ab = new Vector3f(f[0]).add(f[1]).normalize();
            Vector3f bc = new Vector3f(f[1]).add(f[2]).normalize();
            Vector3f ca = new Vector3f(f[2]).add(f[0]).normalize();
            finer.add(new Vector3f[] {f[0], ab, ca});
            finer.add(new Vector3f[] {ab, f[1], bc});
            finer.add(new Vector3f[] {ca, bc, f[2]});
            finer.add(new Vector3f[] {ab, bc, ca});
        }
        return finer;
    }

    /** Fester, funkelnder Kern. {@code heat} von 0 (glimmt nur) bis 1 (weißglühend). */
    static void core(PoseStack pose, MultiBufferSource buffers, float size, float heat, double time) {
        VertexConsumer out = buffers.getBuffer(GlowTypes.CORE);
        Matrix4f matrix = pose.last().pose();
        int cold = mix(0x3A4C9A, 0xFFB24A, heat);
        int hot = mix(0x9FC4FF, 0xFFFFFF, heat);
        for (int i = 0; i < CORE.size(); i++) {
            // Jede Facette funkelt in ihrem eigenen Takt.
            float shine = 0.5f + 0.5f * Mth.sin((float) (time * 0.06 + i * 2.399));
            int color = 0xFF000000 | mix(cold, hot, 0.25f + 0.75f * shine);
            Vector3f[] f = CORE.get(i);
            triangle(out, matrix, f[0].mul(size, new Vector3f()), f[1].mul(size, new Vector3f()), f[2].mul(size, new Vector3f()), color, color, color);
        }
    }

    /**
     * Die gläserne Schale. {@code share} ist der fertige Anteil, {@code gap} schiebt die Scherben nach außen und
     * {@code spin} lässt sie sich dabei einzeln drehen.
     */
    static void shell(PoseStack pose, MultiBufferSource buffers, float radius, float share, float gap, double time, float alpha) {
        float full = share * SHARDS.size();
        for (int i = 0; i < SHARDS.size() && i < full; i++) {
            float grown = Mth.clamp(full - i, 0, 1);
            Vector3f[] f = SHARDS.get(i);
            Vector3f middle = new Vector3f(f[0]).add(f[1]).add(f[2]).div(3);
            float drift = gap <= 0 ? 0 : gap * (1 + 0.25f * Mth.sin((float) (time * 0.03 + i * 1.7)));
            Vector3f center = new Vector3f(middle).mul(radius * (1 + drift));
            Vector3f[] p = new Vector3f[3];
            for (int k = 0; k < 3; k++) {
                Vector3f arm = new Vector3f(f[k]).sub(middle).mul(radius * 0.9f * grown);
                if (gap > 0) {
                    arm.rotateAxis((float) (time * 0.012 + i), middle.x / middle.length(), middle.y / middle.length(), middle.z / middle.length());
                }
                p[k] = arm.add(center);
            }
            float glint = 0.5f + 0.5f * Mth.sin((float) (time * 0.05 + i * 0.9));
            VertexConsumer glass = buffers.getBuffer(GlowTypes.HAZE);
            triangle(glass, pose.last().pose(), p[0], p[1], p[2], Glow.argb(alpha * (0.22f + 0.2f * glint), 0xD8F0FF),
                    Glow.argb(alpha * 0.16f, 0x8FC8FF), Glow.argb(alpha * 0.16f, 0xB7A2FF));
            for (int k = 0; k < 3; k++) {
                int edge = Glow.argb(alpha * (0.55f + 0.4f * glint), 0xE6F6FF);
                Glow.line(pose, buffers, GlowTypes.HAZE, p[k], p[(k + 1) % 3], radius * 0.03f, edge, edge);
            }
        }
    }

    private static void triangle(VertexConsumer out, Matrix4f matrix, Vector3f a, Vector3f b, Vector3f c, int colorA, int colorB, int colorC) {
        out.addVertex(matrix, a.x, a.y, a.z).setColor(colorA);
        out.addVertex(matrix, b.x, b.y, b.z).setColor(colorB);
        out.addVertex(matrix, c.x, c.y, c.z).setColor(colorC);
        out.addVertex(matrix, c.x, c.y, c.z).setColor(colorC);
    }

    static int mix(int a, int b, float t) {
        int result = 0;
        for (int shift = 16; shift >= 0; shift -= 8) {
            result |= Mth.clamp(Math.round(Mth.lerp(Mth.clamp(t, 0, 1), a >> shift & 255, b >> shift & 255)), 0, 255) << shift;
        }
        return result;
    }
}
