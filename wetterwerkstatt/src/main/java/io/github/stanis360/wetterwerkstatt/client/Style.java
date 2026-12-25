package io.github.stanis360.wetterwerkstatt.client;

import com.mojang.blaze3d.systems.RenderSystem;
import io.github.stanis360.wetterwerkstatt.Wetterwerkstatt;
import io.github.stanis360.wetterwerkstatt.logic.Weather;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;

/** Farben und Formen der Menüs: Messing auf Nachtblau. */
final class Style {
    static final int TEXT = 0xFFF2F1EA;
    static final int MUTED = 0xFF9FB0C8;
    static final int BRASS = 0xFFE0A856;
    static final int BRASS_DARK = 0xFF8A5E2E;
    static final int PANEL = 0xFF18223A;
    static final int PANEL_LOW = 0xFF111829;
    static final int WELL = 0xFF0B101D;
    static final int LINE = 0xFF33436A;
    static final int GOOD = 0xFF8FE39A;
    static final int WARN = 0xFFFFC861;

    private Style() {}

    static void panel(GuiGraphics g, int x, int y, int width, int height) {
        g.fill(x, y, x + width, y + height, 0xFF05070C);
        g.fill(x + 1, y + 1, x + width - 1, y + height - 1, BRASS_DARK);
        g.fill(x + 1, y + 1, x + width - 2, y + 2, BRASS);
        g.fill(x + 1, y + 1, x + 2, y + height - 2, BRASS);
        g.fillGradient(x + 3, y + 3, x + width - 3, y + height - 3, PANEL, PANEL_LOW);
        for (int i = 0; i < 4; i++) {
            int cx = i % 2 == 0 ? x : x + width - 5;
            int cy = i < 2 ? y : y + height - 5;
            g.fill(cx, cy, cx + 5, cy + 5, 0xFF05070C);
            g.fill(cx + 1, cy + 1, cx + 4, cy + 4, BRASS);
            g.fill(cx + 2, cy + 2, cx + 4, cy + 4, BRASS_DARK);
        }
    }

    static void well(GuiGraphics g, int x, int y, int width, int height) {
        g.fill(x, y, x + width, y + height, LINE);
        g.fill(x + 1, y + 1, x + width - 1, y + height - 1, WELL);
    }

    static void slot(GuiGraphics g, int x, int y) {
        well(g, x - 1, y - 1, 18, 18);
    }

    static void button(GuiGraphics g, int x, int y, int width, int height, Component text, boolean on, boolean hovered, boolean enabled) {
        int edge = !enabled ? 0xFF2A344E : on ? BRASS : hovered ? TEXT : LINE;
        g.fill(x, y, x + width, y + height, edge);
        g.fillGradient(x + 1, y + 1, x + width - 1, y + height - 1, on ? 0xFF4A3A24 : hovered && enabled ? 0xFF2D3D63 : 0xFF223050, on ? 0xFF33281A : 0xFF1A2540);
        Font font = Minecraft.getInstance().font;
        g.drawString(font, text, x + (width - font.width(text)) / 2, y + (height - 8) / 2 + (height % 2 == 0 ? 0 : 1), enabled ? TEXT : 0xFF5F6D8A, false);
    }

    static void icon(GuiGraphics g, Weather weather, int x, int y, int size) {
        RenderSystem.enableBlend();
        g.blit(Wetterwerkstatt.id("textures/weather/" + weather.id() + ".png"), x, y, size, size, 0, 0, 32, 32, 32, 32);
        RenderSystem.disableBlend();
    }

    /** Schreibt umbrochenen Text und gibt die nächste freie Zeile zurück. */
    static int text(GuiGraphics g, FormattedText text, int x, int y, int width, int color) {
        Font font = Minecraft.getInstance().font;
        for (FormattedCharSequence line : font.split(text, width)) {
            g.drawString(font, line, x, y, color, false);
            y += 10;
        }
        return y;
    }

    static boolean inside(double mouseX, double mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseY >= y && mouseX < x + width && mouseY < y + height;
    }
}
