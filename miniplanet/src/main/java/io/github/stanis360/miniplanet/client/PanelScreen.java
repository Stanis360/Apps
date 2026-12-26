package io.github.stanis360.miniplanet.client;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.Locale;
import java.util.function.BiConsumer;
import java.util.function.IntUnaryOperator;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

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
    /** Im Menü zeigt die y-Achse nach unten. */
    protected static final Vector3f STAGE_LIGHT = new Vector3f(-0.5f, -0.6f, 0.62f).normalize();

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

        /** Das Mausrad verstellt um genau eins, das trifft man mit dem Ziehen kaum. */
        @Override
        public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
            set(setting() + (int) Math.signum(scrollY));
            return true;
        }

        private int setting() {
            return (int) Math.round(value * SLIDER_MAX);
        }

        /** Schmale Rille mit Griff in den Farben des Menüs, die Schrift steht darüber frei lesbar. */
        @Override
        public void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            int x = getX();
            int y = getY();
            boolean active = isHoveredOrFocused();
            g.fill(x, y, x + width, y + height, active ? SLOT_EDGE : PANEL);
            g.fill(x + 1, y + 1, x + width - 1, y + height - 1, SLOT);
            g.drawCenteredString(font, getMessage(), x + width / 2, y + 2, TEXT);
            int track = y + height - 4;
            int knob = x + 3 + (int) Math.round(value * (width - 9));
            g.fill(x + 3, track, x + width - 3, track + 2, PANEL);
            g.fill(x + 3, track, knob + 1, track + 2, BORDER);
            g.fill(knob, track - 1, knob + 3, track + 3, active ? 0xFFFFFFFF : 0xFFFFE3A0);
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

    /** Knopf in den Farben des Menüs. */
    protected final class PanelButton extends AbstractButton {
        private final Runnable action;

        PanelButton(int x, int y, int width, int height, Component label, Runnable action) {
            super(x, y, width, height, label);
            this.action = action;
        }

        @Override
        public void onPress() {
            action.run();
        }

        @Override
        protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            boolean active = isHoveredOrFocused();
            g.fill(getX(), getY(), getX() + width, getY() + height, active ? BORDER : SLOT_EDGE);
            g.fill(getX() + 1, getY() + 1, getX() + width - 1, getY() + height - 1, PANEL);
            g.drawCenteredString(font, getMessage(), getX() + width / 2, getY() + (height - 8) / 2, active ? BORDER : TEXT);
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            defaultButtonNarrationText(output);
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

    /** Kleine 3D-Bühne im Menü, leicht von oben gesehen. {@code zoom} ist die Größe eines Blocks in Pixeln. */
    protected static void stage(GuiGraphics g, int x0, int y0, int size, float zoom, BiConsumer<PoseStack, MultiBufferSource> scene) {
        g.flush();
        g.enableScissor(x0, y0, x0 + size, y0 + size);
        PoseStack pose = g.pose();
        pose.pushPose();
        pose.translate(x0 + size / 2f, y0 + size / 2f, 100);
        pose.scale(zoom, -zoom, zoom);
        pose.mulPose(Axis.XP.rotationDegrees(22));
        // Die Himmelskörper sind für das Licht der Welt gemacht, im Menü käme es sonst von unten.
        Lighting.setupLevel();
        scene.accept(pose, g.bufferSource());
        g.flush();
        Lighting.setupFor3DItems();
        pose.popPose();
        g.disableScissor();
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
