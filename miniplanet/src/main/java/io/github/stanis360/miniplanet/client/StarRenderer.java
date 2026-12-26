package io.github.stanis360.miniplanet.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.stanis360.miniplanet.block.StarBlockEntity;
import io.github.stanis360.miniplanet.item.PlanetData;
import java.util.List;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Die Sonne hoch über der Wiege und die Planeten auf ihren Bahnen. */
final class StarRenderer implements BlockEntityRenderer<StarBlockEntity> {
    static final int HEIGHT = 26;
    private static final int RANGE = 34;
    private static final int RINGED_FROM_NOVA = 4;
    private static final int[] AIR = {0xCFEAFF, 0x6FB8FF, 0x7FA0C8, 0xFFC890, 0xFF6A2A};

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
        float size = 1.2f + 3.8f * lit;
        Beam.draw(pose, buffers, star.getLevel(), partialTick, new Vec3(0.5, 0.9, 0.5), new Vec3(0.5, HEIGHT - size + 0.4, 0.5), 0xFFFFC44D, 0.1f);

        pose.pushPose();
        pose.translate(0.5, HEIGHT, 0.5);
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees((float) (time * 0.25 % 360)));
        VoxelBall.draw(pose, buffers, Landscapes.sun(), size, null, 1, fire(lit), LightTexture.FULL_BRIGHT);
        pose.popPose();
        float pulse = 1 + (float) Math.sin(time * 0.05) * 0.03f;
        Glow.halo(pose, buffers, GlowTypes.HAZE, size, size * 3 * pulse, 0xFF8A2A, 0.6f * lit);
        Glow.halo(pose, buffers, GlowTypes.LIGHT, size, size * 2.1f, 0xFFC76A, 0.75f * lit, angle -> rays(angle, time));
        Glow.halo(pose, buffers, GlowTypes.LIGHT, size, size * 1.35f, 0xFFF3CF, 0.8f * lit);
        if (lit >= 1) {
            renderPlanets(pose, buffers, star.planets(), time);
        }
        pose.popPose();
    }

    /** Beim Zünden glüht der Stern erst dunkelrot und wird dann weiß. */
    static int fire(float lit) {
        return 0xFF0000 | (int) (60 + 195 * Math.sqrt(lit)) << 8 | (int) (40 + 215 * lit);
    }

    /** Ungleich lange Strahlen, die langsam wandern. */
    private static double rays(double angle, double time) {
        return 0.62 + 0.16 * Math.sin(angle * 5 + time * 0.011) + 0.13 * Math.sin(angle * 9 - time * 0.017) + 0.09 * Math.sin(angle * 16 + time * 0.029);
    }

    private static void renderPlanets(PoseStack pose, MultiBufferSource buffers, List<PlanetData> planets, double time) {
        Vector3f sun = pose.last().pose().transformPosition(new Vector3f());
        for (int i = 0; i < planets.size(); i++) {
            PlanetData planet = planets.get(i);
            Landscapes.Climate climate = Landscapes.climate(planet);
            float size = 1.05f + 0.09f * planet.nova();
            float distance = 11 + i * 3.6f;
            double angle = Math.toRadians(time * (0.6 - 0.07 * i) % 360 + 137 * i);
            pose.pushPose();
            pose.mulPose(Axis.ZP.rotationDegrees((i % 2 == 0 ? 1 : -1) * (3 + i)));
            // Drehung um die Hochachse zählt andersherum als der Winkel in der Ebene.
            Glow.orbit(pose, buffers, distance, 0.1f, 0xFFE2B0, 0.18f, -angle);
            pose.mulPose(Axis.YP.rotation((float) angle));
            pose.translate(distance, 0, 0);
            Vector3f light = new Vector3f(sun).sub(pose.last().pose().transformPosition(new Vector3f())).normalize();
            Glow.halo(pose, buffers, GlowTypes.HAZE, size, size * 1.6f, planet.mixed() ? Landscapes.shimmer(time + 150 * i) : AIR[climate.ordinal()], 0.5f);
            if (planet.nova() >= RINGED_FROM_NOVA) {
                pose.pushPose();
                pose.mulPose(Axis.XP.rotationDegrees(24));
                Glow.band(pose, buffers, GlowTypes.HAZE, size * 1.45f, size * 1.75f, 0x00E3D5B8, 0xC0E3D5B8, false);
                Glow.band(pose, buffers, GlowTypes.HAZE, size * 1.75f, size * 2.2f, 0xC0D2BD98, 0x20B9A58A, false);
                pose.popPose();
            }
            pose.mulPose(Axis.ZP.rotationDegrees(15));
            pose.mulPose(Axis.YP.rotationDegrees((float) (time * 1.2 % 360)));
            VoxelBall.draw(pose, buffers, Landscapes.planet(climate), size, light, climate == Landscapes.Climate.LAVA ? 0.45f : 0.25f, 0xFFFFFF, LightTexture.FULL_BRIGHT);
            pose.popPose();
        }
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
