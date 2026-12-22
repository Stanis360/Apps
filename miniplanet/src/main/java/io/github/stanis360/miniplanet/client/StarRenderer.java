package io.github.stanis360.miniplanet.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.stanis360.miniplanet.ModContent;
import io.github.stanis360.miniplanet.block.StarBlockEntity;
import io.github.stanis360.miniplanet.item.PlanetData;
import io.github.stanis360.miniplanet.logic.PlanetShape;
import java.util.List;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Die Sonne hoch über der Wiege und die Planeten auf ihren Bahnen. */
final class StarRenderer implements BlockEntityRenderer<StarBlockEntity> {
    static final int HEIGHT = 26;
    private static final int RANGE = 34;

    @Override
    public void render(StarBlockEntity star, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (star.getLevel() == null) {
            return;
        }
        double time = star.getLevel().getGameTime() % 1_728_000 + partialTick;
        float lit = (float) star.ignition();
        if (lit <= 0) {
            return;
        }
        float blockSize = 0.25f + 0.85f * lit;
        Beam.draw(pose, buffers, star.getLevel(), partialTick, new Vec3(0.5, 0.9, 0.5), new Vec3(0.5, HEIGHT - 4 * blockSize, 0.5), 0xFFFFC44D, 0.1f);

        pose.pushPose();
        pose.translate(0.5, HEIGHT, 0.5);
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees((float) (time * 0.25 % 360)));
        Shapes3D.blockBall(pose, buffers, 4, blockSize, c -> sunBlock(c, lit).defaultBlockState());
        pose.popPose();
        if (lit >= 1) {
            renderPlanets(pose, buffers, star.planets(), time);
            float pulse = (float) Math.sin(time * 0.06) * 0.15f;
            Shapes3D.softGlow(pose, buffers, 5.2f + pulse, 9.5f + pulse * 3, 0xFF9A34, 0.8f, 8);
        }
        pose.popPose();
    }

    private static Block sunBlock(PlanetShape.Cell c, float lit) {
        int noise = Math.floorMod(c.x() * 73 + c.y() * 31 + c.z() * 17, 100);
        if (noise >= lit * 100) {
            return Blocks.BLACKSTONE;
        }
        return noise % 7 == 0 ? Blocks.MAGMA_BLOCK : noise % 3 == 0 ? Blocks.SHROOMLIGHT : ModContent.PLANET_CORE.get();
    }

    private static void renderPlanets(PoseStack pose, MultiBufferSource buffers, List<PlanetData> planets, double time) {
        for (int i = 0; i < planets.size(); i++) {
            PlanetData planet = planets.get(i);
            pose.pushPose();
            pose.mulPose(Axis.ZP.rotationDegrees((i % 2 == 0 ? 1 : -1) * (3 + i)));
            Shapes3D.orbitLine(pose, buffers, 11 + i * 3.6f - 0.08f, 0.16f, 0x50FFD9A0);
            pose.mulPose(Axis.YP.rotationDegrees((float) (time * (0.6 - 0.07 * i) % 360) + 137 * i));
            pose.translate(11 + i * 3.6, 0, 0);
            pose.mulPose(Axis.YP.rotationDegrees((float) (time * 1.2 % 360)));
            Shapes3D.blockBall(pose, buffers, 2, 0.45f + 0.03f * planet.nova(), c -> planetBlock(c, planet).defaultBlockState());
            pose.popPose();
        }
    }

    private static Block planetBlock(PlanetShape.Cell c, PlanetData planet) {
        int noise = Math.floorMod(c.x() * 31 + c.y() * 17 + c.z() * 7, 6);
        if (planet.heat() >= 70) {
            return noise == 0 ? Blocks.MAGMA_BLOCK : noise < 3 ? Blocks.NETHERRACK : Blocks.BLACKSTONE;
        }
        if (planet.heat() >= 40) {
            return noise == 0 ? Blocks.GOLD_ORE : noise < 3 ? Blocks.TERRACOTTA : Blocks.COARSE_DIRT;
        }
        if (planet.heat() < 10) {
            return noise == 0 ? Blocks.BLUE_ICE : noise < 3 ? Blocks.PACKED_ICE : Blocks.SNOW_BLOCK;
        }
        return planet.pressure() >= 60 ? (noise < 2 ? Blocks.DEEPSLATE_DIAMOND_ORE : Blocks.DEEPSLATE)
                : noise == 0 ? Blocks.IRON_ORE : noise < 3 ? Blocks.STONE : Blocks.MOSS_BLOCK;
    }

    @Override
    public boolean shouldRenderOffScreen(StarBlockEntity star) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 192;
    }

    @Override
    public AABB getRenderBoundingBox(StarBlockEntity star) {
        return new AABB(star.getBlockPos().above(HEIGHT)).inflate(RANGE).minmax(new AABB(star.getBlockPos()));
    }
}
