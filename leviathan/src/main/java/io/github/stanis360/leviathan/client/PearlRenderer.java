package io.github.stanis360.leviathan.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.stanis360.leviathan.Leviathan;
import io.github.stanis360.leviathan.body.Body;
import io.github.stanis360.leviathan.data.Creature;
import io.github.stanis360.leviathan.item.PearlItem;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Perle mit dem kleinen Leviathan, der darin schwimmt. */
final class PearlRenderer extends BlockEntityWithoutLevelRenderer {
    static final ModelResourceLocation GLASS = ModelResourceLocation.standalone(Leviathan.id("item/pearl_glass"));

    PearlRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Creature creature = PearlItem.creature(stack);
        if (creature != null) {
            CreatureMesh mesh = CreatureMesh.get(creature.species(), creature.lineage(), 1);
            if (mesh != null) {
                Body body = creature.species().body();
                float time = Util.getMillis() % 3_600_000 / 50f;
                float scale = 0.82f / Math.max(Math.max(body.length(), body.span * 1.7f), (body.top - body.low) * 1.25f);
                pose.pushPose();
                pose.translate(0.5, 0.5, 0.5);
                if (context == ItemDisplayContext.GUI) {
                    pose.mulPose(Axis.XP.rotationDegrees(22));
                    pose.mulPose(Axis.YP.rotationDegrees(125));
                } else {
                    pose.mulPose(Axis.YP.rotationDegrees(time * 1.5f % 360));
                }
                pose.scale(scale, scale, scale);
                pose.translate(0, -(body.top + body.low) / 2, -(body.front + body.back) / 2);
                mesh.draw(pose, time * 0.16f, context == ItemDisplayContext.GUI);
                pose.popPose();
            }
        }
        BakedModel glass = Minecraft.getInstance().getModelManager().getModel(GLASS);
        Minecraft.getInstance().getItemRenderer().renderModelLists(glass, stack, light, overlay, pose, buffers.getBuffer(Sheets.translucentItemSheet()));
    }
}
