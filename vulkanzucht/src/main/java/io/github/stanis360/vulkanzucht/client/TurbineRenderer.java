package io.github.stanis360.vulkanzucht.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.stanis360.vulkanzucht.Vulkanzucht;
import io.github.stanis360.vulkanzucht.block.TapBlockEntity;
import io.github.stanis360.vulkanzucht.block.TurbineTier;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.neoforged.neoforge.client.model.data.ModelData;

/** Dreht das Rad der Turbine, je nach Auslastung schneller. */
final class TurbineRenderer implements BlockEntityRenderer<TapBlockEntity> {
    static final Map<TurbineTier, ModelResourceLocation> WHEELS = new EnumMap<>(TurbineTier.class);

    static {
        for (TurbineTier tier : TurbineTier.values()) {
            WHEELS.put(tier, ModelResourceLocation.standalone(Vulkanzucht.id("block/" + tier.id() + "_wheel")));
        }
    }

    @Override
    public void render(TapBlockEntity tap, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        TurbineTier tier = tap.tier();
        if (tier == null) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(tap.angle(partialTick)));
        pose.translate(-0.5, 0, -0.5);
        mc.getBlockRenderer().getModelRenderer().renderModel(pose.last(), buffers.getBuffer(RenderType.cutout()), null,
                mc.getModelManager().getModel(WHEELS.get(tier)), 1, 1, 1, light, overlay, ModelData.EMPTY, RenderType.cutout());
        pose.popPose();
    }
}
