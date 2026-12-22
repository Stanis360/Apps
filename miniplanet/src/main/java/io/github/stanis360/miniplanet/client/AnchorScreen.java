package io.github.stanis360.miniplanet.client;

import io.github.stanis360.miniplanet.block.AnchorBlockEntity;
import io.github.stanis360.miniplanet.logic.PlanetMath;
import io.github.stanis360.miniplanet.menu.AnchorMenu;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.IntUnaryOperator;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Das Menü ist komplett gezeichnet statt aus einer Textur, darum lässt es sich leicht umbauen. */
public final class AnchorScreen extends AbstractContainerScreen<AnchorMenu> {
    private static final int BACKGROUND = 0xFF1B1830;
    private static final int PANEL = 0xFF262243;
    private static final int BORDER = 0xFFE0A93B;
    private static final int SLOT = 0xFF100E1F;
    private static final int SLOT_EDGE = 0xFF4A4470;
    private static final int TEXT = 0xFFECE9FF;
    private static final int MUTED = 0xFFA9A3CC;
    private static final int PLANET_X = 9;
    private static final int PLANET_Y = 20;
    private static final int PLANET_SIZE = 60;
    private static final int BAR_X = 78;
    private static final int BAR_WIDTH = 125;
    private static final int ORES_Y = 105;
    private static final String[] SLOT_HINTS = {"feed", "feed", "feed", "fuel", "core", "growth", "richness", "density"};

    private final AnchorBlockEntity anchor;

    public AnchorScreen(AnchorMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        anchor = menu.anchor;
        imageWidth = AnchorMenu.WIDTH;
        imageHeight = AnchorMenu.HEIGHT;
    }

    @Override
    protected void init() {
        super.init();
        addRenderableWidget(new SettingSlider(leftPos + 9, topPos + 85, "heat", anchor.heat(), AnchorMenu::heatButton));
        addRenderableWidget(new SettingSlider(leftPos + 108, topPos + 85, "pressure", anchor.pressure(), AnchorMenu::pressureButton));
    }

    private final class SettingSlider extends AbstractSliderButton {
        private final String key;
        private final IntUnaryOperator button;
        private int sent;

        SettingSlider(int x, int y, String key, int start, IntUnaryOperator button) {
            super(x, y, 95, 16, Component.empty(), start / (double) PlanetMath.MAX_SETTING);
            this.key = key;
            this.button = button;
            this.sent = start;
            updateMessage();
        }

        private int setting() {
            return (int) Math.round(value * PlanetMath.MAX_SETTING);
        }

        @Override
        protected void updateMessage() {
            setMessage(Component.translatable("gui.miniplanet." + key, setting()));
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
        renderPlanet(g, leftPos + PLANET_X, topPos + PLANET_Y);

        int cells = anchor.grownCells();
        int total = anchor.cellCount();
        bar(g, 20, Component.translatable("gui.miniplanet.mass", number(anchor.mass()), number(anchor.massCapacity())),
                anchor.mass() / (double) anchor.massCapacity(), 0xFFB98A5A);
        bar(g, 38, Component.translatable("gui.miniplanet.energy", number(anchor.energy()), number(anchor.energyCapacity())),
                anchor.energy() / (double) anchor.energyCapacity(), 0xFFFF6B4A);
        bar(g, 56, Component.translatable("gui.miniplanet.growth", cells, total), cells / (double) total, 0xFF6BE6FF);

        boolean fine = anchor.status() == AnchorBlockEntity.Status.GROWING || anchor.status() == AnchorBlockEntity.Status.COMPLETE;
        g.drawString(font, Component.translatable("gui.miniplanet.status." + anchor.status().name().toLowerCase(Locale.ROOT)),
                leftPos + BAR_X, topPos + 73, fine ? 0xFF8CF29A : 0xFFFFC04D, false);
        renderOres(g);
    }

    private void bar(GuiGraphics g, int y, Component label, double fraction, int color) {
        int x = leftPos + BAR_X;
        g.drawString(font, label, x, topPos + y, TEXT, false);
        int top = topPos + y + 10;
        g.fill(x, top, x + BAR_WIDTH, top + 4, SLOT);
        g.fill(x, top, x + (int) (BAR_WIDTH * Mth.clamp(fraction, 0, 1)), top + 4, color);
    }

    /** Kleiner Pixelplanet, der mit dem echten mitwächst und sich mit der Hitze verfärbt. */
    private void renderPlanet(GuiGraphics g, int x0, int y0) {
        g.fill(x0, y0, x0 + PLANET_SIZE, y0 + PLANET_SIZE, 0xFF0B0A18);
        int pixel = 3;
        int grid = PLANET_SIZE / pixel;
        for (int i = 0; i < 14; i++) {
            int sx = x0 + (i * 37 + 11) % (PLANET_SIZE - 1);
            int sy = y0 + (i * 53 + 7) % (PLANET_SIZE - 1);
            g.fill(sx, sy, sx + 1, sy + 1, 0xFF8F8AB8);
        }
        double full = 4 + anchor.coreTier();
        double radius = full * Math.cbrt(anchor.grownCells() / (double) anchor.cellCount());
        float heat = anchor.heat() / 100f;
        for (int py = 0; py < grid; py++) {
            for (int px = 0; px < grid; px++) {
                double dx = px - grid / 2.0 + 0.5;
                double dy = py - grid / 2.0 + 0.5;
                double d = Math.sqrt(dx * dx + dy * dy);
                if (d > Math.max(1, radius)) {
                    continue;
                }
                int noise = Math.floorMod(px * 7349 ^ py * 9151, 5);
                int color;
                if (d < 1.6) {
                    color = 0xFFFFD166;
                } else if (noise == 0) {
                    color = heat > 0.6f ? 0xFFFF9A3C : 0xFFD9B98C;
                } else {
                    int cool = d > radius - 1.4 ? 0x5FA843 : 0x7D7D86;
                    int hot = d > radius - 1.4 ? 0x7A2F2B : 0x4A3B44;
                    float shade = 1 - (float) (dx + dy + 10) / 60;
                    color = 0xFF000000 | mix(cool, hot, heat, shade);
                }
                g.fill(x0 + px * pixel, y0 + py * pixel, x0 + (px + 1) * pixel, y0 + (py + 1) * pixel, color);
            }
        }
    }

    private static int mix(int a, int b, float t, float shade) {
        int result = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            float channel = Mth.lerp(t, (a >> shift) & 255, (b >> shift) & 255) * shade;
            result |= Mth.clamp((int) channel, 0, 255) << shift;
        }
        return result;
    }

    private void renderOres(GuiGraphics g) {
        g.fill(leftPos + 9, topPos + ORES_Y - 1, leftPos + 203, topPos + ORES_Y + 26, PANEL);
        List<AnchorBlockEntity.Preview> ores = anchor.preview();
        if (ores.isEmpty()) {
            g.drawCenteredString(font, Component.translatable("gui.miniplanet.no_ores"), leftPos + imageWidth / 2, topPos + ORES_Y + 8, MUTED);
            return;
        }
        for (int i = 0; i < ores.size(); i++) {
            int x = oreX(i);
            g.renderItem(new ItemStack(ores.get(i).block()), x, topPos + ORES_Y);
            g.pose().pushPose();
            g.pose().translate(x + 8, topPos + ORES_Y + 18, 0);
            g.pose().scale(0.75f, 0.75f, 1);
            g.drawCenteredString(font, percent(ores.get(i).permille()), 0, 0, TEXT);
            g.pose().popPose();
        }
    }

    private int oreX(int index) {
        return leftPos + 14 + index * 24;
    }

    private static String percent(int permille) {
        return permille >= 100 ? Math.round(permille / 10f) + "%" : String.format(Locale.GERMANY, "%.1f%%", permille / 10.0);
    }

    private static String number(int value) {
        if (value >= 1_000_000) {
            return String.format(Locale.GERMANY, "%.1fM", value / 1_000_000.0);
        }
        return value >= 10_000 ? value / 1000 + "k" : Integer.toString(value);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(font, title, 9, 7, BORDER, false);
        Component tier = Component.translatable("gui.miniplanet.tier", anchor.coreTier());
        g.drawString(font, tier, imageWidth - 9 - font.width(tier), 7, MUTED, false);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        renderTooltip(g, mouseX, mouseY);
        if (hoveredSlot != null && !hoveredSlot.hasItem() && hoveredSlot.index < SLOT_HINTS.length && menu.getCarried().isEmpty()) {
            g.renderTooltip(font, font.split(Component.translatable("gui.miniplanet.slot." + SLOT_HINTS[hoveredSlot.index]), 170), mouseX, mouseY);
        }
        List<AnchorBlockEntity.Preview> ores = anchor.preview();
        for (int i = 0; i < ores.size(); i++) {
            if (mouseX >= oreX(i) && mouseX < oreX(i) + 16 && mouseY >= topPos + ORES_Y && mouseY < topPos + ORES_Y + 16) {
                List<Component> lines = new ArrayList<>();
                lines.add(ores.get(i).block().getName());
                lines.add(Component.translatable("gui.miniplanet.ore_share", percent(ores.get(i).permille())).withColor(MUTED));
                g.renderComponentTooltip(font, lines, mouseX, mouseY);
            }
        }
    }
}
