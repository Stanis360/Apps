package io.github.stanis360.lebendeswerkzeug.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.stanis360.lebendeswerkzeug.offshoot.OffshootBlock;
import io.github.stanis360.lebendeswerkzeug.offshoot.OffshootBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import com.mojang.math.Axis;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class OffshootRenderer implements BlockEntityRenderer<OffshootBlockEntity> {
    private static final float BITE_TICKS = 7;

    @Override
    public void render(OffshootBlockEntity offshoot, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Direction facing = offshoot.getBlockState().getValue(OffshootBlock.FACING);
        float bite = 1 - Mth.clamp((offshoot.bitten + partial) / BITE_TICKS, 0, 1);
        // Es schaut ein wenig zum Spieler hinüber.
        Vec3 eye = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().subtract(offshoot.getBlockPos().getCenter());
        float lookX;
        float lookY;
        if (facing.getAxis().isVertical()) {
            lookX = side(-eye.x);
            lookY = side(facing == Direction.UP ? eye.z : -eye.z);
        } else {
            Vec3 left = Vec3.atLowerCornerOf(facing.getClockWise().getNormal());
            lookX = side(-eye.dot(left));
            lookY = side(eye.y);
        }
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        if (facing.getAxis().isVertical()) {
            pose.mulPose(Axis.XP.rotationDegrees(facing == Direction.UP ? 90 : -90));
        } else {
            pose.mulPose(Axis.YP.rotationDegrees(180 - facing.toYRot()));
        }
        // Von innen gesehen wäre es dunkel, deshalb zählt das Licht davor.
        int front = LevelRenderer.getLightColor(offshoot.getLevel(), offshoot.getBlockPos().relative(facing));
        new Critter(pose, buffers.getBuffer(Critter.TYPE), Math.max(light, front), offshoot.gene().stage())
                .offshoot(offshoot.kind(), offshoot.age + partial + offshoot.getBlockPos().hashCode() % 50, offshoot.gene().stage(), bite, lookX, lookY);
        pose.popPose();
    }

    private static float side(double amount) {
        return (float) Mth.clamp(amount / 3, -1, 1);
    }

    @Override
    public AABB getRenderBoundingBox(OffshootBlockEntity offshoot) {
        return new AABB(offshoot.getBlockPos()).inflate(0.5);
    }
}
