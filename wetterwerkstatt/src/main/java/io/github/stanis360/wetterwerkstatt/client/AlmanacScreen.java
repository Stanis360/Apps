package io.github.stanis360.wetterwerkstatt.client;

import io.github.stanis360.wetterwerkstatt.ModContent;
import io.github.stanis360.wetterwerkstatt.item.BottleItem;
import io.github.stanis360.wetterwerkstatt.logic.Weather;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Das Wetterrad: außen die Grundsorten, in der Mitte die Mischungen, innen die Meisterwetter. */
public final class AlmanacScreen extends Screen {
    private static final int WIDTH = 356;
    private static final int HEIGHT = 212;
    private static final int WHEEL_X = 98;
    private static final int WHEEL_Y = 112;
    private static final int[] RADIUS = {80, 51, 21};
    private static final int NODE = 22;
    private static final int DETAIL_X = 196;
    private static final int DETAIL_WIDTH = 150;
    private static final int MACHINES_PER_ROW = 8;

    /** Beim nächsten Öffnen steht das Buch noch auf derselben Seite. */
    private static Weather selected = Weather.SUN;

    private int left;
    private int top;

    public AlmanacScreen() {
        super(Component.translatable("item.wetterwerkstatt.almanac"));
    }

    static void select(Weather weather) {
        selected = weather;
    }

    @Override
    protected void init() {
        left = (width - WIDTH) / 2;
        top = (height - HEIGHT) / 2;
    }

    private static double angle(Weather weather) {
        double index = weather.tier() == 1 ? weather.ordinal() : weather.tier() == 2 ? weather.ordinal() - 6 + 0.5 : (weather.ordinal() - 12) * 2 + 1;
        return Math.toRadians(-90 + 60 * index);
    }

    private int nodeX(Weather weather) {
        return left + WHEEL_X + (int) Math.round(Math.cos(angle(weather)) * RADIUS[weather.tier() - 1]);
    }

    private int nodeY(Weather weather) {
        return top + WHEEL_Y + (int) Math.round(Math.sin(angle(weather)) * RADIUS[weather.tier() - 1]);
    }

    private Weather nodeAt(double mouseX, double mouseY) {
        for (Weather weather : Weather.ALL) {
            if (Math.hypot(mouseX - nodeX(weather), mouseY - nodeY(weather)) <= NODE / 2.0) {
                return weather;
            }
        }
        return null;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);
        Style.panel(g, left, top, WIDTH, HEIGHT);
        g.drawString(font, title, left + 9, top + 8, Style.BRASS, false);
        g.fill(left + DETAIL_X - 8, top + 10, left + DETAIL_X - 7, top + HEIGHT - 10, Style.LINE);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        for (Weather weather : Weather.ALL) {
            if (weather.first() != null) {
                line(g, weather, weather.first());
                line(g, weather, weather.second());
            }
        }
        Weather hovered = nodeAt(mouseX, mouseY);
        for (Weather weather : Weather.ALL) {
            node(g, weather, weather == hovered);
        }
        Component tooltip = details(g, mouseX, mouseY);
        if (hovered != null) {
            tooltip = BottleItem.title(hovered, 1);
        }
        if (tooltip != null) {
            g.renderTooltip(font, tooltip, mouseX, mouseY);
        }
    }

    private void line(GuiGraphics g, Weather from, Weather to) {
        boolean lit = selected.contains(from);
        int color = lit ? 0xFF000000 | selected.color() : Style.LINE;
        int x0 = nodeX(from);
        int y0 = nodeY(from);
        int x1 = nodeX(to);
        int y1 = nodeY(to);
        int steps = Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0));
        for (int i = 0; i <= steps; i++) {
            int x = Math.round(Mth.lerp(i / (float) steps, x0, x1));
            int y = Math.round(Mth.lerp(i / (float) steps, y0, y1));
            g.fill(x, y, x + (lit ? 2 : 1), y + (lit ? 2 : 1), color);
        }
    }

    private void node(GuiGraphics g, Weather weather, boolean hovered) {
        int x = nodeX(weather);
        int y = nodeY(weather);
        boolean chosen = weather == selected;
        int edge = chosen ? Style.BRASS : hovered ? Style.TEXT : selected.contains(weather) ? 0xFF000000 | selected.color() : Style.LINE;
        disc(g, x, y, NODE / 2 + (chosen ? 2 : 1), edge);
        disc(g, x, y, NODE / 2, 0xFF000000 | weather.dark());
        Style.icon(g, weather, x - 9, y - 9, 18);
    }

    private static void disc(GuiGraphics g, int x, int y, int r, int color) {
        for (int dy = -r; dy < r; dy++) {
            int half = (int) Math.round(Math.sqrt(r * r - (dy + 0.5) * (dy + 0.5)));
            g.fill(x - half, y + dy, x + half, y + dy + 1, color);
        }
    }

    private Component details(GuiGraphics g, int mouseX, int mouseY) {
        Component tooltip = null;
        int x = left + DETAIL_X;
        int y = top + 9;
        g.drawString(font, BottleItem.title(selected, 1), x, y, 0xFF000000 | SkyView.mix(selected.color(), 0xFFFFFF, 0.25f), false);
        y += 11;
        g.drawString(font, Component.translatable("gui.wetterwerkstatt.tier." + selected.tier()), x, y, Style.MUTED, false);
        y += 14;
        if (selected.first() == null) {
            y = Style.text(g, Component.translatable("weather.wetterwerkstatt." + selected.id() + ".catch"), x, y, DETAIL_WIDTH, Style.WARN) + 3;
        } else {
            List<ItemStack> row = List.of(BottleItem.stack(selected.first(), 1), BottleItem.stack(selected.second(), 1),
                    first(selected.tier() == 2 ? ModContent.STIR_MIX : ModContent.STIR_MASTER));
            int rx = x;
            for (int i = 0; i < row.size(); i++) {
                Style.slot(g, rx + 1, y + 1);
                g.renderItem(row.get(i), rx + 1, y + 1);
                if (Style.inside(mouseX, mouseY, rx, y, 18, 18)) {
                    tooltip = row.get(i).getHoverName();
                }
                rx += 18;
                if (i + 1 < row.size()) {
                    g.drawString(font, "+", rx + 4, y + 5, Style.MUTED, false);
                    rx += 14;
                }
            }
            y += 23;
        }
        y = Style.text(g, Component.translatable("weather.wetterwerkstatt." + selected.id() + ".long"), x, y, DETAIL_WIDTH, Style.TEXT) + 3;
        if (selected.tier() > 1) {
            g.drawString(font, Component.translatable("gui.wetterwerkstatt.includes"), x, y, Style.MUTED, false);
            y += 11;
            int px = x;
            for (Weather part : Weather.ALL) {
                if (part != selected && selected.contains(part)) {
                    Style.icon(g, part, px, y, 16);
                    if (Style.inside(mouseX, mouseY, px, y, 16, 16)) {
                        tooltip = BottleItem.title(part, 1).append(": ").append(Component.translatable("weather.wetterwerkstatt." + part.id() + ".short"));
                    }
                    px += 19;
                }
            }
            y += 20;
        }
        List<ItemStack> machines = machines(selected);
        if (!machines.isEmpty()) {
            g.drawString(font, Component.translatable("gui.wetterwerkstatt.faster"), x, y, Style.MUTED, false);
            y += 11;
            int rows = Math.max(1, (top + HEIGHT - 7 - y) / 18);
            int shown = Math.min(machines.size(), rows * MACHINES_PER_ROW);
            // Passt nicht alles hin, wechselt die Auswahl alle paar Sekunden.
            int page = machines.size() <= shown ? 0 : (int) (System.currentTimeMillis() / 2500 % Mth.positiveCeilDiv(machines.size(), shown));
            for (int i = page * shown; i < Math.min(machines.size(), (page + 1) * shown); i++) {
                int mx = x + (i % shown) % MACHINES_PER_ROW * 18;
                int my = y + (i % shown) / MACHINES_PER_ROW * 18;
                g.renderItem(machines.get(i), mx, my);
                if (Style.inside(mouseX, mouseY, mx, my, 18, 18)) {
                    tooltip = machines.get(i).getHoverName();
                }
            }
        }
        return tooltip;
    }

    static ItemStack first(TagKey<Item> tag) {
        return BuiltInRegistries.ITEM.getTag(tag).filter(t -> t.size() > 0).map(t -> new ItemStack(t.get(0))).orElse(ItemStack.EMPTY);
    }

    /** Alle Anlagen, die dieses Wetter oder eines seiner Teile mögen. */
    static List<ItemStack> machines(Weather weather) {
        List<ItemStack> found = new ArrayList<>();
        for (Weather part : Weather.ALL) {
            if (weather.contains(part)) {
                BuiltInRegistries.BLOCK.getTag(ModContent.LIKES.get(part)).ifPresent(tag -> tag.stream().map(Holder::value)
                        .map(ItemStack::new).filter(stack -> !stack.isEmpty()).forEach(found::add));
            }
        }
        return found;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        Weather weather = nodeAt(mouseX, mouseY);
        if (weather != null) {
            selected = weather;
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1));
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (minecraft.options.keyInventory.matches(key, scan)) {
            onClose();
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
