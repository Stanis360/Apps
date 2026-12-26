package io.github.stanis360.sternengiesserei.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.stanis360.sternengiesserei.block.LightningCoilBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Der Blitz, der von der Blitzspule in den Guss überspringt. */
final class CoilRenderer implements BlockEntityRenderer<LightningCoilBlockEntity> {
    private static final int LASTS = 7;
    private static final int STEPS = 6;

    @Override
    public void render(LightningCoilBlockEntity coil, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        float age = coil.getLevel().getGameTime() - coil.flashTime + partialTick;
        if (age < 0 || age > LASTS) {
            return;
        }
        VertexConsumer out = buffers.getBuffer(RenderType.lightning());
        Direction side = coil.flashSide;
        Vec3 from = new Vec3(0.5, 0.92, 0.5);
        Vec3 to = side.getAxis().isVertical() ? new Vec3(0.5, side == Direction.UP ? 1.4 : -0.35, 0.5)
                : new Vec3(0.5 + side.getStepX(), 0.68, 0.5 + side.getStepZ());
        // Alle zwei Ticks ein neuer Zacken, damit es flackert.
        RandomSource random = RandomSource.create(coil.flashTime * 31 + (int) age / 2);
        int alpha = (int) (230 * (1 - age / LASTS));
        for (int bolt = 0; bolt < 3; bolt++) {
            Vec3 at = from;
            for (int i = 1; i <= STEPS; i++) {
                double t = i / (double) STEPS;
                double wild = i == STEPS ? 0.12 : 0.22;
                Vec3 next = from.lerp(to, t).add((random.nextDouble() - 0.5) * wild, (random.nextDouble() - 0.5) * wild + Math.sin(t * Math.PI) * 0.22, (random.nextDouble() - 0.5) * wild);
                beam(pose.last(), out, at, next, 0.035f, 255, 205, 80, alpha / 3);
                beam(pose.last(), out, at, next, 0.012f, 255, 250, 225, alpha);
                at = next;
            }
        }
    }

    /** Zwei gekreuzte Streifen, von jeder Seite sichtbar. */
    private static void beam(PoseStack.Pose pose, VertexConsumer out, Vec3 a, Vec3 b, float half, int red, int green, int blue, int alpha) {
        Vec3 along = b.subtract(a).normalize();
        Vec3 u = along.cross(Math.abs(along.y) > 0.9 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize().scale(half);
        Vec3 v = along.cross(u).normalize().scale(half);
        for (Vec3 w : new Vec3[] {u, v}) {
            Vec3[] corners = {a.subtract(w), b.subtract(w), b.add(w), a.add(w)};
            for (int i = 0; i < 8; i++) {
                Vec3 p = corners[i < 4 ? i : 7 - i];
                out.addVertex(pose, (float) p.x, (float) p.y, (float) p.z).setColor(red, green, blue, alpha);
            }
        }
    }

    @Override
    public AABB getRenderBoundingBox(LightningCoilBlockEntity coil) {
        return new AABB(coil.getBlockPos()).inflate(1);
    }
}
