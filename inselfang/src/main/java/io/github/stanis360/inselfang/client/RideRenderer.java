package io.github.stanis360.inselfang.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.stanis360.inselfang.entity.ChainRide;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Eine kleine Rolle, die über die Kette läuft. */
final class RideRenderer extends EntityRenderer<ChainRide> {
    private final ItemRenderer items;
    private final ItemStack hook = new ItemStack(Items.TRIPWIRE_HOOK);

    RideRenderer(EntityRendererProvider.Context context) {
        super(context);
        items = context.getItemRenderer();
    }

    @Override
    public void render(ChainRide ride, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        pose.mulPose(entityRenderDispatcher.cameraOrientation());
        pose.mulPose(Axis.ZP.rotationDegrees(180));
        items.renderStatic(hook, ItemDisplayContext.GROUND, light, OverlayTexture.NO_OVERLAY, pose, buffers, ride.level(), ride.getId());
        pose.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(ChainRide ride) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
