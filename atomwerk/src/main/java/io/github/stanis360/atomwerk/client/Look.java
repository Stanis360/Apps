package io.github.stanis360.atomwerk.client;

import io.github.stanis360.atomwerk.Element;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FastColor;

/** Farben und Bausteine, die Menüs und JEI teilen. */
public final class Look {
    static final int PANEL = 0xFF25313B;
    static final int LIGHT = 0xFF5F7686;
    static final int DARK = 0xFF10171D;
    static final int WELL = 0xFF18212A;
    static final int ACCENT = 0xFF26BEB4;
    static final int TEXT = 0xFFEAF3F6;
    static final int SOFT = 0xFF9FB4C0;

    private Look() {}

    static void box(GuiGraphics g, int x, int y, int w, int h, int fill, int topLeft, int bottomRight) {
        g.fill(x, y, x + w, y + h, bottomRight);
        g.fill(x, y, x + w - 1, y + h - 1, topLeft);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, fill);
    }

    static void well(GuiGraphics g, int x, int y, int w, int h) {
        box(g, x, y, w, h, WELL, DARK, LIGHT);
    }

    static void bar(GuiGraphics g, int x, int y, int w, int h, double part, int color) {
        g.fill(x, y, x + w, y + h, DARK);
        g.fill(x, y, x + (int) Math.round(w * Math.clamp(part, 0, 1)), y + h, color);
    }

    /** Ein Feld wie im Periodensystem, 16 mal 16. */
    public static void chip(GuiGraphics g, Element e, int x, int y, boolean bright) {
        int c = 0xFF000000 | (bright ? e.color : FastColor.ARGB32.lerp(0.68F, e.color, 0x18212A));
        double luma = (c >> 16 & 255) * 0.3 + (c >> 8 & 255) * 0.59 + (c & 255) * 0.11;
        if (luma > 125) {
            // Immer helle Schrift auf dunklerem Feld: Der Dunkelmodus dreht dunkle Schrift sonst zu Weiß auf Weiß.
            c = 0xFF000000 | FastColor.ARGB32.lerp((float) (1 - 125 / luma), c, 0);
        }
        g.fill(x, y, x + 16, y + 16, FastColor.ARGB32.multiply(c, 0xFF9A9A9A));
        g.fill(x, y, x + 15, y + 15, c);
        Font font = Minecraft.getInstance().font;
        g.drawString(font, e.symbol, x + 8 - font.width(e.symbol) / 2, y + 4, 0xFFFFFFFF, false);
    }

    /** Zu langer Text wird kleiner statt abgeschnitten. */
    static void fit(GuiGraphics g, Component text, int x, int y, int width, int color) {
        Font font = Minecraft.getInstance().font;
        float scale = Math.min(1, (float) width / Math.max(1, font.width(text)));
        g.pose().pushPose();
        g.pose().translate(x, y + (1 - scale) * 4, 0);
        g.pose().scale(scale, scale, 1);
        g.drawString(font, text, 0, 0, color, false);
        g.pose().popPose();
    }

    public static String number(long n) {
        return n < 10_000 ? Long.toString(n) : n < 1_000_000 ? n / 1000 + "k" : (n < 1_000_000_000 ? String.format(java.util.Locale.ROOT, "%.1fM", n / 1e6) : String.format(java.util.Locale.ROOT, "%.1fG", n / 1e9)).replace(".0", "");
    }
}
