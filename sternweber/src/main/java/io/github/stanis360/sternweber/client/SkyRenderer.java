package io.github.stanis360.sternweber.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.stanis360.sternweber.Config;
import io.github.stanis360.sternweber.block.LoomBlockEntity;
import io.github.stanis360.sternweber.logic.Constellation;
import io.github.stanis360.sternweber.logic.SkyDome;
import io.github.stanis360.sternweber.logic.Star;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

/** Zeichnet den Himmel eines Webstuhls. Es gibt dort keine echten Blöcke, man kann also hindurchbauen. */
final class SkyRenderer implements BlockEntityRenderer<LoomBlockEntity> {
    private static final int VIEW_DISTANCE = 256;
    private static final int LINK_STEPS = 5;
    private static final int DIM = 0x8A93B8;
    private static final Map<LoomBlockEntity, Cloth> CLOTHS = new WeakHashMap<>();
    /** Eckpunkte des Tuchs je Himmelsrichtung, sie ändern sich nie. */
    private static final float[][] CORNERS = new float[4][];
    private static final double CROWDED = 12;
    private static final long REMEMBER_NANOS = 1_000_000_000L;
    /** Wann ein Webstuhl zuletzt gezeichnet werden sollte. */
    private static final Map<LoomBlockEntity, Long> SEEN = new WeakHashMap<>();

    /** Dicht nebeneinander überstrahlen sich die Himmel nur, dann ist allein der des nächsten Webstuhls zu sehen. */
    private static boolean isOutshone(LoomBlockEntity loom) {
        long now = System.nanoTime();
        SEEN.put(loom, now);
        Vec3 eye = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        double distance = loom.getBlockPos().distToCenterSqr(eye);
        for (Map.Entry<LoomBlockEntity, Long> entry : SEEN.entrySet()) {
            LoomBlockEntity other = entry.getKey();
            if (other == loom || other.isRemoved() || other.getLevel() != loom.getLevel() || now - entry.getValue() > REMEMBER_NANOS
                    || other.facing() != loom.facing() || !other.getBlockPos().closerThan(loom.getBlockPos(), CROWDED)) {
                continue;
            }
            double otherDistance = other.getBlockPos().distToCenterSqr(eye);
            if (otherDistance < distance || otherDistance == distance && other.getBlockPos().compareTo(loom.getBlockPos()) < 0) {
                return true;
            }
        }
        return false;
    }

    static Cloth cloth(LoomBlockEntity loom) {
        Cloth cloth = CLOTHS.computeIfAbsent(loom, l -> new Cloth());
        cloth.update(loom.sky(), loom.origin());
        return cloth;
    }

    private static Vec3 point(LoomBlockEntity loom, double x, double y, double radius) {
        double[] p = SkyDome.point(x, y, loom.facing().getStepX(), loom.facing().getStepZ(), radius);
        return new Vec3(p[0], p[1], p[2]);
    }

    @Override
    public void render(LoomBlockEntity loom, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (loom.getLevel() == null || loom.sky().stars().isEmpty() || !Config.SHOW_SKY.get() || isOutshone(loom)) {
            return;
        }
        float time = loom.getLevel().getGameTime() % 24000 + partialTick;
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        if (Config.SHOW_CLOTH.get()) {
            cloth(loom, pose.last(), buffers.getBuffer(Draw.CLOTH));
        }
        Quaternionf camera = Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation();
        VertexConsumer glow = buffers.getBuffer(Draw.GLOW);
        if (Config.SHOW_CLOTH.get()) {
            glints(loom, pose.last(), glow, time);
        }
        for (Constellation c : loom.sky().constellations()) {
            links(loom, c, pose.last(), glow, time, true);
        }
        for (Star star : loom.sky().stars()) {
            Vec3 p = point(loom, star.x(), star.y(), SkyDome.RADIUS);
            pose.pushPose();
            pose.translate(p.x, p.y, p.z);
            float pulse = 1 + 0.12f * (float) Math.sin(time * 0.08 + star.cell() * 1.7);
            Draw.halo(pose, glow, camera, size(star) * 2.6f * pulse, star.color().rgb, star.enabled() ? 1.3f : 0.6f);
            pose.popPose();
        }
        VertexConsumer solid = buffers.getBuffer(Draw.SOLID);
        for (Constellation c : loom.sky().constellations()) {
            links(loom, c, pose.last(), solid, time, false);
        }
        for (Star star : loom.sky().stars()) {
            Vec3 p = point(loom, star.x(), star.y(), SkyDome.RADIUS);
            pose.pushPose();
            pose.translate(p.x, p.y, p.z);
            star(pose, solid, size(star), star.color().rgb, time * 0.9f + star.cell() * 40);
            pose.popPose();
        }
        // Ein zweiter, kleiner Schein vor den Sternen lässt sie selbst leuchten.
        Vec3 eye = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().subtract(Vec3.atCenterOf(loom.getBlockPos()));
        glow = buffers.getBuffer(Draw.GLOW);
        for (Star star : loom.sky().stars()) {
            Vec3 p = point(loom, star.x(), star.y(), SkyDome.RADIUS);
            pose.pushPose();
            pose.translate(p.x, p.y, p.z);
            Vec3 toCamera = eye.subtract(p).normalize().scale(size(star) * 2);
            pose.translate(toCamera.x, toCamera.y, toCamera.z);
            Draw.halo(pose, glow, camera, size(star) * 1.1f, Draw.mix(star.color().rgb, Draw.WHITE, 0.4f), star.enabled() ? 1.3f : 0.5f);
            pose.popPose();
        }
        pose.popPose();
    }

    private static float size(Star star) {
        return 0.85f + 0.14f * star.size();
    }

    /** Heller Kern mit sechs farbigen Zacken. */
    static void star(PoseStack pose, VertexConsumer out, float size, int rgb, float angle) {
        pose.mulPose(Axis.YP.rotationDegrees(angle));
        pose.mulPose(Axis.XP.rotationDegrees(18));
        int light = Draw.mix(rgb, Draw.WHITE, 0.55f);
        PoseStack.Pose last = pose.last();
        Draw.box(last, out, size, size, size, Draw.mix(rgb, Draw.WHITE, 0.95f), 1, true);
        Draw.box(last, out, size * 2, size * 0.6f, size * 0.6f, light, 1, true);
        Draw.box(last, out, size * 0.6f, size * 2, size * 0.6f, light, 1, true);
        Draw.box(last, out, size * 0.6f, size * 0.6f, size * 2, light, 1, true);
        Draw.box(last, out, size * 3, size * 0.28f, size * 0.28f, rgb, 1, true);
        Draw.box(last, out, size * 0.28f, size * 3.4f, size * 0.28f, rgb, 1, true);
        Draw.box(last, out, size * 0.28f, size * 0.28f, size * 3, rgb, 1, true);
    }

    private static void links(LoomBlockEntity loom, Constellation c, PoseStack.Pose pose, VertexConsumer out, float time, boolean glow) {
        boolean active = c.shape() != null && c.enabled();
        int rgb = active ? c.color().rgb : DIM;
        for (int[] link : c.links()) {
            Star a = c.stars().get(link[0]);
            Star b = c.stars().get(link[1]);
            double length = Math.hypot(a.x() - b.x(), a.y() - b.y());
            double startGap = 0.17 * size(a) / length;
            double endGap = 1 - 0.17 * size(b) / length;
            List<Vec3> points = new ArrayList<>();
            for (int i = 0; i <= LINK_STEPS; i++) {
                double t = startGap + (endGap - startGap) * i / LINK_STEPS;
                points.add(point(loom, a.x() + (b.x() - a.x()) * t, a.y() + (b.y() - a.y()) * t, SkyDome.RADIUS));
            }
            for (int i = 0; i < LINK_STEPS; i++) {
                if (glow) {
                    Draw.beam(pose, out, points.get(i), points.get(i + 1), 0.42, 0.42, rgb, active ? 0.45f : 0.12f, active ? 0.45f : 0.12f);
                } else {
                    int core = active ? Draw.mix(rgb, Draw.WHITE, 0.6f) : 0x59618A;
                    Draw.beam(pose, out, points.get(i), points.get(i + 1), 0.13, 0.13, core, 1, 1);
                }
            }
            if (active && glow) {
                double t = (time * 0.02 + link[0] * 0.37) % 1;
                Vec3 from = points.getFirst().lerp(points.getLast(), t);
                Vec3 to = points.getFirst().lerp(points.getLast(), Math.min(1, t + 0.12));
                Draw.beam(pose, out, from, to, 0, 0.6, Draw.WHITE, 0, 0.9f);
            }
        }
    }

    private static void cloth(LoomBlockEntity loom, PoseStack.Pose pose, VertexConsumer out) {
        Direction facing = loom.facing();
        float[] corners = CORNERS[facing.get2DDataValue()];
        int stride = Cloth.WIDTH + 1;
        if (corners == null) {
            corners = new float[stride * (Cloth.HEIGHT + 1) * 3];
            for (int i = 0; i < corners.length / 3; i++) {
                double[] p = SkyDome.point(Cloth.gridX(i % stride), Cloth.gridX(i / stride), facing.getStepX(), facing.getStepZ(), SkyDome.RADIUS + 3);
                for (int k = 0; k < 3; k++) {
                    corners[i * 3 + k] = (float) p[k];
                }
            }
            CORNERS[facing.get2DDataValue()] = corners;
        }
        int[] pixels = cloth(loom).pixels;
        for (int i = 0; i < pixels.length; i++) {
            if (pixels[i] != 0) {
                int corner = i / Cloth.WIDTH * stride + i % Cloth.WIDTH;
                corner(pose, out, corners, corner, pixels[i]);
                corner(pose, out, corners, corner + 1, pixels[i]);
                corner(pose, out, corners, corner + stride + 1, pixels[i]);
                corner(pose, out, corners, corner + stride, pixels[i]);
            }
        }
    }

    /** Kleine weiße Punkte, jeder viel kleiner als ein Bildpunkt des Tuchs. */
    private static void glints(LoomBlockEntity loom, PoseStack.Pose pose, VertexConsumer out, float time) {
        int[] pixels = cloth(loom).pixels;
        double half = 0.11 / Cloth.DETAIL;
        for (int i = 0; i < pixels.length; i++) {
            int glint = pixels[i] == 0 ? 0 : Cloth.glint(i);
            if (glint == 0) {
                continue;
            }
            float twinkle = 0.75f + 0.25f * (float) Math.sin(time * 0.05 + i * 2.4);
            double x = Cloth.gridX(i % Cloth.WIDTH + 0.5);
            double y = Cloth.gridX(i / Cloth.WIDTH + 0.5);
            double size = half * (glint > 200 ? 1.7 : 1);
            int color = Draw.argb(0xDDE6FF, glint / 255f * twinkle);
            for (int k = 0; k < 4; k++) {
                Vec3 p = point(loom, x + (k == 0 || k == 3 ? -size : size), y + (k < 2 ? -size : size), SkyDome.RADIUS + 2);
                Draw.vertex(pose, out, p.x, p.y, p.z, color);
            }
        }
    }

    private static void corner(PoseStack.Pose pose, VertexConsumer out, float[] corners, int index, int argb) {
        out.addVertex(pose, corners[index * 3], corners[index * 3 + 1], corners[index * 3 + 2]).setColor(argb);
    }

    @Override
    public boolean shouldRenderOffScreen(LoomBlockEntity loom) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return VIEW_DISTANCE;
    }

    @Override
    public AABB getRenderBoundingBox(LoomBlockEntity loom) {
        return new AABB(loom.getBlockPos()).inflate(SkyDome.RADIUS + 6);
    }
}
