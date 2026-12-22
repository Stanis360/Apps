package io.github.stanis360.weltenbaum.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;

/** Farben und Rahmen der beiden Menüs: dunkle Rinde mit hellem Holzrand. */
final class Palette {
    static final int EDGE = 0xFF23140E;
    static final int RIM = 0xFFC98F52;
    static final int RIM_DARK = 0xFF8A5A32;
    static final int BARK = 0xFF3A251B;
    static final int PANEL = 0xFF2A1A13;
    static final int SLOT = 0xFF1C110C;
    static final int SLOT_EDGE = 0xFF6B4931;
    static final int TEXT = 0xFFF6EAD6;
    static final int MUTED = 0xFFC2A78A;
    static final int GOLD = 0xFFFFD76A;
    static final int GOOD = 0xFF9BE07A;
    static final int WARN = 0xFFFFB061;

    private Palette() {}

    static void window(GuiGraphics g, int x, int y, int width, int height, AbstractContainerMenu menu) {
        g.fill(x + 1, y, x + width - 1, y + height, EDGE);
        g.fill(x, y + 1, x + width, y + height - 1, EDGE);
        g.fill(x + 1, y + 1, x + width - 1, y + height - 1, RIM_DARK);
        g.fill(x + 1, y + 1, x + width - 2, y + height - 2, RIM);
        g.fill(x + 3, y + 3, x + width - 3, y + height - 3, BARK);
        // Feine Rindenmaserung, damit die Fläche nicht wie Plastik wirkt.
        for (int i = 0; i < width * height / 260; i++) {
            int px = 4 + Math.floorMod(i * 7919, width - 9);
            int py = 4 + Math.floorMod(i * 104729, height - 16);
            g.fill(x + px, y + py, x + px + 1, y + py + 3 + i % 6, i % 3 == 0 ? 0xFF442C20 : 0xFF321F16);
        }
        for (Slot slot : menu.slots) {
            slot(g, x + slot.x, y + slot.y);
        }
    }

    static void slot(GuiGraphics g, int x, int y) {
        g.fill(x - 1, y - 1, x + 17, y + 17, SLOT_EDGE);
        g.fill(x - 1, y - 1, x + 16, y + 16, 0xFF120A07);
        g.fill(x, y, x + 16, y + 16, SLOT);
    }

    static void panel(GuiGraphics g, int x, int y, int width, int height) {
        g.fill(x - 1, y - 1, x + width + 1, y + height + 1, 0xFF120A07);
        g.fill(x, y, x + width + 1, y + height + 1, SLOT_EDGE);
        g.fill(x, y, x + width, y + height, PANEL);
    }

    static int shade(int rgb, float factor) {
        int r = Math.clamp((int) ((rgb >> 16 & 255) * factor), 0, 255);
        int g = Math.clamp((int) ((rgb >> 8 & 255) * factor), 0, 255);
        int b = Math.clamp((int) ((rgb & 255) * factor), 0, 255);
        return 0xFF000000 | r << 16 | g << 8 | b;
    }
}
