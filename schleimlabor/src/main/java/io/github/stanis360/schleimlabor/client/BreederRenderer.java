package io.github.stanis360.schleimlabor.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.stanis360.schleimlabor.block.BreederBlockEntity;
import io.github.stanis360.schleimlabor.item.SlimeItem;
import io.github.stanis360.schleimlabor.logic.Species;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.world.item.ItemStack;

final class BreederRenderer implements BlockEntityRenderer<BreederBlockEntity> {
    @Override
    public void render(BreederBlockEntity breeder, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        float beat = breeder.age + partialTick;
        float near = breeder.busy() ? breeder.progress() : 0;
        for (int i = 0; i < 2; i++) {
            Species species = SlimeItem.species(breeder.items().getStackInSlot(i));
            if (species == null) {
                continue;
            }
            float side = i == 0 ? -1 : 1;
            pose.pushPose();
            pose.translate(0.5, 2.1 / 16, 0.5);
            // Beim Kreuzen tanzen die beiden umeinander und rücken immer näher zusammen.
            pose.mulPose(Axis.YP.rotationDegrees(breeder.busy() ? beat * 4 : 30));
            pose.translate(side * (0.22 - near * 0.08), 0, 0);
            pose.mulPose(Axis.YP.rotationDegrees(-side * 90));
            SlimeModel.draw(pose, buffers, species, 0.3f, beat + i * 9, breeder.busy(), light, ItemStack.EMPTY);
            pose.popPose();
        }
        Species child = SlimeItem.species(breeder.items().getStackInSlot(BreederBlockEntity.CHILD));
        if (child != null) {
            pose.pushPose();
            pose.translate(0.5, 9 / 16.0, 0.5);
            pose.mulPose(Axis.YP.rotationDegrees(beat * 2));
            SlimeModel.draw(pose, buffers, child, 0.2f, beat, false, light, ItemStack.EMPTY);
            pose.popPose();
        }
    }
}
