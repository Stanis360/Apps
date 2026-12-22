package io.github.stanis360.miniplanet.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

final class Beam {
    static final int VIEW_DISTANCE = 128;

    private Beam() {}

    /** Zeichnet einen Leuchtfeuer-Strahl zwischen zwei Punkten, beide relativ zur Blockecke. */
    static void draw(PoseStack pose, MultiBufferSource buffers, Level level, float partialTick, Vec3 from, Vec3 to,
                     int color, float radius) {
        Vec3 direction = to.subtract(from);
        float length = (float) direction.length();
        int whole = Math.max(1, (int) length);
        pose.pushPose();
        pose.translate(from.x, from.y, from.z);
        pose.mulPose(new Quaternionf().rotationTo(new Vector3f(0, 1, 0), direction.normalize().toVector3f()));
        pose.scale(1, length / whole, 1);
        // Der Leuchtfeuer-Strahl zeichnet um die Blockmitte.
        pose.translate(-0.5, 0, -0.5);
        BeaconRenderer.renderBeaconBeam(pose, buffers, BeaconRenderer.BEAM_LOCATION, partialTick, 1,
                level.getGameTime(), 0, whole, color, radius, radius * 1.8f);
        pose.popPose();
    }
}
