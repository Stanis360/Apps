package io.github.stanis360.sternengiesserei.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.stanis360.sternengiesserei.Content;
import io.github.stanis360.sternengiesserei.Sternengiesserei;
import io.github.stanis360.sternengiesserei.block.BellowsBlock;
import io.github.stanis360.sternengiesserei.block.BellowsBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.util.Mth;

/** Der bewegliche Teil des Blasebalgs: Lederfalten und das Brett außen. */
final class BellowsRenderer implements BlockEntityRenderer<BellowsBlockEntity> {
    private static final int FOLDS = 4;

    @Override
    public void render(BellowsBlockEntity bellows, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        float stroke = 0.75f;
        if (bellows.pumping()) {
            float time = bellows.getLevel().getGameTime() % 100000 + partialTick + bellows.getBlockPos().hashCode() % 40;
            stroke = 0.5f + 0.5f * Mth.sin(time * 0.16f);
        }
        pose.pushPose();
        pose.translate(0.5f, 0, 0.5f);
        // Danach liegt der Tiegel bei z = 0 und der Balg geht nach +z auf.
        pose.mulPose(Axis.YP.rotationDegrees(-bellows.getBlockState().getValue(BellowsBlock.FACING).toYRot()));
        pose.translate(-0.5f, 0, -0.5f);
        VertexConsumer out = buffers.getBuffer(Paint.SOLID);
        String kind = Content.id(bellows.getBlockState().getBlock());
        var leather = Paint.sprite(Sternengiesserei.id("block/" + kind + "_leather"));
        var wood = Paint.sprite(Sternengiesserei.id("block/" + kind + "_wood"));
        float from = 4.5f;
        float length = 3 + 6 * stroke;
        for (int i = 0; i < FOLDS; i++) {
            float z0 = from + length * i / FOLDS;
            float z1 = from + length * (i + 1) / FOLDS;
            float mid = (z0 + z1) / 2;
            Paint.box(pose.last(), out, leather, 0xFFB8B8B8, light, 3, 3, z0, 13, 13, mid);
            Paint.box(pose.last(), out, leather, 0xFFFFFFFF, light, 2, 2, mid, 14, 14, z1);
        }
        Paint.box(pose.last(), out, wood, 0xFFFFFFFF, light, 1, 1, from + length, 15, 15, from + length + 1.5f);
        Paint.box(pose.last(), out, wood, 0xFFB0A090, light, 7, 6, from + length + 1.5f, 9, 10, from + length + 2.5f);
        pose.popPose();
    }
}
