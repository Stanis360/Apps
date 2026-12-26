package io.github.stanis360.miniplanet.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.stanis360.miniplanet.block.LaserBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class LaserRenderer implements BlockEntityRenderer<LaserBlockEntity> {
    private static final Vec3 MUZZLE = new Vec3(0.5, 0.95, 0.5);

    @Override
    public void render(LaserBlockEntity laser, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        BlockPos target = laser.beamTarget();
        if (target == null || laser.getLevel() == null) {
            return;
        }
        Vec3 end = Vec3.atCenterOf(target.subtract(laser.getBlockPos()));
        Beam.draw(pose, buffers, laser.getLevel(), partialTick, MUZZLE, end, laser.tier().color, 0.06f);
        // Glühender Einschlag und ein Schimmer an der Mündung.
        float flicker = 0.8f + 0.2f * (float) Math.sin((laser.getLevel().getGameTime() % 24000 + partialTick) * 1.3 + target.hashCode() % 7);
        Vec3 surface = end.subtract(end.subtract(MUZZLE).normalize().scale(0.8));
        glow(pose, buffers, surface, 1.5f * flicker, laser.tier().color);
        glow(pose, buffers, surface, 0.6f * flicker, 0xFFFFFF);
        glow(pose, buffers, MUZZLE, 0.45f, laser.tier().color);
    }

    private static void glow(PoseStack pose, MultiBufferSource buffers, Vec3 at, float radius, int color) {
        pose.pushPose();
        pose.translate(at.x, at.y, at.z);
        Glow.spark(pose, buffers, radius, color, 0.9f);
        pose.popPose();
    }

    @Override
    public boolean shouldRenderOffScreen(LaserBlockEntity laser) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return Beam.VIEW_DISTANCE;
    }

    @Override
    public AABB getRenderBoundingBox(LaserBlockEntity laser) {
        AABB box = new AABB(laser.getBlockPos());
        BlockPos target = laser.beamTarget();
        return target == null ? box : box.minmax(new AABB(target));
    }
}
