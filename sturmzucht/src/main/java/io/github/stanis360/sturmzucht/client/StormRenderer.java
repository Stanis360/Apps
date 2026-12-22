package io.github.stanis360.sturmzucht.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.stanis360.sturmzucht.StormConfig;
import io.github.stanis360.sturmzucht.Sturmzucht;
import io.github.stanis360.sturmzucht.block.KettleBlockEntity;
import io.github.stanis360.sturmzucht.logic.StormMath;
import java.util.Random;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Zeichnet Wolke, Rüssel und Blitze. Es stehen keine echten Blöcke am Himmel, darum kann man hindurchbauen. */
final class StormRenderer implements BlockEntityRenderer<KettleBlockEntity> {
    private static final RenderType CLOUD = RenderType.entitySolid(Sturmzucht.id("textures/entity/cloud.png"));
    private static final int VIEW_DISTANCE = 192;
    private static final int REACH = 24;
    private static final int BOLT_TICKS = 7;
    private static final int SPARKS = 4;
    private static final float SPARK_TICKS = 14;
    private static final float KETTLE_TOP = 0.9f;
    private static final int[] FUNNEL_COLORS = {StormMesh.GREY, StormMesh.SLATE, StormMesh.WHITE, StormMesh.GLOW, StormMesh.SLATE};

    @Override
    public void render(KettleBlockEntity kettle, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Level level = kettle.getLevel();
        int stage = kettle.stage();
        if (level == null || stage == 0) {
            return;
        }
        StormMesh mesh = StormMesh.stage(stage);
        double inStage = kettle.size() / StormMath.SIZE_PER_STAGE - (stage - 1);
        float scale = (float) (stage == 1 ? 0.35 + 0.65 * inStage : 0.75 + 0.25 * inStage);
        float height = StormConfig.STORM_HEIGHT.get();
        // Nach einem Tag springt die Zeit für Kommazahlen sonst sichtbar.
        float time = level.getGameTime() % 24000 + partialTick;
        if (StormConfig.SHOW_STORM.get()) {
            storm(kettle, mesh, pose, buffers, stage, scale, height, time);
        }
        bolts(kettle, pose, buffers, height - mesh.bottom * scale, mesh.radius * scale, level.getGameTime() + partialTick);
    }

    private static void storm(KettleBlockEntity kettle, StormMesh mesh, PoseStack pose, MultiBufferSource buffers, int stage,
                              float scale, float height, float time) {
        int skyLight = LevelRenderer.getLightColor(kettle.getLevel(), kettle.getBlockPos().above((int) height));

        pose.pushPose();
        pose.translate(0.5, height, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(stage < 3 ? (float) Math.sin(time * 0.01) * 6 : time * -0.45f));
        pose.scale(scale, scale, scale);
        mesh.draw(pose.last(), buffers.getBuffer(CLOUD), skyLight);
        pose.popPose();
        if (stage == StormMath.MAX_TIER) {
            eternal(pose, buffers, scale, height, time, skyLight);
        }

        if (stage >= 3) {
            float top = height - mesh.bottom * scale + 0.5f;
            funnel(pose, buffers.getBuffer(CLOUD), top, (stage == 3 ? 4.4f : 5.4f) * scale, time, skyLight);
            if (stage == StormMath.MAX_TIER) {
                strands(pose, buffers.getBuffer(CLOUD), top, 5.4f * scale, time);
            }
        }
    }

    /** Obere Scheiben und Kern des Ewigen Sturms, dazu Funken vom Kern in die Scheiben. */
    private static void eternal(PoseStack pose, MultiBufferSource buffers, float scale, float height, float time, int light) {
        pose.pushPose();
        pose.translate(0.5, height, 0.5);
        pose.scale(scale, scale, scale);
        for (StormMesh.Layer layer : StormMesh.ETERNAL) {
            pose.pushPose();
            pose.translate(0, layer.y(), 0);
            pose.mulPose(Axis.YP.rotationDegrees(time * layer.speed()));
            layer.mesh().draw(pose.last(), buffers.getBuffer(CLOUD), light);
            pose.popPose();
        }
        for (int i = 0; i < SPARKS; i++) {
            float shifted = time + i * SPARK_TICKS / (float) SPARKS;
            Random random = new Random((long) (shifted / SPARK_TICKS) * 31 + i);
            double angle = random.nextDouble() * Math.PI * 2;
            double reach = 8 + random.nextDouble() * 5;
            float y = i % 2 == 0 ? 4 : 10.5f;
            path(pose, buffers.getBuffer(RenderType.lightning()), new Vec3(0, y, 0),
                    new Vec3(Math.cos(angle) * reach, y + 1, Math.sin(angle) * reach), random, 0x8FC8FF, 1 - shifted % SPARK_TICKS / SPARK_TICKS, 1);
        }
        pose.popPose();
    }

    /** Ringe aus Würfeln, die unten schnell und oben langsam kreisen. */
    private static void funnel(PoseStack pose, VertexConsumer out, float top, float topRadius, float time, int light) {
        int ring = 0;
        for (float y = KETTLE_TOP; y < top; y += 0.5f, ring++) {
            float f = (y - KETTLE_TOP) / (top - KETTLE_TOP);
            float radius = funnelRadius(f, topRadius);
            int count = Math.max(4, Math.round(radius * 5));
            pose.pushPose();
            pose.translate(0.5 + swayX(f, y, time), y, 0.5 + swayZ(f, y, time));
            pose.mulPose(Axis.YP.rotation(-time * 0.5f / (radius + 0.8f) + ring * 0.9f));
            for (int i = 0; i < count; i++) {
                int hash = Math.floorMod(ring * 31 + i * 17 + ring * i, 11);
                if (hash == 0) {
                    continue;
                }
                double angle = Math.PI * 2 * i / count;
                int color = FUNNEL_COLORS[hash % FUNNEL_COLORS.length];
                StormMesh.cube(pose.last(), out, (float) Math.cos(angle) * radius, hash * 0.03f, (float) Math.sin(angle) * radius,
                        0.4f + 0.55f * f + hash * 0.015f, color, color == StormMesh.GLOW ? LightTexture.FULL_BRIGHT : light);
            }
            pose.popPose();
        }
    }

    /** Zwei leuchtende Bänder, die sich um den Rüssel des Ewigen Sturms winden. */
    private static void strands(PoseStack pose, VertexConsumer out, float top, float topRadius, float time) {
        for (float y = KETTLE_TOP; y < top; y += 0.2f) {
            float f = (y - KETTLE_TOP) / (top - KETTLE_TOP);
            float radius = funnelRadius(f, topRadius) + 0.3f + 0.2f * f;
            for (int side = 0; side < 2; side++) {
                double angle = y * 0.8 + side * Math.PI - time * 0.12;
                StormMesh.cube(pose.last(), out, 0.5f + swayX(f, y, time) + (float) Math.cos(angle) * radius, y,
                        0.5f + swayZ(f, y, time) + (float) Math.sin(angle) * radius, 0.25f + 0.45f * f,
                        side == 0 ? StormMesh.CORE : StormMesh.CORE_BLUE, LightTexture.FULL_BRIGHT);
            }
        }
    }

    private static float funnelRadius(float f, float topRadius) {
        return 0.35f + (topRadius - 0.35f) * (float) Math.pow(f, 1.8);
    }

    private static float swayX(float f, float y, float time) {
        return (float) Math.sin(time * 0.05 + y * 0.35) * 0.6f * (1 - f) * f * 3;
    }

    private static float swayZ(float f, float y, float time) {
        return (float) Math.cos(time * 0.04 + y * 0.3) * 0.6f * (1 - f) * f * 3;
    }

    private static void bolts(KettleBlockEntity kettle, PoseStack pose, MultiBufferSource buffers, float bottom, float cloudRadius, float now) {
        for (KettleBlockEntity.Bolt bolt : kettle.bolts()) {
            float age = now - bolt.born();
            if (age < 0 || age > BOLT_TICKS) {
                continue;
            }
            float fade = (1 - age / BOLT_TICKS) * (((int) age & 1) == 0 ? 1 : 0.6f);
            Random random = new Random(bolt.seed());
            Vec3 end = Vec3.atBottomCenterOf(bolt.target().subtract(kettle.getBlockPos())).add(0, bolt.caught() ? 1.95 : 0, 0);
            double distance = Math.sqrt(end.x * end.x + end.z * end.z);
            double pull = Math.min(1, cloudRadius * 0.7 / Math.max(0.1, distance));
            Vec3 start = new Vec3(end.x * pull + random.nextDouble() * 2 - 1, bottom + 1, end.z * pull + random.nextDouble() * 2 - 1);
            int color = bolt.caught() ? 0x8FC8FF : 0xFFB070;
            path(pose, buffers.getBuffer(RenderType.lightning()), start, end, random, color, fade, 2);
        }
    }

    private static void path(PoseStack pose, VertexConsumer out, Vec3 start, Vec3 end, Random random, int color, float fade, int branches) {
        int steps = Math.max(3, (int) (start.distanceTo(end) / 1.6));
        Vec3 from = start;
        for (int i = 1; i <= steps; i++) {
            Vec3 to = start.lerp(end, i / (double) steps);
            if (i < steps) {
                to = to.add((random.nextDouble() - 0.5) * 1.6, (random.nextDouble() - 0.5) * 0.5, (random.nextDouble() - 0.5) * 1.6);
            }
            segment(pose, out, from, to, 0.24f, color, fade * 0.4f);
            segment(pose, out, from, to, 0.08f, 0xFFFFFF, fade);
            if (branches > 0 && random.nextInt(4) == 0) {
                Vec3 tip = to.add((random.nextDouble() - 0.5) * 5, -1.5 - random.nextDouble() * 2, (random.nextDouble() - 0.5) * 5);
                path(pose, out, to, tip, random, color, fade * 0.6f, 0);
                branches--;
            }
            from = to;
        }
    }

    /** Vier Seiten um die Strecke, damit der Blitz aus jeder Richtung gleich dick aussieht. */
    private static void segment(PoseStack pose, VertexConsumer out, Vec3 a, Vec3 b, float width, int color, float alpha) {
        Vec3 along = b.subtract(a).normalize();
        Vec3 side = along.cross(Math.abs(along.y) > 0.9 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize().scale(width);
        Vec3 other = along.cross(side.normalize()).scale(width);
        Vec3[] corners = {side.add(other), side.subtract(other), side.scale(-1).subtract(other), other.subtract(side)};
        int argb = (int) (Math.clamp(alpha, 0, 1) * 255) << 24 | color;
        PoseStack.Pose last = pose.last();
        for (int i = 0; i < 4; i++) {
            vertex(last, out, a.add(corners[i]), argb);
            vertex(last, out, b.add(corners[i]), argb);
            vertex(last, out, b.add(corners[(i + 1) % 4]), argb);
            vertex(last, out, a.add(corners[(i + 1) % 4]), argb);
        }
    }

    private static void vertex(PoseStack.Pose pose, VertexConsumer out, Vec3 p, int argb) {
        out.addVertex(pose, (float) p.x, (float) p.y, (float) p.z).setColor(argb);
    }

    @Override
    public boolean shouldRenderOffScreen(KettleBlockEntity kettle) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return VIEW_DISTANCE;
    }

    @Override
    public AABB getRenderBoundingBox(KettleBlockEntity kettle) {
        return new AABB(kettle.getBlockPos()).inflate(REACH, 12, REACH).expandTowards(0, StormConfig.STORM_HEIGHT.get() + 14, 0);
    }
}
