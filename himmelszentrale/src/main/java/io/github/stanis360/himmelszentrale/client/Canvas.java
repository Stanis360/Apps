package io.github.stanis360.himmelszentrale.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/** Eine Fläche zum Zeichnen: das Menü oder ein Bildschirm in der Welt. So sehen beide gleich aus. */
abstract class Canvas {
    private static final FormattedText DOTS = FormattedText.of("…");

    final Font font = Minecraft.getInstance().font;

    abstract void fill(float x, float y, float width, float height, int argb);

    abstract void text(FormattedCharSequence text, float x, float y, float scale, int argb);

    abstract void item(ItemStack stack, float x, float y, float size);

    /** Ein ganzes Bild, auf diese Fläche gezogen. */
    abstract void image(ResourceLocation texture, float x, float y, float width, float height);

    /** Alles danach liegt über dem, was schon da ist. In der Welt braucht das einen kleinen Abstand. */
    void raise() {}

    void lower() {}

    final void text(Component text, float x, float y, float scale, int argb) {
        text(text.getVisualOrderText(), x, y, scale, argb);
    }

    final void textRight(Component text, float right, float y, float scale, int argb) {
        text(text, right - font.width(text) * scale, y, scale, argb);
    }

    final void textCentered(Component text, float center, float y, float scale, int argb) {
        text(text, center - font.width(text) * scale / 2, y, scale, argb);
    }

    /** Kürzt mit drei Punkten, wenn der Platz nicht reicht. */
    final void fitted(Component text, float x, float y, float maxWidth, float scale, int argb) {
        int max = (int) (maxWidth / scale);
        if (font.width(text) <= max) {
            text(text, x, y, scale, argb);
        } else if (max > font.width(DOTS)) {
            FormattedText cut = FormattedText.composite(font.substrByWidth(text, max - font.width(DOTS)), DOTS);
            text(Language.getInstance().getVisualOrder(cut), x, y, scale, argb);
        }
    }

    final void bar(float x, float y, float width, float height, float share, int color) {
        fill(x, y, width, height, Style.TRACK);
        if (share > 0) {
            raise();
            fill(x, y, Math.max(1, width * share), height, 0xFF000000 | color);
            lower();
        }
    }
}
