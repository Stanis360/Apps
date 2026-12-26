package io.github.stanis360.wolkenweide.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.stanis360.wolkenweide.logic.PastureMath;
import java.util.Random;
import net.minecraft.util.Mth;

/** Die Wolke aus halben Blöcken: oben eine flache Wiese, ringsum ein Wall aus Watte. Die Wiese liegt auf Höhe 0. */
final class CloudMesh {
    private static final float VOXEL = 0.5f;
    private static final CloudMesh[] CACHE = new CloudMesh[PastureMath.MAX_TIER * 4];

    /** Je Fläche: Richtung, dann x, y, z der Ecke und Breite und Tiefe, alles in Blöcken. */
    private float[] faces = new float[6 * 1024];
    private int[] colors = new int[1024];
    private int size;
    final float radius;
    /** Unterkante in der Mitte, dort hängt das Seil. */
    float bottom;

    static CloudMesh of(int tier, int look) {
        int i = (tier - 1) * 4 + (look & 3);
        if (CACHE[i] == null) {
            CACHE[i] = new CloudMesh(PastureMath.radius(tier), i + 7);
        }
        return CACHE[i];
    }

    private CloudMesh(float radius, long seed) {
        this.radius = radius;
        Random random = new Random(seed);
        int puffs = 7 + (int) (radius * 1.6f);
        float[][] balls = new float[puffs + 5][];
        for (int i = 0; i < puffs; i++) {
            float angle = (i + random.nextFloat() * 0.5f) * Mth.TWO_PI / puffs;
            float size = 0.75f + radius * 0.13f + random.nextFloat() * 0.6f;
            float far = radius * (0.86f + random.nextFloat() * 0.1f);
            balls[i] = new float[] {Mth.cos(angle) * far, -0.62f * size + random.nextFloat() * 0.3f, Mth.sin(angle) * far, size};
        }
        for (int i = puffs; i < balls.length; i++) {
            float angle = random.nextFloat() * Mth.TWO_PI;
            float far = radius * 0.45f * random.nextFloat();
            balls[i] = new float[] {Mth.cos(angle) * far, -radius * 0.2f - 0.3f, Mth.sin(angle) * far, radius * (0.2f + random.nextFloat() * 0.08f)};
        }
        int half = (int) ((radius * 1.1f + 2.6f) / VOXEL);
        int low = (int) ((radius * 0.7f + 1.5f) / VOXEL);
        int high = 5;
        int width = half * 2;
        boolean[][][] full = new boolean[width][low + high][width];
        for (int x = 0; x < width; x++) {
            for (int z = 0; z < width; z++) {
                float px = (x - half + 0.5f) * VOXEL;
                float pz = (z - half + 0.5f) * VOXEL;
                float r = Mth.sqrt(px * px + pz * pz);
                for (int y = 0; y < low + high; y++) {
                    float py = (y - low + 0.5f) * VOXEL;
                    boolean in = py < 0 && r < radius && (r / radius) * (r / radius) + (py / (radius * 0.26f + 0.5f)) * (py / (radius * 0.26f + 0.5f)) < 1;
                    for (int b = 0; !in && b < balls.length; b++) {
                        float[] ball = balls[b];
                        float dx = px - ball[0];
                        float dy = py - ball[1];
                        float dz = pz - ball[2];
                        in = dx * dx + dy * dy * 1.2f + dz * dz < ball[3] * ball[3];
                    }
                    full[x][y][z] = in && (py < 0 || r > radius * 0.95f && Mth.sin(Mth.sqrt(px * px + 2) * 1.7f + pz * 1.3f) > 0.55f);
                }
            }
        }
        bottom = 0;
        for (int y = 0; y < low; y++) {
            if (full[half][y][half]) {
                bottom = (y - low) * VOXEL;
                break;
            }
        }
        for (int side = 0; side < 6; side++) {
            faces(full, side, half, low, random);
        }
    }

    private void faces(boolean[][][] full, int side, int half, int low, Random random) {
        int width = full.length;
        int height = full[0].length;
        int dx = side == 0 ? 1 : side == 1 ? -1 : 0;
        int dy = side == 2 ? 1 : side == 3 ? -1 : 0;
        int dz = side == 4 ? 1 : side == 5 ? -1 : 0;
        for (int y = 0; y < height; y++) {
            for (int a = 0; a < width; a++) {
                int last = -1;
                // Gleichfarbige Nachbarn werden zu einem Streifen.
                for (int b = 0; b < width; b++) {
                    int x = dx != 0 ? a : b;
                    int z = dx != 0 ? b : a;
                    if (!full[x][y][z] || solid(full, x + dx, y + dy, z + dz)) {
                        last = -1;
                        continue;
                    }
                    float py = (y - low) * VOXEL;
                    int color;
                    if (side == 2 && y == low - 1 && inside(x, z, half)) {
                        int hash = (x * 73 + z * 151 + x * z * 7) & 15;
                        color = hash < 4 ? 0x9BD98F : hash < 5 ? 0xB9EDA8 : 0xA7E19A;
                    } else {
                        float deep = Mth.clamp((1.2f - py) / (radius * 0.45f + 2), 0, 1);
                        // In Stufen, damit Streifen entstehen können.
                        color = Boxes.mix(0xFFFFFF, 0xA9BCE4, Math.round(deep * 8) / 8f * 0.9f);
                        if (side == 2 && (solid(full, x + 1, y + 1, z) || solid(full, x - 1, y + 1, z) || solid(full, x, y + 1, z + 1) || solid(full, x, y + 1, z - 1))) {
                            color = Boxes.mix(color, 0x9FB2DC, 0.28f);
                        }
                    }
                    // Die Wolke bringt ihre Schatten selbst mit. Das Licht von Minecraft malt Unterseiten sonst gewittergrau.
                    color = Boxes.mix(color, 0x8FA6D6, side == 2 ? 0 : side == 3 ? 0.3f : side < 2 ? 0.16f : 0.08f);
                    if (last >= 0 && colors[last] == color) {
                        faces[last * 6 + (dx != 0 ? 5 : 4)] += VOXEL;
                        continue;
                    }
                    last = add(side, (x - half) * VOXEL, py, (z - half) * VOXEL, color);
                }
            }
        }
    }

    private boolean inside(int x, int z, int half) {
        float px = (x - half + 0.5f) * VOXEL;
        float pz = (z - half + 0.5f) * VOXEL;
        return px * px + pz * pz < radius * radius * 0.94f;
    }

    private static boolean solid(boolean[][][] full, int x, int y, int z) {
        return x >= 0 && y >= 0 && z >= 0 && x < full.length && y < full[0].length && z < full.length && full[x][y][z];
    }

    private int add(int side, float x, float y, float z, int color) {
        if (size == colors.length) {
            colors = java.util.Arrays.copyOf(colors, size * 2);
            faces = java.util.Arrays.copyOf(faces, size * 12);
        }
        int i = size * 6;
        faces[i] = side;
        faces[i + 1] = x;
        faces[i + 2] = y;
        faces[i + 3] = z;
        faces[i + 4] = VOXEL;
        faces[i + 5] = VOXEL;
        colors[size] = color;
        return size++;
    }

    void draw(PoseStack.Pose pose, VertexConsumer out, int light) {
        for (int q = 0; q < size; q++) {
            int i = q * 6;
            float x = faces[i + 1];
            float y = faces[i + 2];
            float z = faces[i + 3];
            float w = faces[i + 4];
            float d = faces[i + 5];
            float h = VOXEL;
            int c = 0xFF000000 | colors[q];
            switch ((int) faces[i]) {
                case 0 -> face(pose, out, c, light, x + h, y, z + d, x + h, y, z, x + h, y + h, z, x + h, y + h, z + d);
                case 1 -> face(pose, out, c, light, x, y, z, x, y, z + d, x, y + h, z + d, x, y + h, z);
                case 2 -> face(pose, out, c, light, x, y + h, z + h, x + w, y + h, z + h, x + w, y + h, z, x, y + h, z);
                case 3 -> face(pose, out, c, light, x, y, z, x + w, y, z, x + w, y, z + h, x, y, z + h);
                case 4 -> face(pose, out, c, light, x, y, z + h, x + w, y, z + h, x + w, y + h, z + h, x, y + h, z + h);
                default -> face(pose, out, c, light, x + w, y, z, x, y, z, x, y + h, z, x + w, y + h, z);
            }
        }
    }

    private static void face(PoseStack.Pose pose, VertexConsumer out, int c, int light, float x0, float y0, float z0, float x1, float y1, float z1,
            float x2, float y2, float z2, float x3, float y3, float z3) {
        Boxes.vertex(pose, out, x0, y0, z0, c, light, 0, 1, 0, 1, 0);
        Boxes.vertex(pose, out, x1, y1, z1, c, light, 1, 1, 0, 1, 0);
        Boxes.vertex(pose, out, x2, y2, z2, c, light, 1, 0, 0, 1, 0);
        Boxes.vertex(pose, out, x3, y3, z3, c, light, 0, 0, 0, 1, 0);
    }
}
