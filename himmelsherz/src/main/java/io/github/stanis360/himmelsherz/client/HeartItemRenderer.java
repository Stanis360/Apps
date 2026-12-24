package io.github.stanis360.himmelsherz.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Das Himmelsherz in der Hand, im Inventar und am Boden: derselbe Stern, nur klein. */
final class HeartItemRenderer extends BlockEntityWithoutLevelRenderer {
    HeartItemRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        double time = Util.getMillis() / 50.0 % 1_728_000;
        float size = 0.27f * (1 + 0.06f * HeartRenderer.beat(time, 40));
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        if (context == ItemDisplayContext.GUI || context == ItemDisplayContext.FIXED) {
            flat(pose, buffers, size, time);
        } else {
            HeartRenderer.glory(pose, buffers, size * 0.8f, HeartRenderer.rayColors(java.util.List.of()), time * 3);
        }
        pose.popPose();
    }

    /** Im Menü gibt es keine Kamera, zu der sich der Lichthof drehen könnte. */
    static void flat(PoseStack pose, MultiBufferSource buffers, float size, double time) {
        Glow.band(pose, buffers, GlowTypes.HAZE, size * 0.8f, size * 1.3f, 0xE0FFC060, 0x70FF9A3A, true);
        Glow.band(pose, buffers, GlowTypes.HAZE, size * 1.3f, size * 1.85f, 0x70FF9A3A, 0x00FF7A2A, true);
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees((float) (time * 2 % 360)));
        pose.mulPose(Axis.XP.rotationDegrees(18));
        Crystal.core(pose, buffers, size, 1, time);
        pose.popPose();
    }
}
