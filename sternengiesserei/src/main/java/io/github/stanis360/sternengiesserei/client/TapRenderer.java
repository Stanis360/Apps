package io.github.stanis360.sternengiesserei.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.stanis360.sternengiesserei.block.TapBlock;
import io.github.stanis360.sternengiesserei.block.TapBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;

/** Der Strahl aus dem Zapfhahn und die farbige Marke, die sein Metall verrät. */
final class TapRenderer implements BlockEntityRenderer<TapBlockEntity> {
    @Override
    public void render(TapBlockEntity tap, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (tap.getLevel() == null) {
            return;
        }
        pose.pushPose();
        pose.translate(0.5f, 0, 0.5f);
        pose.mulPose(Axis.YP.rotationDegrees(180 - tap.getBlockState().getValue(TapBlock.FACING).toYRot()));
        pose.translate(-0.5f, 0, -0.5f);
        if (tap.only() != Fluids.EMPTY) {
            Paint.box(pose.last(), buffers.getBuffer(Paint.SOLID), Paint.sprite(Paint.STILL), Paint.color(tap.only()), Paint.BRIGHT, 6.5f, 8.9f, 9.5f, 9.5f, 9.4f, 12.5f);
        }
        if (tap.flowing() != Fluids.EMPTY) {
            int color = Paint.color(tap.flowing());
            float bottom = -tap.drop() + Paint.landing(tap.getLevel(), tap.getBlockPos().below(tap.drop()));
            Paint.surface(pose.last(), buffers, color, 6.5f / 16, 6.5f / 16, 9.5f / 16, 1, 5.6f / 16, 2);
            Paint.stream(pose.last(), buffers, color, 0.5f, 0.45f, 5.6f / 16, bottom, 3 / 16f);
        }
        pose.popPose();
    }

    @Override
    public AABB getRenderBoundingBox(TapBlockEntity tap) {
        return new AABB(tap.getBlockPos()).expandTowards(0, -tap.drop(), 0);
    }
}
