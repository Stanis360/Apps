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
        if (anchor.getLevel() == null || anchor.grownCells() == 0) {
            return;
        }
        // Der Strahl endet kurz im Planeten, auch wenn der noch klein ist.
        double grownRadius = Math.cbrt(anchor.grownCells() * 3 / (4 * Math.PI));
        double top = PlanetConfig.PLANET_HEIGHT.get() + 0.5 - Math.max(0, grownRadius - 0.6);
        Beam.draw(pose, buffers, anchor.getLevel(), partialTick, new Vec3(0.5, 0.9, 0.5), new Vec3(0.5, top, 0.5), COLOR, 0.09f);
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
        return new AABB(anchor.getBlockPos()).expandTowards(0, PlanetConfig.PLANET_HEIGHT.get(), 0);
    }
}
