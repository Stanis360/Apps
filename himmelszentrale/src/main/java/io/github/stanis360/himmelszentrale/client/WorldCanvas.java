package io.github.stanis360.himmelszentrale.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.joml.Matrix4f;

/** Zeichnet auf einen Bildschirm in der Welt. Die Ebenen liegen einen Hauch auseinander, sonst flimmert es von weitem. */
final class WorldCanvas extends Canvas {
    private static final float STEP = 0.006f;
    private static final int LIGHT = LightTexture.FULL_BRIGHT;

    private final PoseStack pose;
    private final MultiBufferSource buffers;
    private final Level level;
    private final float step;
    private int depth;

    /** @param units Bildpunkte je Block. {@code pose} ist schon so skaliert, dass 1 ein Bildpunkt ist. */
    WorldCanvas(PoseStack pose, MultiBufferSource buffers, Level level, int units) {
        this.pose = pose;
        this.buffers = buffers;
        this.level = level;
        step = STEP * units;
    }

    @Override
    void raise() {
        depth++;
    }

    @Override
    void lower() {
        depth--;
    }

    @Override
    void fill(float x, float y, float width, float height, int argb) {
        Matrix4f matrix = pose.last().pose();
        VertexConsumer out = buffers.getBuffer(RenderType.textBackground());
        float z = depth * step;
        out.addVertex(matrix, x, y + height, z).setColor(argb).setLight(LIGHT);
        out.addVertex(matrix, x + width, y + height, z).setColor(argb).setLight(LIGHT);
        out.addVertex(matrix, x + width, y, z).setColor(argb).setLight(LIGHT);
        out.addVertex(matrix, x, y, z).setColor(argb).setLight(LIGHT);
    }

    @Override
    void text(FormattedCharSequence text, float x, float y, float scale, int argb) {
        pose.pushPose();
        pose.translate(x, y, depth * step + step / 2);
        pose.scale(scale, scale, 1);
        font.drawInBatch(text, 0, 0, argb, false, pose.last().pose(), buffers, Font.DisplayMode.NORMAL, 0, LIGHT);
        pose.popPose();
    }

    @Override
    void image(ResourceLocation texture, float x, float y, float width, float height) {
        Matrix4f matrix = pose.last().pose();
        VertexConsumer out = buffers.getBuffer(RenderType.text(texture));
        float z = depth * step;
        out.addVertex(matrix, x, y + height, z).setColor(-1).setUv(0, 1).setLight(LIGHT);
        out.addVertex(matrix, x + width, y + height, z).setColor(-1).setUv(1, 1).setLight(LIGHT);
        out.addVertex(matrix, x + width, y, z).setColor(-1).setUv(1, 0).setLight(LIGHT);
        out.addVertex(matrix, x, y, z).setColor(-1).setUv(0, 0).setLight(LIGHT);
    }

    @Override
    void item(ItemStack stack, float x, float y, float size) {
        pose.pushPose();
        pose.translate(x + size / 2, y + size / 2, depth * step + step / 2);
        // Fast flach gedrückt, damit der Gegenstand wie ein Bild auf dem Schirm klebt.
        pose.scale(size, -size, step / 2);
        Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemDisplayContext.GUI, LIGHT, OverlayTexture.NO_OVERLAY, pose, buffers, level, 0);
        pose.popPose();
    }
}
