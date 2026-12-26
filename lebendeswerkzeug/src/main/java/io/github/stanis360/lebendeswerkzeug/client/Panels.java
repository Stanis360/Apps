package io.github.stanis360.lebendeswerkzeug.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvents;

/** Rahmen, Kästen und Balken der beiden Menüs. */
final class Panels {
    static final int TEXT = 0xFFF3E6D2;
    static final int SOFT = 0xFFB89F92;
    static final int GOLD = 0xFFFFC777;
    static final int GOOD = 0xFF9BE08A;
    static final int BAD = 0xFFFF9880;

    private Panels() {}

    static void window(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x + 2, y, x + w - 2, y + h, 0xFF120C12);
        g.fill(x, y + 2, x + w, y + h - 2, 0xFF120C12);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0xFFB4623C);
        g.fill(x + 2, y + 2, x + w - 1, y + h - 1, 0xFF6E3A26);
        g.fillGradient(x + 3, y + 3, x + w - 3, y + h - 3, 0xFF3A2A31, 0xFF271C26);
        for (int[] c : new int[][] {{x + 2, y + 2}, {x + w - 5, y + 2}, {x + 2, y + h - 5}, {x + w - 5, y + h - 5}}) {
            g.fill(c[0], c[1], c[0] + 3, c[1] + 3, 0xFFE9A06C);
        }
    }

    static void inset(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + h, 0xFF150F16);
        g.fill(x + 1, y + 1, x + w, y + h, 0xFF5A4048);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0xFF1F1620);
    }

    static void tile(GuiGraphics g, int x, int y, int w, int h, boolean hovered, int border, int fill) {
        g.fill(x, y, x + w, y + h, hovered ? 0xFFFFF0D8 : border);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, fill);
    }

    static void bar(GuiGraphics g, int x, int y, int w, int h, float part, int from, int to) {
        g.fill(x, y, x + w, y + h, 0xFF150F16);
        int full = Math.round((w - 2) * Math.clamp(part, 0, 1));
        if (part > 0 && full == 0) {
            full = 1;
        }
        if (full > 0) {
            g.fillGradient(x + 1, y + 1, x + 1 + full, y + h - 1, from, to);
        }
    }

    static void click() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
    }
}
