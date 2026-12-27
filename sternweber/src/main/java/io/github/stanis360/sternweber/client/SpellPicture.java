package io.github.stanis360.sternweber.client;

import io.github.stanis360.sternweber.logic.OwnSpell;
import io.github.stanis360.sternweber.logic.Shape;
import io.github.stanis360.sternweber.logic.StarColor;
import net.minecraft.client.gui.GuiGraphics;

/** Malt einen eigenen Zauber als Sternbild. Die Form gibt die Plätze vor, die Farben füllen sie der Reihe nach. */
final class SpellPicture {
    /** Plätze in Prozent der Fläche, die ersten fünf gehören den Farben. */
    private static final int[][] POINTS = {
            {50, 14, 84, 80, 16, 80, 67, 47, 33, 47}, {50, 12, 86, 40, 72, 84, 28, 84, 14, 40}, {50, 50, 50, 10, 88, 40, 72, 88, 28, 88, 12, 40},
            {20, 18, 80, 18, 50, 50, 80, 82, 20, 82}, {10, 72, 30, 34, 50, 62, 70, 28, 90, 52}, {36, 12, 64, 34, 36, 58, 10, 34, 62, 72, 88, 88}};
    private static final int[][] LINKS = {
            {0, 3, 3, 1, 1, 2, 2, 4, 4, 0}, {0, 1, 1, 2, 2, 3, 3, 4, 4, 0}, {0, 1, 0, 2, 0, 3, 0, 4, 0, 5},
            {0, 1, 1, 2, 2, 0, 2, 3, 3, 4, 4, 2}, {0, 1, 1, 2, 2, 3, 3, 4}, {0, 1, 1, 2, 2, 3, 3, 0, 2, 4, 4, 5}};

    private SpellPicture() {}

    static int x(Shape shape, int index, int x, int w) {
        return x + POINTS[shape.ordinal()][index * 2] * w / 100;
    }

    static int y(Shape shape, int index, int y, int h) {
        return y + POINTS[shape.ordinal()][index * 2 + 1] * h / 100;
    }

    static void draw(GuiGraphics g, OwnSpell spell, int x, int y, int w, int h, boolean large) {
        Shape shape = spell.shape();
        int[] links = LINKS[shape.ordinal()];
        for (int i = 0; i < links.length; i += 2) {
            line(g, spell, links[i], links[i + 1], x, y, w, h);
        }
        int count = POINTS[shape.ordinal()].length / 2;
        for (int i = 0; i < count; i++) {
            int px = x(shape, i, x, w);
            int py = y(shape, i, y, h);
            if (i < spell.colors().size()) {
                int rgb = spell.colors().get(i).rgb;
                if (large) {
                    Ui.glow(g, px, py, 10, rgb, 0.4f);
                }
                Ui.star(g, px, py, rgb, large ? 9 : 2, 1);
            } else {
                int dim = Draw.argb(0x8C98C8, 0.5f);
                g.fill(px - 1, py, px + 2, py + 1, dim);
                g.fill(px, py - 1, px + 1, py + 2, dim);
            }
        }
    }

    private static void line(GuiGraphics g, OwnSpell spell, int a, int b, int x, int y, int w, int h) {
        Shape shape = spell.shape();
        float x1 = x(shape, a, x, w);
        float y1 = y(shape, a, y, h);
        float x2 = x(shape, b, x, w);
        float y2 = y(shape, b, y, h);
        int from = color(spell, a);
        int to = color(spell, b);
        boolean lit = Math.max(a, b) < spell.colors().size();
        int parts = 12;
        for (int i = 0; i < parts; i++) {
            float s = i / (float) parts;
            float e = (i + 1) / (float) parts;
            Ui.line(g, x1 + (x2 - x1) * s, y1 + (y2 - y1) * s, x1 + (x2 - x1) * e, y1 + (y2 - y1) * e, Draw.argb(Draw.mix(from, to, s), lit ? 0.9f : 0.3f));
        }
    }

    private static int color(OwnSpell spell, int index) {
        return index < spell.colors().size() ? spell.colors().get(index).rgb : 0x8C98C8;
    }

    /** Ein Stück Nachthimmel als Hintergrund, eingefärbt von den Sternen des Zaubers. */
    static void sky(GuiGraphics g, OwnSpell spell, int x, int y, int w, int h) {
        int tile = 4;
        for (int ty = 0; ty < h; ty += tile) {
            for (int tx = 0; tx < w; tx += tile) {
                int color = 0x0E1330;
                for (int i = 0; i < spell.colors().size(); i++) {
                    StarColor star = spell.colors().get(i);
                    double distance = Math.hypot(x(spell.shape(), i, 0, w) - tx - 2, y(spell.shape(), i, 0, h) - ty - 2);
                    double near = Math.max(0, 1 - distance / 42);
                    color = Draw.mix(color, star.rgb, (float) (near * near * 0.4));
                }
                int right = Math.min(x + w, x + tx + tile);
                int bottom = Math.min(y + h, y + ty + tile);
                g.fill(x + tx, y + ty, right, bottom, 0xFF000000 | color);
                int hash = (tx * 374761393 + ty * 668265263) * 1274126177 >>> 8;
                if (hash % 13 == 0 && x + tx + 2 < right) {
                    g.fill(x + tx + 1, y + ty + 1, x + tx + 2, y + ty + 2, 0x80DDE6FF);
                }
            }
        }
    }
}
