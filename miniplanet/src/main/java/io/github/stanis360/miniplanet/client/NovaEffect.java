package io.github.stanis360.miniplanet.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Die Supernova: Der Planet saugt Licht an, blitzt auf und schleudert Druckwelle, Trümmer und einen bunten Nebel hinaus. */
final class NovaEffect {
    static final int RANGE = 60;
    private static final Block[] DEBRIS = {Blocks.MAGMA_BLOCK, Blocks.BLACKSTONE, Blocks.MAGMA_BLOCK, Blocks.GOLD_ORE, Blocks.NETHERRACK, Blocks.DEEPSLATE_DIAMOND_ORE};
    private static final int[] NEBULA = {0xFF6A3C, 0xB04BFF, 0x3C8CFF, 0xFF4B8C, 0xFFB04B, 0x4BE0D0, 0x8C4BFF};
    private static final int STREAKS = 90;
    private static final int PIECES = 130;

    private NovaEffect() {}

    /** {@code charge} läuft von 0 bis 1, {@code left} sind die Ticks bis zum Blitz. */
    static void collapse(PoseStack pose, MultiBufferSource buffers, float charge, float left, int radius) {
        float shake = (float) Math.sin(left * 1.7) * 0.25f * charge * charge;
        // So groß ist der Rest des Planeten noch, er verschwindet von außen nach innen.
        float rest = radius * (float) Math.cbrt(1 - charge) + 0.5f;
        Glow.halo(pose, buffers, GlowTypes.HAZE, rest, rest + 4 + 5 * charge + shake, 0xFF7A2C, 0.3f + 0.5f * charge);
        Glow.halo(pose, buffers, GlowTypes.LIGHT, rest, rest + 2 + 6 * charge * charge + shake, 0xFFE0A0, 0.3f + 0.7f * charge);
        // Liegt vor dem Planeten, der dadurch zum Schluss selbst weiß glüht.
        pose.pushPose();
        Glow.pullCloser(pose);
        Glow.spark(pose, buffers, rest * 1.2f + 6 * charge * charge * charge + shake, 0xFFD9A0, 0.9f * charge * charge * charge);
        pose.popPose();
        for (int i = 0; i < STREAKS; i++) {
            Vector3f direction = direction(i);
            // Jede Spur läuft in eigenem Takt nach innen, gegen Ende immer schneller.
            float phase = Mth.frac(i * 0.618f + (float) Math.pow(charge, 1.6) * 9);
            float far = Mth.lerp(phase * phase, radius + 13, rest);
            float near = Math.max(rest, far - 1 - 3 * phase);
            float alpha = charge * Mth.sin(phase * Mth.PI) * 0.9f;
            Glow.line(pose, buffers, GlowTypes.LIGHT, new Vector3f(direction).mul(far), direction.mul(near), 0.09f,
                    Glow.argb(0, 0xFFB060), Glow.argb(alpha, 0xFFD890));
        }
    }

    /** {@code progress} läuft vom Blitz bis zum Ende des Nachleuchtens von 0 bis 1. */
    static void burst(PoseStack pose, MultiBufferSource buffers, float progress) {
        float fade = 1 - progress;
        float spread = 1 - fade * fade * fade;
        for (int i = 0; i < PIECES; i++) {
            Vector3f at = direction(i).mul(3 + spread * (14 + i * 7 % 23));
            pose.pushPose();
            pose.translate(at.x, at.y - 6 * progress * progress, at.z);
            pose.mulPose(new Quaternionf().rotateAxis(i + progress * (3 + i % 5), 0.6f, 0.8f, 0));
            VoxelBall.cube(pose, buffers, DEBRIS[i % DEBRIS.length], (0.35f + i % 4 * 0.2f) * Math.min(1, fade * 2), VoxelBall.DAYLIGHT, 0.6f, 1, LightTexture.FULL_BRIGHT);
            pose.popPose();
        }
        for (int i = 0; i < NEBULA.length; i++) {
            Vector3f at = direction(i * 13 + 5).mul(9 * spread);
            pose.pushPose();
            pose.translate(at.x, at.y * 0.7, at.z);
            Glow.halo(pose, buffers, GlowTypes.LIGHT, 0, 4 + 15 * spread, NEBULA[i], 0.42f * fade * Math.min(1, progress * 8));
            pose.popPose();
        }
        shockwave(pose, buffers, 14, 3 + 48 * spread, fade);
        shockwave(pose, buffers, -38, 2 + 34 * spread, fade * 0.7f);
        pose.pushPose();
        Glow.pullCloser(pose);
        Glow.bubble(pose, buffers, 3 + 28 * spread, 5, 0xFFC890, 0.55f * fade * fade);
        // Der Blitz selbst ist kurz und sehr hell, zurück bleibt ein kleiner Kern.
        float flash = Math.max(0, 1 - progress * 4);
        Glow.spark(pose, buffers, 12 + 40 * flash, 0xFFF0D0, flash);
        Glow.halo(pose, buffers, GlowTypes.LIGHT, 0, 6 + 14 * fade, 0xFFE9B0, fade,
                angle -> 0.35 + 0.65 * Math.pow(Math.abs(Math.sin(angle * 2)), 12) + 0.2 * Math.pow(Math.abs(Math.sin(angle * 4.5)), 6));
        Glow.spark(pose, buffers, 1 + 5 * fade, 0xFFFFFF, Math.min(1, fade * 1.6f));
        pose.popPose();
    }

    private static void shockwave(PoseStack pose, MultiBufferSource buffers, float tilt, float radius, float strength) {
        pose.pushPose();
        pose.mulPose(Axis.ZP.rotationDegrees(tilt));
        float width = Math.min(radius, 7);
        Glow.band(pose, buffers, GlowTypes.LIGHT, radius - width, radius, 0x00FF7A3C, Glow.argb(0.75f * strength, 0xFFD8A0), false);
        Glow.band(pose, buffers, GlowTypes.LIGHT, radius, radius + 0.8f, Glow.argb(0.75f * strength, 0xFFD8A0), 0x00FFFFFF, false);
        pose.popPose();
    }

    /** Gleichmäßig über die Kugel verteilte Richtungen. */
    private static Vector3f direction(int i) {
        double y = 1 - 2 * Mth.frac(i * 0.7548777f + 0.5f);
        double angle = i * Math.PI * (3 - Math.sqrt(5));
        double ring = Math.sqrt(1 - y * y);
        return new Vector3f((float) (Math.cos(angle) * ring), (float) y, (float) (Math.sin(angle) * ring));
    }
}
