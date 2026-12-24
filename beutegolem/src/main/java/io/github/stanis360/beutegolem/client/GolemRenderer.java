package io.github.stanis360.beutegolem.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.stanis360.beutegolem.Beutegolem;
import io.github.stanis360.beutegolem.entity.GolemEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

final class GolemRenderer extends HumanoidMobRenderer<GolemEntity, GolemModel> {
    private static final String[] BODIES = {"stone", "deepslate", "blackstone", "obsidian", "star"};
    private static final ResourceLocation[] TEXTURES = new ResourceLocation[BODIES.length];
    private static final RenderType[] GLOWS = new RenderType[BODIES.length];
    private static final float SCALE = 1.28f;

    static {
        for (int i = 0; i < BODIES.length; i++) {
            TEXTURES[i] = Beutegolem.id("textures/entity/golem_" + BODIES[i] + ".png");
            GLOWS[i] = RenderType.eyes(Beutegolem.id("textures/entity/golem_" + BODIES[i] + "_glow.png"));
        }
    }

    GolemRenderer(EntityRendererProvider.Context context) {
        super(context, new GolemModel(context.bakeLayer(GolemModel.LAYER)), 0.6f);
        addLayer(new HumanoidArmorLayer<>(this, new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR)),
                new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR)), context.getModelManager()));
        addLayer(new EyesLayer<>(this) {
            @Override
            public RenderType renderType() {
                return GLOWS[0];
            }

            @Override
            public void render(PoseStack pose, MultiBufferSource buffers, int light, GolemEntity golem, float limbSwing, float limbSwingAmount,
                               float partialTick, float age, float headYaw, float headPitch) {
                getParentModel().renderToBuffer(pose, buffers.getBuffer(GLOWS[look(golem)]), 15728640, OverlayTexture.NO_OVERLAY);
            }
        });
    }

    private static int look(GolemEntity golem) {
        return Math.clamp(golem.body(), 0, BODIES.length - 1);
    }

    @Override
    public ResourceLocation getTextureLocation(GolemEntity golem) {
        return TEXTURES[look(golem)];
    }

    @Override
    protected void scale(GolemEntity golem, PoseStack pose, float partialTick) {
        pose.scale(SCALE, SCALE, SCALE);
    }
}
