package io.github.stanis360.miniplanet.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.stanis360.miniplanet.PlanetConfig;
import io.github.stanis360.miniplanet.block.OrbitBlockEntity;
import io.github.stanis360.miniplanet.item.MoonItem;
import io.github.stanis360.miniplanet.item.MoonType;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

/** Zeichnet Monde und Ring um den Planeten des verbundenen Ankers. */
final class OrbitRenderer implements BlockEntityRenderer<OrbitBlockEntity> {
    private static final Block[] ASTEROIDS = {Blocks.STONE, Blocks.DEEPSLATE, Blocks.IRON_ORE, Blocks.GOLD_ORE, Blocks.COPPER_ORE, Blocks.DEEPSLATE_DIAMOND_ORE, Blocks.TUFF};
    private static final double RING_INNER = 10;
    private static final double RING_OUTER = 12.5;
    private static final int ROCKS_PER_SEGMENT = 9;

    @Override
    public void render(OrbitBlockEntity orbit, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        BlockPos anchor = orbit.anchorPos();
        if (anchor == null || orbit.getLevel() == null || orbit.status() == OrbitBlockEntity.Status.TIER_TOO_LOW
                || orbit.status() == OrbitBlockEntity.Status.OCCUPIED) {
            return;
        }
        double time = orbit.getLevel().getGameTime() % 1_728_000 + partialTick;
        BlockPos offset = anchor.above(PlanetConfig.PLANET_HEIGHT.get()).subtract(orbit.getBlockPos());
        pose.pushPose();
        pose.translate(offset.getX() + 0.5, offset.getY() + 0.5, offset.getZ() + 0.5);
        for (int i = 0; i < OrbitBlockEntity.MOONS; i++) {
            if (!orbit.moon(i).isEmpty()) {
                renderMoon(pose, buffers, orbit.moon(i), i, time);
            }
        }
        renderRing(pose, buffers, orbit.items().getStackInSlot(OrbitBlockEntity.RING_SLOT).getCount(), time);
        pose.popPose();
    }

    private static void renderMoon(PoseStack pose, MultiBufferSource buffers, ItemStack stack, int slot, double time) {
        MoonType type = OrbitBlockEntity.type(stack);
        int level = MoonItem.data(stack).level();
        pose.pushPose();
        pose.mulPose(Axis.ZP.rotationDegrees(8 + 5 * slot));
        pose.mulPose(Axis.YP.rotationDegrees((float) (time * (0.35 - 0.05 * slot) % 360) + 90 * slot));
        pose.translate(15.5 + slot * 1.8, 0, 0);
        pose.mulPose(Axis.YP.rotationDegrees((float) (time * 0.8 % 360)));
        Shapes3D.blockBall(pose, buffers, level >= 4 ? 3 : 2, 0.4f + 0.06f * level,
                c -> (Math.floorMod(c.x() * 31 + c.y() * 17 + c.z() * 7, 5) == 0 ? type.accent : type.main).defaultBlockState());
        pose.popPose();
    }

    private static void renderRing(PoseStack pose, MultiBufferSource buffers, int segments, double time) {
        if (segments == 0) {
            return;
        }
        pose.pushPose();
        pose.mulPose(Axis.ZP.rotationDegrees(-16));
        pose.mulPose(Axis.YP.rotationDegrees((float) (time * 0.12 % 360)));
        int rocks = segments * ROCKS_PER_SEGMENT;
        for (int i = 0; i < rocks; i++) {
            // Feste Pseudozufallswerte je Brocken, damit der Ring beim Drehen nicht flimmert.
            int hash = i * 0x9E3779B9;
            hash ^= hash >>> 15;
            double angle = i * Math.PI * 2 / rocks;
            double r = RING_INNER + (RING_OUTER - RING_INNER) * ((hash & 255) / 255.0);
            pose.pushPose();
            pose.translate(Math.cos(angle) * r, ((hash >> 8 & 255) / 255.0 - 0.5) * 0.7, Math.sin(angle) * r);
            pose.mulPose(Axis.of(new org.joml.Vector3f(0.6f, 0.8f, 0)).rotationDegrees(hash & 1023));
            Shapes3D.block(pose, buffers, ASTEROIDS[Math.floorMod(hash >> 16, ASTEROIDS.length)].defaultBlockState(), 0.35f + (hash >> 24 & 15) / 30f);
            pose.popPose();
        }
        pose.popPose();
    }

    @Override
    public boolean shouldRenderOffScreen(OrbitBlockEntity orbit) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return Beam.VIEW_DISTANCE;
    }

    @Override
    public AABB getRenderBoundingBox(OrbitBlockEntity orbit) {
        BlockPos anchor = orbit.anchorPos();
        return anchor == null ? new AABB(orbit.getBlockPos())
                : new AABB(anchor.above(PlanetConfig.PLANET_HEIGHT.get())).inflate(24);
    }
}
