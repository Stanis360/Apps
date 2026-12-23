package io.github.stanis360.stadtimglas.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Sammelt Vierecke einmal und zeichnet sie danach schnell immer wieder.
 * Maße sind Blöcke, der Ursprung ist die Mitte des Stadtbodens. Kacheln kommen aus dem Atlas mit 8 x 8 Bildern.
 */
final class CityMesh {
    /** HALO ist durchscheinender Lichtschein, den es nur nachts gibt. */
    enum Layer { MAIN, DETAIL, WINDOWS, GLOW, HALO }

    /** Eine Kachel ist so breit wie ein halber Block. */
    static final float TILE = 0.5f;
    static final int WHITE = 0xFFFFFFFF;
    private static final int FLOATS = 20;
    /** Was kleiner als rund zwei Bildpunkte wäre, wird gar nicht erst gezeichnet. */
    private static final float SMALLEST = 0.0024f * 0.0024f;

    private static final class Part {
        float[] data = new float[FLOATS * 64];
        /** Jede Ecke hat ihre eigene Farbe, darin stecken auch die Schatten. */
        int[] colors = new int[64 * 4];
        int size;
    }

    record Spot(float x, float y, float z, int kind) {}

    private final Part[] parts = new Part[Layer.values().length];
    /** Schornsteine, Windräder und Funkenspitzen. Ihre Bewegung zeichnet der Renderer. */
    final List<Spot> chimneys = new ArrayList<>();
    final List<Spot> mills = new ArrayList<>();
    final List<Spot> sparks = new ArrayList<>();

    /** Alles, was Schatten wirft: x0, z0, x1, z1, y0, y1. */
    private final List<float[]> solids = new ArrayList<>();

    private Layer layer = Layer.MAIN;
    private float ox;
    private float oy;
    private float oz;
    private int turn;

    CityMesh() {
        Arrays.setAll(parts, i -> new Part());
    }

    CityMesh on(Layer newLayer) {
        layer = newLayer;
        return this;
    }

    /** Alles Weitere wird um diesen Punkt gebaut und in Vierteldrehungen gedreht. */
    void origin(double x, double y, double z, int quarterTurns) {
        ox = (float) x;
        oy = (float) y;
        oz = (float) z;
        turn = quarterTurns & 3;
    }

    int turn() {
        return turn;
    }

    Spot spot(double x, double y, double z, int kind) {
        float[] p = place(x, y, z);
        return new Spot(p[0], p[1], p[2], kind);
    }

    private float[] place(double x, double y, double z) {
        double rx = turn == 0 ? x : turn == 1 ? -z : turn == 2 ? -x : z;
        double rz = turn == 0 ? z : turn == 1 ? x : turn == 2 ? -z : -x;
        return new float[] {(float) rx + ox, (float) y + oy, (float) rz + oz};
    }

    /** Ecken gegen den Uhrzeigersinn von außen gesehen: unten links, unten rechts, oben rechts, oben links. */
    void quad(int tile, int color, float u0, float v0, float u1, float v1, double... c) {
        Part part = parts[layer.ordinal()];
        if (part.size * 4 == part.colors.length) {
            part.data = Arrays.copyOf(part.data, part.data.length * 2);
            part.colors = Arrays.copyOf(part.colors, part.colors.length * 2);
        }
        float[] a = place(c[0], c[1], c[2]);
        float[] b = place(c[3], c[4], c[5]);
        float[] d = place(c[6], c[7], c[8]);
        float[] e = place(c[9], c[10], c[11]);
        Vector3f normal = new Vector3f(b[0] - a[0], b[1] - a[1], b[2] - a[2])
                .cross(e[0] - a[0], e[1] - a[1], e[2] - a[2]);
        if (normal.lengthSquared() < 1e-12f) {
            normal.set(d[0] - b[0], d[1] - b[1], d[2] - b[2]).cross(a[0] - b[0], a[1] - b[1], a[2] - b[2]);
        }
        normal.normalize();
        int i = part.size * FLOATS;
        float[] out = part.data;
        System.arraycopy(a, 0, out, i, 3);
        System.arraycopy(b, 0, out, i + 3, 3);
        System.arraycopy(d, 0, out, i + 6, 3);
        System.arraycopy(e, 0, out, i + 9, 3);
        out[i + 12] = normal.x;
        out[i + 13] = normal.y;
        out[i + 14] = normal.z;
        // Ein Hauch Abstand zum Kachelrand, sonst blitzt die Nachbarkachel durch.
        float tu = tile % 8 / 8f;
        float tv = tile / 8 / 8f;
        out[i + 15] = tu + (0.01f + 0.98f * u0) / 8;
        out[i + 16] = tv + (0.01f + 0.98f * v0) / 8;
        out[i + 17] = tu + (0.01f + 0.98f * u1) / 8;
        out[i + 18] = tv + (0.01f + 0.98f * v1) / 8;
        out[i + 19] = Math.max(squared(a, b), squared(b, d));
        boolean lawn = tile == Architect.GRASS || tile == Architect.FLOWERS;
        for (int v = 0; v < 4; v++) {
            float[] corner = v == 0 ? a : v == 1 ? b : v == 2 ? d : e;
            part.colors[part.size * 4 + v] = lawn ? lawn(corner[0], corner[2]) : color;
        }
        part.size++;
    }

    private static float squared(float[] a, float[] b) {
        float x = a[0] - b[0];
        float y = a[1] - b[1];
        float z = a[2] - b[2];
        return x * x + y * y + z * z;
    }

    /** Senkrechte Wand von a nach b, außen ist rechts der Laufrichtung. Große Wände werden gekachelt. */
    void wall(int tile, int color, double x0, double z0, double x1, double z1, double y0, double y1, double tileWidth, double tileHeight) {
        double length = Math.hypot(x1 - x0, z1 - z0);
        int columns = Math.max(1, (int) Math.round(length / tileWidth));
        boolean fits = length >= tileWidth * 0.75;
        for (double y = y0; y < y1 - 1e-4; y += tileHeight) {
            double top = Math.min(y1, y + tileHeight);
            float v0 = 1 - (float) ((top - y) / tileHeight);
            for (int i = 0; i < columns; i++) {
                double a = i / (double) columns;
                double b = (i + 1) / (double) columns;
                quad(tile, color, 0, v0, fits ? 1 : (float) (length / tileWidth), 1,
                        x0 + (x1 - x0) * a, y, z0 + (z1 - z0) * a, x0 + (x1 - x0) * b, y, z0 + (z1 - z0) * b,
                        x0 + (x1 - x0) * b, top, z0 + (z1 - z0) * b, x0 + (x1 - x0) * a, top, z0 + (z1 - z0) * a);
            }
        }
    }

    void walls(int tile, int color, double x0, double y0, double z0, double x1, double y1, double z1, double tileWidth, double tileHeight) {
        solid(x0, y0, z0, x1, y1, z1);
        wall(tile, color, x0, z1, x1, z1, y0, y1, tileWidth, tileHeight);
        wall(tile, color, x1, z1, x1, z0, y0, y1, tileWidth, tileHeight);
        wall(tile, color, x1, z0, x0, z0, y0, y1, tileWidth, tileHeight);
        wall(tile, color, x0, z0, x0, z1, y0, y1, tileWidth, tileHeight);
    }

    void solid(double x0, double y0, double z0, double x1, double y1, double z1) {
        if (layer == Layer.MAIN && y1 - y0 > 0.06) {
            float[] a = place(x0, y0, z0);
            float[] b = place(x1, y1, z1);
            solids.add(new float[] {Math.min(a[0], b[0]), Math.min(a[2], b[2]), Math.max(a[0], b[0]), Math.max(a[2], b[2]), a[1], b[1]});
        }
    }

    /** Boden aus mehreren Feldern, damit die Schatten der Häuser weich auslaufen. */
    void floor(int tile, int color, double half, double y) {
        int n = 4;
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                double x = -half + half * 2 * i / n;
                double z = -half + half * 2 * j / n;
                double step = half * 2 / n;
                quad(tile, color, i / (float) n, j / (float) n, (i + 1) / (float) n, (j + 1) / (float) n,
                        x, y, z + step, x + step, y, z + step, x + step, y, z, x, y, z);
            }
        }
    }

    /** Lichtfleck auf dem Boden. */
    void halo(double x, double y, double z, double size, int color) {
        Layer before = layer;
        on(Layer.HALO).quad(Architect.HALO, color, 0, 0, 1, 1, x - size, y, z + size, x + size, y, z + size, x + size, y, z - size, x - size, y, z - size);
        on(before);
    }

    // ---------------------------------------------------------------- Licht und Schatten

    /** Rasen ist nirgends ganz gleich grün. */
    private static int lawn(float x, float z) {
        double wave = Math.sin(x * 2.1 + Math.sin(z * 1.3) * 1.7) * Math.cos(z * 1.9 + Math.sin(x * 1.7) * 1.3);
        double fine = Math.sin(x * 7.3 + z * 3.1) * Math.sin(z * 6.1 - x * 2.3);
        double light = 0.93 + wave * 0.05 + fine * 0.03;
        return tint((float) (light + wave * 0.05), (float) light, (float) (light - 0.06));
    }

    private static int tint(float r, float g, float b) {
        return 0xFF000000 | channel(r) << 16 | channel(g) << 8 | channel(b);
    }

    private static int channel(float value) {
        return Math.clamp((int) (value * 255), 0, 255);
    }

    private static int shade(int color, float f) {
        return color & 0xFF000000 | (int) ((color >> 16 & 255) * f) << 16 | (int) ((color >> 8 & 255) * f) << 8 | (int) ((color & 255) * f);
    }

    /**
     * Rechnet einmal weiche Schatten in die Farben: am Fuß der Häuser, auf dem Boden daneben und in engen Straßen.
     * Muss als Letztes laufen, wenn alles gebaut ist.
     */
    void bake() {
        int n = 32;
        double cell = 0.45;
        List<List<float[]>> grid = new ArrayList<>();
        float[] heights = new float[n * n];
        for (int i = 0; i < n * n; i++) {
            grid.add(new ArrayList<>());
        }
        for (float[] s : solids) {
            for (int gx = bucket(s[0] - REACH, cell, n); gx <= bucket(s[2] + REACH, cell, n); gx++) {
                for (int gz = bucket(s[1] - REACH, cell, n); gz <= bucket(s[3] + REACH, cell, n); gz++) {
                    grid.get(gx * n + gz).add(s);
                    heights[gx * n + gz] = Math.max(heights[gx * n + gz], s[5]);
                }
            }
        }
        for (Layer which : new Layer[] {Layer.MAIN, Layer.DETAIL}) {
            Part part = parts[which.ordinal()];
            for (int q = 0; q < part.size; q++) {
                int at = q * FLOATS;
                float ny = part.data[at + 13];
                for (int v = 0; v < 4; v++) {
                    float x = part.data[at + v * 3];
                    float y = part.data[at + v * 3 + 1];
                    float z = part.data[at + v * 3 + 2];
                    int gx = bucket(x, cell, n);
                    int gz = bucket(z, cell, n);
                    float f;
                    if (y < -0.04f) {
                        f = Math.abs(ny) > 0.5f ? 1 : 1 + 0.3f * y;
                    } else if (ny > 0.5f) {
                        f = 1 - 0.45f * covered(grid.get(gx * n + gz), x, y, z);
                    } else if (ny < -0.5f) {
                        f = 0.8f;
                    } else {
                        float around = 0;
                        for (int i = -1; i <= 1; i++) {
                            for (int j = -1; j <= 1; j++) {
                                around += heights[Math.clamp(gx + i, 0, n - 1) * n + Math.clamp(gz + j, 0, n - 1)] / 9;
                            }
                        }
                        float up = Math.clamp(y / (0.1f + 0.5f * around), 0, 1);
                        f = 0.7f + 0.3f * up * (2 - up);
                    }
                    part.colors[q * 4 + v] = shade(part.colors[q * 4 + v], f);
                }
            }
        }
        solids.clear();
    }

    private static final float REACH = 0.16f;

    private static int bucket(double at, double cell, int n) {
        return Math.clamp((int) Math.floor(at / cell) + n / 2, 0, n - 1);
    }

    private static float covered(List<float[]> near, float x, float y, float z) {
        float most = 0;
        for (float[] s : near) {
            float over = s[5] - y;
            if (over < 0.03f || s[4] > y + 0.1f) {
                continue;
            }
            float dx = Math.max(0, Math.max(s[0] - x, x - s[2]));
            float dz = Math.max(0, Math.max(s[1] - z, z - s[3]));
            float d = (float) Math.sqrt(dx * dx + dz * dz);
            most = Math.max(most, (1 - d / REACH) * Math.min(1, over / 0.15f));
        }
        return most;
    }

    void top(int tile, int color, double x0, double z0, double x1, double z1, double y) {
        float u = (float) Math.min(1, (x1 - x0) / TILE);
        float v = (float) Math.min(1, (z1 - z0) / TILE);
        quad(tile, color, 0, 0, u, v, x0, y, z1, x1, y, z1, x1, y, z0, x0, y, z0);
    }

    void box(int side, int top, int color, double x0, double y0, double z0, double x1, double y1, double z1) {
        walls(side, color, x0, y0, z0, x1, y1, z1, TILE, TILE);
        top(top, color, x0, z0, x1, z1, y1);
    }

    /** Kasten rund um einen Punkt, y ist die Unterkante. */
    void block(int tile, int color, double x, double y, double z, double width, double height, double depth) {
        box(tile, tile, color, x - width / 2, y, z - depth / 2, x + width / 2, y + height, z + depth / 2);
    }

    /** Satteldach mit First entlang der x-Achse. Der Giebel bekommt die Wandfarbe. */
    void gable(int roof, int gable, int color, int paint, double x0, double z0, double x1, double z1, double y, double height, double eave) {
        double m = (z0 + z1) / 2;
        double drop = height * eave / ((z1 - z0) / 2);
        quad(roof, color, 0, 0, 1, 1, x0 - eave, y - drop, z1 + eave, x1 + eave, y - drop, z1 + eave, x1 + eave, y + height, m, x0 - eave, y + height, m);
        quad(roof, color, 0, 0, 1, 1, x1 + eave, y - drop, z0 - eave, x0 - eave, y - drop, z0 - eave, x0 - eave, y + height, m, x1 + eave, y + height, m);
        // Unterseite, sonst schaut man von unten durch den Überstand.
        quad(roof, 0xFF999999, 0, 0, 1, 1, x1 + eave, y - drop, z1 + eave, x0 - eave, y - drop, z1 + eave, x0 - eave, y + height - 0.004, m, x1 + eave, y + height - 0.004, m);
        quad(roof, 0xFF999999, 0, 0, 1, 1, x0 - eave, y - drop, z0 - eave, x1 + eave, y - drop, z0 - eave, x1 + eave, y + height - 0.004, m, x0 - eave, y + height - 0.004, m);
        quad(gable, paint, 0.3f, 0, 0.45f, 0.1f, x1, y, z1, x1, y, z0, x1, y + height, m, x1, y + height, m);
        quad(gable, paint, 0.3f, 0, 0.45f, 0.1f, x0, y, z0, x0, y, z1, x0, y + height, m, x0, y + height, m);
    }

    /** Pyramide, etwa als Turmspitze. */
    void spire(int tile, int color, double x, double z, double half, double y, double height) {
        double[][] corners = {{-half, half}, {half, half}, {half, -half}, {-half, -half}};
        for (int i = 0; i < 4; i++) {
            double[] a = corners[i];
            double[] b = corners[(i + 1) & 3];
            quad(tile, color, 0, 0, 1, 1, x + a[0], y, z + a[1], x + b[0], y, z + b[1], x, y + height, z, x, y + height, z);
        }
    }

    /** Hauswände mit passendem Nachtlicht davor. */
    void facade(int tile, int color, boolean lit, double x0, double y0, double z0, double x1, double y1, double z1, double width, double storeys) {
        Layer before = layer;
        walls(tile, color, x0, y0, z0, x1, y1, z1, width, storeys);
        if (lit) {
            double e = 0.003;
            on(Layer.WINDOWS).walls(tile + 8, WHITE, x0 - e, y0, z0 - e, x1 + e, y1, z1 + e, width, storeys);
        }
        on(before);
    }

    int size() {
        return Arrays.stream(parts).mapToInt(part -> part.size).sum();
    }

    /** Zeichnet nur, was zur Kamera zeigt. Die Kameraposition ist relativ zum Ursprung der Stadt. */
    void draw(PoseStack.Pose pose, VertexConsumer out, Layer which, int light, float camX, float camY, float camZ, float scaleY, float alpha) {
        Part part = parts[which.ordinal()];
        float[] d = part.data;
        Matrix4f m = pose.pose();
        Vector3f normal = new Vector3f();
        for (int q = 0, i = 0; q < part.size; q++, i += FLOATS) {
            float nx = d[i + 12];
            float ny = d[i + 13];
            float nz = d[i + 14];
            float toX = camX - d[i];
            float toY = camY - d[i + 1] * scaleY;
            float toZ = camZ - d[i + 2];
            if (nx * toX + ny * toY + nz * toZ <= 0 || d[i + 19] < SMALLEST * (toX * toX + toY * toY + toZ * toZ)) {
                continue;
            }
            pose.transformNormal(nx, ny, nz, normal);
            for (int v = 0; v < 4; v++) {
                int color = part.colors[q * 4 + v];
                if (alpha < 1) {
                    color = color & 0xFFFFFF | (int) ((color >>> 24) * alpha) << 24;
                }
                float x = d[i + v * 3];
                float y = d[i + v * 3 + 1] * scaleY;
                float z = d[i + v * 3 + 2];
                out.addVertex(m.m00() * x + m.m10() * y + m.m20() * z + m.m30(), m.m01() * x + m.m11() * y + m.m21() * z + m.m31(),
                        m.m02() * x + m.m12() * y + m.m22() * z + m.m32(), color, d[i + (v == 0 || v == 3 ? 15 : 17)], d[i + (v < 2 ? 18 : 16)],
                        OverlayTexture.NO_OVERLAY, light, normal.x, normal.y, normal.z);
            }
        }
    }
}
