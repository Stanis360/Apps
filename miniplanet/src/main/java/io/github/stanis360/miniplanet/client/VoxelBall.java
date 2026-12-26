package io.github.stanis360.miniplanet.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.stanis360.miniplanet.logic.PlanetShape;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Kleine Himmelskörper aus Blocktexturen. Gezeichnet werden nur die sichtbaren Außenflächen, darum dürfen die Kugeln
 * viel feiner sein als aus echten Blockmodellen. Licht und Schatten kommen aus der Richtung einer Sonne.
 */
final class VoxelBall {
    /** Welcher Block an welcher Stelle liegt. */
    @FunctionalInterface
    interface Paint {
        Block at(int x, int y, int z);
    }

    /** Einmal berechnete Kugel: Flächen und ihre Blöcke. */
    record Mesh(int radius, int[] xyz, Direction[] sides, Block[] blocks) {}

    /** Licht von schräg oben für alles, was keine eigene Sonne hat. */
    static final Vector3f DAYLIGHT = new Vector3f(-0.45f, 0.75f, 0.5f).normalize();
    /**
     * Tageslicht mit einem Rest Eigenleuchten für die Nacht. Volle Helligkeit hielten Shader für Fackelschein und
     * färbten Eis und Stein orange.
     */
    static final int SKY_LIT = LightTexture.pack(4, 15);
    private static final Map<Direction, float[][]> CORNERS = new EnumMap<>(Direction.class);

    static {
        for (Direction d : Direction.values()) {
            Vector3f n = d.step();
            Vector3f u = d.getAxis().isVertical() ? new Vector3f(1, 0, 0) : new Vector3f(-n.z, 0, n.x);
            Vector3f v = d.getAxis().isVertical() ? new Vector3f(0, 0, 1) : new Vector3f(0, 1, 0);
            float[][] corners = new float[4][];
            int[][] signs = {{-1, -1}, {1, -1}, {1, 1}, {-1, 1}};
            for (int i = 0; i < 4; i++) {
                corners[i] = new float[] {
                        (n.x + u.x * signs[i][0] + v.x * signs[i][1]) / 2,
                        (n.y + u.y * signs[i][0] + v.y * signs[i][1]) / 2,
                        (n.z + u.z * signs[i][0] + v.z * signs[i][1]) / 2,
                        (signs[i][0] + 1) / 2f, (1 - signs[i][1]) / 2f};
            }
            CORNERS.put(d, corners);
        }
    }

    private VoxelBall() {}

    static Mesh build(int radius, Paint paint) {
        List<int[]> positions = new ArrayList<>();
        List<Direction> sides = new ArrayList<>();
        for (int i = 0; i < PlanetShape.count(radius); i++) {
            PlanetShape.Cell c = PlanetShape.cell(i);
            for (Direction d : Direction.values()) {
                if (!PlanetShape.isInside(c.x() + d.getStepX(), c.y() + d.getStepY(), c.z() + d.getStepZ(), radius)) {
                    positions.add(new int[] {c.x(), c.y(), c.z()});
                    sides.add(d);
                }
            }
        }
        int[] xyz = new int[positions.size() * 3];
        Block[] blocks = new Block[positions.size()];
        for (int i = 0; i < blocks.length; i++) {
            int[] p = positions.get(i);
            System.arraycopy(p, 0, xyz, i * 3, 3);
            blocks[i] = paint.at(p[0], p[1], p[2]);
        }
        return new Mesh(radius, xyz, sides.toArray(Direction[]::new), blocks);
    }

    /** Zeichnet die Kugel mit dem Halbmesser {@code size}. {@code sun} zeigt zum Licht, {@code null} heißt: leuchtet selbst. */
    static void draw(PoseStack pose, MultiBufferSource buffers, Mesh mesh, float size, Vector3f sun, float ambient, int tint, int light) {
        VertexConsumer out = buffers.getBuffer(GlowTypes.BLOCKS);
        float unit = size / (mesh.radius + 0.5f);
        Vector3f normal = new Vector3f();
        for (int i = 0; i < mesh.blocks.length; i++) {
            float x = mesh.xyz[i * 3];
            float y = mesh.xyz[i * 3 + 1];
            float z = mesh.xyz[i * 3 + 2];
            Direction side = mesh.sides[i];
            float shade = 1;
            if (sun != null) {
                // Halb Würfelseite, halb Kugel: so hat der Himmelskörper eine runde Nachtseite und bleibt trotzdem kantig.
                float length = (float) Math.sqrt(x * x + y * y + z * z) + 0.001f;
                normal.set(x / length + side.getStepX() * 0.6f, y / length + side.getStepY() * 0.6f, z / length + side.getStepZ() * 0.6f).normalize();
                pose.last().normal().transform(normal);
                shade = ambient + (1 - ambient) * Math.max(0, normal.dot(sun) * 0.9f + 0.1f);
            }
            face(out, pose.last().pose(), sprite(mesh.blocks[i]), side, x * unit, y * unit, z * unit, unit, shade(tint, shade), light);
        }
    }

    /** Einzelner Brocken um den Ursprung. */
    static void cube(PoseStack pose, MultiBufferSource buffers, Block block, float size, Vector3f sun, float ambient, float brightness, int light) {
        VertexConsumer out = buffers.getBuffer(GlowTypes.BLOCKS);
        TextureAtlasSprite sprite = sprite(block);
        Vector3f normal = new Vector3f();
        for (Direction side : Direction.values()) {
            pose.last().normal().transform(normal.set(side.getStepX(), side.getStepY(), side.getStepZ()));
            float shade = ambient + (1 - ambient) * Math.max(0, normal.dot(sun)) * brightness;
            face(out, pose.last().pose(), sprite, side, 0, 0, 0, size, shade(0xFFFFFF, shade), light);
        }
    }

    static int shade(int rgb, float shade) {
        int result = 0xFF;
        for (int shift = 16; shift >= 0; shift -= 8) {
            result = result << 8 | Math.clamp(Math.round((rgb >> shift & 255) * shade), 0, 255);
        }
        return result;
    }

    private static TextureAtlasSprite sprite(Block block) {
        return Minecraft.getInstance().getBlockRenderer().getBlockModelShaper().getParticleIcon(block.defaultBlockState());
    }

    private static void face(VertexConsumer out, Matrix4f matrix, TextureAtlasSprite sprite, Direction side, float x, float y, float z, float size, int color, int light) {
        for (float[] c : CORNERS.get(side)) {
            // Die Helligkeit steckt schon in der Farbe, darum zeigen alle Normalen nach oben.
            out.addVertex(matrix, x + c[0] * size, y + c[1] * size, z + c[2] * size).setColor(color)
                    .setUv(sprite.getU(c[3]), sprite.getV(c[4])).setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(light).setNormal(0, 1, 0);
        }
    }
}
