package io.github.stanis360.miniplanet.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.stanis360.miniplanet.MiniPlanet;
import io.github.stanis360.miniplanet.PlanetConfig;
import io.github.stanis360.miniplanet.block.AnchorBlockEntity;
import io.github.stanis360.miniplanet.block.ShellBlockEntity;
import io.github.stanis360.miniplanet.logic.OrbitMath;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Zeichnet die klappbaren Platten rund um den Planeten. */
final class ShellRenderer implements BlockEntityRenderer<ShellBlockEntity> {
    private static final List<ResourceLocation> OUTSIDE = Stream.of("copper", "gold", "diamond", "star")
            .map(n -> MiniPlanet.id("textures/entity/plate_" + n + ".png")).toList();
    private static final ResourceLocation INSIDE = MiniPlanet.id("textures/entity/plate_inside.png");
    private static final List<Plate> PLATES = layout();
    private static final int GLOWING_SORT = 3;
    static final float GAP = 2.4f;
    private static final float THICKNESS = 0.3f;
    private static final float SEAM = 0.07f;
    private static final float MAX_OPEN = 78;
    private static final int CURVE = 3;

    @Override
    public void render(ShellBlockEntity shell, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        BlockPos anchorPos = shell.anchorPos();
        if (anchorPos == null || shell.getLevel() == null || shell.plates() == 0
                || shell.status() == ShellBlockEntity.Status.OCCUPIED
                || !(shell.getLevel().getBlockEntity(anchorPos) instanceof AnchorBlockEntity anchor)) {
            return;
        }
        Clouds.cover(anchorPos, shell.getLevel().getGameTime());
        BlockPos offset = anchorPos.above(PlanetConfig.PLANET_HEIGHT.get()).subtract(shell.getBlockPos());
        float radius = anchor.radius() + GAP;
        boolean hot = shell.status() == ShellBlockEntity.Status.OVERHEATED;
        float heat = (float) Math.clamp(shell.temperature() / 100, 0, 1);

        pose.pushPose();
        pose.translate(offset.getX() + 0.5, offset.getY() + 0.5, offset.getZ() + 0.5);
        drawPlates(pose, buffers, shell, radius, VoxelBall.DAYLIGHT);
        if (heat > 0.05f) {
            // Glut, die durch die Fugen scheint.
            Glow.halo(pose, buffers, GlowTypes.LIGHT, radius - 0.5f, radius + 2.5f, hot ? 0xFF4A20 : 0xFFA050, 0.55f * heat);
        }
        pose.popPose();
    }

    /** Alle Platten um den aktuellen Ursprung, in der Welt genauso wie im Menü. */
    static void drawPlates(PoseStack pose, MultiBufferSource buffers, ShellBlockEntity shell, float radius, Vector3f sun) {
        float open = (float) Math.toRadians((100 - shell.closed()) / 100f * MAX_OPEN);
        boolean hot = shell.status() == ShellBlockEntity.Status.OVERHEATED;
        int tint = hot ? 0xFF8060 : 0xFFFFFF;
        int plates = Math.min(shell.plates(), OrbitMath.SHELL_PLATES);
        // Erst alle Außenseiten je Sorte, dann alle Innenseiten: jeder Wechsel der Textur kostet einen Zeichenaufruf.
        int[] counts = shell.plateCounts();
        int index = 0;
        for (int sort = 0; sort < counts.length && index < plates; sort++) {
            int end = Math.min(plates, index + counts[sort]);
            if (index < end) {
                VertexConsumer out = buffers.getBuffer(RenderType.entityCutoutNoCull(OUTSIDE.get(sort)));
                int plateLight = hot || sort == GLOWING_SORT ? LightTexture.FULL_BRIGHT : LightTexture.pack(8, 15);
                for (; index < end; index++) {
                    drawPlate(pose, out, PLATES.get(index), radius, open, true, tint, plateLight, sun);
                }
            }
        }
        VertexConsumer inside = buffers.getBuffer(RenderType.entityCutoutNoCull(INSIDE));
        for (int i = 0; i < plates; i++) {
            drawPlate(pose, inside, PLATES.get(i), radius, open, false, tint, LightTexture.FULL_BRIGHT, sun);
        }
    }

    /** Feld der Schale zwischen zwei Breiten- und zwei Längengraden, alles im Bogenmaß. */
    private record Plate(double south, double north, double west, double east) {}

    /** Reihen von unten nach oben. Am Äquator passen mehr Platten nebeneinander als an den Polen. */
    private static List<Plate> layout() {
        int[] rows = {3, 8, 13, 16, 16, 16, 13, 8, 3};
        List<Plate> plates = new ArrayList<>();
        // Unten und oben bleibt eine Öffnung, durch die der Strahl des Ankers passt.
        double pole = Math.toRadians(85);
        double[] edges = new double[rows.length + 1];
        for (int i = 0; i <= rows.length; i++) {
            edges[i] = Math.clamp(-Math.PI / 2 + Math.PI * i / rows.length, -pole, pole);
        }
        for (int row = 0; row < rows.length; row++) {
            double step = Math.PI * 2 / rows[row];
            for (int i = 0; i < rows[row]; i++) {
                double west = step * (i + (row % 2) * 0.5);
                plates.add(new Plate(edges[row], edges[row + 1], west, west + step));
            }
        }
        if (plates.size() != OrbitMath.SHELL_PLATES) {
            throw new IllegalStateException("Schale hat " + plates.size() + " Felder");
        }
        return List.copyOf(plates);
    }

    /** Gewölbte Platte mit Rand, an ihrer Oberkante aufgehängt. */
    private static void drawPlate(PoseStack pose, VertexConsumer out, Plate plate, float radius, float open, boolean outer, int tint, int light, Vector3f sun) {
        double middle = (plate.west + plate.east) / 2;
        Vector3f hinge = point(plate.north, middle, radius);
        Vector3f axis = new Vector3f((float) -Math.sin(middle), 0, (float) Math.cos(middle));
        pose.pushPose();
        pose.translate(hinge.x, hinge.y, hinge.z);
        pose.mulPose(new Quaternionf().rotateAxis(open, axis));
        pose.translate(-hinge.x, -hinge.y, -hinge.z);
        float r = outer ? radius : radius - THICKNESS;
        for (int i = 0; i < CURVE; i++) {
            for (int j = 0; j < CURVE; j++) {
                float u0 = i / (float) CURVE;
                float u1 = (i + 1) / (float) CURVE;
                float v0 = j / (float) CURVE;
                float v1 = (j + 1) / (float) CURVE;
                Vector3f normal = at(plate, (u0 + u1) / 2, (v0 + v1) / 2, radius, 1);
                quad(pose, out, plate, radius, new float[][] {{u0, v0, r}, {u1, v0, r}, {u1, v1, r}, {u0, v1, r}}, outer ? normal : normal.negate(), 0, tint, light, sun);
            }
        }
        if (outer) {
            float low = radius - THICKNESS;
            for (int i = 0; i < CURVE; i++) {
                float a = i / (float) CURVE;
                float b = (i + 1) / (float) CURVE;
                Vector3f up = new Vector3f(0, 1, 0);
                quad(pose, out, plate, radius, new float[][] {{a, 1, radius}, {b, 1, radius}, {b, 1, low}, {a, 1, low}}, up, 1, tint, light, sun);
                quad(pose, out, plate, radius, new float[][] {{a, 0, radius}, {b, 0, radius}, {b, 0, low}, {a, 0, low}}, new Vector3f(0, -1, 0), 1, tint, light, sun);
                quad(pose, out, plate, radius, new float[][] {{0, a, radius}, {0, b, radius}, {0, b, low}, {0, a, low}}, new Vector3f(axis).negate(), 1, tint, light, sun);
                quad(pose, out, plate, radius, new float[][] {{1, a, radius}, {1, b, radius}, {1, b, low}, {1, a, low}}, new Vector3f(axis), 1, tint, light, sun);
            }
        }
        pose.popPose();
    }

    private static Vector3f point(double latitude, double longitude, float radius) {
        return new Vector3f((float) (Math.cos(latitude) * Math.cos(longitude)), (float) Math.sin(latitude), (float) (Math.cos(latitude) * Math.sin(longitude))).mul(radius);
    }

    /** Punkt auf der Platte, u von West nach Ost und v von Süd nach Nord, mit gleich breiter Fuge ringsum. */
    private static Vector3f at(Plate p, float u, float v, float radius, float height) {
        double seam = SEAM / radius;
        double latitude = Mth.lerp(v, p.south + seam, p.north - seam);
        double side = Math.min(seam / Math.cos(latitude), (p.east - p.west) * 0.3);
        return point(latitude, Mth.lerp(u, p.west + side, p.east - side), height);
    }

    /** {@code rim} nimmt statt der ganzen Textur nur deren Randfarbe. */
    private static void quad(PoseStack pose, VertexConsumer out, Plate plate, float radius, float[][] corners, Vector3f normal, int rim, int tint, int light, Vector3f sun) {
        pose.last().normal().transform(normal);
        float shade = 0.5f + 0.5f * Math.max(0, normal.dot(sun) * 0.85f + 0.15f);
        int color = VoxelBall.shade(tint, shade);
        for (float[] c : corners) {
            Vector3f p = at(plate, c[0], c[1], radius, c[2]);
            float u = rim == 0 ? c[0] : 0.01f + (c[0] + c[1]) * 0.2f;
            float v = rim == 0 ? 1 - c[1] : 0.01f;
            out.addVertex(pose.last().pose(), p.x, p.y, p.z).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(light).setNormal(0, 1, 0);
        }
    }

    @Override
    public boolean shouldRenderOffScreen(ShellBlockEntity shell) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return Beam.VIEW_DISTANCE;
    }

    @Override
    public AABB getRenderBoundingBox(ShellBlockEntity shell) {
        BlockPos anchor = shell.anchorPos();
        return anchor == null ? new AABB(shell.getBlockPos())
                : new AABB(anchor.above(PlanetConfig.PLANET_HEIGHT.get())).inflate(14);
    }
}
