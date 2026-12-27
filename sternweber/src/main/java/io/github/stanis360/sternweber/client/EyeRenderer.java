package io.github.stanis360.sternweber.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.stanis360.sternweber.block.EyeBlock;
import io.github.stanis360.sternweber.block.EyeBlockEntity;
import io.github.stanis360.sternweber.logic.StarColor;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.core.Direction;

/** Der Stern im Ring des Sternenauges. Die Farben des Zaubers kreisen als kleine Sterne um ihn. */
final class EyeRenderer implements BlockEntityRenderer<EyeBlockEntity> {
    private static final double CENTER = 10.5 / 16;

    @Override
    public void render(EyeBlockEntity eye, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        List<StarColor> colors = eye.spell().colors();
        float time = eye.getLevel() == null ? 0 : eye.getLevel().getGameTime() % 24000 + partialTick;
        var camera = Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation();
        Direction facing = eye.getBlockState().getValue(EyeBlock.FACING);
        pose.pushPose();
        if (facing.getAxis().isHorizontal()) {
            pose.translate(0.5, CENTER, 0.5);
        } else {
            pose.translate(0.5, 0.5, 0.5);
            pose.translate(0, facing.getStepY() * (CENTER - 0.5), 0);
        }
        if (colors.isEmpty()) {
            SkyRenderer.star(pose, buffers.getBuffer(Draw.SOLID), 0.05f, 0x8890B0, time);
        } else {
            int rgb = colors.getFirst().rgb;
            float pulse = 1 + 0.08f * (float) Math.sin(time * 0.12);
            Draw.halo(pose, buffers.getBuffer(Draw.GLOW), camera, 0.24f * pulse, SkyRenderer.glowColor(colors.getFirst()), 0.85f);
            SkyRenderer.star(pose, buffers.getBuffer(Draw.SOLID), 0.1f, rgb, time * 2);
            for (int i = 1; i < colors.size(); i++) {
                double angle = time * 0.06 + Math.PI * 2 * i / (colors.size() - 1);
                pose.pushPose();
                pose.translate(Math.cos(angle) * 0.2, 0.04 * Math.sin(angle * 2), Math.sin(angle) * 0.2);
                SkyRenderer.star(pose, buffers.getBuffer(Draw.SOLID), 0.03f, colors.get(i).rgb, time * 3);
                pose.popPose();
            }
        }
        pose.popPose();
    }
}
