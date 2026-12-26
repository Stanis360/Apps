package io.github.stanis360.lebendeswerk.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.stanis360.lebendeswerk.Lebendeswerk;
import io.github.stanis360.lebendeswerk.item.Living;
import io.github.stanis360.lebendeswerk.item.SuitItem;
import net.minecraft.client.model.HumanoidArmorModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/** Lässt die Adern des Anzugs im Herzschlag leuchten, solange er Strom hat. */
final class SuitGlow<T extends LivingEntity, M extends HumanoidModel<T>> extends RenderLayer<T, M> {
    private static final RenderType[] GLOW = {type(1), type(2)};
    private final HumanoidArmorModel<T> inner;
    private final HumanoidArmorModel<T> outer;

    SuitGlow(RenderLayerParent<T, M> parent, EntityModelSet models, boolean slim) {
        super(parent);
        inner = new HumanoidArmorModel<>(models.bakeLayer(slim ? ModelLayers.PLAYER_SLIM_INNER_ARMOR : ModelLayers.PLAYER_INNER_ARMOR));
        outer = new HumanoidArmorModel<>(models.bakeLayer(slim ? ModelLayers.PLAYER_SLIM_OUTER_ARMOR : ModelLayers.PLAYER_OUTER_ARMOR));
    }

    private static RenderType type(int layer) {
        ResourceLocation texture = Lebendeswerk.id("textures/models/armor/living_glow_" + layer + ".png");
        return RenderType.eyes(texture);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, T wearer, float swing, float amount, float partialTick, float age, float yaw, float pitch) {
        float beat = age % 32 / 32;
        float glow = 0.55f + 0.45f * (float) (Math.exp(-Math.pow((beat - 0.1f) / 0.07, 2)) + 0.7 * Math.exp(-Math.pow((beat - 0.32f) / 0.07, 2)));
        int level = Mth.clamp((int) (255 * glow), 0, 255);
        for (EquipmentSlot slot : new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack stack = wearer.getItemBySlot(slot);
            if (!(stack.getItem() instanceof SuitItem) || Living.energy(stack) <= 0) {
                continue;
            }
            HumanoidArmorModel<T> model = slot == EquipmentSlot.LEGS ? inner : outer;
            getParentModel().copyPropertiesTo(model);
            model.setAllVisible(false);
            switch (slot) {
                case HEAD -> model.head.visible = model.hat.visible = true;
                case CHEST -> model.body.visible = model.rightArm.visible = model.leftArm.visible = true;
                case LEGS -> model.body.visible = model.rightLeg.visible = model.leftLeg.visible = true;
                default -> model.rightLeg.visible = model.leftLeg.visible = true;
            }
            model.renderToBuffer(pose, buffers.getBuffer(GLOW[slot == EquipmentSlot.LEGS ? 1 : 0]), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                    0xFF000000 | level << 16 | level << 8 | level);
        }
    }
}
