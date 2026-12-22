package io.github.stanis360.miniplanet.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.stanis360.miniplanet.PlanetConfig;
import io.github.stanis360.miniplanet.block.AnchorBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class AnchorRenderer implements BlockEntityRenderer<AnchorBlockEntity> {
    private static final int COLOR = 0xFF6BE6FF;

    @Override
    public void render(AnchorBlockEntity anchor, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (anchor.getLevel() == null) {
            return;
        }
        if (anchor.isNova()) {
            renderNova(anchor, partialTick, pose, buffers);
            return;
        }
        if (anchor.grownCells() == 0) {
            return;
        }
        // Der Strahl endet kurz im Planeten, auch wenn der noch klein ist.
        double grownRadius = Math.cbrt(anchor.grownCells() * 3 / (4 * Math.PI));
        double top = PlanetConfig.PLANET_HEIGHT.get() + 0.5 - Math.max(0, grownRadius - 0.6);
        Beam.draw(pose, buffers, anchor.getLevel(), partialTick, new Vec3(0.5, 0.9, 0.5), new Vec3(0.5, top, 0.5), COLOR, 0.09f);
    }

    /** Der Kern glüht beim Zusammenfallen auf, dann rast eine Leuchtwelle nach außen und verblasst. */
    private static void renderNova(AnchorBlockEntity anchor, float partialTick, PoseStack pose, MultiBufferSource buffers) {
        float left = anchor.ticksToFlash(partialTick);
        pose.pushPose();
        pose.translate(0.5, PlanetConfig.PLANET_HEIGHT.get() + 0.5, 0.5);
        if (left > 0) {
            float charge = 1 - left / AnchorBlockEntity.NOVA_COLLAPSE;
            float shake = (float) Math.sin(left * 1.7) * 0.2f * charge;
            Shapes3D.softGlow(pose, buffers, 1 + 2 * charge + shake, 2 + 5 * charge + shake, 0xFFE9A0, 0.4f + 0.6f * charge, 6);
            Shapes3D.softGlow(pose, buffers, anchor.radius() * (1.2f - 0.6f * charge), anchor.radius() * (1.6f - 0.7f * charge) + shake, 0xFF9A3C, 0.4f, 5);
        } else {
            float fade = Math.max(0, 1 + left / AnchorBlockEntity.NOVA_AFTERGLOW);
            float wave = 1 - fade;
            float front = 3 + 34 * (float) Math.sqrt(wave);
            Shapes3D.softGlow(pose, buffers, front * 0.8f, front, 0xFFE9A0, 0.7f * fade, 6);
            Shapes3D.softGlow(pose, buffers, 2 + 16 * wave, 4 + 24 * wave, 0xFF7A3C, 0.8f * fade, 8);
            Shapes3D.softGlow(pose, buffers, 3 * fade, 2 + 8 * fade, 0xFFFFFF, 1.6f * fade, 8);
        }
        pose.popPose();
    }

    @Override
    public boolean shouldRenderOffScreen(AnchorBlockEntity anchor) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return Beam.VIEW_DISTANCE;
    }

    @Override
    public AABB getRenderBoundingBox(AnchorBlockEntity anchor) {
        return new AABB(anchor.getBlockPos()).expandTowards(0, PlanetConfig.PLANET_HEIGHT.get(), 0).inflate(anchor.isNova() ? 40 : 0);
    }
}
