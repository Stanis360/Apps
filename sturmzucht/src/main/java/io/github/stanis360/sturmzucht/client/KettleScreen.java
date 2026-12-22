package io.github.stanis360.sturmzucht.client;

import io.github.stanis360.sturmzucht.block.KettleBlockEntity;
import io.github.stanis360.sturmzucht.logic.StormMath;
import io.github.stanis360.sturmzucht.menu.KettleMenu;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Set;
import java.util.function.IntUnaryOperator;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/** Das Menü ist komplett gezeichnet statt aus einer Textur, darum lässt es sich leicht umbauen. */
public final class KettleScreen extends AbstractContainerScreen<KettleMenu> {
    private static final int BACKGROUND = 0xFF172131;
    private static final int PANEL = 0xFF0F1724;
    private static final int BORDER = 0xFFD0764C;
    private static final int SLOT = 0xFF0C121C;
    private static final int SLOT_EDGE = 0xFF45566F;
    private static final int TEXT = 0xFFE9EFF7;
    private static final int MUTED = 0xFFA3B4C9;
    private static final int YELLOW = 0xFFFFD65C;
    private static final int GOOD = 0xFF8CD9FF;
    private static final int WARN = 0xFFFFB45C;
    private static final int PICTURE_X = 9;
    private static final int PICTURE_Y = 20;
    private static final int PICTURE_SIZE = 60;
    private static final int BAR_X = 78;
    private static final int BAR_WIDTH = 125;
    private static final int PANEL_Y = 105;
    private static final String[] SLOT_HINTS = {"water", "fuel", "dust", "heart", "power", "speed", "saving", "coil"};
    private static final Set<KettleBlockEntity.Status> FINE = EnumSet.of(KettleBlockEntity.Status.GROWING,
            KettleBlockEntity.Status.STABLE, KettleBlockEntity.Status.FULL);

    private final KettleBlockEntity kettle;

    public KettleScreen(KettleMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        kettle = menu.kettle;
        imageWidth = KettleMenu.WIDTH;
        imageHeight = KettleMenu.HEIGHT;
    }

    @Override
    protected void init() {
        super.init();
        addRenderableWidget(new SettingSlider(leftPos + 9, topPos + 85, "water", kettle.waterSetting(), KettleMenu::waterButton));
        addRenderableWidget(new SettingSlider(leftPos + 108, topPos + 85, "heat", kettle.heatSetting(), KettleMenu::heatButton));
    }

    private final class SettingSlider extends AbstractSliderButton {
        private final String key;
        private final IntUnaryOperator button;
        private int sent;

        SettingSlider(int x, int y, String key, int start, IntUnaryOperator button) {
            super(x, y, 95, 16, Component.empty(), start / (double) StormMath.MAX_SETTING);
            this.key = key;
            this.button = button;
            this.sent = start;
            setTooltip(Tooltip.create(Component.translatable("gui.sturmzucht." + key + ".hint")));
            updateMessage();
        }

        private int setting() {
            return (int) Math.round(value * StormMath.MAX_SETTING);
        }

        @Override
        protected void updateMessage() {
            setMessage(Component.translatable("gui.sturmzucht." + key, setting()));
        }

        @Override
        protected void applyValue() {
            if (setting() != sent && minecraft != null && minecraft.gameMode != null) {
                sent = setting();
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, button.applyAsInt(sent));
            }
        }
    }

    /** Der Container verschluckt sonst das Ziehen, bevor es beim Regler ankommt. */
    @Override
    public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        if (getFocused() instanceof SettingSlider slider && isDragging() && button == 0) {
            return slider.mouseDragged(x, y, button, dx, dy);
        }
        return super.mouseDragged(x, y, button, dx, dy);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        g.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, BORDER);
        g.fill(leftPos + 1, topPos + 1, leftPos + imageWidth - 1, topPos + imageHeight - 1, BACKGROUND);
        for (Slot slot : menu.slots) {
            int x = leftPos + slot.x;
            int y = topPos + slot.y;
            g.fill(x - 1, y - 1, x + 17, y + 17, SLOT_EDGE);
            g.fill(x, y, x + 16, y + 16, SLOT);
        }
        renderStorm(g, leftPos + PICTURE_X, topPos + PICTURE_Y);
        bar(g, 20, Component.translatable("gui.sturmzucht.tank", number(kettle.water()), number(kettle.waterCapacity())),
                kettle.water() / (double) kettle.waterCapacity(), 0xFF4A90E2);
        bar(g, 38, Component.translatable("gui.sturmzucht.warmth", number(kettle.warmth()), number(kettle.warmthCapacity())),
                kettle.warmth() / (double) kettle.warmthCapacity(), 0xFFFF7A3C);
        bar(g, 56, Component.translatable("gui.sturmzucht.energy", number(kettle.energy()), number(kettle.energyCapacity())),
                kettle.energy() / (double) kettle.energyCapacity(), YELLOW);
        g.drawString(font, Component.translatable("gui.sturmzucht.status." + kettle.status().name().toLowerCase(Locale.ROOT)),
                leftPos + BAR_X, topPos + 74, FINE.contains(kettle.status()) ? GOOD : WARN, false);

        int x = leftPos + 9;
        int y = topPos + PANEL_Y;
        g.fill(x, y, x + 194, y + 26, PANEL);
        g.drawString(font, Component.translatable("gui.sturmzucht.output", number(kettle.output())), x + 5, y + 4, YELLOW, false);
        g.drawString(font, Component.translatable("gui.sturmzucht.dust." + kettle.dust()), x + 5, y + 15, MUTED, false);
        right(g, Component.translatable("gui.sturmzucht.caught", kettle.caughtPercent()), x + 189, y + 4,
                kettle.caughtPercent() < 95 ? WARN : TEXT);
        right(g, Component.translatable("gui.sturmzucht.masts", kettle.mastCount()), x + 189, y + 15, kettle.mastCount() == 0 ? WARN : MUTED);
    }

    private void right(GuiGraphics g, Component text, int x, int y, int color) {
        g.drawString(font, text, x - font.width(text), y, color, false);
    }

    private void bar(GuiGraphics g, int y, Component label, double fraction, int color) {
        int x = leftPos + BAR_X;
        g.drawString(font, label, x, topPos + y, TEXT, false);
        int top = topPos + y + 10;
        g.fill(x, top, x + BAR_WIDTH, top + 4, SLOT);
        g.fill(x, top, x + (int) (BAR_WIDTH * Mth.clamp(fraction, 0, 1)), top + 4, color);
    }

    /** Kleines Pixelbild vom Sturm, das mit dem echten mitwächst. */
    private void renderStorm(GuiGraphics g, int x0, int y0) {
        for (int row = 0; row < PICTURE_SIZE; row += 3) {
            float f = Math.abs(row - 38) / 38f;
            g.fill(x0, y0 + row, x0 + PICTURE_SIZE, y0 + row + 3, mix(0xB87A52, 0x18222F, Math.min(1, f * 1.6f)));
        }
        g.fill(x0 + 12, y0 + 54, x0 + 48, y0 + 57, 0xFF6AA844);
        g.fill(x0 + 18, y0 + 57, x0 + 42, y0 + 60, 0xFF86603F);
        g.fill(x0 + 27, y0 + 51, x0 + 33, y0 + 54, BORDER);
        g.fill(x0 + 15, y0 + 45, x0 + 18, y0 + 54, BORDER);
        g.fill(x0 + 42, y0 + 45, x0 + 45, y0 + 54, BORDER);
        double size = kettle.size();
        int stage = kettle.stage();
        if (stage == 0) {
            return;
        }
        long time = kettle.getLevel() == null ? 0 : kettle.getLevel().getGameTime();
        if (stage >= 3) {
            for (int row = 0; row < 9; row++) {
                int half = 1 + (8 - row) * (8 - row) / 12;
                int shift = (int) Math.round(Math.sin(time * 0.2 + row) * 0.7);
                pixels(g, x0, y0, 10 + shift - half, 8 + row, half * 2, (row + time / 3) % 3 == 0 ? 0xFF9A9EFF : 0xFF8D99AB);
            }
        }
        if (stage == StormMath.MAX_TIER) {
            // Drei Scheiben, oben am breitesten, dazwischen der leuchtende Kern.
            pixels(g, x0, y0, 9, 0, 2, 0xFFF2FDFF);
            for (int disc = 0; disc < 3; disc++) {
                int half = 9 - disc * 2;
                int row = 1 + disc * 3;
                pixels(g, x0, y0, 10 - half, row, half * 2, 0xFF8D99AB);
                pixels(g, x0, y0, 11 - half, row + 1, half * 2 - 2, 0xFF3A4157);
                pixels(g, x0, y0, 10 - half + (int) ((time / 4 + disc * 5) % (half * 2 - 1)), row + 1, 2, 0xFF86DEFF);
                pixels(g, x0, y0, 9, row + 2, 2, 0xFFF2FDFF);
            }
        } else {
            int half = (int) Math.round(1.5 + size / 80 * 7.5);
            int top = Math.max(1, 6 - stage);
            for (int row = top; row <= 8; row++) {
                int cut = row == top ? half / 2 : row == 8 ? half / 3 : 0;
                pixels(g, x0, y0, 10 - half + cut, row, (half - cut) * 2, row == 8 ? 0xFF565F77 : row <= top + 1 ? 0xFFEEF2F6 : 0xFF8D99AB);
            }
        }
        if (time % 14 < 3 && size >= StormMath.MIN_STRIKE_SIZE && kettle.mastCount() > 0) {
            int column = time % 28 < 14 ? 5 : 14;
            for (int row = 9; row < 15; row++) {
                pixels(g, x0, y0, column + (row & 1), row, 1, 0xFFFFFFFF);
            }
        }
    }

    private static void pixels(GuiGraphics g, int x0, int y0, int column, int row, int width, int color) {
        g.fill(x0 + column * 3, y0 + row * 3, x0 + (column + width) * 3, y0 + row * 3 + 3, color);
    }

    private static int mix(int a, int b, float t) {
        int result = 0xFF000000;
        for (int shift = 0; shift <= 16; shift += 8) {
            result |= (int) Mth.lerp(t, (a >> shift) & 255, (b >> shift) & 255) << shift;
        }
        return result;
    }

    private static String number(int value) {
        if (value >= 1_000_000_000) {
            return String.format(Locale.GERMANY, "%.1f G", value / 1e9);
        }
        if (value >= 1_000_000) {
            return String.format(Locale.GERMANY, "%.1f M", value / 1e6);
        }
        return value >= 10_000 ? value / 1000 + " k" : Integer.toString(value);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(font, title, 9, 7, 0xFFF0A27C, false);
        Component stage = Component.translatable("gui.sturmzucht.stage." + kettle.stage(), (int) kettle.size());
        g.drawString(font, stage, imageWidth - 9 - font.width(stage), 7, MUTED, false);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        renderTooltip(g, mouseX, mouseY);
        if (hoveredSlot != null && !hoveredSlot.hasItem() && hoveredSlot.index < SLOT_HINTS.length && menu.getCarried().isEmpty()) {
            g.renderTooltip(font, font.split(Component.translatable("gui.sturmzucht.slot." + SLOT_HINTS[hoveredSlot.index]), 170), mouseX, mouseY);
        }
    }
}
