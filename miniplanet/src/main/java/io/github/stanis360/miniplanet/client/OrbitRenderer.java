package io.github.stanis360.miniplanet.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.stanis360.miniplanet.PlanetConfig;
import io.github.stanis360.miniplanet.block.OrbitBlockEntity;
import io.github.stanis360.miniplanet.item.MoonItem;
import io.github.stanis360.miniplanet.item.MoonType;
import io.github.stanis360.miniplanet.logic.OrbitMath;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Zeichnet Monde und Ring um den Planeten des verbundenen Ankers. */
final class OrbitRenderer implements BlockEntityRenderer<OrbitBlockEntity> {
    private static final Block[] ASTEROIDS = {Blocks.STONE, Blocks.ANDESITE, Blocks.DRIPSTONE_BLOCK, Blocks.SMOOTH_SANDSTONE, Blocks.STONE, Blocks.TUFF, Blocks.IRON_ORE, Blocks.GOLD_ORE, Blocks.PACKED_ICE};
    private static final double RING_INNER = 10;
    private static final double RING_OUTER = 13;
    private static final float PLANET_SHADOW = 7;
    private static final int[] GLOW = {0xBFE4FF, 0xFF7A3C, 0xB6E88A, 0xD2A6FF};
    private static final int ROCKS_PER_SEGMENT = 24;
    /** Reihen vom Rand nach innen: Halbmesser, Deckkraft und Farbe des Ringstaubs. */
    static final float[][] DUST = {{9.6f, 0}, {10.0f, 0.34f}, {10.7f, 0.42f}, {10.9f, 0.08f}, {11.1f, 0.4f}, {12.2f, 0.5f}, {12.5f, 0.1f}, {12.7f, 0.3f}, {13.4f, 0}};
    static final int[] DUST_COLORS = {0xB9A58A, 0xCDB998, 0xD9C8A8, 0x8C7F70, 0xBFAE94, 0xE3D5B8, 0x8C7F70, 0xAFA190, 0xA09484};

    @Override
    public void render(OrbitBlockEntity orbit, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        BlockPos anchor = orbit.anchorPos();
        if (anchor == null || orbit.getLevel() == null || orbit.status() == OrbitBlockEntity.Status.TIER_TOO_LOW
                || orbit.status() == OrbitBlockEntity.Status.OCCUPIED) {
            return;
        }
        double time = orbit.getLevel().getGameTime() % 1_728_000 + partialTick;
        float daylight = Glow.daylight(orbit.getLevel(), partialTick);
        BlockPos offset = anchor.above(PlanetConfig.PLANET_HEIGHT.get()).subtract(orbit.getBlockPos());
        pose.pushPose();
        pose.translate(offset.getX() + 0.5, offset.getY() + 0.5, offset.getZ() + 0.5);
        for (int i = 0; i < OrbitBlockEntity.MOONS; i++) {
            if (!orbit.moon(i).isEmpty()) {
                renderMoon(pose, buffers, orbit.moon(i), i, time);
            }
        }
        renderRing(pose, buffers, orbit.items().getStackInSlot(OrbitBlockEntity.RING_SLOT).getCount(), time, daylight);
        pose.popPose();
    }

    private static void renderMoon(PoseStack pose, MultiBufferSource buffers, ItemStack stack, int slot, double time) {
        MoonType type = OrbitBlockEntity.type(stack);
        int level = MoonItem.data(stack).level();
        pose.pushPose();
        pose.mulPose(Axis.ZP.rotationDegrees(8 + 5 * slot));
        pose.mulPose(Axis.YP.rotationDegrees((float) (time * (0.35 - 0.05 * slot) % 360) + 90 * slot));
        pose.translate(15.5 + slot * 1.8, 0, 0);
        float size = 1.1f + 0.28f * level;
        Glow.halo(pose, buffers, GlowTypes.HAZE, size, size * 1.7f, GLOW[type.ordinal()], 0.45f);
        pose.mulPose(Axis.YP.rotationDegrees((float) (time * 0.8 % 360)));
        VoxelBall.draw(pose, buffers, Landscapes.moon(type), size, VoxelBall.DAYLIGHT, type == MoonType.EMBER ? 0.6f : 0.55f, 0xFFFFFF, type == MoonType.EMBER ? LightTexture.FULL_BRIGHT : VoxelBall.SKY_LIT);
        pose.popPose();
    }

    private static void renderRing(PoseStack pose, MultiBufferSource buffers, int segments, double time, float daylight) {
        if (segments == 0) {
            return;
        }
        Vector3f center = pose.last().pose().transformPosition(new Vector3f());
        pose.pushPose();
        pose.mulPose(Axis.ZP.rotationDegrees(-16));
        pose.mulPose(Axis.YP.rotationDegrees((float) (time * 0.12 % 360)));
        float full = segments / (float) OrbitMath.MAX_RING_SEGMENTS;
        for (int i = 0; i + 1 < DUST.length; i++) {
            Glow.band(pose, buffers, GlowTypes.HAZE, DUST[i][0], DUST[i + 1][0], Glow.argb(DUST[i][1] * full, VoxelBall.shade(DUST_COLORS[i], daylight)),
                    Glow.argb(DUST[i + 1][1] * full, VoxelBall.shade(DUST_COLORS[i + 1], daylight)), false);
        }
        int rocks = segments * ROCKS_PER_SEGMENT;
        Vector3f place = new Vector3f();
        for (int i = 0; i < rocks; i++) {
            // Feste Pseudozufallswerte je Brocken, damit der Ring beim Drehen nicht flimmert.
            int hash = i * 0x9E3779B9;
            hash = (hash ^ hash >>> 15) * 0x2C1B3C6D;
            hash ^= hash >>> 13;
            double angle = (i + (hash >>> 24) / 255.0) * Math.PI * 2 / rocks;
            double r = RING_INNER + (RING_OUTER - RING_INNER) * ((hash & 255) / 255.0);
            // Die meisten Brocken sind klein, nur wenige groß.
            float big = (hash >>> 16 & 255) / 255f;
            float size = 0.12f + 0.4f * big * big * big;
            pose.pushPose();
            pose.translate(Math.cos(angle) * r, ((hash >>> 8 & 255) / 255.0 - 0.5) * 0.35, Math.sin(angle) * r);
            pose.last().pose().transformPosition(place.zero()).sub(center);
            pose.mulPose(new Quaternionf().rotateAxis((float) (hash % 360 + time * 0.02 * (hash >> 5 & 3)), 0.6f, 0.8f, 0));
            VoxelBall.cube(pose, buffers, ASTEROIDS[Math.floorMod(hash >> 10, ASTEROIDS.length)], size, VoxelBall.DAYLIGHT, 0.5f, planetShadow(place), VoxelBall.SKY_LIT);
            pose.popPose();
        }
        pose.popPose();
    }

    /** Hinter dem Planeten, vom Licht aus gesehen, liegt der Ring im Schatten. */
    private static float planetShadow(Vector3f place) {
        float along = place.dot(VoxelBall.DAYLIGHT);
        return along < 0 && place.lengthSquared() - along * along < PLANET_SHADOW * PLANET_SHADOW ? 0.15f : 1;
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
