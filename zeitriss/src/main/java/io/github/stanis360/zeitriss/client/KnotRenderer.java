package io.github.stanis360.zeitriss.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.stanis360.zeitriss.Zeitriss;
import io.github.stanis360.zeitriss.block.AnchorBlockEntity;
import io.github.stanis360.zeitriss.entity.KnotEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Ein leuchtender Knoten aus drei drehenden Rahmen, dazu ein Kreis, der bis zum Platzen abläuft. */
final class KnotRenderer extends EntityRenderer<KnotEntity> {
    KnotRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(KnotEntity knot, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        float time = knot.tickCount + partial;
        float life = knot.progress();
        int tint = RiftTypes.mix(knot.color(), 0xFF3A20, life * life);
        float beat = 1 + (0.06f + 0.14f * life) * Mth.sin(time * (0.25f + 0.6f * life));
        VertexConsumer solid = buffers.getBuffer(RiftTypes.SOLID);
        pose.pushPose();
        pose.translate(0, knot.getBbHeight() / 2, 0);
        pose.pushPose();
        pose.scale(1.5f * beat, 1.5f * beat, 1.5f * beat);
        pose.mulPose(Axis.YP.rotationDegrees(time * 5));
        pose.mulPose(Axis.XP.rotationDegrees(45));
        RiftTypes.cube(pose.last(), solid, 0, 0, 0, 0.11f, 0xFFFFFFFF);
        for (int i = 0; i < 3; i++) {
            pose.mulPose(Axis.of(new org.joml.Vector3f(i == 0 ? 1 : 0, i == 1 ? 1 : 0, i == 2 ? 1 : 0)).rotationDegrees(time * (3 + i) + i * 60));
            hoop(pose.last(), solid, 0.24f + 0.06f * i, 0.028f, 0xFF000000 | RiftTypes.mix(tint, 0xFFFFFF, 0.15 * i));
        }
        pose.popPose();
        VertexConsumer glow = buffers.getBuffer(RiftTypes.GLOW);
        RiftTypes.cube(pose.last(), glow, 0, 0, 0, 0.42f * beat, RiftTypes.color(tint, 0.25));
        pose.pushPose();
        pose.mulPose(entityRenderDispatcher.cameraOrientation());
        int left = (int) Math.ceil(24 * (1 - life));
        for (int i = 0; i < 24; i++) {
            float a = Mth.HALF_PI - Mth.TWO_PI * i / 24;
            RiftTypes.cube(pose.last(), glow, Mth.cos(a) * 0.78f, Mth.sin(a) * 0.78f, 0, i < left ? 0.024f : 0.01f, RiftTypes.color(i < left ? 0xFFFFFF : tint, i < left ? 0.95 : 0.4));
        }
        pose.popPose();
        // Ein Faden verbindet den Knoten mit dem Riss.
        if (knot.level().getBlockEntity(knot.anchor()) instanceof AnchorBlockEntity anchor) {
            Vec3 to = anchor.riftCenter().subtract(knot.getPosition(partial)).subtract(0, knot.getBbHeight() / 2, 0);
            Vec3 last = Vec3.ZERO;
            for (int i = 1; i <= 8; i++) {
                double t = i / 8.0;
                Vec3 next = to.scale(t).add(0, Math.sin(t * Math.PI) * 0.4 + 0.05 * Math.sin(time * 0.4 + i), 0);
                RiftTypes.beam(pose.last(), glow, last, next, 0.022, RiftTypes.color(tint, 0.65), RiftTypes.color(tint, 0.65));
                last = next;
            }
        }
        pose.popPose();
        super.render(knot, yaw, partial, pose, buffers, LightTexture.FULL_BRIGHT);
    }

    private static void hoop(PoseStack.Pose pose, VertexConsumer out, float radius, float width, int color) {
        for (int i = 0; i < 16; i++) {
            float a = Mth.TWO_PI * i / 16;
            RiftTypes.cube(pose, out, Mth.cos(a) * radius, Mth.sin(a) * radius, 0, width, color);
        }
    }

    @Override
    public ResourceLocation getTextureLocation(KnotEntity knot) {
        return Zeitriss.id("textures/block/rift_crystal.png");
    }
}
