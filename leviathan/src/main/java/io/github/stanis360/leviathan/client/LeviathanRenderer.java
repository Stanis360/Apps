package io.github.stanis360.leviathan.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.stanis360.leviathan.entity.LeviathanEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;

final class LeviathanRenderer extends EntityRenderer<LeviathanEntity> {
    LeviathanRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(LeviathanEntity entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        CreatureMesh mesh = CreatureMesh.get(entity.species(), entity.lineage(), entity.load());
        if (mesh == null) {
            return;
        }
        float voxel = entity.voxel();
        float swim = entity.swim(partialTick);
        pose.pushPose();
        // Angedockte wiegen sich leicht, ohne dass sich der Boden unter den Füßen bewegt.
        pose.translate(0, Mth.sin(swim * 0.5f) * 0.05f, 0);
        pose.mulPose(Axis.YP.rotationDegrees(-Mth.rotLerp(partialTick, entity.yRotO, entity.getYRot())));
        pose.mulPose(Axis.XP.rotationDegrees(Mth.lerp(partialTick, entity.xRotO, entity.getXRot())));
        pose.scale(voxel, voxel, voxel);
        mesh.draw(pose, swim, false);
        pose.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(LeviathanEntity entity) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}
