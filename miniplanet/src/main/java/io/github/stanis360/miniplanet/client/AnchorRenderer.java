package io.github.stanis360.miniplanet.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.stanis360.miniplanet.PlanetConfig;
import io.github.stanis360.miniplanet.block.AnchorBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class AnchorRenderer implements BlockEntityRenderer<AnchorBlockEntity> {
    private static final int COLOR = 0xFF6BE6FF;
    private static final float CLOUDS_FROM = 0.7f;
    private static final int CLOUDS_MIN_RADIUS = 4;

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
        pose.pushPose();
        pose.translate(0.5, PlanetConfig.PLANET_HEIGHT.get() + 0.5, 0.5);
        renderAir(anchor, partialTick, pose, buffers, (float) grownRadius);
        pose.popPose();
    }

    /** Dunstrand in der Farbe des Klimas und Wolken, sobald der Planet fast ausgewachsen ist. */
    private static void renderAir(AnchorBlockEntity anchor, float partialTick, PoseStack pose, MultiBufferSource buffers, float radius) {
        double time = anchor.getLevel().getGameTime() % 1_728_000 + partialTick;
        double heat = anchor.isGrownMixed() ? 0 : anchor.grownHeat();
        float daylight = Glow.daylight(anchor.getLevel(), partialTick);
        int air = anchor.isGrownMixed() ? Landscapes.shimmer(time) : heat < 15 ? 0xCFEAFF : heat < 45 ? 0x7CC0FF : heat < 70 ? 0xFFC890 : 0xFF6A2A;
        float grown = anchor.grownCells() / (float) anchor.cellCount();
        Glow.halo(pose, buffers, GlowTypes.HAZE, radius + 0.4f, radius + 1 + 3 * grown, heat < 70 ? VoxelBall.shade(air, daylight) : air, 0.5f * grown);
        float density = Math.clamp((grown - CLOUDS_FROM) / 0.2f, 0, 1);
        if (density > 0 && !Clouds.isCovered(anchor.getBlockPos()) && anchor.radius() >= CLOUDS_MIN_RADIUS) {
            pose.mulPose(Axis.YP.rotationDegrees((float) (time * 0.06 % 360)));
            Clouds.draw(pose, buffers, anchor.radius(), VoxelBall.shade(heat < 70 ? 0xFFFFFF : 0x5A4A48, daylight * daylight), density * (heat < 70 ? 0.6f : 0.7f));
        }
    }

    /** Der Kern glüht beim Zusammenfallen auf, dann rast eine Leuchtwelle nach außen und verblasst. */
    private static void renderNova(AnchorBlockEntity anchor, float partialTick, PoseStack pose, MultiBufferSource buffers) {
        float left = anchor.ticksToFlash(partialTick);
        pose.pushPose();
        pose.translate(0.5, PlanetConfig.PLANET_HEIGHT.get() + 0.5, 0.5);
        if (left > 0) {
            NovaEffect.collapse(pose, buffers, 1 - left / AnchorBlockEntity.NOVA_COLLAPSE, left, anchor.radius());
        } else {
            NovaEffect.burst(pose, buffers, Math.clamp(-left / AnchorBlockEntity.NOVA_AFTERGLOW, 0, 1));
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
        return new AABB(anchor.getBlockPos()).expandTowards(0, PlanetConfig.PLANET_HEIGHT.get(), 0).inflate(anchor.isNova() ? NovaEffect.RANGE : anchor.radius() + 5);
    }
}
