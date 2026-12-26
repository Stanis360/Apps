package io.github.stanis360.waldriese.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.stanis360.waldriese.Waldriese;
import io.github.stanis360.waldriese.entity.GiantEntity;
import io.github.stanis360.waldriese.entity.LiftedTree;
import io.github.stanis360.waldriese.logic.GiantMath;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.RenderTypeHelper;
import net.neoforged.neoforge.client.model.data.ModelData;

final class GiantRenderer extends EntityRenderer<GiantEntity> {
    private static final ResourceLocation[] TEXTURES = new ResourceLocation[GiantEntity.LOOKS.size()];
    private static final RenderType GLOW = RenderType.eyes(Waldriese.id("textures/entity/giant_glow.png"));
    /** Wo die vier Stämme im Korb stehen, in Pixeln: rechts, zurück, Höhe, Drehung. */
    private static final float[][] CARGO = {{-3, 8, 3, 8}, {2.4f, 7.3f, 5, -12}, {-0.4f, 9.3f, 7.5f, 30}, {3.6f, 9.6f, 2, 55}};

    /** Im Fenster schaut er immer nach vorn und trägt keinen Baum. */
    static boolean portrait;

    static {
        for (int i = 0; i < TEXTURES.length; i++) {
            TEXTURES[i] = Waldriese.id("textures/entity/giant_" + i + ".png");
        }
    }

    private final GiantModel model;
    private final BlockRenderDispatcher blocks;

    GiantRenderer(EntityRendererProvider.Context context) {
        super(context);
        model = new GiantModel(context.bakeLayer(GiantModel.LAYER));
        blocks = context.getBlockRenderDispatcher();
    }

    @Override
    public ResourceLocation getTextureLocation(GiantEntity giant) {
        return TEXTURES[Math.clamp(giant.look(), 0, TEXTURES.length - 1)];
    }

    @Override
    protected float getShadowRadius(GiantEntity giant) {
        return portrait ? 0 : 0.55f * GiantMath.scale(giant.stage());
    }

    /** Mitten im Laub wäre er sonst stockdunkel, darum zählt auch das Licht über ihm. */
    @Override
    protected int getSkyLightLevel(GiantEntity giant, BlockPos pos) {
        return Math.max(giant.level().getBrightness(LightLayer.SKY, pos), giant.level().getBrightness(LightLayer.SKY, above(giant, pos)));
    }

    @Override
    protected int getBlockLightLevel(GiantEntity giant, BlockPos pos) {
        return Math.max(giant.level().getBrightness(LightLayer.BLOCK, pos), giant.level().getBrightness(LightLayer.BLOCK, above(giant, pos)));
    }

    private static BlockPos above(GiantEntity giant, BlockPos pos) {
        return pos.above(Mth.ceil(GiantMath.scale(giant.stage()) * 1.5f));
    }

    @Override
    protected boolean shouldShowName(GiantEntity giant) {
        return !portrait && super.shouldShowName(giant);
    }

    @Override
    public void render(GiantEntity giant, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        float scale = GiantMath.scale(giant.stage());
        float age = giant.tickCount + partial;
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(180 - (portrait ? yaw : giant.getViewYRot(partial))));
        pose.scale(-scale, -scale, scale);
        pose.translate(0, -1.5f, 0);
        model.setupAnim(giant, giant.stride(partial), giant.swing(partial), age, partial, 0);
        model.renderToBuffer(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(getTextureLocation(giant))), light, OverlayTexture.NO_OVERLAY);
        if (giant.doing() != GiantEntity.Doing.SIT) {
            model.renderToBuffer(pose, buffers.getBuffer(GLOW), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        }
        if (giant.cargo() > 0) {
            model.body.translateAndRotate(pose);
            for (int i = 0; i < giant.cargo(); i++) {
                float[] at = CARGO[i];
                pose.pushPose();
                pose.translate(at[0] / 16, -(12 + at[2]) / 16, at[1] / 16);
                pose.mulPose(Axis.YP.rotationDegrees(at[3]));
                pose.mulPose(Axis.ZP.rotationDegrees(at[0] * 2.5f));
                pose.scale(0.24f, 0.75f, 0.24f);
                pose.translate(-0.5f, 0, -0.5f);
                blocks.renderSingleBlock(giant.log(), pose, buffers, light, OverlayTexture.NO_OVERLAY);
                pose.popPose();
            }
        }
        pose.popPose();
        if (giant.lifted() != null && !portrait) {
            renderTree(giant, giant.lifted(), partial, pose, buffers, light);
        }
        if (!portrait) {
            super.render(giant, yaw, partial, pose, buffers, light);
        }
    }

    /** Der Baum löst sich aus dem Boden, kippt über die Schulter und verschwindet im Korb. */
    private void renderTree(GiantEntity giant, LiftedTree tree, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        float scale = GiantMath.scale(giant.stage());
        float q = Math.min(1, (tree.age + partial) / tree.length);
        float lift = smooth((q - 0.08f) / 0.5f);
        float stow = smooth((q - 0.58f) / 0.42f);
        Vec3 from = tree.base.getBottomCenter().subtract(giant.getPosition(partial));
        float yaw = giant.getViewYRot(partial) * Mth.DEG_TO_RAD;
        Vec3 ahead = new Vec3(-Mth.sin(yaw), 0, Mth.cos(yaw));
        Vec3 over = ahead.scale(0.35 * scale).add(0, 2.1 * scale, 0);
        Vec3 basket = ahead.scale(-0.5 * scale).add(0, 1.3 * scale, 0);
        Vec3 at = from.lerp(over, lift).lerp(basket, stow);
        float held = Mth.clamp(scale * 0.4f, 0.25f, 0.9f);
        float size = Mth.lerp(stow, Mth.lerp(lift, 1, held), 0.04f);
        float shake = (1 - lift) * Mth.sin(q * 90) * 4;
        pose.pushPose();
        pose.translate(at.x, at.y, at.z);
        pose.mulPose(Axis.YN.rotation(yaw));
        pose.mulPose(Axis.XP.rotationDegrees(shake - 62 * lift - 30 * stow));
        pose.mulPose(Axis.YP.rotation(yaw));
        pose.scale(size, size, size);
        pose.translate(-0.5, 0, -0.5);
        TreeView view = new TreeView(giant.level(), tree.base, tree.blocks, LightTexture.sky(light), LightTexture.block(light));
        tree.blocks.forEach((pos, state) -> {
            pose.pushPose();
            pose.translate(pos.getX(), pos.getY(), pos.getZ());
            var model = blocks.getBlockModel(state);
            long seed = state.getSeed(pos);
            for (RenderType type : model.getRenderTypes(state, RandomSource.create(seed), ModelData.EMPTY)) {
                blocks.getModelRenderer().tesselateBlock(view, model, state, pos, pose, buffers.getBuffer(RenderTypeHelper.getMovingBlockRenderType(type)), true,
                        RandomSource.create(), seed, OverlayTexture.NO_OVERLAY, ModelData.EMPTY, type);
            }
            pose.popPose();
        });
        pose.popPose();
    }

    private static float smooth(float t) {
        t = Mth.clamp(t, 0, 1);
        return t * t * (3 - 2 * t);
    }

    @Override
    protected void renderNameTag(GiantEntity giant, Component name, PoseStack pose, MultiBufferSource buffers, int light, float partial) {
        pose.pushPose();
        // Die Krone ist höher als der Körper, der Name soll darüber stehen.
        pose.translate(0, GiantMath.scale(giant.stage()) * (0.5f + giant.stage() * 0.25f), 0);
        super.renderNameTag(giant, name, pose, buffers, light, partial);
        pose.popPose();
    }
}
