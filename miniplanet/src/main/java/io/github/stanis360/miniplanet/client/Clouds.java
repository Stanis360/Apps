package io.github.stanis360.miniplanet.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.Util;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Kantige Wolken, die eine Blocklage über dem Planeten treiben. Sie sind nur gezeichnet und halten keinen Laser auf. */
final class Clouds {
    /** Ecken der Außenflächen, je Fläche vier Punkte, dazu die Seite für die Helligkeit. */
    private record Mesh(float[] corners, Direction[] sides) {}

    private static final Map<Integer, Mesh> BY_RADIUS = new HashMap<>();
    private static final long COVERED_FOR = 1500;
    private static final double COVER = 0.64;

    /** Anker, deren Planet gerade in einer Schale steckt, mit der Uhrzeit der letzten Zeichnung in Millisekunden. */
    private static final Map<BlockPos, Long> COVERED = new HashMap<>();

    private Clouds() {}

    /** Unter einer Schale ist kein Platz für Wolken, sie würden durch die Platten stoßen. */
    static void cover(BlockPos anchor) {
        long time = Util.getMillis();
        COVERED.values().removeIf(seen -> time - seen > COVERED_FOR);
        COVERED.put(anchor.immutable(), time);
    }

    static boolean isCovered(BlockPos anchor) {
        Long seen = COVERED.get(anchor);
        return seen != null && Util.getMillis() - seen <= COVERED_FOR;
    }

    static void draw(PoseStack pose, MultiBufferSource buffers, int planetRadius, int rgb, float alpha) {
        Mesh mesh = BY_RADIUS.computeIfAbsent(planetRadius, Clouds::build);
        VertexConsumer out = buffers.getBuffer(GlowTypes.HAZE);
        Matrix4f matrix = pose.last().pose();
        for (int face = 0; face < mesh.sides.length; face++) {
            float shade = switch (mesh.sides[face]) {
                case UP -> 1f;
                case DOWN -> 0.72f;
                default -> 0.88f;
            };
            int color = VoxelBall.shade(rgb, shade) & 0xFFFFFF | Glow.argb(alpha, 0);
            for (int i = face * 12; i < face * 12 + 12; i += 3) {
                out.addVertex(matrix, mesh.corners[i], mesh.corners[i + 1], mesh.corners[i + 2]).setColor(color);
            }
        }
    }

    private static boolean isCloud(int x, int y, int z, int radius) {
        double d = Math.sqrt(x * x + y * y + z * z);
        return d > radius + 0.95 && d <= radius + 1.95 && Landscapes.noise(x * 0.27, y * 0.5, z * 0.27, 77) > COVER;
    }

    private static Mesh build(int radius) {
        List<Float> corners = new ArrayList<>();
        List<Direction> sides = new ArrayList<>();
        int range = radius + 2;
        for (int x = -range; x <= range; x++) {
            for (int y = -range; y <= range; y++) {
                for (int z = -range; z <= range; z++) {
                    if (!isCloud(x, y, z, radius)) {
                        continue;
                    }
                    for (Direction d : Direction.values()) {
                        if (isCloud(x + d.getStepX(), y + d.getStepY(), z + d.getStepZ(), radius)) {
                            continue;
                        }
                        // Flächen zum Planeten hin sieht man nie, durchscheinend würden sie nur die Farbe verfälschen.
                        if (x * d.getStepX() + y * d.getStepY() + z * d.getStepZ() < 0) {
                            continue;
                        }
                        sides.add(d);
                        addFace(corners, x, y, z, d);
                    }
                }
            }
        }
        float[] flat = new float[corners.size()];
        for (int i = 0; i < flat.length; i++) {
            flat[i] = corners.get(i);
        }
        return new Mesh(flat, sides.toArray(Direction[]::new));
    }

    private static void addFace(List<Float> corners, int x, int y, int z, Direction d) {
        Vector3f n = d.step();
        Vector3f u = d.getAxis().isVertical() ? new Vector3f(1, 0, 0) : new Vector3f(-n.z, 0, n.x);
        Vector3f v = d.getAxis().isVertical() ? new Vector3f(0, 0, 1) : new Vector3f(0, 1, 0);
        int[][] signs = {{-1, -1}, {1, -1}, {1, 1}, {-1, 1}};
        for (int[] s : signs) {
            corners.add(x + (n.x + u.x * s[0] + v.x * s[1]) / 2);
            corners.add(y + (n.y + u.y * s[0] + v.y * s[1]) / 2);
            corners.add(z + (n.z + u.z * s[0] + v.z * s[1]) / 2);
        }
    }
}
