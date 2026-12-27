package io.github.stanis360.miniplanet.client;

import io.github.stanis360.miniplanet.block.AnchorBlockEntity;
import io.github.stanis360.miniplanet.logic.PlanetMath;
import io.github.stanis360.miniplanet.menu.AnchorMenu;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** Das Menü ist komplett gezeichnet statt aus einer Textur, darum lässt es sich leicht umbauen. */
public final class AnchorScreen extends PanelScreen<AnchorMenu> {
    private static final int PLANET_X = 9;
    private static final int PLANET_Y = 20;
    private static final int PLANET_SIZE = 60;
    private static final int ORES_Y = 105;
    private static final String[] SLOT_HINTS = {"feed", "feed", "feed", "fuel", "core", "growth", "richness", "density", "special"};

    private static final int PAGE_MILLIS = 2000;
    /** Kupfer, Gold, Smaragd, Diamant, Lapis, Amethyst, Redstone, Eisen. */
    private static final int[] GEM_COLORS = {0xFFE77C56, 0xFFFCD34B, 0xFF35D670, 0xFF5DECF5, 0xFF4B78E8, 0xFFB48CF5, 0xFFFF5548, 0xFFE3BFA6};

    private static final int MAP_X = 9;
    private static final int MAP_Y = 20;
    private static final int MAP_WIDTH = 194;
    private static final int MAP_HEIGHT = 111;

    private final AnchorBlockEntity anchor;
    private SettingSlider heat;
    private SettingSlider pressure;
    private boolean showMap;
    @Nullable
    private PanelButton mode;

    public AnchorScreen(AnchorMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, AnchorMenu.WIDTH, AnchorMenu.HEIGHT);
        anchor = menu.anchor;
    }

    @Override
    protected void init() {
        super.init();
        // Nach dem Mischkristall rücken die Regler zusammen und machen Platz für den Umschalter.
        int slider = anchor.isMixedUnlocked() ? 69 : 95;
        mode = anchor.isMixedUnlocked() ? addRenderableWidget(new PanelButton(leftPos + 153, topPos + 85, 50, 16, modeLabel(), () -> setMixed(!anchor.isMixed()))) : null;
        heat = addRenderableWidget(new SettingSlider(leftPos + 9, topPos + 85, slider, "gui.miniplanet.heat", anchor.heat(), AnchorMenu::heatButton));
        pressure = addRenderableWidget(new SettingSlider(leftPos + 12 + slider, topPos + 85, slider, "gui.miniplanet.pressure", anchor.pressure(), AnchorMenu::pressureButton));
        addRenderableWidget(new PanelButton(leftPos + 88, topPos + 4, 34, 13, Component.translatable("gui.miniplanet.map"), () -> setShowMap(!showMap)));
        setShowMap(showMap);
    }

    private void setShowMap(boolean show) {
        showMap = show;
        heat.visible = !show;
        pressure.visible = !show;
        if (mode != null) {
            mode.visible = !show;
        }
    }

    private Component modeLabel() {
        return Component.translatable(anchor.isMixed() ? "gui.miniplanet.mode.mixed" : "gui.miniplanet.mode.targeted");
    }

    private void setMixed(boolean mixed) {
        if (minecraft != null && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, mixed ? AnchorMenu.MIXED_BUTTON : AnchorMenu.TARGETED_BUTTON);
        }
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (mode == null && anchor.isMixedUnlocked()) {
            rebuildWidgets();
        } else if (mode != null) {
            mode.setMessage(modeLabel());
        }
    }

    private int mapX(int heatValue) {
        return leftPos + MAP_X + 5 + heatValue * (MAP_WIDTH - 10) / 100;
    }

    private int mapY(int pressureValue) {
        return topPos + MAP_Y + MAP_HEIGHT - 5 - pressureValue * (MAP_HEIGHT - 10) / 100;
    }

    /** Ein Klick auf die Karte stellt Hitze und Druck genau dort ein. Wer ein Erz auswählt, will es auch gezielt züchten. */
    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (showMap && x >= leftPos + MAP_X && x < leftPos + MAP_X + MAP_WIDTH && y >= topPos + MAP_Y && y < topPos + MAP_Y + MAP_HEIGHT) {
            AnchorMenu.MapOre hovered = hoveredMapOre(x, y);
            if (hovered != null && anchor.isMixed()) {
                setMixed(false);
            }
            heat.set(hovered != null ? hovered.heat() : (int) Math.round((x - leftPos - MAP_X - 5) * 100 / (MAP_WIDTH - 10)));
            pressure.set(hovered != null ? hovered.pressure() : (int) Math.round((topPos + MAP_Y + MAP_HEIGHT - 5 - y) * 100 / (MAP_HEIGHT - 10)));
            return true;
        }
        return super.mouseClicked(x, y, button);
    }

    @Nullable
    private AnchorMenu.MapOre hoveredMapOre(double x, double y) {
        AnchorMenu.MapOre best = null;
        double nearest = 7;
        for (AnchorMenu.MapOre ore : menu.mapOres) {
            double d = Math.hypot(x - mapX(ore.heat()), y - mapY(ore.pressure()));
            if (d < nearest) {
                nearest = d;
                best = ore;
            }
        }
        return best;
    }

    private void renderMap(GuiGraphics g) {
        int x0 = leftPos + MAP_X;
        int y0 = topPos + MAP_Y;
        // Kalt nach heiß von links nach rechts, hoher Druck wird dunkler.
        for (int i = 0; i < MAP_WIDTH; i++) {
            float t = i / (float) MAP_WIDTH;
            int low = 0xFF000000 | mix(0x24405E, 0x7A3320, t, 1);
            int high = 0xFF000000 | mix(0x24405E, 0x7A3320, t, 0.45f);
            g.fillGradient(x0 + i, y0, x0 + i + 1, y0 + MAP_HEIGHT, high, low);
        }
        int cx = mapX(anchor.heat());
        int cy = mapY(anchor.pressure());
        g.fill(cx, y0, cx + 1, y0 + MAP_HEIGHT, 0x80FFFFFF);
        g.fill(x0, cy, x0 + MAP_WIDTH, cy + 1, 0x80FFFFFF);
        for (AnchorMenu.MapOre ore : menu.mapOres) {
            int x = mapX(ore.heat());
            int y = mapY(ore.pressure());
            g.pose().pushPose();
            g.pose().translate(x - 5, y - 5, 0);
            g.pose().scale(0.625f, 0.625f, 0.625f);
            g.renderItem(new ItemStack(ore.block()), 0, 0);
            g.pose().popPose();
            if (ore.minTier() > anchor.coreTier()) {
                g.pose().pushPose();
                g.pose().translate(0, 0, 200);
                g.fill(x - 5, y - 5, x + 5, y + 5, 0xB0100E1F);
                g.pose().popPose();
            }
        }
        g.pose().pushPose();
        g.pose().translate(0, 0, 220);
        g.renderOutline(cx - 7, cy - 7, 15, 15, 0xFFFFFFFF);
        g.pose().popPose();
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        renderPanel(g);
        if (showMap) {
            renderMap(g);
            return;
        }
        renderPlanet(g, leftPos + PLANET_X, topPos + PLANET_Y);

        int cells = anchor.grownCells();
        int total = anchor.cellCount();
        bar(g, 20, Component.translatable("gui.miniplanet.mass", number(anchor.mass()), number(anchor.massCapacity())),
                anchor.mass() / (double) anchor.massCapacity(), 0xFFB98A5A);
        bar(g, 38, Component.translatable("gui.miniplanet.energy", number(anchor.energy()), number(anchor.energyCapacity())),
                anchor.energy() / (double) anchor.energyCapacity(), 0xFFFF6B4A);
        bar(g, 56, Component.translatable("gui.miniplanet.growth", cells, total), cells / (double) total, 0xFF6BE6FF);

        // Fehlt Masse oder Energie, ist diese Warnung wichtiger als die Restzeit.
        if (anchor.isIgniterWaiting() && anchor.status() != AnchorBlockEntity.Status.NO_MASS && anchor.status() != AnchorBlockEntity.Status.NO_ENERGY) {
            g.drawString(font, Component.translatable("gui.miniplanet.nova_rest", Mth.positiveCeilDiv((int) anchor.novaRestTicks(), 1200)),
                    leftPos + BAR_X, topPos + 73, 0xFFFFC04D, false);
            renderOres(g);
            return;
        }
        if (anchor.lootCount() > 0) {
            g.drawString(font, Component.translatable("gui.miniplanet.loot", number(anchor.lootCount())), leftPos + BAR_X, topPos + 73, BORDER, false);
            renderOres(g);
            return;
        }
        boolean fine = anchor.status() == AnchorBlockEntity.Status.GROWING || anchor.status() == AnchorBlockEntity.Status.COMPLETE
                || anchor.status() == AnchorBlockEntity.Status.NOVA;
        g.drawString(font, Component.translatable("gui.miniplanet.status." + anchor.status().name().toLowerCase(Locale.ROOT)),
                leftPos + BAR_X, topPos + 73, fine ? 0xFF8CF29A : 0xFFFFC04D, false);
        renderOres(g);
    }

    /** Kleiner Pixelplanet, der mit dem echten mitwächst und sich mit der Hitze verfärbt. */
    private void renderPlanet(GuiGraphics g, int x0, int y0) {
        sky(g, x0, y0, PLANET_SIZE);
        int pixel = 3;
        int grid = PLANET_SIZE / pixel;
        double full = 4 + anchor.coreTier();
        double radius = full * Math.cbrt(anchor.grownCells() / (double) anchor.cellCount());
        float heat = anchor.heat() / 100f;
        boolean mixed = anchor.isGrownMixed();
        int shift = (int) (Util.getMillis() / 1200);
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
                } else if (mixed && noise <= 1) {
                    color = GEM_COLORS[Math.floorMod(px * 5 + py * 11 + shift, GEM_COLORS.length)];
                } else if (noise == 0) {
                    color = heat > 0.6f ? 0xFFFF9A3C : 0xFFD9B98C;
                } else {
                    int cool = mixed ? 0x6A4A6E : d > radius - 1.4 ? 0x5FA843 : 0x7D7D86;
                    int hot = d > radius - 1.4 ? 0x7A2F2B : 0x4A3B44;
                    float shade = 1 - (float) (dx + dy + 10) / 60;
                    color = 0xFF000000 | mix(cool, hot, mixed ? 0 : heat, shade);
                }
                g.fill(x0 + px * pixel, y0 + py * pixel, x0 + (px + 1) * pixel, y0 + (py + 1) * pixel, color);
            }
        }
    }

    private void renderOres(GuiGraphics g) {
        g.fill(leftPos + 9, topPos + ORES_Y - 1, leftPos + 203, topPos + ORES_Y + 26, PANEL);
        List<AnchorBlockEntity.Preview> ores = visibleOres();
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

    /** Der Mischplanet hat mehr Erze, als nebeneinander passen. Alle zwei Sekunden kommt die nächste Seite. */
    private List<AnchorBlockEntity.Preview> visibleOres() {
        List<AnchorBlockEntity.Preview> all = anchor.preview();
        int pages = Mth.positiveCeilDiv(all.size(), AnchorBlockEntity.PREVIEW_SIZE);
        if (pages <= 1) {
            return all;
        }
        int from = (int) (Util.getMillis() / PAGE_MILLIS % pages) * AnchorBlockEntity.PREVIEW_SIZE;
        return all.subList(from, Math.min(all.size(), from + AnchorBlockEntity.PREVIEW_SIZE));
    }

    private int oreX(int index) {
        return leftPos + 14 + index * 24;
    }

    private static String percent(int permille) {
        return permille >= 100 ? Math.round(permille / 10f) + "%" : String.format(Locale.GERMANY, "%.1f%%", permille / 10.0);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(font, title, 9, 7, BORDER, false);
        Component tier = anchor.nova() > 0
                ? Component.translatable("gui.miniplanet.tier_nova", anchor.coreTier(), anchor.nova())
                : Component.translatable("gui.miniplanet.tier", anchor.coreTier());
        g.drawString(font, tier, imageWidth - 9 - font.width(tier), 7, MUTED, false);
    }

    @Override
    protected String slotHint(int slot) {
        return slot < SLOT_HINTS.length ? "gui.miniplanet.slot." + SLOT_HINTS[slot] : null;
    }

    @Override
    protected void renderExtraTooltips(GuiGraphics g, int mouseX, int mouseY) {
        List<Component> lines = new ArrayList<>();
        if (showMap) {
            AnchorMenu.MapOre ore = hoveredMapOre(mouseX, mouseY);
            if (ore != null) {
                lines.add(ore.block().getName());
                lines.add(Component.translatable("gui.miniplanet.map.ore", ore.heat(), ore.pressure()).withColor(MUTED));
                if (anchor.isMixed()) {
                    lines.add(Component.translatable("gui.miniplanet.map.targeted").withColor(BORDER));
                }
                if (ore.minTier() > PlanetMath.MAX_TIER) {
                    lines.add(Component.translatable("gui.miniplanet.map.star").withColor(BORDER));
                } else if (ore.minTier() > anchor.coreTier()) {
                    lines.add(Component.translatable("gui.miniplanet.map.locked", ore.minTier()).withColor(BORDER));
                }
            }
        } else if (anchor.grownCells() > 0 && mouseX >= leftPos + PLANET_X && mouseX < leftPos + PLANET_X + PLANET_SIZE
                && mouseY >= topPos + PLANET_Y && mouseY < topPos + PLANET_Y + PLANET_SIZE) {
            lines.add(Component.translatable(anchor.isGrownMixed() ? "gui.miniplanet.grown_mixed" : "gui.miniplanet.grown_with"));
            lines.add(Component.translatable("gui.miniplanet.map.ore", Math.round(anchor.grownHeat()), Math.round(anchor.grownPressure())).withColor(MUTED));
        } else {
            if (mode != null && mode.isHovered()) {
                g.renderTooltip(font, font.split(Component.translatable(anchor.isMixed() ? "gui.miniplanet.mode.mixed.hint" : "gui.miniplanet.mode.targeted.hint"), 190), mouseX, mouseY);
                return;
            }
            List<AnchorBlockEntity.Preview> ores = visibleOres();
            for (int i = 0; i < ores.size(); i++) {
                if (mouseX >= oreX(i) && mouseX < oreX(i) + 16 && mouseY >= topPos + ORES_Y && mouseY < topPos + ORES_Y + 16) {
                    lines.add(ores.get(i).block().getName());
                    lines.add(Component.translatable("gui.miniplanet.ore_share", percent(ores.get(i).permille())).withColor(MUTED));
                }
            }
        }
        if (!lines.isEmpty()) {
            g.renderComponentTooltip(font, lines, mouseX, mouseY);
        }
    }
}
