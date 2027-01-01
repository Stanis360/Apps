package io.github.stanis360.himmelsfluegel.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.stanis360.himmelsfluegel.wings.Wings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;

/** Die Flügel als Gegenstand, immer so groß, dass sie ins Feld passen. */
final class WingItemRenderer extends BlockEntityWithoutLevelRenderer implements IClientItemExtensions {
    private static final Pose SHOWN = Pose.flat(0.9f, 0, 0, 0.1f);

    WingItemRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    @Override
    public BlockEntityWithoutLevelRenderer getCustomRenderer() {
        return this;
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Wings wings = Wings.of(stack);
        int stage = Math.max(1, wings.stage());
        // Höhere Stufen wirken auch im Fach größer.
        float size = (0.36f + 0.03f * stage) / (Shape.of(wings.style(), stage).span() / 16);
        pose.pushPose();
        pose.translate(0.5, 0.52, 0.5);
        pose.scale(size, size, size);
        WingPainter.draw(pose, buffers, light, wings.style(), stage, SHOWN, Pilot.ticks, 0);
        pose.popPose();
    }
}
