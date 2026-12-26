package io.github.stanis360.schleimlabor.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.world.inventory.InventoryMenu;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.fluids.FluidStack;

/** Flüssigkeiten im Glas und im Menü. */
final class Liquid {
    private Liquid() {}

    private static TextureAtlasSprite sprite(FluidStack fluid) {
        return Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(IClientFluidTypeExtensions.of(fluid.getFluid()).getStillTexture(fluid));
    }

    /** Eine Schicht am Boden des Glases, Maße in Pixeln. */
    static void layer(PoseStack pose, MultiBufferSource buffers, FluidStack fluid, float inset, float y0, float y1, int light) {
        TextureAtlasSprite sprite = sprite(fluid);
        int color = IClientFluidTypeExtensions.of(fluid.getFluid()).getTintColor(fluid);
        int glow = Math.max(light & 0xFF, fluid.getFluidType().getLightLevel(fluid) << 4) | light & 0xFF0000;
        VertexConsumer out = buffers.getBuffer(RenderType.entityTranslucentCull(InventoryMenu.BLOCK_ATLAS));
        float a = inset / 16;
        float b = 1 - a;
        float low = y0 / 16;
        float high = y1 / 16;
        float u0 = sprite.getU(a);
        float u1 = sprite.getU(b);
        float v0 = sprite.getV(a);
        float v1 = sprite.getV(b);
        float side = sprite.getV(Math.min(1, high - low));
        float top = sprite.getV(0);
        PoseStack.Pose p = pose.last();
        quad(p, out, color, glow, new float[] {a, high, b, b, high, b, b, high, a, a, high, a}, u0, u1, v0, v1, 0, 1, 0);
        quad(p, out, color, glow, new float[] {a, low, b, b, low, b, b, high, b, a, high, b}, u0, u1, top, side, 0, 0, 1);
        quad(p, out, color, glow, new float[] {b, low, a, a, low, a, a, high, a, b, high, a}, u0, u1, top, side, 0, 0, -1);
        quad(p, out, color, glow, new float[] {b, low, b, b, low, a, b, high, a, b, high, b}, u0, u1, top, side, 1, 0, 0);
        quad(p, out, color, glow, new float[] {a, low, a, a, low, b, a, high, b, a, high, a}, u0, u1, top, side, -1, 0, 0);
    }

    private static void quad(PoseStack.Pose pose, VertexConsumer out, int color, int light, float[] c, float u0, float u1, float v0, float v1, float nx, float ny, float nz) {
        for (int i = 0; i < 4; i++) {
            out.addVertex(pose, c[i * 3], c[i * 3 + 1], c[i * 3 + 2]).setColor(color).setUv(i == 0 || i == 3 ? u0 : u1, i < 2 ? v1 : v0)
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
        }
    }

    /** Füllt eine Fläche im Menü von unten. */
    static void tank(GuiGraphics g, FluidStack fluid, int x, int y, int w, int h, float part) {
        if (fluid.isEmpty()) {
            return;
        }
        int height = Math.clamp(Math.round(h * part), 1, h);
        int color = IClientFluidTypeExtensions.of(fluid.getFluid()).getTintColor(fluid);
        TextureAtlasSprite sprite = sprite(fluid);
        g.enableScissor(x, y + h - height, x + w, y + h);
        RenderSystem.enableBlend();
        for (int dy = h - 16; dy > -16; dy -= 16) {
            for (int dx = 0; dx < w; dx += 16) {
                g.blit(x + dx, y + dy, 0, 16, 16, sprite, (color >> 16 & 255) / 255f, (color >> 8 & 255) / 255f, (color & 255) / 255f, (color >>> 24) / 255f);
            }
        }
        RenderSystem.disableBlend();
        g.disableScissor();
        g.fill(x, y + h - height, x + w, y + h - height + 1, 0x50FFFFFF);
    }
}
