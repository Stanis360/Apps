package io.github.stanis360.sternweber.client;

import io.github.stanis360.sternweber.logic.BeastKind;
import net.minecraft.client.gui.GuiGraphics;

/** Die Sternentiere als flache Sternbilder, für den Himmel und das Menü. Punkte in Prozent, y zeigt nach unten. */
record BeastFigure(int[] points, int[] links) {
    private static final BeastFigure[] ALL = {
            // Fuchs: Schnauze, Ohr, Ohr, Nacken, Hüfte, Schwanz, Schwanzspitze, Hinterpfote, Vorderpfote, Brust
            new BeastFigure(new int[] {4, 42, 16, 14, 27, 26, 36, 40, 64, 42, 82, 28, 97, 40, 66, 84, 36, 86, 30, 56},
                    new int[] {0, 1, 1, 2, 2, 3, 3, 4, 4, 5, 5, 6, 4, 7, 9, 8, 0, 9, 3, 9}),
            // Eule: Ohr, Ohr, Auge, Auge, Schnabel, Flügel, Flügelspitze, Flügel, Flügelspitze, Füße
            new BeastFigure(new int[] {38, 12, 62, 12, 42, 28, 58, 28, 50, 38, 26, 46, 4, 24, 74, 46, 96, 24, 50, 88},
                    new int[] {0, 2, 2, 4, 4, 3, 3, 1, 0, 1, 2, 5, 5, 6, 3, 7, 7, 8, 5, 9, 9, 7}),
            // Hase: Ohr, Ohr, Kopf, Nase, Brust, Vorderpfote, Rücken, Schwanz, Hinterpfote
            new BeastFigure(new int[] {30, 4, 46, 6, 34, 36, 16, 44, 34, 62, 28, 90, 62, 50, 86, 70, 68, 92},
                    new int[] {0, 2, 1, 2, 2, 3, 3, 4, 4, 5, 2, 6, 6, 7, 7, 8, 8, 4}),
            // Wal: Maul, Stirn, Rücken, Schwanzansatz, Fluke, Fluke, Bauch, Flosse
            new BeastFigure(new int[] {4, 56, 18, 34, 46, 28, 76, 44, 96, 22, 98, 54, 40, 68, 52, 90},
                    new int[] {0, 1, 1, 2, 2, 3, 3, 4, 3, 5, 3, 6, 6, 0, 6, 7}),
            // Löwe: Schnauze, Mähne rundum, Rücken, Hüfte, Schwanz, Quaste, Hinterpfote, Vorderpfote
            new BeastFigure(new int[] {8, 42, 14, 16, 32, 8, 46, 24, 42, 46, 24, 56, 74, 38, 90, 22, 96, 4, 76, 88, 40, 88},
                    new int[] {0, 1, 1, 2, 2, 3, 3, 4, 4, 5, 5, 0, 3, 6, 6, 7, 7, 8, 6, 9, 4, 10}),
            // Schwan: Schnabel, Kopf, Hals, Brust, Flügel, Flügelspitze, Schwanz, Bauch
            new BeastFigure(new int[] {6, 26, 20, 14, 28, 34, 22, 60, 50, 44, 84, 18, 94, 56, 56, 82},
                    new int[] {0, 1, 1, 2, 2, 3, 3, 7, 7, 6, 6, 5, 5, 4, 4, 3, 4, 6})};

    static BeastFigure of(BeastKind kind) {
        return ALL[kind.ordinal()];
    }

    int count() {
        return points.length / 2;
    }

    /** Von -0,5 bis 0,5, nach rechts und nach oben. */
    double x(int i) {
        return points[i * 2] / 100.0 - 0.5;
    }

    double y(int i) {
        return 0.5 - points[i * 2 + 1] / 100.0;
    }

    static void draw(GuiGraphics g, BeastKind kind, int x, int y, int size, float alpha) {
        BeastFigure f = of(kind);
        int rgb = kind.color.rgb;
        for (int i = 0; i < f.links.length; i += 2) {
            Ui.line(g, x + f.points[f.links[i] * 2] * size / 100f, y + f.points[f.links[i] * 2 + 1] * size / 100f,
                    x + f.points[f.links[i + 1] * 2] * size / 100f, y + f.points[f.links[i + 1] * 2 + 1] * size / 100f, Draw.argb(rgb, 0.6f * alpha));
        }
        for (int i = 0; i < f.count(); i++) {
            int px = x + Math.round(f.points[i * 2] * size / 100f);
            int py = y + Math.round(f.points[i * 2 + 1] * size / 100f);
            g.fill(px - 1, py, px + 2, py + 1, Draw.argb(rgb, alpha));
            g.fill(px, py - 1, px + 1, py + 2, Draw.argb(rgb, alpha));
            g.fill(px, py, px + 1, py + 1, Draw.argb(Draw.WHITE, alpha));
        }
    }
}
