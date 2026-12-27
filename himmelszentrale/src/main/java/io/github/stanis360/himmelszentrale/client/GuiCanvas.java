package io.github.stanis360.himmelszentrale.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/** Zeichnet ins Menü. Hier liegt immer oben, was zuletzt kommt. */
final class GuiCanvas extends Canvas {
    private final GuiGraphics g;

    GuiCanvas(GuiGraphics g) {
        this.g = g;
    }

    @Override
    void fill(float x, float y, float width, float height, int argb) {
        g.fill(Math.round(x), Math.round(y), Math.round(x + width), Math.round(y + height), argb);
    }

    @Override
    void text(FormattedCharSequence text, float x, float y, float scale, int argb) {
        if (scale == 1) {
            g.drawString(font, text, Math.round(x), Math.round(y), argb, false);
            return;
        }
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(scale, scale, 1);
        g.drawString(font, text, 0, 0, argb, false);
        g.pose().popPose();
    }

    @Override
    void image(ResourceLocation texture, float x, float y, float width, float height) {
        int w = Math.round(width);
        int h = Math.round(height);
        g.blit(texture, Math.round(x), Math.round(y), 0, 0, w, h, w, h);
    }

    @Override
    void item(ItemStack stack, float x, float y, float size) {
        g.pose().pushPose();
        g.pose().translate(Math.round(x), Math.round(y), 0);
        g.pose().scale(size / 16, size / 16, 1);
        g.renderItem(stack, 0, 0);
        g.pose().popPose();
    }
}
