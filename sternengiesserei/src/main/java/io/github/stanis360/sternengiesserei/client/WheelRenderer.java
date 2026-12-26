package io.github.stanis360.sternengiesserei.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.stanis360.sternengiesserei.Content;
import io.github.stanis360.sternengiesserei.Sternengiesserei;
import io.github.stanis360.sternengiesserei.block.WheelBlockEntity;
import io.github.stanis360.sternengiesserei.logic.Metal;
import io.github.stanis360.sternengiesserei.logic.Shape;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Das drehende Rad mit seinen acht Formen: vorne glüht es, hinten liegt das fertige Teil. */
final class WheelRenderer implements BlockEntityRenderer<WheelBlockEntity> {
    private static final int MOLDS = 8;
    private static final float RADIUS = 5.7f / 16;

    @Override
    public void render(WheelBlockEntity wheel, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        float angle = Mth.lerp(partialTick, wheel.angleBefore, wheel.angle);
        Shape shape = wheel.shape();
        ItemStack result = wheel.result();
        Metal metal = Content.metal(wheel.fluid().getFluid());
        pose.pushPose();
        pose.translate(0.5f, 0, 0.5f);
        pose.mulPose(Axis.YP.rotationDegrees(angle));
        var solid = buffers.getBuffer(Paint.SOLID);
        var disc = Paint.sprite(Sternengiesserei.id("block/wheel_disc"));
        for (int i = 0; i < 4; i++) {
            Paint.plate(pose.last(), solid, disc, i == 3 ? 0xFFFFFFFF : 0xFF9098A8, light, 0, 0, 0.5f, (9.4f + i * 0.35f) / 16);
        }
        for (int i = 0; i < MOLDS && shape != null; i++) {
            float turn = i / (float) MOLDS;
            // Wo diese Form gerade auf dem Weg vom Einguss (0) bis zum Auswurf (1) steht.
            float way = Mth.positiveModulo(angle / 360 + turn, 1);
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(turn * 360));
            pose.translate(0, 10.55f / 16, RADIUS);
            Paint.plate(pose.last(), buffers.getBuffer(Paint.SOLID), Paint.sprite(CasterRenderer.mold(shape)), 0xFFFFFFFF, light, 0, 0, 2.1f / 16, 0);
            if (metal != null && wheel.turning()) {
                if (way < 0.55f) {
                    int color = Paint.mix(Paint.mix(0xFF000000 | metal.molten, 0xFFFFFFFF, 0.3f), 0xFF000000 | metal.solid, way / 0.55f);
                    Paint.plate(pose.last(), buffers.getBuffer(Paint.GLOW), Paint.sprite(CasterRenderer.cavity(shape)), color, way < 0.4f ? Paint.BRIGHT : light, 0, 0, 2.1f / 16, 0.006f);
                } else if (way < 0.92f && !result.isEmpty()) {
                    pose.translate(0, 0.03f, 0);
                    pose.mulPose(Axis.XP.rotationDegrees(-90));
                    pose.scale(0.24f, 0.24f, 0.24f);
                    Minecraft.getInstance().getItemRenderer().renderStatic(result, ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, pose, buffers, wheel.getLevel(), i);
                }
            }
            pose.popPose();
        }
        pose.popPose();
    }
}
