package io.github.stanis360.miniplanet.client;

import java.util.Locale;
import java.util.function.IntUnaryOperator;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import org.jetbrains.annotations.Nullable;

/** Gemeinsames Aussehen aller Menüs der Mod. Alles ist gezeichnet statt aus einer Textur. */
abstract class PanelScreen<M extends AbstractContainerMenu> extends AbstractContainerScreen<M> {
    protected static final int BACKGROUND = 0xFF1B1830;
    protected static final int PANEL = 0xFF262243;
    protected static final int BORDER = 0xFFE0A93B;
    protected static final int SLOT = 0xFF100E1F;
    protected static final int SLOT_EDGE = 0xFF4A4470;
    protected static final int TEXT = 0xFFECE9FF;
    protected static final int MUTED = 0xFFA9A3CC;
    protected static final int GOOD = 0xFF8CF29A;
    protected static final int WARN = 0xFFFFC04D;
    protected static final int BAR_X = 78;
    protected static final int BAR_WIDTH = 125;
    private static final int SLIDER_MAX = 100;

    protected PanelScreen(M menu, Inventory inventory, Component title, int width, int height) {
        super(menu, inventory, title);
        imageWidth = width;
        imageHeight = height;
    }

    /** Übersetzungsschlüssel für den Hinweis auf einem leeren Platz oder {@code null}. */
    @Nullable
    protected abstract String slotHint(int slot);

    protected void renderExtraTooltips(GuiGraphics g, int mouseX, int mouseY) {}

    protected final class SettingSlider extends AbstractSliderButton {
        private final String key;
        private final IntUnaryOperator button;
        private int sent;

        SettingSlider(int x, int y, int width, String key, int start, IntUnaryOperator button) {
            super(x, y, width, 16, Component.empty(), start / (double) SLIDER_MAX);
            this.key = key;
            this.button = button;
            this.sent = start;
            updateMessage();
        }

        void set(int newValue) {
            value = Mth.clamp(newValue, 0, SLIDER_MAX) / (double) SLIDER_MAX;
            updateMessage();
            applyValue();
        }

        private int setting() {
            return (int) Math.round(value * SLIDER_MAX);
        }

        @Override
        protected void updateMessage() {
            setMessage(Component.translatable(key, setting()));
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
        if (getFocused() instanceof AbstractSliderButton slider && isDragging() && button == 0) {
            return slider.mouseDragged(x, y, button, dx, dy);
        }
        return super.mouseDragged(x, y, button, dx, dy);
    }

    protected final void renderPanel(GuiGraphics g) {
        g.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, BORDER);
        g.fill(leftPos + 1, topPos + 1, leftPos + imageWidth - 1, topPos + imageHeight - 1, BACKGROUND);
        for (Slot slot : menu.slots) {
            int x = leftPos + slot.x;
            int y = topPos + slot.y;
            g.fill(x - 1, y - 1, x + 17, y + 17, SLOT_EDGE);
            g.fill(x, y, x + 16, y + 16, SLOT);
        }
    }

    protected final void bar(GuiGraphics g, int y, Component label, double fraction, int color) {
        int x = leftPos + BAR_X;
        g.drawString(font, label, x, topPos + y, TEXT, false);
        int top = topPos + y + 10;
        g.fill(x, top, x + BAR_WIDTH, top + 4, SLOT);
        g.fill(x, top, x + (int) (BAR_WIDTH * Mth.clamp(fraction, 0, 1)), top + 4, color);
    }

    /** Sternenhimmel als Hintergrund für die kleinen Vorschaubilder. */
    protected static void sky(GuiGraphics g, int x0, int y0, int size) {
        g.fill(x0, y0, x0 + size, y0 + size, 0xFF0B0A18);
        for (int i = 0; i < 14; i++) {
            int x = x0 + (i * 37 + 11) % (size - 1);
            int y = y0 + (i * 53 + 7) % (size - 1);
            g.fill(x, y, x + 1, y + 1, 0xFF8F8AB8);
        }
    }

    protected static int mix(int a, int b, float t, float shade) {
        int result = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            float channel = Mth.lerp(t, (a >> shift) & 255, (b >> shift) & 255) * shade;
            result |= Mth.clamp((int) channel, 0, 255) << shift;
        }
        return result;
    }

    protected static String number(long value) {
        if (value >= 1_000_000) {
            return String.format(Locale.GERMANY, "%.1fM", value / 1_000_000.0);
        }
        return value >= 10_000 ? value / 1000 + "k" : Long.toString(value);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(font, title, 9, 7, BORDER, false);
    }

    @Override
    public final void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        renderTooltip(g, mouseX, mouseY);
        if (hoveredSlot != null && !hoveredSlot.hasItem() && menu.getCarried().isEmpty()) {
            String hint = hoveredSlot.container instanceof Inventory ? null : slotHint(hoveredSlot.index);
            if (hint != null) {
                g.renderTooltip(font, font.split(Component.translatable(hint), 170), mouseX, mouseY);
            }
        }
        renderExtraTooltips(g, mouseX, mouseY);
    }
}
