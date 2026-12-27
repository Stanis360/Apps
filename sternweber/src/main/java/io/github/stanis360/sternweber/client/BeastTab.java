package io.github.stanis360.sternweber.client;

import io.github.stanis360.sternweber.beast.Beast;
import io.github.stanis360.sternweber.beast.Wish;
import io.github.stanis360.sternweber.logic.BeastKind;
import io.github.stanis360.sternweber.logic.BeastMath;
import io.github.stanis360.sternweber.net.BeastPayload;
import io.github.stanis360.sternweber.net.BeastPayload.Action;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/** Reiter „Tiere“ im Menü des Stabs: rufen, füttern, Plätze zeigen und Wünsche wählen. */
final class BeastTab {
    private static final int LEFT = 8;
    private static final int KIND_Y = 22;
    private static final int KIND_W = 49;
    private static final int KIND_H = 36;
    private static final int LIST_Y = 62;
    private static final int LIST_W = 100;
    private static final int ROW_H = 22;
    private static final int ROWS = 5;
    private static final int CALL_Y = 196;
    private static final int X = 114;
    private static final int W = 194;
    private static final int BAR_Y = 86;
    private static final int BUTTON_Y = 100;
    private static final int BUTTON_W = 63;
    private static final int WISH_Y = 122;
    private static final int PICK_Y = 146;
    private static final int CELL = 18;
    private static final int GRID_X = X + 16;
    private static final int COLUMNS = 9;
    private static final int PICK_ROWS = 4;
    private static final int REFRESH_TICKS = 10;

    private static BeastKind kind = BeastKind.FOX;
    private static int chosen = -1;

    private final Font font;
    private int listScroll;
    private int pickScroll;
    private int ticks;
    private int releasing;

    BeastTab(Font font) {
        this.font = font;
        send(new BeastPayload(Action.LIST, 0));
    }

    private static void send(BeastPayload payload) {
        PacketDistributor.sendToServer(payload);
    }

    private static MutableComponent text(String key, Object... args) {
        return Component.translatable("gui.sternweber.beast." + key, args);
    }

    static MutableComponent name(BeastKind kind) {
        return Component.translatable("gui.sternweber.beast.kind." + kind.id());
    }

    private static List<Beast> herd() {
        return BeastBook.beasts().stream().filter(beast -> beast.kind() == kind).toList();
    }

    @Nullable
    private static Beast beast() {
        List<Beast> herd = herd();
        return herd.stream().filter(b -> b.id() == chosen).findAny().orElse(herd.isEmpty() ? null : herd.getFirst());
    }

    void tick() {
        if (++ticks % REFRESH_TICKS == 0) {
            send(new BeastPayload(Action.LIST, 0));
        }
        releasing = Math.max(0, releasing - 1);
    }

    private static boolean inside(double x, double y, int left, int top, int width, int height) {
        return x >= left && y >= top && x < left + width && y < top + height;
    }

    /** Alles, was man für dieses Tier auswählen kann. */
    private static List<ItemStack> picks(BeastKind kind) {
        List<ItemStack> picks = new ArrayList<>();
        if (kind.pick == BeastKind.Pick.POTIONS) {
            BuiltInRegistries.POTION.holders().filter(p -> !p.value().getEffects().isEmpty())
                    .forEach(p -> picks.add(PotionContents.createItemStack(Items.POTION, p)));
        } else if (kind.pick == BeastKind.Pick.ITEMS && Minecraft.getInstance().player != null) {
            for (int i = 0; i < COLUMNS * PICK_ROWS; i++) {
                picks.add(Minecraft.getInstance().player.getInventory().getItem((i + COLUMNS) % (COLUMNS * PICK_ROWS)));
            }
        }
        return picks;
    }

    private int pickAt(double x, double y) {
        return inside(x, y, GRID_X, PICK_Y, COLUMNS * CELL, PICK_ROWS * CELL)
                ? ((int) (y - PICK_Y) / CELL + pickScroll) * COLUMNS + (int) (x - GRID_X) / CELL : -1;
    }

    private static int wishAt(double x, double y) {
        return inside(x, y, GRID_X, WISH_Y, COLUMNS * CELL, CELL) ? (int) (x - GRID_X) / CELL : -1;
    }

    // ---- Maus

    /** @return Tonhöhe des Klicks, 0 wenn nichts getroffen wurde */
    float click(double x, double y, int button) {
        for (BeastKind each : BeastKind.values()) {
            if (inside(x, y, kindX(each), KIND_Y, KIND_W, KIND_H)) {
                kind = each;
                listScroll = 0;
                pickScroll = 0;
                releasing = 0;
                return 1.1f;
            }
        }
        List<Beast> herd = herd();
        for (int i = 0; i < Math.min(ROWS, herd.size() - listScroll); i++) {
            if (inside(x, y, LEFT, LIST_Y + i * (ROW_H + 2), LIST_W, ROW_H)) {
                chosen = herd.get(listScroll + i).id();
                releasing = 0;
                return 1.1f;
            }
        }
        if (inside(x, y, LEFT, CALL_Y, LIST_W, 22)) {
            if (canCall()) {
                send(new BeastPayload(Action.CALL, kind.ordinal()));
                return 1.4f;
            }
            return 0.5f;
        }
        Beast beast = beast();
        if (beast == null) {
            return 0;
        }
        if (inside(x, y, X + W - 50, BAR_Y - 3, 50, 14)) {
            send(new BeastPayload(Action.FEED, beast.id()));
            return BeastBook.star(kind.color) > 0 ? 1.4f : 0.5f;
        }
        for (int i = 0; i < 3; i++) {
            if (inside(x, y, buttonX(i), BUTTON_Y, BUTTON_W, 16)) {
                press(beast, i);
                return 1.2f;
            }
        }
        int wish = wishAt(x, y);
        if (wish >= 0 && wish < beast.wishes().size()) {
            Wish old = beast.wishes().get(wish);
            if (button == 1 && kind == BeastKind.SWAN) {
                send(new BeastPayload(Action.WISH, beast.id(), wish, old.count(), !old.hold(), old.stack()));
            } else {
                send(new BeastPayload(Action.WISH, beast.id(), wish, 0, false, ItemStack.EMPTY));
            }
            return 0.8f;
        }
        int pick = pickAt(x, y);
        List<ItemStack> picks = pick < 0 ? List.of() : picks(kind);
        if (pick >= 0 && pick < picks.size() && !picks.get(pick).isEmpty() && beast.wishes().size() < BeastMath.MAX_WISHES) {
            ItemStack stack = picks.get(pick).copyWithCount(1);
            // Der Schwan soll eine gewählte Wirkung gleich auf dem Spieler halten, das ist der häufigste Wunsch.
            send(new BeastPayload(Action.WISH, beast.id(), beast.wishes().size(), kind == BeastKind.SWAN ? 3 : stack.getMaxStackSize(), kind == BeastKind.SWAN, stack));
            return 1.3f;
        }
        return 0;
    }

    private void press(Beast beast, int button) {
        switch (button) {
            case 0 -> {
                send(new BeastPayload(Action.GUIDE, beast.id()));
                Minecraft.getInstance().setScreen(null);
            }
            case 1 -> send(new BeastPayload(Action.REST, beast.id()));
            default -> {
                if (releasing > 0) {
                    send(new BeastPayload(Action.RELEASE, beast.id()));
                    releasing = 0;
                } else {
                    releasing = 60;
                }
            }
        }
    }

    boolean scroll(double x, double y, double amount) {
        int step = amount > 0 ? 1 : -1;
        if (inside(x, y, LEFT, LIST_Y, LIST_W, ROWS * (ROW_H + 2))) {
            listScroll = Math.clamp(listScroll - step, 0, Math.max(0, herd().size() - ROWS));
            return true;
        }
        Beast beast = beast();
        int wish = wishAt(x, y);
        if (beast != null && kind != BeastKind.FOX && wish >= 0 && wish < beast.wishes().size()) {
            Wish old = beast.wishes().get(wish);
            int by = Screen.hasControlDown() ? 1000 : Screen.hasShiftDown() ? 64 : kind == BeastKind.SWAN ? 3 : 8;
            int count = Math.clamp(by > 1 && old.count() == 1 && step > 0 ? by : old.count() + step * by, 1, Wish.MAX);
            send(new BeastPayload(Action.WISH, beast.id(), wish, count, old.hold(), old.stack()));
            // Sofort zeigen, sonst zählt schnelles Drehen immer vom alten Wert aus.
            beast.wishes().set(wish, new Wish(old.stack(), count, old.hold()));
            return true;
        }
        if (beast != null && kind.pick == BeastKind.Pick.POTIONS && inside(x, y, GRID_X, PICK_Y, COLUMNS * CELL, PICK_ROWS * CELL)) {
            int rows = Math.ceilDiv(picks(kind).size(), COLUMNS);
            pickScroll = Math.clamp(pickScroll - step, 0, Math.max(0, rows - PICK_ROWS));
            return true;
        }
        return false;
    }

    // ---- Zeichnen

    private static int kindX(BeastKind kind) {
        return LEFT + kind.ordinal() * (KIND_W + 1);
    }

    private static int buttonX(int i) {
        return X + i * (BUTTON_W + 2);
    }

    private static boolean canCall() {
        boolean free = Minecraft.getInstance().player != null && Minecraft.getInstance().player.hasInfiniteMaterials();
        return free || BeastBook.star(kind.color) >= BeastMath.CALL_SIZE && BeastBook.light() >= BeastMath.CALL_LIGHT;
    }

    private void button(GuiGraphics g, Component label, int x, int y, int w, int h, boolean hover, boolean enabled, int color) {
        Ui.frame(g, x, y, w, h, hover && enabled ? Ui.BORDER : Ui.EDGE, hover && enabled ? Ui.PANEL_HOVER : Ui.PANEL);
        g.drawString(font, label, x + (w - font.width(label)) / 2, y + (h - 8) / 2, enabled ? color : Ui.MUTED, false);
    }

    private void wrap(GuiGraphics g, Component text, int x, int y, int color) {
        g.drawWordWrap(font, text, x, y, W - 4, color);
    }

    void draw(GuiGraphics g, int x, int y, List<Component> tooltip) {
        for (BeastKind each : BeastKind.values()) {
            int kx = kindX(each);
            boolean hover = inside(x, y, kx, KIND_Y, KIND_W, KIND_H);
            Ui.frame(g, kx, KIND_Y, KIND_W, KIND_H, each == kind ? Ui.BORDER : Ui.EDGE, each == kind ? 0xFF1A2046 : hover ? Ui.PANEL_HOVER : Ui.PANEL);
            long count = BeastBook.beasts().stream().filter(b -> b.kind() == each).count();
            BeastFigure.draw(g, each, kx + 13, KIND_Y + 2, 23, count > 0 ? 1 : 0.55f);
            Component name = name(each);
            g.drawString(font, name, kx + (KIND_W - font.width(name)) / 2, KIND_Y + 26, count > 0 ? Ui.TEXT : Ui.MUTED, false);
            if (count > 0) {
                g.drawString(font, String.valueOf(count), kx + 3, KIND_Y + 3, Ui.GOLD, false);
            }
            if (hover) {
                tooltip.add(name(each).withColor(Ui.GOLD));
                tooltip.add(text("job." + each.id()));
            }
        }
        list(g, x, y, tooltip);
        Beast beast = beast();
        if (beast == null) {
            g.drawString(font, name(kind), X, LIST_Y, Ui.GOLD, false);
            wrap(g, text("job." + kind.id()), X, LIST_Y + 14, Ui.TEXT);
            wrap(g, text("none"), X, LIST_Y + 60, Ui.MUTED);
            return;
        }
        details(g, beast, x, y, tooltip);
        if (kind.pick != BeastKind.Pick.NOTHING) {
            wishes(g, beast, x, y, tooltip);
        } else {
            wrap(g, text("how." + kind.id()), X, WISH_Y + 4, Ui.MUTED);
        }
    }

    private void list(GuiGraphics g, int x, int y, List<Component> tooltip) {
        List<Beast> herd = herd();
        Beast current = beast();
        for (int i = 0; i < Math.min(ROWS, herd.size() - listScroll); i++) {
            Beast beast = herd.get(listScroll + i);
            int ry = LIST_Y + i * (ROW_H + 2);
            boolean hover = inside(x, y, LEFT, ry, LIST_W, ROW_H);
            Ui.frame(g, LEFT, ry, LIST_W, ROW_H, beast == current ? Ui.BORDER : Ui.EDGE, beast == current ? 0xFF1A2046 : hover ? Ui.PANEL_HOVER : Ui.PANEL);
            g.drawString(font, title(beast), LEFT + 5, ry + 3, Ui.TEXT, false);
            g.drawString(font, status(beast), LEFT + 5, ry + 12, statusColor(beast), false);
        }
        boolean hover = inside(x, y, LEFT, CALL_Y, LIST_W, 22);
        button(g, text("call", name(kind)), LEFT, CALL_Y, LIST_W, 22, hover, canCall(), Ui.GOLD);
        if (hover) {
            tooltip.add(text("call.cost", Component.translatable("gui.sternweber.beast.color." + kind.color.id()), BeastMath.CALL_SIZE, Ui.number(BeastMath.CALL_LIGHT)));
            tooltip.add(text("call.have", BeastBook.star(kind.color), Ui.number(BeastBook.light())).withColor(Ui.MUTED));
        }
    }

    /** Mehrere Tiere einer Art werden durchgezählt. */
    private static Component title(Beast beast) {
        return text("title", name(beast.kind()), herd().stream().map(Beast::id).toList().indexOf(beast.id()) + 1, beast.level());
    }

    private static Component status(Beast beast) {
        return text("status." + beast.status());
    }

    private static int statusColor(Beast beast) {
        return switch (beast.status()) {
            case "works" -> Ui.GOOD;
            case "waits", "rests" -> Ui.MUTED;
            default -> Ui.WARN;
        };
    }

    private void details(GuiGraphics g, Beast beast, int x, int y, List<Component> tooltip) {
        int level = beast.level();
        g.drawString(font, title(beast), X, LIST_Y, Ui.GOLD, false);
        Component places = text("places", beast.places().size(), BeastMath.maxPlaces(level));
        g.drawString(font, places, X + W - font.width(places), LIST_Y, Ui.TEXT, false);
        g.drawString(font, text("power." + kind.id(), power(level)), X, LIST_Y + 11, Ui.MUTED, false);
        if (inside(x, y, X, LIST_Y - 2, W, 21)) {
            tooltip.add(text("reach", BeastMath.reach(level)));
            tooltip.add(text("power." + kind.id(), power(level)));
        }
        int barWidth = W - 54;
        g.fill(X, BAR_Y, X + barWidth, BAR_Y + 8, Ui.EDGE);
        g.fill(X + 1, BAR_Y + 1, X + barWidth - 1, BAR_Y + 7, Ui.PANEL);
        g.fill(X + 1, BAR_Y + 1, X + 1 + (int) ((barWidth - 2) * BeastMath.progress(beast.fed())), BAR_Y + 7, Draw.argb(kind.color.rgb, 1));
        boolean hover = inside(x, y, X + W - 50, BAR_Y - 3, 50, 14);
        int star = BeastBook.star(kind.color);
        button(g, text("feed"), X + W - 50, BAR_Y - 3, 50, 14, hover, star > 0 && level < BeastMath.MAX_LEVEL, Ui.TEXT);
        if (hover || inside(x, y, X, BAR_Y - 2, barWidth, 12)) {
            tooltip.add(level >= BeastMath.MAX_LEVEL ? text("grown") : text("feed.need", level + 1, Ui.number(Math.ceil(BeastMath.needed(level + 1) - beast.fed()))));
            tooltip.add((star > 0 ? text("feed.star", star) : text("feed.none")).withColor(Ui.MUTED));
        }
        Component[] labels = {text("guide"), text(beast.resting() ? "work" : "rest"), text(releasing > 0 ? "release.sure" : "release")};
        for (int i = 0; i < 3; i++) {
            boolean over = inside(x, y, buttonX(i), BUTTON_Y, BUTTON_W, 16);
            button(g, labels[i], buttonX(i), BUTTON_Y, BUTTON_W, 16, over, true, i == 0 ? Ui.GOLD : i == 2 && releasing > 0 ? Ui.WARN : Ui.TEXT);
            if (over) {
                tooltip.add(text(i == 0 ? "guide.hint" : i == 1 ? "rest.hint" : "release.hint"));
            }
        }
    }

    /** Die wichtigste Zahl des Tiers auf dieser Stufe. */
    private static String power(int level) {
        return switch (kind) {
            case FOX, OWL -> Ui.number(BeastMath.load(level));
            case HARE -> Ui.number(1 + BeastMath.hareTicks(level));
            case WHALE -> Ui.number(BeastMath.water(level) / 1000.0);
            case LION -> Ui.number(BeastMath.guardRadius(level));
            case SWAN -> Ui.number(BeastMath.potionTime(level) * 100);
        };
    }

    private void wishes(GuiGraphics g, Beast beast, int x, int y, List<Component> tooltip) {
        for (int i = 0; i < COLUMNS; i++) {
            int wx = GRID_X + i * CELL;
            boolean filled = i < beast.wishes().size();
            boolean hover = inside(x, y, wx, WISH_Y, CELL, CELL);
            boolean hold = filled && beast.wishes().get(i).hold();
            Ui.frame(g, wx, WISH_Y, CELL, CELL, hold ? Ui.BORDER : Ui.EDGE, hover ? Ui.PANEL_HOVER : 0xFF141A3C);
            if (!filled) {
                continue;
            }
            Wish wish = beast.wishes().get(i);
            g.renderItem(wish.stack(), wx + 1, WISH_Y + 1);
            if (kind != BeastKind.FOX) {
                small(g, amount(wish.count()), wx + CELL - 1, WISH_Y + CELL - 6);
            }
            if (hover) {
                describe(wish.stack(), tooltip);
                if (kind != BeastKind.FOX) {
                    tooltip.add(text("wish.count", wish.count()).withColor(Ui.GOLD));
                    tooltip.add(text("wish.scroll").withColor(Ui.MUTED));
                }
                if (kind == BeastKind.SWAN) {
                    tooltip.add(text(wish.hold() ? "wish.hold" : "wish.no_hold").withColor(Ui.GOLD));
                    tooltip.add(text("wish.right").withColor(Ui.MUTED));
                }
                tooltip.add(text("wish.remove").withColor(Ui.MUTED));
            }
        }
        if (beast.wishes().isEmpty()) {
            Component hint = text("wish.empty." + kind.id());
            g.pose().pushPose();
            g.pose().translate(0, 0, 200);
            g.drawString(font, hint, GRID_X + (COLUMNS * CELL - font.width(hint)) / 2, WISH_Y + 5, Ui.TEXT, true);
            g.pose().popPose();
        }
        List<ItemStack> picks = picks(kind);
        for (int i = 0; i < COLUMNS * PICK_ROWS; i++) {
            int px = GRID_X + i % COLUMNS * CELL;
            int py = PICK_Y + i / COLUMNS * CELL;
            int index = i + pickScroll * COLUMNS;
            boolean hover = inside(x, y, px, py, CELL, CELL);
            Ui.frame(g, px, py, CELL, CELL, 0xFF262E52, hover ? Ui.PANEL_HOVER : Ui.PANEL);
            if (index < picks.size() && !picks.get(index).isEmpty()) {
                g.renderItem(picks.get(index), px + 1, py + 1);
                if (hover) {
                    describe(picks.get(index), tooltip);
                    tooltip.add(text("pick." + kind.id()).withColor(Ui.MUTED));
                }
            }
        }
    }

    private static void describe(ItemStack stack, List<Component> tooltip) {
        tooltip.add(stack.getHoverName());
        PotionContents contents = stack.get(net.minecraft.core.component.DataComponents.POTION_CONTENTS);
        if (contents != null) {
            contents.addPotionTooltip(tooltip::add, 1, 20);
        }
    }

    private static String amount(int count) {
        return count >= 1_000_000 ? count / 1_000_000 + "M" : count >= 1000 ? count / 1000 + "k" : String.valueOf(count);
    }

    private void small(GuiGraphics g, String text, int right, int y) {
        g.pose().pushPose();
        g.pose().translate(right - font.width(text) * 0.75f, y - 0.5f, 200);
        g.pose().scale(0.75f, 0.75f, 1);
        g.drawString(font, text, 0, 0, 0xFFFFFFFF, true);
        g.pose().popPose();
    }
}
