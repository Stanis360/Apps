package io.github.stanis360.lebendeswerkzeug.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.stanis360.lebendeswerkzeug.egg.EggBlock;
import io.github.stanis360.lebendeswerkzeug.egg.EggBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.model.data.ModelData;

/** Das Ei wackelt, sobald es warm ist, und je weiter es ist, desto mehr. */
final class EggRenderer implements BlockEntityRenderer<EggBlockEntity> {
    @Override
    public void render(EggBlockEntity egg, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        BlockRenderDispatcher blocks = Minecraft.getInstance().getBlockRenderer();
        var state = egg.getBlockState();
        pose.pushPose();
        if (egg.warm) {
            float t = egg.age + partial;
            int cracks = state.getValue(EggBlock.CRACKS);
            // Ein kurzes Ruckeln, dann Pause. Mit jedem Riss werden die Pausen kürzer.
            float period = 60 - cracks * 14;
            float phase = t % period / 16;
            float angle = phase < 1 ? Mth.sin(phase * Mth.TWO_PI * 2) * (1 - phase) * (5 + cracks * 3) : 0;
            pose.translate(0.5, 0, 0.5);
            pose.mulPose(Axis.ZP.rotationDegrees(angle));
            pose.mulPose(Axis.XP.rotationDegrees(angle * 0.4f));
            pose.translate(-0.5, 0, -0.5);
        }
        blocks.getModelRenderer().renderModel(pose.last(), buffers.getBuffer(ItemBlockRenderTypes.getRenderType(state, false)), state, blocks.getBlockModel(state), 1, 1, 1,
                light, overlay, ModelData.EMPTY, null);
        pose.popPose();
    }
}
