package io.github.stanis360.sternengiesserei.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.stanis360.sternengiesserei.Content;
import io.github.stanis360.sternengiesserei.Sternengiesserei;
import io.github.stanis360.sternengiesserei.block.CasterBlockEntity;
import io.github.stanis360.sternengiesserei.logic.Metal;
import io.github.stanis360.sternengiesserei.logic.Shape;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Form, Guss und fertiges Teil auf Gießtisch und Gießbecken. */
final class CasterRenderer implements BlockEntityRenderer<CasterBlockEntity> {
    @Override
    public void render(CasterBlockEntity caster, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Shape shape = caster.shape();
        float shown = Mth.lerp(partialTick, caster.shownBefore, caster.shown);
        if (caster.basin()) {
            basin(caster, shown, pose, buffers, light);
            return;
        }
        if (shape != null) {
            Paint.plate(pose.last(), buffers.getBuffer(Paint.SOLID), Paint.sprite(mold(shape)), 0xFFFFFFFF, light, 0.5f, 0.5f, 6.4f / 16, 10.2f / 16);
            if (!caster.fluid().isEmpty() && shown > 0) {
                Paint.plate(pose.last(), buffers.getBuffer(Paint.GLOW), Paint.sprite(cavity(shape)), Paint.fade(heat(caster), Math.min(1, shown * 1.6f)),
                        glow(caster, light), 0.5f, 0.5f, 6.4f / 16, 10.3f / 16 + shown * 0.012f);
            }
        }
        ItemStack done = caster.output();
        if (!done.isEmpty()) {
            pose.pushPose();
            pose.translate(0.5f, 10.8f / 16, 0.5f);
            pose.mulPose(Axis.XP.rotationDegrees(90));
            pose.mulPose(Axis.YP.rotationDegrees(180));
            pose.mulPose(Axis.ZP.rotationDegrees(180));
            pose.scale(0.72f, 0.72f, 0.72f);
            Minecraft.getInstance().getItemRenderer().renderStatic(done, ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, pose, buffers, caster.getLevel(), 0);
            pose.popPose();
        }
    }

    private static void basin(CasterBlockEntity caster, float shown, PoseStack pose, MultiBufferSource buffers, int light) {
        if (!caster.fluid().isEmpty() && shown > 0) {
            float y = (3.05f + 7.2f * shown) / 16;
            Paint.surface(pose.last(), buffers, heat(caster), 2 / 16f, 2 / 16f, 14 / 16f, 14 / 16f, y);
        }
        ItemStack block = caster.output();
        if (!block.isEmpty()) {
            pose.pushPose();
            pose.translate(0.5f, 9 / 16f, 0.5f);
            pose.scale(1.46f, 1.46f, 1.46f);
            Minecraft.getInstance().getItemRenderer().renderStatic(block, ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, pose, buffers, caster.getLevel(), 0);
            pose.popPose();
        }
    }

    static ResourceLocation mold(Shape shape) {
        return Sternengiesserei.id("block/mold/" + shape.id());
    }

    static ResourceLocation cavity(Shape shape) {
        return Sternengiesserei.id("block/mold/" + shape.id() + "_cavity");
    }

    /** Erst glüht der Guss, dann nimmt er langsam die Farbe des festen Metalls an. */
    private static int heat(CasterBlockEntity caster) {
        Metal metal = Content.metal(caster.fluid().getFluid());
        int molten = Paint.color(caster.fluid().getFluid());
        return metal == null ? molten : Paint.mix(Paint.mix(molten, 0xFFFFFFFF, 0.25f), 0xFF000000 | metal.solid, caster.cooled());
    }

    private static int glow(CasterBlockEntity caster, int light) {
        int block = (int) Mth.lerp(caster.cooled(), 15, LightTexture.block(light));
        return LightTexture.pack(block, Math.max(LightTexture.sky(light), block));
    }
}
