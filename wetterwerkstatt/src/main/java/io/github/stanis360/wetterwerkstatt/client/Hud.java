package io.github.stanis360.wetterwerkstatt.client;

import io.github.stanis360.wetterwerkstatt.WeatherConfig;
import io.github.stanis360.wetterwerkstatt.item.BottleItem;
import io.github.stanis360.wetterwerkstatt.logic.WeatherMath;
import io.github.stanis360.wetterwerkstatt.world.WeatherCell;
import io.github.stanis360.wetterwerkstatt.world.Weathers;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/** Kleines Schild oben links: welches Wetter und wie lange noch. */
final class Hud {
    private static final int HEIGHT = 22;

    private Hud() {}

    static void draw(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.options.hideGui || mc.getDebugOverlay().showDebugScreen() || !WeatherConfig.HUD.get()) {
            return;
        }
        WeatherCell cell = Weathers.at(Weathers.all(mc.level), mc.player.getX(), mc.player.getZ());
        if (cell == null) {
            return;
        }
        int left = cell.left(mc.level.getGameTime());
        Component name = BottleItem.title(cell.weather(), cell.grade());
        String clock = WeatherMath.clock(left);
        int x = WeatherConfig.HUD_X.get();
        int y = WeatherConfig.HUD_Y.get();
        int width = 26 + Math.max(mc.font.width(name), mc.font.width(clock) + 34) + 5;
        g.fill(x, y, x + width, y + HEIGHT, 0xB0141B2B);
        g.fill(x, y, x + 2, y + HEIGHT, 0xFF000000 | cell.weather().color());
        Style.icon(g, cell.weather(), x + 5, y + 3, 16);
        g.drawString(mc.font, name, x + 25, y + 3, Style.TEXT, false);
        g.drawString(mc.font, clock, x + 25, y + 12, Style.MUTED, false);
        int bar = x + 25 + mc.font.width(clock) + 5;
        int end = x + width - 5;
        float share = Math.min(1, left / (float) Math.max(1, cell.end() - cell.start()));
        g.fill(bar, y + 15, end, y + 17, 0xFF2B3550);
        g.fill(bar, y + 15, bar + Math.round((end - bar) * share), y + 17, 0xFF000000 | cell.weather().color());
    }
}
