package io.github.stanis360.sternweber.client;

import io.github.stanis360.sternweber.ModContent;
import io.github.stanis360.sternweber.Sternweber;
import io.github.stanis360.sternweber.block.LoomBlockEntity;
import io.github.stanis360.sternweber.logic.Constellation;
import io.github.stanis360.sternweber.logic.Shape;
import io.github.stanis360.sternweber.logic.Sky;
import io.github.stanis360.sternweber.logic.Star;
import io.github.stanis360.sternweber.logic.StarColor;
import io.github.stanis360.sternweber.logic.StarMath;
import io.github.stanis360.sternweber.logic.Upgrade;
import io.github.stanis360.sternweber.magic.WeavingRecipe;
import io.github.stanis360.sternweber.menu.LoomMenu;
import io.github.stanis360.sternweber.net.LoomPayload;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/** Das Menü des Sternwebstuhls mit den Reitern Himmel, Kräfte, Vorrat und Buch. Alles ist gezeichnet, es gibt keine Textur. */
public final class LoomScreen extends AbstractContainerScreen<LoomMenu> {
    private enum Tab { SKY, POWERS, STORE, BOOK }

    private static final int TAB_WIDTH = 48;
    private static final int CELL = 16;
    private static final int MAP_X = 8;
    private static final int MAP_Y = 22;
    private static final int MAP_W = 212;
    private static final int MAP_H = 148;
    private static final int PALETTE_Y = 174;
    private static final int PALETTE_W = 34;
    private static final int PALETTE_H = 22;
    private static final int LIST_X = 225;
    private static final int LIST_W = 83;
    private static final int LIST_ROW = 23;
    private static final int LIST_ROWS = 7;
    private static final int AUTO_Y = 186;
    private static final int NET_Y = 136;
    private static final int NET_W = 64;
    private static final int NET_H = 42;
    private static final int POWER_Y = 38;
    private static final int POWER_ROW = 24;
    private static final int NEW_SKY_Y = 186;
    private static final int BOOK_LIST_W = 88;
    private static final int BOOK_ROW = 32;
    private static final int BOOK_TEXT_X = 104;
    private static final int RECIPES_PER_ROW = 3;
    /** Vor dem Neubeginn muss man zweimal klicken, das hier ist die Zeit dafür. */
    private static final long CONFIRM_MILLIS = 4000;

    private static Tab tab = Tab.SKY;
    private static Shape bookShape = Shape.TRIANGLE;
    private static StarColor selected = StarColor.RED;

    private final LoomBlockEntity loom;
    @Nullable
    private StarColor recipeColor;
    /** Stern, von dem aus gerade eine Verbindung gezogen wird, sonst -1. */
    private int dragFrom = -1;
    private int scroll;
    private long confirmUntil;
    private final List<Component> tooltip = new ArrayList<>();
    private final List<AbstractWidget> hiddenWidgets = new ArrayList<>();

    public LoomScreen(LoomMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        loom = menu.loom;
        imageWidth = LoomMenu.WIDTH;
        imageHeight = LoomMenu.HEIGHT;
    }

    @Override
    protected void init() {
        super.init();
        hiddenWidgets.clear();
        show(tab);
    }

    /** Knöpfe anderer Mods, etwa zum Sortieren, gehören zu den Plätzen und sind deshalb nur im Vorrat zu sehen. */
    private void updateForeignWidgets() {
        if (tab == Tab.STORE) {
            hiddenWidgets.forEach(widget -> widget.visible = true);
            hiddenWidgets.clear();
            return;
        }
        for (GuiEventListener child : children()) {
            if (child instanceof AbstractWidget widget && widget.visible) {
                widget.visible = false;
                hiddenWidgets.add(widget);
            }
        }
    }

    private void show(Tab newTab) {
        tab = newTab;
        menu.slotsVisible = newTab == Tab.STORE;
        dragFrom = -1;
        recipeColor = null;
    }

    private static void send(LoomPayload.Action action, int a, int b) {
        PacketDistributor.sendToServer(new LoomPayload(action, a, b));
    }

    private void click(float pitch) {
        if (minecraft != null) {
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.AMETHYST_BLOCK_CHIME, pitch, 0.6f));
        }
    }

    private static boolean inside(double x, double y, int left, int top, int width, int height) {
        return x >= left && y >= top && x < left + width && y < top + height;
    }

    private static MutableComponent text(String key, Object... args) {
        return Component.translatable("gui.sternweber." + key, args);
    }

    private static int nodeX(int cell) {
        return MAP_X + 10 + cell % Sky.WIDTH * CELL;
    }

    private static int nodeY(int cell) {
        return MAP_Y + 10 + cell / Sky.WIDTH * CELL;
    }

    /** Zelle unter der Maus, -1 außerhalb der Karte. */
    private int cellAt(double mx, double my) {
        double x = mx - leftPos - MAP_X - 10 + CELL / 2.0;
        double y = my - topPos - MAP_Y - 10 + CELL / 2.0;
        int cx = (int) Math.floor(x / CELL);
        int cy = (int) Math.floor(y / CELL);
        return cx < 0 || cy < 0 || cx >= Sky.WIDTH || cy >= Sky.HEIGHT ? -1 : cy * Sky.WIDTH + cx;
    }

    // ---- Maus

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        double x = mouseX - leftPos;
        double y = mouseY - topPos;
        for (Tab t : Tab.values()) {
            if (inside(x, y, tabX(t), 4, TAB_WIDTH, 14)) {
                show(t);
                click(1.2f);
                return true;
            }
        }
        boolean used = switch (tab) {
            case SKY -> clickSky(mouseX, mouseY, x, y, button);
            case POWERS -> clickPowers(x, y);
            case BOOK -> clickBook(x, y);
            case STORE -> clickStore(x, y, button);
        };
        return used || super.mouseClicked(mouseX, mouseY, button);
    }

    private boolean clickSky(double mouseX, double mouseY, double x, double y, int button) {
        int cell = cellAt(mouseX, mouseY);
        if (cell >= 0) {
            Star star = loom.sky().star(cell);
            if (star == null) {
                int best = loom.pouch().best(selected);
                if (button == 0 && best > 0 && loom.sky().stars().size() < loom.places()) {
                    send(LoomPayload.Action.PLACE, cell, selected.ordinal() << 4 | best);
                    click(0.9f + selected.ordinal() * 0.1f);
                }
            } else if (button == 1) {
                send(LoomPayload.Action.TAKE, cell, 0);
                click(0.6f);
            } else {
                dragFrom = cell;
            }
            return true;
        }
        for (StarColor color : StarColor.values()) {
            if (inside(x, y, paletteX(color), PALETTE_Y, PALETTE_W, PALETTE_H)) {
                selected = color;
                click(0.9f + color.ordinal() * 0.1f);
                return true;
            }
        }
        List<Constellation> all = loom.sky().constellations();
        for (int row = 0; row < LIST_ROWS && row + scroll < all.size(); row++) {
            if (inside(x, y, LIST_X, listY(row), LIST_W, LIST_ROW - 1)) {
                send(LoomPayload.Action.TOGGLE, all.get(row + scroll).stars().getFirst().cell(), 0);
                click(1);
                return true;
            }
        }
        if (inside(x, y, LIST_X, AUTO_Y, LIST_W, 14)) {
            send(LoomPayload.Action.AUTO, 0, 0);
            click(1);
            return true;
        }
        return false;
    }

    private boolean clickPowers(double x, double y) {
        for (Upgrade upgrade : Upgrade.values()) {
            if (inside(x, y, MAP_X, powerY(upgrade), imageWidth - 16, POWER_ROW - 2)) {
                boolean affordable = loom.upgrade(upgrade) < upgrade.max && loom.light() >= upgrade.cost(loom.upgrade(upgrade));
                if (affordable) {
                    send(LoomPayload.Action.BUY, upgrade.ordinal(), 0);
                }
                click(affordable ? 1.3f : 0.5f);
                return true;
            }
        }
        if (inside(x, y, MAP_X, NEW_SKY_Y, imageWidth - 16, 28) && StarMath.originFor(loom.gathered()) > 0) {
            if (System.currentTimeMillis() < confirmUntil) {
                send(LoomPayload.Action.NEW_SKY, 0, 0);
                confirmUntil = 0;
                onClose();
            } else {
                confirmUntil = System.currentTimeMillis() + CONFIRM_MILLIS;
                click(0.7f);
            }
            return true;
        }
        return false;
    }

    private boolean clickStore(double x, double y, int button) {
        if (loom.linked() && inside(x, y, MAP_X, NET_Y, NET_W, NET_H)) {
            send(LoomPayload.Action.KEEP, button == 1 ? -1 : 1, 0);
            click(1.2f);
            return true;
        }
        return false;
    }

    private boolean clickBook(double x, double y) {
        for (Shape shape : Shape.values()) {
            if (inside(x, y, MAP_X, bookY(shape), BOOK_LIST_W, BOOK_ROW - 2)) {
                bookShape = shape;
                recipeColor = null;
                click(1);
                return true;
            }
        }
        if (recipeColor != null) {
            recipeColor = null;
            click(0.8f);
            return true;
        }
        int row = bookRow(x, y);
        if (bookShape == Shape.RING && row >= 0) {
            recipeColor = StarColor.byIndex(row);
            click(1);
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (dragFrom >= 0) {
            int cell = cellAt(mouseX, mouseY);
            if (cell >= 0 && cell != dragFrom && loom.sky().star(cell) != null) {
                send(LoomPayload.Action.LINK, dragFrom, cell);
                click(1.5f);
            }
            dragFrom = -1;
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dx, double dy) {
        return dragFrom >= 0 || super.mouseDragged(mouseX, mouseY, button, dx, dy);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (tab == Tab.SKY) {
            scroll = Math.clamp(scroll - (int) Math.signum(scrollY), 0, Math.max(0, loom.sky().constellations().size() - LIST_ROWS));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    // ---- Zeichnen

    private int tabX(Tab t) {
        return imageWidth - 8 - (Tab.values().length - t.ordinal()) * (TAB_WIDTH + 2) + 2;
    }

    private static int paletteX(StarColor color) {
        return MAP_X + color.ordinal() * (PALETTE_W + 1) + color.ordinal() / 3;
    }

    private static int listY(int row) {
        return MAP_Y + row * LIST_ROW;
    }

    private static int powerY(Upgrade upgrade) {
        return POWER_Y + upgrade.ordinal() * POWER_ROW;
    }

    private static int bookY(Shape shape) {
        return MAP_Y + shape.ordinal() * BOOK_ROW;
    }

    /** Alle Texte und Flächen rechnen ab der linken oberen Ecke des Fensters. */
    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        tooltip.clear();
        g.pose().pushPose();
        g.pose().translate(leftPos, topPos, 0);
        int x = mouseX - leftPos;
        int y = mouseY - topPos;
        Ui.window(g, imageWidth, imageHeight);
        for (Tab t : Tab.values()) {
            boolean active = t == tab;
            boolean hover = inside(x, y, tabX(t), 4, TAB_WIDTH, 14);
            g.fill(tabX(t), 4, tabX(t) + TAB_WIDTH, 18, active ? Ui.BORDER : hover ? Ui.PANEL_HOVER : Ui.PANEL);
            center(g, text("tab." + t.name().toLowerCase(Locale.ROOT)), tabX(t) + TAB_WIDTH / 2, 7, active ? 0xFF1A1530 : Ui.TEXT);
        }
        switch (tab) {
            case SKY -> drawSky(g, mouseX, mouseY, x, y, partialTick);
            case POWERS -> drawPowers(g, x, y);
            case STORE -> drawStore(g, x, y);
            case BOOK -> drawBook(g, x, y);
        }
        g.pose().popPose();
    }

    private void center(GuiGraphics g, Component text, int x, int y, int color) {
        g.drawString(font, text, x - font.width(text) / 2, y, color, false);
    }

    private void right(GuiGraphics g, Component text, int x, int y, int color) {
        g.drawString(font, text, x - font.width(text), y, color, false);
    }

    @SuppressWarnings("deprecation")
    private void drawSky(GuiGraphics g, int mouseX, int mouseY, int x, int y, float partialTick) {
        Ui.frame(g, MAP_X - 1, MAP_Y - 1, MAP_W + 2, MAP_H + 2, Ui.EDGE, 0xFF1B2549);
        g.enableScissor(leftPos + MAP_X, topPos + MAP_Y, leftPos + MAP_X + MAP_W, topPos + MAP_Y + MAP_H);
        // Gesammelt zeichnen, sonst wäre jeder Bildpunkt ein eigener Zeichenbefehl.
        g.drawManaged(() -> drawMap(g, mouseX, mouseY, partialTick));
        g.disableScissor();
        if (loom.sky().stars().isEmpty() && dragFrom < 0) {
            List<FormattedCharSequence> lines = font.split(text("empty_sky"), 170);
            for (int i = 0; i < lines.size(); i++) {
                g.drawString(font, lines.get(i), MAP_X + (MAP_W - font.width(lines.get(i))) / 2, MAP_Y + 52 + i * 11, Ui.TEXT, true);
            }
        }
        drawPalette(g, x, y);
        drawList(g, x, y);

        Component light = text("light.short", Ui.number(loom.light()), Ui.number(loom.lightPerTick() * 20));
        g.drawString(font, light, MAP_X, 204, Ui.GOLD, false);
        Component places = text("places", loom.sky().stars().size(), loom.places());
        right(g, places, MAP_X + MAP_W, 204, loom.sky().stars().size() >= loom.places() ? Ui.WARN : Ui.MUTED);
        if (inside(x, y, MAP_X, 202, 130, 12)) {
            tooltip.add(text("light.hint"));
        }
    }

    private void drawMap(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        Sky sky = loom.sky();
        int[] pixels = SkyRenderer.cloth(loom).pixels;
        int size = CELL / Cloth.DETAIL;
        int left = MAP_X + 10 - Cloth.MARGIN * CELL;
        int top = MAP_Y + 10 - Cloth.MARGIN * CELL;
        for (int i = 0; i < pixels.length; i++) {
            if (pixels[i] != 0) {
                int px = left + i % Cloth.WIDTH * size;
                int py = top + i / Cloth.WIDTH * size;
                g.fill(px, py, px + size, py + size, pixels[i]);
                if (Cloth.glint(i) > 0) {
                    g.fill(px + 1, py + 1, px + 2, py + 2, Draw.argb(0xDDE6FF, Cloth.glint(i) / 255f * 0.8f));
                }
            }
        }
        for (int cell = 0; cell < Sky.CELLS; cell++) {
            g.fill(nodeX(cell), nodeY(cell), nodeX(cell) + 1, nodeY(cell) + 1, 0x50C8D4FF);
        }
        float time = minecraft == null || minecraft.level == null ? 0 : minecraft.level.getGameTime() % 24000 + partialTick;
        for (Constellation c : sky.constellations()) {
            boolean active = c.shape() != null && c.enabled();
            int rgb = active ? c.color().rgb : 0x7C86AC;
            for (int[] link : c.links()) {
                int a = c.stars().get(link[0]).cell();
                int b = c.stars().get(link[1]).cell();
                Ui.line(g, nodeX(a), nodeY(a), nodeX(b), nodeY(b), Draw.argb(rgb, active ? 0.8f : 0.5f));
                if (active) {
                    double t = (time * 0.02 + link[0] * 0.37) % 1;
                    int px = (int) Math.round(nodeX(a) + (nodeX(b) - nodeX(a)) * t);
                    int py = (int) Math.round(nodeY(a) + (nodeY(b) - nodeY(a)) * t);
                    g.fill(px, py, px + 2, py + 2, 0xE0FFFFFF);
                }
            }
        }
        int hovered = cellAt(mouseX, mouseY);
        if (dragFrom >= 0) {
            boolean target = hovered >= 0 && hovered != dragFrom && sky.star(hovered) != null;
            Ui.line(g, nodeX(dragFrom), nodeY(dragFrom), target ? nodeX(hovered) : mouseX - leftPos, target ? nodeY(hovered) : mouseY - topPos,
                    target ? 0xFFFFFFFF : 0xA0FFFFFF);
        }
        for (Star star : sky.stars()) {
            int cx = nodeX(star.cell());
            int cy = nodeY(star.cell());
            int glow = 5 + Math.min(5, star.size() / 2);
            Ui.glow(g, cx, cy, glow, star.color().rgb, star.cell() == hovered ? 0.6f : 0.3f);
            Ui.star(g, cx, cy, star.color().rgb, star.size(), star.enabled() ? 1 : 0.6f);
        }
        if (hovered < 0 || dragFrom >= 0) {
            return;
        }
        Star star = sky.star(hovered);
        if (star != null) {
            tooltip.add(text("star", text("color." + star.color().id()), star.size()));
            tooltip.add(text("star.hint").withStyle(ChatFormatting.GRAY));
        } else if (sky.stars().size() >= loom.places()) {
            tooltip.add(text("no_places"));
        } else if (loom.pouch().best(selected) > 0) {
            Ui.star(g, nodeX(hovered), nodeY(hovered), selected.rgb, loom.pouch().best(selected), 0.5f);
        }
    }

    private void drawPalette(GuiGraphics g, int x, int y) {
        for (StarColor color : StarColor.values()) {
            int px = paletteX(color);
            int best = loom.pouch().best(color);
            boolean hover = inside(x, y, px, PALETTE_Y, PALETTE_W, PALETTE_H);
            Ui.frame(g, px, PALETTE_Y, PALETTE_W, PALETTE_H, color == selected ? Ui.BORDER : Ui.EDGE, hover ? Ui.PANEL_HOVER : Ui.PANEL);
            Ui.star(g, px + 10, PALETTE_Y + 10, color.rgb, best, best > 0 ? 1 : 0.3f);
            g.drawString(font, best > 0 ? Integer.toString(best) : "-", px + 20, PALETTE_Y + 7, best > 0 ? Ui.TEXT : Ui.MUTED, false);
            if (hover) {
                tooltip.add(text("pouch", text("color." + color.id())));
                for (int size = best; size > 0; size--) {
                    if (loom.pouch().count(color, size) > 0) {
                        tooltip.add(text("pouch.line", loom.pouch().count(color, size), size).withStyle(ChatFormatting.GRAY));
                    }
                }
                tooltip.add(text(best > 0 ? "pouch.hint" : "pouch.empty").withStyle(ChatFormatting.DARK_GRAY));
            }
        }
    }

    private void drawList(GuiGraphics g, int x, int y) {
        List<Constellation> all = loom.sky().constellations();
        scroll = Math.clamp(scroll, 0, Math.max(0, all.size() - LIST_ROWS));
        if (all.isEmpty()) {
            g.drawWordWrap(font, text("no_constellations"), LIST_X, MAP_Y + 2, LIST_W, Ui.MUTED);
        }
        for (int row = 0; row < LIST_ROWS && row + scroll < all.size(); row++) {
            Constellation c = all.get(row + scroll);
            int top = listY(row);
            boolean hover = inside(x, y, LIST_X, top, LIST_W, LIST_ROW - 1);
            g.fill(LIST_X, top, LIST_X + LIST_W, top + LIST_ROW - 1, hover ? Ui.PANEL_HOVER : Ui.PANEL);
            boolean known = c.shape() != null;
            g.fill(LIST_X, top, LIST_X + 2, top + LIST_ROW - 1, known && c.enabled() ? 0xFF000000 | c.color().rgb : Ui.EDGE);
            g.drawString(font, known ? Ui.name(c.shape(), c.color()) : text("unknown"), LIST_X + 5, top + 3, known && c.enabled() ? Ui.TEXT : Ui.MUTED, false);
            g.drawString(font, !known ? text("unknown.short") : c.enabled() ? text("level", loom.level(c)) : text("off"), LIST_X + 5, top + 12,
                    known && c.enabled() ? Ui.GOLD : Ui.MUTED, false);
            if (hover) {
                describe(c);
            }
        }
        boolean hover = inside(x, y, LIST_X, AUTO_Y, LIST_W, 14);
        g.fill(LIST_X, AUTO_Y, LIST_X + LIST_W, AUTO_Y + 14, hover ? Ui.PANEL_HOVER : Ui.PANEL);
        Ui.frame(g, LIST_X + 3, AUTO_Y + 3, 8, 8, Ui.MUTED, loom.auto() ? Ui.GOOD : Ui.PANEL);
        g.drawString(font, text("auto"), LIST_X + 15, AUTO_Y + 3, Ui.TEXT, false);
        if (hover) {
            tooltip.add(text("auto.hint"));
        }
        String key = "status." + loom.status().name().toLowerCase(Locale.ROOT);
        g.drawString(font, text(key), LIST_X, 204, loom.status() == LoomBlockEntity.Status.FULL ? Ui.WARN : Ui.MUTED, false);
        if (inside(x, y, LIST_X, 202, LIST_W, 12)) {
            tooltip.add(text(key + ".hint"));
            tooltip.add(text("falls", String.format(Locale.GERMANY, "%.1f", loom.fallInterval() / 20.0)).withStyle(ChatFormatting.GRAY));
        }
    }

    private void describe(Constellation c) {
        if (c.shape() == null) {
            tooltip.add(text("unknown.hint"));
            return;
        }
        tooltip.add(Ui.name(c.shape(), c.color()).copy().withStyle(style -> style.withColor(c.color().rgb)));
        tooltip.add(Ui.effect(c.shape(), c.color()));
        double power = loom.power(c);
        int level = loom.level(c);
        switch (c.shape()) {
            case CROWN -> tooltip.add(text("rate.crown", Ui.number(StarMath.itemsPerTick(power) * 1200)).withStyle(ChatFormatting.GOLD));
            case RING -> tooltip.add(text("rate.ring", Ui.number(StarMath.weavesPerTick(power) * 1200)).withStyle(ChatFormatting.GOLD));
            case CHAIN -> tooltip.add(text("rate.chain", Ui.number(StarMath.zapDamage(level)), c.stars().size() - 2 + level / 3).withStyle(ChatFormatting.GOLD));
            default -> { }
        }
        if (c.shape() != Shape.KITE && c.shape() != Shape.RING && c.shape() != Shape.CROWN) {
            tooltip.add(text("range", loom.range()).withStyle(ChatFormatting.GRAY));
        }
        tooltip.add(text(c.enabled() ? "click_off" : "click_on").withStyle(ChatFormatting.DARK_GRAY));
    }

    private void drawPowers(GuiGraphics g, int x, int y) {
        g.drawString(font, text("light", Ui.number(loom.light()), Ui.number(loom.lightPerTick() * 20)), MAP_X, 25, Ui.GOLD, false);
        if (loom.bonus() > 1) {
            right(g, text("bonus", loom.origin(), loom.prisms(), Math.round((loom.bonus() - 1) * 100)), imageWidth - 8, 25, 0xFFBFD8FF);
        }
        for (Upgrade upgrade : Upgrade.values()) {
            int top = powerY(upgrade);
            int level = loom.upgrade(upgrade);
            boolean full = level >= upgrade.max;
            double cost = upgrade.cost(level);
            boolean affordable = !full && loom.light() >= cost;
            boolean hover = inside(x, y, MAP_X, top, imageWidth - 16, POWER_ROW - 2);
            g.fill(MAP_X, top, imageWidth - 8, top + POWER_ROW - 2, hover ? Ui.PANEL_HOVER : Ui.PANEL);
            if (!full) {
                int width = (int) ((imageWidth - 16) * Math.min(1, loom.light() / cost));
                g.fill(MAP_X, top + POWER_ROW - 3, MAP_X + width, top + POWER_ROW - 2, affordable ? Ui.GOOD : Ui.BORDER);
            }
            g.blit(Sternweber.id("textures/gui/power_" + upgrade.id() + ".png"), MAP_X + 4, top + 2, 0, 0, 16, 16, 16, 16);
            g.drawString(font, text("power." + upgrade.id()), MAP_X + 25, top + 3, Ui.TEXT, false);
            g.drawString(font, text("power." + upgrade.id() + ".hint", value(upgrade, level), value(upgrade, level + 1)), MAP_X + 25, top + 12, Ui.MUTED, false);
            right(g, text("power.level", level, upgrade.max), imageWidth - 13, top + 3, Ui.MUTED);
            right(g, full ? text("power.full") : text("cost", Ui.number(cost)), imageWidth - 13, top + 12, full || affordable ? Ui.GOOD : Ui.WARN);
        }
        int gain = StarMath.originFor(loom.gathered());
        boolean hover = inside(x, y, MAP_X, NEW_SKY_Y, imageWidth - 16, 28);
        boolean confirm = System.currentTimeMillis() < confirmUntil;
        Ui.frame(g, MAP_X, NEW_SKY_Y, imageWidth - 16, 28, gain > 0 ? 0xFFBFD8FF : Ui.EDGE, hover && gain > 0 ? Ui.PANEL_HOVER : Ui.PANEL);
        g.drawString(font, confirm ? text("new_sky.confirm") : text("new_sky"), MAP_X + 6, NEW_SKY_Y + 5, confirm ? Ui.WARN : gain > 0 ? Ui.TEXT : Ui.MUTED, false);
        g.drawString(font, gain > 0 ? text("new_sky.gain", gain, gain * 20)
                : text("new_sky.locked", Ui.number(loom.gathered()), Ui.number(StarMath.lightForOrigin(1))), MAP_X + 6, NEW_SKY_Y + 16, Ui.MUTED, false);
        if (hover) {
            tooltip.add(text("new_sky.hint"));
        }
    }

    private static String value(Upgrade upgrade, int level) {
        int l = Math.min(level, upgrade.max);
        return switch (upgrade) {
            case PLACES -> Integer.toString(StarMath.places(l));
            case SPEED -> String.format(Locale.GERMANY, "%.1f", StarMath.fallInterval(l, 0, false) / 20.0);
            case SIZE -> Integer.toString(1 + l);
            case GLOW -> String.format(Locale.GERMANY, "%.0f", (Math.pow(1.12, l) - 1) * 100);
            case POWER -> Integer.toString(l * 25);
            case RANGE -> Integer.toString(StarMath.range(l));
        };
    }

    private void drawStore(GuiGraphics g, int x, int y) {
        for (Slot slot : menu.slots) {
            g.fill(slot.x - 1, slot.y - 1, slot.x + 17, slot.y + 17, Ui.EDGE);
            g.fill(slot.x, slot.y, slot.x + 16, slot.y + 16, Ui.PANEL);
        }
        center(g, text("store.bait"), LoomMenu.BAIT_X + 8, 34, Ui.TEXT);
        center(g, text("store.input"), LoomMenu.INPUT_X + 26, 34, Ui.TEXT);
        center(g, text("store.output"), LoomMenu.OUTPUT_X + 62, 34, Ui.TEXT);
        StarColor bait = LoomBlockEntity.baitColor(loom.items().getStackInSlot(LoomBlockEntity.BAIT_SLOT));
        Component hint = bait == null ? text("store.bait_none") : text("store.bait_active", text("color." + bait.id()));
        g.drawWordWrap(font, hint, MAP_X + 4, 94, 296, bait == null ? Ui.MUTED : Draw.argb(Draw.mix(bait.rgb, Draw.WHITE, 0.3f), 1));
        g.drawWordWrap(font, text("store.pipes"), MAP_X + 4, 94 + font.wordWrapHeight(hint, 296) + 4, 296, Ui.MUTED);
        if (loom.linked()) {
            boolean hover = inside(x, y, MAP_X, NET_Y, NET_W, NET_H);
            Ui.frame(g, MAP_X, NET_Y, NET_W, NET_H, hover ? Ui.BORDER : Ui.EDGE, hover ? Ui.PANEL_HOVER : Ui.PANEL);
            center(g, text("net"), MAP_X + NET_W / 2, NET_Y + 5, Ui.GOLD);
            center(g, text(loom.keep() == 0 ? "net.all" : "net.keep"), MAP_X + NET_W / 2, NET_Y + 17, Ui.TEXT);
            if (loom.keep() > 0) {
                center(g, text("cost", Ui.number(loom.keep())), MAP_X + NET_W / 2, NET_Y + 28, Ui.TEXT);
            }
            if (hover) {
                tooltip.add(loom.keep() == 0 ? text("net.all.hint") : text("net.keep.hint", Ui.number(loom.keep())));
                tooltip.add(text("net.click").withStyle(ChatFormatting.GRAY));
            }
        }
    }

    private int bookRow(double x, double y) {
        for (int i = 0; i < StarColor.COUNT; i++) {
            if (inside(x, y, BOOK_TEXT_X, 72 + i * 23, imageWidth - BOOK_TEXT_X - 8, 22)) {
                return i;
            }
        }
        return -1;
    }

    private void drawBook(GuiGraphics g, int x, int y) {
        for (Shape shape : Shape.values()) {
            int top = bookY(shape);
            boolean active = shape == bookShape;
            boolean hover = inside(x, y, MAP_X, top, BOOK_LIST_W, BOOK_ROW - 2);
            Ui.frame(g, MAP_X, top, BOOK_LIST_W, BOOK_ROW - 2, active ? Ui.BORDER : Ui.EDGE, hover ? Ui.PANEL_HOVER : Ui.PANEL);
            Ui.shape(g, MAP_X + 6, top + 7, shape, active ? 0xFFD77A : 0xA2ACCB);
            g.drawString(font, text("shape." + shape.id()), MAP_X + 28, top + 11, active ? Ui.GOLD : Ui.TEXT, false);
        }
        int width = imageWidth - BOOK_TEXT_X - 8;
        if (recipeColor != null) {
            drawRecipes(g, x, y, recipeColor);
            return;
        }
        g.drawWordWrap(font, text("shape." + bookShape.id() + ".hint"), BOOK_TEXT_X, MAP_Y + 1, width, Ui.TEXT);
        int hovered = bookShape == Shape.RING ? bookRow(x, y) : -1;
        for (StarColor color : StarColor.values()) {
            int top = 72 + color.ordinal() * 23;
            g.fill(BOOK_TEXT_X, top, BOOK_TEXT_X + width, top + 22, hovered == color.ordinal() ? Ui.PANEL_HOVER : Ui.PANEL);
            g.fill(BOOK_TEXT_X, top, BOOK_TEXT_X + 2, top + 22, 0xFF000000 | color.rgb);
            List<FormattedCharSequence> lines = font.split(Ui.effect(bookShape, color), width - 10);
            for (int i = 0; i < Math.min(2, lines.size()); i++) {
                g.drawString(font, lines.get(i), BOOK_TEXT_X + 6, top + (lines.size() == 1 ? 7 : 2 + i * 10), Ui.TEXT, false);
            }
        }
        if (hovered >= 0) {
            tooltip.add(text("recipes.open"));
        }
    }

    private void drawRecipes(GuiGraphics g, int x, int y, StarColor color) {
        g.drawString(font, Ui.name(Shape.RING, color), BOOK_TEXT_X, MAP_Y + 1, 0xFF000000 | Draw.mix(color.rgb, Draw.WHITE, 0.3f), false);
        g.drawString(font, text("recipes.back"), BOOK_TEXT_X, MAP_Y + 12, Ui.MUTED, false);
        if (minecraft == null || minecraft.level == null) {
            return;
        }
        List<WeavingRecipe> recipes = minecraft.level.getRecipeManager().getAllRecipesFor(ModContent.WEAVING.get()).stream()
                .map(RecipeHolder::value).filter(r -> r.color() == color).sorted(Comparator.comparingInt(WeavingRecipe::level)).toList();
        int width = (imageWidth - BOOK_TEXT_X - 8) / RECIPES_PER_ROW;
        for (int i = 0; i < recipes.size(); i++) {
            WeavingRecipe recipe = recipes.get(i);
            int left = BOOK_TEXT_X + i % RECIPES_PER_ROW * width;
            int top = 48 + i / RECIPES_PER_ROW * 20;
            g.fill(left, top, left + width - 2, top + 18, Ui.PANEL);
            ItemStack[] options = recipe.ingredient().getItems();
            if (options.length == 0) {
                continue;
            }
            ItemStack input = options[(int) (System.currentTimeMillis() / 1200 % options.length)].copyWithCount(recipe.count());
            item(g, input, left + 1, top + 1, x, y, recipe);
            g.drawString(font, "\u203a", left + 23, top + 5, Ui.GOLD, false);
            item(g, recipe.result(), left + 32, top + 1, x, y, recipe);
            if (recipe.level() > 1) {
                g.drawString(font, "S" + recipe.level(), left + 51, top + 6, loomHasLevel(color, recipe.level()) ? Ui.GOOD : Ui.MUTED, false);
            }
        }
    }

    private boolean loomHasLevel(StarColor color, int level) {
        return loom.sky().constellations().stream().anyMatch(c -> c.shape() == Shape.RING && c.color() == color && loom.level(c) >= level);
    }

    private void item(GuiGraphics g, ItemStack stack, int left, int top, int x, int y, WeavingRecipe recipe) {
        g.renderItem(stack, left, top);
        g.renderItemDecorations(font, stack, left, top);
        if (inside(x, y, left, top, 16, 16)) {
            tooltip.add(stack.getHoverName());
            if (recipe.level() > 1) {
                tooltip.add(text("recipes.level", recipe.level()).withStyle(ChatFormatting.GRAY));
            }
            if (recipe.effort() > 1) {
                tooltip.add(text("recipes.effort", recipe.effort()).withStyle(ChatFormatting.GRAY));
            }
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(font, title, 8, 7, Ui.GOLD, false);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        updateForeignWidgets();
        super.render(g, mouseX, mouseY, partialTick);
        if (!tooltip.isEmpty()) {
            List<FormattedCharSequence> lines = new ArrayList<>();
            tooltip.forEach(line -> lines.addAll(font.split(line, 200)));
            g.renderTooltip(font, lines, mouseX, mouseY);
        } else {
            renderTooltip(g, mouseX, mouseY);
        }
    }
}
