package io.github.stanis360.sternweber.client;

import io.github.stanis360.sternweber.logic.Shape;
import io.github.stanis360.sternweber.logic.StarColor;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/** Farben und kleine Zeichnungen, die Menü und Anzeige teilen. */
final class Ui {
    static final int PANEL = 0xFF0C1022;
    static final int PANEL_HOVER = 0xFF1D2548;
    static final int BORDER = 0xFFC9A45C;
    static final int EDGE = 0xFF3A4470;
    static final int TEXT = 0xFFEEF1FA;
    static final int MUTED = 0xFFA2ACCB;
    static final int GOLD = 0xFFFFD77A;
    static final int GOOD = 0xFF9BE3A8;
    static final int WARN = 0xFFFFB45C;

    /** Beispielbilder der Formen: erst Punkte auf 16 mal 16, dann Verbindungen. */
    private static final int[][] SHAPE_POINTS = {
            {8, 2, 14, 13, 2, 13}, {8, 1, 14, 6, 12, 14, 4, 14, 2, 6}, {8, 8, 8, 1, 15, 7, 12, 15, 4, 15, 1, 7},
            {2, 2, 14, 2, 8, 8, 14, 14, 2, 14}, {1, 12, 5, 4, 10, 11, 15, 3}, {6, 1, 11, 5, 6, 10, 1, 5, 10, 14, 15, 15}};
    private static final int[][] SHAPE_LINKS = {
            {0, 1, 1, 2, 2, 0}, {0, 1, 1, 2, 2, 3, 3, 4, 4, 0}, {0, 1, 0, 2, 0, 3, 0, 4, 0, 5},
            {0, 1, 1, 2, 2, 0, 2, 3, 3, 4, 4, 2}, {0, 1, 1, 2, 2, 3}, {0, 1, 1, 2, 2, 3, 3, 0, 2, 4, 4, 5}};

    private Ui() {}

    static Component name(Shape shape, StarColor color) {
        return Component.translatable("constellation.sternweber." + shape.id() + "." + color.id());
    }

    static Component effect(Shape shape, StarColor color) {
        return Component.translatable("effect.sternweber." + shape.id() + "." + color.id());
    }

    static void frame(GuiGraphics g, int x, int y, int w, int h, int edge, int fill) {
        g.fill(x, y, x + w, y + h, edge);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, fill);
    }

    /** Hintergrund des Menüs: Nachtblau mit kleinen Sternen, goldener Rand mit verzierten Ecken. */
    static void window(GuiGraphics g, int w, int h) {
        g.fill(0, 0, w, h, 0xFF6E5630);
        g.fill(1, 0, w - 1, h - 1, BORDER);
        g.fill(1, 1, w - 1, h - 1, 0xFF0A0E20);
        g.fillGradient(2, 2, w - 2, h - 2, 0xFF1C2348, 0xFF10142B);
        for (int i = 0; i < 70; i++) {
            int hash = (i * 374761393 ^ i * 668265263 >>> 7) & 0x7FFFFFFF;
            int x = 4 + hash % (w - 8);
            int y = 4 + hash / 613 % (h - 8);
            g.fill(x, y, x + 1, y + 1, Draw.argb(0xC8D4FF, 0.12f + hash % 5 * 0.06f));
        }
        for (int cx = 0; cx < w; cx += w - 1) {
            for (int cy = 0; cy < h; cy += h - 1) {
                g.fill(cx - 3, cy, cx + 4, cy + 1, BORDER);
                g.fill(cx, cy - 3, cx + 1, cy + 4, BORDER);
                g.fill(cx - 1, cy - 1, cx + 2, cy + 2, GOLD);
                g.fill(cx, cy, cx + 1, cy + 1, 0xFFFFFFFF);
            }
        }
    }

    /** Runder Schein aus drei Stufen. */
    static void glow(GuiGraphics g, int cx, int cy, int radius, int rgb, float alpha) {
        for (int step = 0; step < 3; step++) {
            int size = Math.max(1, radius - step * Math.max(1, radius / 3));
            int cut = Math.max(1, size / 3);
            int color = Draw.argb(rgb, alpha * 0.45f);
            g.fill(cx - size + cut, cy - size, cx + size + 1 - cut, cy - size + cut, color);
            g.fill(cx - size, cy - size + cut, cx + size + 1, cy + size + 1 - cut, color);
            g.fill(cx - size + cut, cy + size + 1 - cut, cx + size + 1 - cut, cy + size + 1, color);
        }
    }

    /** Ein Stern aus Bildpunkten, je größer desto mehr Zacken. */
    static void star(GuiGraphics g, int cx, int cy, int rgb, int size, float alpha) {
        int color = Draw.argb(rgb, alpha);
        int light = Draw.argb(Draw.mix(rgb, Draw.WHITE, 0.7f), alpha);
        int arm = 2 + Math.min(3, size / 3);
        g.fill(cx - arm, cy, cx + arm + 1, cy + 1, color);
        g.fill(cx, cy - arm, cx + 1, cy + arm + 1, color);
        g.fill(cx - 1, cy - 1, cx + 2, cy + 2, size > 1 ? light : color);
        if (size >= 5) {
            g.fill(cx - 2, cy - 2, cx - 1, cy - 1, color);
            g.fill(cx + 2, cy - 2, cx + 3, cy - 1, color);
            g.fill(cx - 2, cy + 2, cx - 1, cy + 3, color);
            g.fill(cx + 2, cy + 2, cx + 3, cy + 3, color);
        }
        g.fill(cx, cy, cx + 1, cy + 1, Draw.argb(Draw.WHITE, alpha));
    }

    static void line(GuiGraphics g, float x1, float y1, float x2, float y2, int argb) {
        int steps = Math.max(1, (int) Math.max(Math.abs(x2 - x1), Math.abs(y2 - y1)));
        for (int i = 0; i <= steps; i++) {
            int x = Math.round(x1 + (x2 - x1) * i / steps);
            int y = Math.round(y1 + (y2 - y1) * i / steps);
            g.fill(x, y, x + 1, y + 1, argb);
        }
    }

    static void shape(GuiGraphics g, int x, int y, Shape shape, int rgb) {
        int[] points = SHAPE_POINTS[shape.ordinal()];
        int[] links = SHAPE_LINKS[shape.ordinal()];
        for (int i = 0; i < links.length; i += 2) {
            line(g, x + points[links[i] * 2], y + points[links[i] * 2 + 1], x + points[links[i + 1] * 2], y + points[links[i + 1] * 2 + 1], Draw.argb(rgb, 0.55f));
        }
        for (int i = 0; i < points.length; i += 2) {
            int px = x + points[i];
            int py = y + points[i + 1];
            g.fill(px - 1, py, px + 2, py + 1, Draw.argb(rgb, 1));
            g.fill(px, py - 1, px + 1, py + 2, Draw.argb(rgb, 1));
            g.fill(px, py, px + 1, py + 1, 0xFFFFFFFF);
        }
    }

    static String number(double value) {
        String[] units = {"", " k", " Mio", " Mrd", " Bio", " Brd"};
        int unit = 0;
        double v = value;
        while (v >= 9999.5 && unit < units.length - 1 || unit > 0 && v >= 999.5 && unit < units.length - 1) {
            v /= 1000;
            unit++;
        }
        return String.format(Locale.GERMANY, v < 10 && v != Math.rint(v) || unit > 0 && v < 100 ? "%.1f" : "%.0f", v) + units[unit];
    }

}
