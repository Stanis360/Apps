package io.github.stanis360.schwarzesloch.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.stanis360.schwarzesloch.logic.HoleMath;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.core.Direction;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;

/** Kugel und Scheibe eines Lochs mit Radius 1 aus Würfeln. Je höher die Stufe, desto feiner. */
final class HoleMesh {
    static final float DISK_INNER = 1.3f;
    static final float DISK_OUTER = 2.7f;
    private static final int[] SPHERE_CELLS = {3, 4, 6, 8, 10};
    private static final float[] DISK_CELL = {0.32f, 0.25f, 0.2f, 0.165f, 0.14f};
    private static final int BLACK = 0xFF030205;
    /** Farben der Scheibe je Stufe, von innen nach außen. Vom violetten Glimmen bis zum blauweißen Quasar wird es immer heißer. */
    private static final int[][] HEAT = {
            {0xFFFFE6F4, 0xFFFFA6D0, 0xFFF0609A, 0xFFB8387E, 0xFF7E2670, 0xFF521C5C, 0xFF34143F},
            {0xFFFFF0DC, 0xFFFFC48A, 0xFFFF8A4A, 0xFFE85A2C, 0xFFB83A24, 0xFF82281F, 0xFF541A1C},
            {0xFFFFFBEA, 0xFFFFE9A0, 0xFFFFC53D, 0xFFFF9326, 0xFFF0601E, 0xFFC23A1C, 0xFF7E2018},
            {0xFFFFFDF0, 0xFFFFF0A8, 0xFFFFD040, 0xFFFF9A30, 0xFFF0583C, 0xFFC03060, 0xFF6E1F5E},
            {0xFFFFFFFF, 0xFFE4F4FF, 0xFFA8DCFF, 0xFFFFE6A0, 0xFFFFAE3C, 0xFFF0602A, 0xFF9A2450}};
    private static final int[] ROCKS = {0xFF4A3F4C, 0xFF5E4A48, 0xFF3A3040, 0xFF7A5A48};
    private static final HoleMesh[] STAGES = new HoleMesh[HoleMath.MAX_STAGE];

    private record Face(float x, float y, float z, float size, Direction side, int color) {}

    /** Ein Ring der Scheibe, dreht sich als Ganzes. */
    private record Ring(List<Face> faces, float speed) {}

    private final int[] heat;
    private final List<Face> sphere = new ArrayList<>();
    private final List<Ring> disk = new ArrayList<>();

    private HoleMesh(int stage) {
        heat = HEAT[stage - 1];
        buildSphere(SPHERE_CELLS[stage - 1]);
        buildDisk(DISK_CELL[stage - 1], new Random(stage * 7L));
        buildRocks(6 + stage * 9, DISK_CELL[stage - 1], new Random(stage * 11L));
    }

    static HoleMesh stage(int stage) {
        if (STAGES[stage - 1] == null) {
            STAGES[stage - 1] = new HoleMesh(stage);
        }
        return STAGES[stage - 1];
    }

    /** Farbe der Scheibe: 0 ist innen am heißesten, 1 außen am kühlsten. */
    int heat(float f) {
        float at = Mth.clamp(f, 0, 1) * (heat.length - 1.001f);
        return FastColor.ARGB32.lerp(at % 1, heat[(int) at], heat[(int) at + 1]);
    }

    private void buildSphere(int cells) {
        float size = 1f / cells;
        for (int x = -cells; x < cells; x++) {
            for (int y = -cells; y < cells; y++) {
                for (int z = -cells; z < cells; z++) {
                    if (!inSphere(x, y, z, cells)) {
                        continue;
                    }
                    for (Direction side : Direction.values()) {
                        if (!inSphere(x + side.getStepX(), y + side.getStepY(), z + side.getStepZ(), cells)) {
                            sphere.add(new Face(x * size, y * size, z * size, size, side, BLACK));
                        }
                    }
                }
            }
        }
    }

    private static boolean inSphere(int x, int y, int z, int cells) {
        return Mth.square(x + 0.5) + Mth.square(y + 0.5) + Mth.square(z + 0.5) < cells * cells;
    }

    private void buildDisk(float cell, Random random) {
        int rings = Math.round((DISK_OUTER - DISK_INNER) / cell);
        for (int ring = 0; ring < rings; ring++) {
            float f = ring / (float) (rings - 1);
            float radius = Mth.lerp(f, DISK_INNER, DISK_OUTER);
            List<Face> faces = new ArrayList<>();
            int count = Math.round(Mth.TWO_PI * radius / cell * 0.95f);
            // Helle und dunkle Schlieren laufen über mehrere Würfel, außen franst die Scheibe aus.
            double wave = random.nextDouble() * Mth.TWO_PI;
            for (int i = 0; i < count; i++) {
                double angle = Mth.TWO_PI * i / count;
                double streak = 0.5 * Math.sin(angle * 3 + wave) + 0.3 * Math.sin(angle * 7 - wave * 2) + (random.nextDouble() - 0.5) * 0.7;
                if (streak < -0.75 + f * f * 0.75) {
                    continue;
                }
                float cooling = Mth.clamp((f * f * 5.6f + f * 0.6f - (float) streak * 0.9f) / 6, 0, 1);
                int color = heat(cooling);
                float size = cell * (0.75f + 0.4f * random.nextFloat());
                float x = (float) Math.cos(angle) * radius - size / 2;
                float y = (random.nextFloat() - 0.5f) * cell * 0.7f - size / 2;
                float z = (float) Math.sin(angle) * radius - size / 2;
                for (Direction side : Direction.values()) {
                    faces.add(new Face(x, y, z, size, side, color));
                }
            }
            // Wie bei echten Umlaufbahnen: innen viel schneller als außen.
            disk.add(new Ring(faces, 2.6f / (float) Math.pow(radius, 1.5)));
        }
    }

    /** Dunkle Brocken treiben außerhalb der Scheibe und warten, bis sie an der Reihe sind. */
    private void buildRocks(int count, float cell, Random random) {
        for (int belt = 0; belt < 3; belt++) {
            List<Face> faces = new ArrayList<>();
            float middle = DISK_OUTER + 0.25f + belt * 0.28f;
            for (int i = 0; i < count / (belt + 1); i++) {
                double angle = random.nextDouble() * Mth.TWO_PI;
                double radius = middle + (random.nextDouble() - 0.5) * 0.3;
                float size = cell * (0.25f + 0.5f * random.nextFloat());
                int color = random.nextInt(6) == 0 ? heat(0.6f) : ROCKS[random.nextInt(ROCKS.length)];
                for (Direction side : Direction.values()) {
                    faces.add(new Face((float) (Math.cos(angle) * radius), (random.nextFloat() - 0.5f) * 0.22f, (float) (Math.sin(angle) * radius), size, side, color));
                }
            }
            disk.add(new Ring(faces, 2.6f / (float) Math.pow(middle, 1.5)));
        }
    }

    void drawSphere(PoseStack.Pose pose, VertexConsumer out) {
        for (Face face : sphere) {
            face(pose, out, face);
        }
    }

    void drawDisk(PoseStack pose, VertexConsumer out, float time, float speed) {
        for (Ring ring : disk) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(-time * ring.speed * speed % 360));
            for (Face face : ring.faces) {
                face(pose.last(), out, face);
            }
            pose.popPose();
        }
    }

    static void cube(PoseStack.Pose pose, VertexConsumer out, double x, double y, double z, float size, int color) {
        for (Direction side : Direction.values()) {
            face(pose, out, new Face((float) x - size / 2, (float) y - size / 2, (float) z - size / 2, size, side, color));
        }
    }

    private static float shade(Direction side) {
        return switch (side) {
            case UP -> 1;
            case DOWN -> 0.72f;
            case NORTH, SOUTH -> 0.9f;
            case WEST, EAST -> 0.8f;
        };
    }

    private static void face(PoseStack.Pose pose, VertexConsumer out, Face face) {
        float x = face.x;
        float y = face.y;
        float z = face.z;
        float x1 = x + face.size;
        float y1 = y + face.size;
        float z1 = z + face.size;
        float s = shade(face.side);
        int c = FastColor.ARGB32.color(255, (int) (FastColor.ARGB32.red(face.color) * s), (int) (FastColor.ARGB32.green(face.color) * s),
                (int) (FastColor.ARGB32.blue(face.color) * s));
        switch (face.side) {
            case UP -> quad(pose, out, c, x, y1, z, x, y1, z1, x1, y1, z1, x1, y1, z);
            case DOWN -> quad(pose, out, c, x, y, z1, x, y, z, x1, y, z, x1, y, z1);
            case NORTH -> quad(pose, out, c, x1, y1, z, x1, y, z, x, y, z, x, y1, z);
            case SOUTH -> quad(pose, out, c, x, y1, z1, x, y, z1, x1, y, z1, x1, y1, z1);
            case WEST -> quad(pose, out, c, x, y1, z, x, y, z, x, y, z1, x, y1, z1);
            case EAST -> quad(pose, out, c, x1, y1, z1, x1, y, z1, x1, y, z, x1, y1, z);
        }
    }

    private static void quad(PoseStack.Pose pose, VertexConsumer out, int color, float... p) {
        for (int i = 0; i < 12; i += 3) {
            out.addVertex(pose, p[i], p[i + 1], p[i + 2]).setColor(color);
        }
    }
}
