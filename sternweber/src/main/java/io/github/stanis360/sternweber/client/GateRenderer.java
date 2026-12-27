package io.github.stanis360.sternweber.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.stanis360.sternweber.block.GateBlockEntity;
import io.github.stanis360.sternweber.logic.StarColor;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

/** Ring und Wirbel eines Sternentors. */
final class GateRenderer implements BlockEntityRenderer<GateBlockEntity> {
    private static final float SCALE = 1.03f / 16;
    private static final int RESOLUTION = 26;
    /** Weiter weg reicht ein gröberes Bild. */
    private static final double COARSE_DISTANCE = 32;
    private static final Map<BeastModel.Part, Matrix4f> STILL = Map.of(BeastModel.Part.BODY, new Matrix4f());

    @Override
    public void render(GateBlockEntity gate, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        StarColor color = gate.color();
        float time = gate.getLevel() == null ? 0 : gate.getLevel().getGameTime() % 24000 + partialTick;
        float yaw = -gate.facing().toYRot();
        Minecraft minecraft = Minecraft.getInstance();
        Quaternionf camera = Axis.YP.rotationDegrees(-yaw).mul(minecraft.getEntityRenderDispatcher().cameraOrientation(), new Quaternionf());
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(yaw));
        if (color != null) {
            Vec3 eye = minecraft.gameRenderer.getMainCamera().getPosition();
            vortex(pose, buffers.getBuffer(Draw.CLOTH), color, time, eye.distanceTo(Vec3.atCenterOf(gate.getBlockPos())) > COARSE_DISTANCE);
        }
        BeastModel ring = BeastModel.gate();
        pose.pushPose();
        pose.scale(SCALE, SCALE, SCALE);
        ring.draw(pose.last(), buffers.getBuffer(RenderType.entityCutoutNoCull(ring.texture())), STILL);
        pose.popPose();
        int rgb = color == null ? 0x8890B0 : color.rgb;
        for (int i = 0; i < 4; i++) {
            double angle = Math.PI / 2 * i;
            pose.pushPose();
            pose.translate(Math.cos(angle) * 38 * SCALE, (38 + Math.sin(angle) * 38) * SCALE, 0);
            for (int side = -1; side <= 1; side += 2) {
                pose.pushPose();
                pose.translate(0, 0, side * 5.8 * SCALE);
                if (color != null && i < 3) {
                    Draw.halo(pose, buffers.getBuffer(Draw.GLOW), camera, 0.3f * (1 + 0.1f * (float) Math.sin(time * 0.1 + i * 2)), rgb, 0.9f);
                }
                SkyRenderer.star(pose, buffers.getBuffer(Draw.SOLID), 0.1f, rgb, time * 2 + i * 40);
                pose.popPose();
            }
            pose.popPose();
        }
        if (color != null) {
            pose.pushPose();
            pose.translate(0, GateBlockEntity.CENTER, 0);
            Draw.halo(pose, buffers.getBuffer(Draw.GLOW), camera, 2.2f, rgb, 0.4f);
            pose.popPose();
        }
        pose.popPose();
    }

    /** Ein langsamer Wirbel aus Sternenstaub, in Bildpunkten wie der Rest von Minecraft. */
    private static void vortex(PoseStack pose, VertexConsumer out, StarColor color, float time, boolean coarse) {
        int half = coarse ? RESOLUTION / 2 : RESOLUTION;
        double pixel = GateBlockEntity.RADIUS / half;
        double detail = coarse ? 2 : 1;
        int dark = Draw.mix(0x120A24, color.rgb, 0.12f);
        int bright = Draw.mix(color.rgb, 0xFFE8C0, 0.35f);
        int star = Draw.mix(color.rgb, Draw.WHITE, 0.8f);
        PoseStack.Pose last = pose.last();
        for (int x = -half; x < half; x++) {
            for (int y = -half; y < half; y++) {
                double cx = (x + 0.5) * pixel;
                double cy = (y + 0.5) * pixel;
                double distance = Math.sqrt(cx * cx + cy * cy);
                if (distance > GateBlockEntity.RADIUS) {
                    continue;
                }
                int hash = hash((int) (x * detail), (int) (y * detail));
                double wave = 0.5 + 0.5 * Math.sin((Math.atan2(cy, cx) + distance * 1.6) * 3 + time * 0.03 + Math.sin(distance * 4) * 0.7);
                wave = wave * 0.7 + 0.3 * (hash % 100 / 100.0);
                int rgb = Draw.mix(dark, color.rgb, (float) Math.min(1, wave * (0.35 + distance * 0.33)));
                if (wave > 0.8) {
                    rgb = Draw.mix(rgb, bright, 0.5f);
                }
                if (hash / 100 % 41 == 0) {
                    rgb = Draw.mix(rgb, star, 0.65f + 0.35f * (float) Math.sin(time * 0.08 + hash % 63));
                }
                int argb = 0xF4000000 | rgb;
                double x0 = x * pixel;
                double y0 = GateBlockEntity.CENTER + y * pixel;
                Draw.vertex(last, out, x0, y0, 0, argb);
                Draw.vertex(last, out, x0 + pixel, y0, 0, argb);
                Draw.vertex(last, out, x0 + pixel, y0 + pixel, 0, argb);
                Draw.vertex(last, out, x0, y0 + pixel, 0, argb);
            }
        }
    }

    private static int hash(int x, int y) {
        int h = x * 374761393 + y * 668265263;
        h = (h ^ h >>> 13) * 1274126177;
        return (h ^ h >>> 16) & 0x7FFFFFFF;
    }

    @Override
    public AABB getRenderBoundingBox(GateBlockEntity gate) {
        BlockPos pos = gate.getBlockPos();
        return new AABB(pos).inflate(2.5, 0, 2.5).expandTowards(0, 4.5, 0);
    }

    @Override
    public int getViewDistance() {
        return 128;
    }
}
