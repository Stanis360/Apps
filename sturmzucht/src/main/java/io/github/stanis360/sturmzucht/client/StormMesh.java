package io.github.stanis360.sturmzucht.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/** Wolkenform einer Sturmstufe aus Würfeln. Verdeckte Seiten fallen beim Bauen weg, darum bleibt das Zeichnen günstig. */
final class StormMesh {
    static final int WHITE = 0xEEF2F6;
    static final int GREY = 0x8D99AB;
    static final int SLATE = 0x565F77;
    static final int DARK = 0x3A4157;
    static final int GLOW = 0x9A9EFF;
    static final int EYE = 0xBFEFFF;
    /** Farben des Ewigen Sturms, die auf allen Seiten gleich hell leuchten. */
    static final int CORE = 0xF2FDFF;
    static final int CORE_BLUE = 0x86DEFF;
    /** Halbe Breite der leuchtenden Adern unter den Scheiben in Blöcken. */
    private static final double VEIN_WIDTH = 0.8;

    private static final StormMesh[] STAGES = {cloud(3, 3, 1, false), cloud(7, 6, 5, true), spiral(13, 6, 2, 0.42, 0, 3, false),
            spiral(19, 5, 3, 0.30, 4, 4, false), spiral(10, 3, 2, 0.45, 4, 5, true)};

    /** Der Ewige Sturm trägt über seiner untersten Scheibe weitere. Jede dreht sich gegen die darunter. */
    static final Layer[] ETERNAL = {new Layer(spiral(15, 3, 3, -0.32, 4, 6, true), 6.5f, 0.6f), new Layer(spiral(21, 4, 4, 0.24, 5, 7, true), 13.5f, -0.35f),
            new Layer(core(), 0, 2.5f)};

    /** Höhe über der untersten Scheibe in Blöcken und Drehung in Grad pro Tick. */
    record Layer(StormMesh mesh, float y, float speed) {}

    private record Quad(int x, int y, int z, Direction side, int color, boolean glow) {}

    private final Quad[] quads;
    /** Unterkante der Wolke in Blöcken unter ihrer Mitte. */
    final float bottom;
    final float radius;

    private StormMesh(Map<BlockPos, Integer> voxels, float radius) {
        List<Quad> list = new ArrayList<>();
        int lowest = 0;
        for (Map.Entry<BlockPos, Integer> voxel : voxels.entrySet()) {
            BlockPos pos = voxel.getKey();
            lowest = Math.min(lowest, pos.getY());
            int color = voxel.getValue();
            for (Direction side : Direction.values()) {
                if (!voxels.containsKey(pos.relative(side))) {
                    list.add(new Quad(pos.getX(), pos.getY(), pos.getZ(), side, color, color == GLOW || color == EYE || selfLit(color)));
                }
            }
        }
        quads = list.toArray(Quad[]::new);
        bottom = -lowest;
        this.radius = radius;
    }

    private static boolean selfLit(int color) {
        return color == CORE || color == CORE_BLUE;
    }

    static StormMesh stage(int stage) {
        return STAGES[stage - 1];
    }

    int quadCount() {
        return quads.length;
    }

    void draw(PoseStack.Pose pose, VertexConsumer out, int light) {
        for (Quad quad : quads) {
            face(pose, out, quad.x - 0.5f, quad.y - 0.5f, quad.z - 0.5f, 1, quad.side, quad.color, quad.glow ? LightTexture.FULL_BRIGHT : light);
        }
    }

    static void cube(PoseStack.Pose pose, VertexConsumer out, float x, float y, float z, float size, int color, int light) {
        for (Direction side : Direction.values()) {
            face(pose, out, x - size / 2, y - size / 2, z - size / 2, size, side, color, light);
        }
    }

    private static void face(PoseStack.Pose pose, VertexConsumer out, float x, float y, float z, float s, Direction side, int color, int light) {
        float x1 = x + s;
        float y1 = y + s;
        float z1 = z + s;
        switch (side) {
            case UP -> quad(pose, out, side, color, light, x, y1, z, x, y1, z1, x1, y1, z1, x1, y1, z);
            case DOWN -> quad(pose, out, side, color, light, x, y, z1, x, y, z, x1, y, z, x1, y, z1);
            case NORTH -> quad(pose, out, side, color, light, x1, y1, z, x1, y, z, x, y, z, x, y1, z);
            case SOUTH -> quad(pose, out, side, color, light, x, y1, z1, x, y, z1, x1, y, z1, x1, y1, z1);
            case WEST -> quad(pose, out, side, color, light, x, y1, z, x, y, z, x, y, z1, x, y1, z1);
            case EAST -> quad(pose, out, side, color, light, x1, y1, z1, x1, y, z1, x1, y, z, x1, y1, z);
        }
    }

    private static void quad(PoseStack.Pose pose, VertexConsumer out, Direction side, int color, int light, float... p) {
        Direction normal = selfLit(color) ? Direction.UP : side;
        for (int i = 0; i < 4; i++) {
            out.addVertex(pose, p[i * 3], p[i * 3 + 1], p[i * 3 + 2])
                    .setColor(0xFF000000 | color)
                    .setUv(i < 2 ? 0 : 1, i == 0 || i == 3 ? 0 : 1)
                    .setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(light)
                    .setNormal(pose, normal.getStepX(), normal.getStepY(), normal.getStepZ());
        }
    }

    // ---------------------------------------------------------------- Formen

    private static StormMesh cloud(int radius, int height, int seed, boolean dark) {
        Random random = new Random(seed);
        List<double[]> puffs = new ArrayList<>();
        puffs.add(new double[] {0, 0, 0, radius * 0.65});
        for (int i = 0; i < 8; i++) {
            puffs.add(new double[] {(random.nextDouble() - 0.5) * 1.3 * radius, random.nextDouble() * height * 0.4,
                    (random.nextDouble() - 0.5) * 1.1 * radius, radius * (0.3 + 0.25 * random.nextDouble())});
        }
        Map<BlockPos, Integer> voxels = new HashMap<>();
        int reach = radius * 3 / 2;
        for (int x = -reach; x <= reach; x++) {
            for (int z = -reach; z <= reach; z++) {
                for (int y = -1; y <= height * 1.4; y++) {
                    for (double[] p : puffs) {
                        double dx = x - p[0];
                        double dy = (y - p[1]) * 1.25;
                        double dz = z - p[2];
                        if (dx * dx + dy * dy + dz * dz < p[3] * p[3]) {
                            int color = y > height * 0.4 ? WHITE : y > 0 ? (dark ? GREY : WHITE) : (dark ? SLATE : GREY);
                            if (dark && y <= 0 && random.nextInt(5) == 0) {
                                color = GLOW;
                            }
                            voxels.put(new BlockPos(x, y, z), color);
                            break;
                        }
                    }
                }
            }
        }
        return new StormMesh(voxels, radius);
    }

    private static StormMesh spiral(int radius, int height, int arms, double twist, int eye, int seed, boolean eternal) {
        Random random = new Random(seed);
        Map<BlockPos, Integer> voxels = new HashMap<>();
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                double q = Math.sqrt(x * x + z * z);
                if (q > radius || q < eye) {
                    continue;
                }
                double f = q / radius;
                double arm = 0.5 + 0.5 * Math.cos(arms * Math.atan2(z, x) - q * twist);
                double noise = 0.5 * Math.sin(x * 0.8 + 1.3 * Math.sin(z * 0.6)) + 0.5 * Math.cos(z * 0.9 + x * 0.3);
                double thickness = Math.pow(1 - f, 0.7) * (0.45 + 0.75 * arm) + 0.13 * noise;
                if (thickness < 0.1 || f > 0.45 && arm < (eternal ? 0.1 : 0.3) + 0.12 * noise) {
                    continue;
                }
                int up = (int) Math.round(height * thickness);
                int down = (int) Math.round(height * 0.38 * thickness);
                for (int y = -down; y <= up; y++) {
                    int color = y >= up - 1 && up > 0 ? (y == up ? WHITE : GREY) : y > 0 ? SLATE : DARK;
                    if (y == -down && f < 0.6 && random.nextDouble() < 0.7 * (1 - f / 0.6)) {
                        color = GLOW;
                    }
                    if (eternal && y == -down && arm > 0.5 + 0.5 * Math.cos(arms * VEIN_WIDTH / q)) {
                        color = CORE_BLUE;
                    }
                    if (eye > 0 && q < eye + 1.2 && y < up) {
                        color = random.nextInt(3) == 0 ? GREY : EYE;
                    }
                    voxels.put(new BlockPos(x, y, z), color);
                }
            }
        }
        return new StormMesh(voxels, radius);
    }

    /** Leuchtende Säule durch die Augen aller Scheiben, oben mit einer Kugel. */
    private static StormMesh core() {
        Random random = new Random(9);
        Map<BlockPos, Integer> voxels = new HashMap<>();
        for (int x = -4; x <= 4; x++) {
            for (int z = -4; z <= 4; z++) {
                for (int y = -1; y <= 22; y++) {
                    boolean column = y < 16 && x * x + z * z < 6.5;
                    boolean ball = x * x + (y - 17) * (y - 17) + z * z < 18;
                    if (column || ball) {
                        voxels.put(new BlockPos(x, y, z), random.nextInt(3) == 0 ? CORE_BLUE : CORE);
                    }
                }
            }
        }
        return new StormMesh(voxels, 4);
    }
}
