package io.github.stanis360.sturmzucht.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.stanis360.sturmzucht.StormConfig;
import io.github.stanis360.sturmzucht.Sturmzucht;
import io.github.stanis360.sturmzucht.block.KettleBlockEntity;
import io.github.stanis360.sturmzucht.logic.StormMath;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Zeichnet Wolke, Rüssel und Blitze. Es stehen keine echten Blöcke am Himmel, darum kann man hindurchbauen. */
final class StormRenderer implements BlockEntityRenderer<KettleBlockEntity> {
    static final RenderType CLOUD = RenderType.entitySolid(Sturmzucht.id("textures/entity/cloud.png"));
    /** Der Leuchtstrahl leuchtet auch mit Shadern in seiner eigenen Farbe. Normale Flächen färbt Blocklicht dort gelblich. */
    static final RenderType EMISSIVE = RenderType.beaconBeam(Sturmzucht.id("textures/entity/cloud.png"), false);
    private static final RenderType GLOW = RenderType.eyes(Sturmzucht.id("textures/entity/glow.png"));
    private static final RenderType RAIN = RenderType.entityTranslucent(ResourceLocation.withDefaultNamespace("textures/environment/rain.png"));
    private static final int BOLT_COLOR = 0x8FC8FF;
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
            int cloudLight = brighten(LevelRenderer.getLightColor(level, kettle.getBlockPos().above((int) height)),
                    flash(kettle, level.getGameTime() + partialTick));
            storm(pose, buffers, stage, scale, height, time, cloudLight);
            if (stage >= 2 && stage < StormMath.MAX_TIER) {
                rain(pose, buffers.getBuffer(RAIN), height - mesh.bottom * scale + 1, mesh.radius * scale, time, cloudLight);
            }
            if (stage == StormMath.MAX_TIER) {
                float pulse = 0.4f + 0.08f * (float) Math.sin(time * 0.12);
                glow(pose, buffers, new Vec3(0.5, height + 17 * scale, 0.5), 11 * scale, StormMesh.CORE_BLUE, pulse);
            }
        }
        bolts(kettle, pose, buffers, height - mesh.bottom * scale, mesh.radius * scale, level.getGameTime() + partialTick);
    }

    /** Kurz nach einem Blitz wird die Wolke etwas heller, den farbigen Schein dazu zeichnet {@link #bolts}. */
    private static float flash(KettleBlockEntity kettle, float now) {
        float strongest = 0;
        for (KettleBlockEntity.Bolt bolt : kettle.bolts()) {
            float age = now - bolt.born();
            if (age >= 0) {
                strongest = Math.max(strongest, 1 - age / BOLT_TICKS);
            }
        }
        return strongest;
    }

    private static int brighten(int light, float flash) {
        return LightTexture.pack(Math.max(LightTexture.block(light), (int) (5 * flash)), LightTexture.sky(light));
    }

    /** Wolke und Rüssel ohne Blitze, auch für das Bild im Menü. */
    static void storm(PoseStack pose, MultiBufferSource buffers, int stage, float scale, float height, float time, int skyLight) {
        StormMesh mesh = StormMesh.stage(stage);
        pose.pushPose();
        pose.translate(0.5, height, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(stage < 3 ? (float) Math.sin(time * 0.01) * 6 : time * -0.45f));
        pose.scale(scale, scale, scale);
        mesh.draw(pose.last(), buffers, skyLight);
        pose.popPose();
        if (stage == StormMath.MAX_TIER) {
            eternal(pose, buffers, scale, height, time, skyLight);
        }

        if (stage >= 3) {
            float top = height - mesh.bottom * scale + 0.5f;
            float topRadius = (stage == 3 ? 4.4f : 5.4f) * scale;
            funnel(pose, buffers.getBuffer(CLOUD), top, topRadius, time, skyLight, false);
            funnel(pose, buffers.getBuffer(EMISSIVE), top, topRadius, time, skyLight, true);
            if (stage == StormMath.MAX_TIER) {
                strands(pose, buffers.getBuffer(EMISSIVE), top, topRadius, time);
            }
        }
    }

    /** Regenschleier unter der Wolke, mit der Regentextur des Spiels. */
    private static void rain(PoseStack pose, VertexConsumer out, float top, float cloudRadius, float time, int light) {
        Random random = new Random(4);
        float yaw = (float) Math.toRadians(Minecraft.getInstance().gameRenderer.getMainCamera().getYRot());
        float sideX = (float) Math.cos(yaw) * 0.5f;
        float sideZ = (float) Math.sin(yaw) * 0.5f;
        int columns = Math.min(40, (int) (cloudRadius * 3));
        for (int i = 0; i < columns; i++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double distance = cloudRadius * 0.7 * Math.sqrt(random.nextDouble());
            float x = 0.5f + (float) (Math.cos(angle) * distance);
            float z = 0.5f + (float) (Math.sin(angle) * distance);
            float u = random.nextInt(4) * 0.25f;
            float shift = -time * (0.05f + random.nextFloat() * 0.02f) + random.nextFloat();
            int color = (int) (70 + random.nextInt(60)) << 24 | 0xDCE8FF;
            PoseStack.Pose last = pose.last();
            rainVertex(last, out, x - sideX, top, z - sideZ, u, shift, color & 0xFFFFFF, light);
            rainVertex(last, out, x - sideX, top - 2, z - sideZ, u, shift + 0.125f, color, light);
            rainVertex(last, out, x + sideX, top - 2, z + sideZ, u + 0.25f, shift + 0.125f, color, light);
            rainVertex(last, out, x + sideX, top, z + sideZ, u + 0.25f, shift, color & 0xFFFFFF, light);
            rainVertex(last, out, x - sideX, top - 2, z - sideZ, u, shift + 0.125f, color, light);
            rainVertex(last, out, x - sideX, 0, z - sideZ, u, shift + top / 16, color, light);
            rainVertex(last, out, x + sideX, 0, z + sideZ, u + 0.25f, shift + top / 16, color, light);
            rainVertex(last, out, x + sideX, top - 2, z + sideZ, u + 0.25f, shift + 0.125f, color, light);
        }
    }

    private static void rainVertex(PoseStack.Pose pose, VertexConsumer out, float x, float y, float z, float u, float v, int argb, int light) {
        out.addVertex(pose, x, y, z).setColor(argb).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0, 1, 0);
    }

    /** Weicher Lichtschein, der immer zum Betrachter zeigt. */
    private static void glow(PoseStack pose, MultiBufferSource buffers, Vec3 at, float radius, int color, float strength) {
        int argb = 0xFF000000 | FastColor.ARGB32.color((int) ((color >> 16 & 255) * strength), (int) ((color >> 8 & 255) * strength),
                (int) ((color & 255) * strength));
        VertexConsumer out = buffers.getBuffer(GLOW);
        pose.pushPose();
        pose.translate(at.x, at.y, at.z);
        pose.mulPose(Minecraft.getInstance().gameRenderer.getMainCamera().rotation());
        PoseStack.Pose last = pose.last();
        for (int i = 0; i < 4; i++) {
            float x = i == 0 || i == 3 ? -1 : 1;
            float y = i < 2 ? -1 : 1;
            out.addVertex(last, x * radius, y * radius, 0).setColor(argb).setUv(x / 2 + 0.5f, 0.5f - y / 2)
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(last, 0, 1, 0);
        }
        pose.popPose();
    }

    /** Ein Blitz fürs Bild im Menü. */
    static void menuBolt(PoseStack pose, MultiBufferSource buffers, Vec3 from, Vec3 to, long seed, float fade) {
        path(pose, buffers.getBuffer(RenderType.lightning()), from, to, new Random(seed), BOLT_COLOR, fade, 0);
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
            layer.mesh().draw(pose.last(), buffers, light);
            pose.popPose();
        }
        for (int i = 0; i < SPARKS; i++) {
            float shifted = time + i * SPARK_TICKS / (float) SPARKS;
            Random random = new Random((long) (shifted / SPARK_TICKS) * 31 + i);
            double angle = random.nextDouble() * Math.PI * 2;
            double reach = 8 + random.nextDouble() * 5;
            float y = i % 2 == 0 ? 4 : 10.5f;
            path(pose, buffers.getBuffer(RenderType.lightning()), new Vec3(0, y, 0),
                    new Vec3(Math.cos(angle) * reach, y + 1, Math.sin(angle) * reach), random, BOLT_COLOR, 1 - shifted % SPARK_TICKS / SPARK_TICKS, 1);
        }
        pose.popPose();
    }

    /** Ringe aus Würfeln, die unten schnell und oben langsam kreisen. */
    private static void funnel(PoseStack pose, VertexConsumer out, float top, float topRadius, float time, int light, boolean glowing) {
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
                if ((color == StormMesh.GLOW) != glowing) {
                    continue;
                }
                float x = (float) Math.cos(angle) * radius;
                float z = (float) Math.sin(angle) * radius;
                float size = 0.4f + 0.55f * f + hash * 0.015f;
                if (glowing) {
                    StormMesh.glowingCube(pose.last(), out, x, hash * 0.03f, z, size, color);
                } else {
                    StormMesh.cube(pose.last(), out, x, hash * 0.03f, z, size, color, light);
                }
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
                StormMesh.glowingCube(pose.last(), out, 0.5f + swayX(f, y, time) + (float) Math.cos(angle) * radius, y,
                        0.5f + swayZ(f, y, time) + (float) Math.sin(angle) * radius, 0.25f + 0.45f * f,
                        side == 0 ? StormMesh.CORE : StormMesh.CORE_BLUE);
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
            glow(pose, buffers, start, 3 + cloudRadius * 0.45f, BOLT_COLOR, fade * 0.45f);
            int color = bolt.caught() ? BOLT_COLOR : 0xFFB070;
            path(pose, buffers.getBuffer(RenderType.lightning()), start, end, random, color, fade, 2);
            glow(pose, buffers, end, bolt.caught() ? 1.8f : 2.6f, color, fade * 0.9f);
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
