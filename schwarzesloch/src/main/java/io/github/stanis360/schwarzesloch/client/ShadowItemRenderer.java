package io.github.stanis360.schwarzesloch.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.stanis360.schwarzesloch.item.ShadowData;
import io.github.stanis360.schwarzesloch.item.ShadowItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Zeigt im Inventar den Mob selbst statt eines festen Bildes. */
final class ShadowItemRenderer extends BlockEntityWithoutLevelRenderer {
    ShadowItemRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        ShadowData data = ShadowItem.data(stack);
        if (data == null) {
            return;
        }
        pose.pushPose();
        pose.translate(0.5, 0.06, 0.5);
        pose.mulPose(Axis.XP.rotationDegrees(12));
        pose.mulPose(Axis.YP.rotationDegrees(context == ItemDisplayContext.GUI ? 28 : 180));
        pose.scale(0.88f, 0.88f, 0.88f);
        MobPreview.draw(data.mob(), pose, buffers, 0, light);
        pose.popPose();
    }
}
