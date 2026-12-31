package io.github.stanis360.stahlhimmel.client;

import io.github.stanis360.stahlhimmel.Config;
import io.github.stanis360.stahlhimmel.cable.End;
import io.github.stanis360.stahlhimmel.cable.CableMenu;
import io.github.stanis360.stahlhimmel.cable.CableMenu.Entry;
import io.github.stanis360.stahlhimmel.cable.CableAction;
import io.github.stanis360.stahlhimmel.cable.CableAction.Op;
import io.github.stanis360.stahlhimmel.cable.EndConfig;
import io.github.stanis360.stahlhimmel.cable.EndConfig.Mode;
import io.github.stanis360.stahlhimmel.cable.Lane;
import io.github.stanis360.stahlhimmel.cable.CableFilter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;

public final class CableScreen extends AbstractContainerScreen<CableMenu> {
    private static final int TEXT = 0xFFF4EEFF;
    private static final int SOFT = 0xFFB9B0D8;
    private static final int GOLD = 0xFFE0B44C;
    private static final int GOOD = 0xFF8DFFD8;
    private static final int DARK = 0xFF14101F;
    private static final int PANEL = 0xFF1A1630;
    private static final int CARD = 0xFF38335A;
    private static final int ROW = 0xFF2B2745;
    private static final int TAKE = 0xFF5AA9FF;
    private static final int PUT = 0xFFE8842E;
    private static final int ROWS = 5;
    private static final int FILTER_X = 14;
    private static final int FILTER_Y = 90;

    private interface Act {
        void run(int button);
    }

    /** Alles Anklickbare, bei jedem Zeichnen neu. */
    private record Area(int x, int y, int w, int h, Act act, List<Component> tip) {
        boolean has(double mx, double my) {
            return mx >= x && my >= y && mx < x + w && my < y + h;
        }
    }

    private final List<Area> areas = new ArrayList<>();
    private int scroll;
    private double mouseX;
    private double mouseY;

    public CableScreen(CableMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 320;
        imageHeight = 232;
    }

    // ------------------------------------------------------------------ Bausteine

    private static Component text(String key, Object... args) {
        return Component.translatable("gui.stahlhimmel." + key, args);
    }

    private static void rect(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x, y, x + w, y + h, color);
    }

    private static void panel(GuiGraphics g, int x, int y, int w, int h, int color) {
        rect(g, x - 1, y - 1, w + 2, h + 2, DARK);
        rect(g, x, y, w, h, color);
    }

    /** Schreibt kleiner, wenn der Text sonst nicht in {@code width} passt. */
    private void write(GuiGraphics g, Component text, float x, float y, int color, float scale, int width, int align) {
        float wide = font.width(text);
        float s = wide * scale > width ? Math.max(0.5f, width / wide) : scale;
        var line = wide * s > width + 0.5f ? font.split(text, (int) (width / s)).getFirst() : text.getVisualOrderText();
        float real = font.width(line) * s;
        g.pose().pushPose();
        g.pose().translate(align == 0 ? x : align == 1 ? x - real / 2 : x - real, y + (scale - s) * 4, 0);
        g.pose().scale(s, s, 1);
        g.drawString(font, line, 0, 0, color, false);
        g.pose().popPose();
    }

    private void button(GuiGraphics g, int x, int y, int w, int h, Component text, int color, int textColor, Act act, Component... tip) {
        boolean over = new Area(x, y, w, h, act, List.of()).has(mouseX, mouseY);
        rect(g, x, y, w, h, DARK);
        rect(g, x + 1, y + 1, w - 2, h - 2, color);
        rect(g, x + 1, y + 1, w - 2, 1, 0x30FFFFFF);
        rect(g, x + 1, y + h - 2, w - 2, 1, 0x50000000);
        if (over) {
            rect(g, x + 1, y + 1, w - 2, h - 2, 0x22FFFFFF);
        }
        write(g, text, x + w / 2f + 0.5f, y + (h - 7) / 2f, textColor, 1, w - 6, 1);
        areas.add(new Area(x, y, w, h, act, List.of(tip)));
    }

    private static void icon(GuiGraphics g, ItemStack stack, float x, float y, float size) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(size / 16, size / 16, 1);
        g.renderItem(stack, 0, 0);
        g.pose().popPose();
    }

    private void send(Op op, int value) {
        send(op, value, ItemStack.EMPTY);
    }

    private void send(Op op, int value, ItemStack stack) {
        PacketDistributor.sendToServer(new CableAction(menu.containerId, op, value, stack));
    }

    /** Linksklick vor, Rechtsklick zurück. */
    private static int step(int now, int button) {
        return now + (button == 1 ? -1 : 1);
    }

    private static int stride() {
        return hasShiftDown() ? 64 : hasControlDown() ? 16 : 1;
    }

    // ------------------------------------------------------------------ Zeichnen

    @Override
    public void render(GuiGraphics g, int mx, int my, float partialTick) {
        mouseX = mx - leftPos;
        mouseY = my - topPos;
        super.render(g, mx, my, partialTick);
        renderTooltip(g, mx, my);
        if (hoveredSlot == null || !hoveredSlot.hasItem()) {
            for (Area area : areas) {
                if (area.has(mouseX, mouseY) && !area.tip.isEmpty()) {
                    g.renderTooltip(font, area.tip.stream().flatMap(line -> font.split(line, 200).stream()).toList(), mx, my);
                    break;
                }
            }
            ItemStack pattern = patternAt(mouseX, mouseY);
            if (!pattern.isEmpty()) {
                g.renderTooltip(font, pattern, mx, my);
            }
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {}

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mx, int my) {
        areas.clear();
        g.pose().pushPose();
        g.pose().translate(leftPos, topPos, 0);
        Lane lane = Lane.ALL[Math.clamp(menu.lane(), 0, Lane.ALL.length - 1)];
        int color = 0xFF000000 | lane.color;
        rect(g, 0, 0, imageWidth, imageHeight, 0xFF14101F);
        rect(g, 1, 1, imageWidth - 2, imageHeight - 2, 0xFF6F6A96);
        rect(g, 2, 2, imageWidth - 4, imageHeight - 4, 0xFF2B2745);
        rect(g, 2, 2, imageWidth - 4, 2, color);
        icon(g, menu.icon, 9, 8, 16);
        write(g, menu.name, 29, 8, GOLD, 1, 176, 0);
        write(g, text("side." + menu.side.getName()), 29, 18, SOFT, 0.75f, 176, 0);
        button(g, 212, 8, 47, 14, text("copy"), 0xFF47416B, TEXT, b -> send(Op.COPY, 0), text("copy.tip"));
        button(g, 263, 8, 47, 14, text("paste"), menu.canPaste ? 0xFF47416B : 0xFF38335A, menu.canPaste ? TEXT : SOFT, b -> send(Op.PASTE, 0), text("paste.tip"));
        settings(g);
        list(g);
        inventory(g);
        g.pose().popPose();
    }

    private void settings(GuiGraphics g) {
        EndConfig c = menu.config;
        panel(g, 8, 28, 182, 103, PANEL);
        Mode[] modes = {Mode.TAKE, Mode.PUT, Mode.OFF};
        int[] colors = {0xFF2F5D8F, 0xFFA8601C, 0xFF544D80};
        for (int i = 0; i < 3; i++) {
            Mode mode = modes[i];
            boolean on = c.mode == mode;
            String key = "mode." + mode.name().toLowerCase(Locale.ROOT);
            button(g, 13 + i * 58, 33, 56, 16, text(key), on ? colors[i] : 0xFF38335A, on ? TEXT : SOFT, b -> send(Op.MODE, mode.ordinal()), text(key + ".tip"));
        }
        Lane lane = Lane.ALL[Math.clamp(menu.lane(), 0, Lane.ALL.length - 1)];
        String amount = number(switch (lane) {
            case ITEM -> Config.itemsPerSecond(menu.tier);
            case FLUID -> Config.fluidPerTick(menu.tier);
            case POWER -> Config.energyPerTick(menu.tier);
        });
        rect(g, 13, 53, 172, 18, CARD);
        rect(g, 13, 53, 3, 18, 0xFF000000 | lane.color);
        write(g, text("rate." + lane.id, menu.tier, amount), 21, 58, TEXT, 1, 160, 0);
        areas.add(new Area(13, 53, 172, 18, null, List.of(text("rate.tip"))));
        if (lane == Lane.POWER) {
            write(g, text("power.simple"), 13, 80, SOFT, 0.75f, 172, 0);
            return;
        }
        write(g, text("filter"), 13, 77, TEXT, 1, 36, 0);
        String match = "match." + c.filter.match.name().toLowerCase(Locale.ROOT);
        button(g, 50, 74, 66, 13, text(match), 0xFF38335A, TEXT, b -> send(Op.MATCH, step(c.filter.match.ordinal(), b)), text(match + ".tip"), next());
        String deny = c.filter.deny ? "filter.deny" : "filter.allow";
        button(g, 118, 74, 68, 13, text(deny), c.filter.deny ? 0xFF5A3434 : 0xFF3B4A34, TEXT, b -> send(Op.DENY, 0), text(deny + ".tip"));
        for (int i = 0; i < CableFilter.SIZE; i++) {
            panel(g, FILTER_X + i * 19, FILTER_Y, 16, 16, 0xFF2B2745);
            ItemStack pattern = c.filter.patterns.get(i);
            if (!pattern.isEmpty()) {
                g.renderItem(pattern, FILTER_X + i * 19, FILTER_Y);
            } else if (mouseX >= FILTER_X + i * 19 && mouseX < FILTER_X + i * 19 + 16 && mouseY >= FILTER_Y && mouseY < FILTER_Y + 16) {
                rect(g, FILTER_X + i * 19, FILTER_Y, 16, 16, 0x40FFFFFF);
            }
        }
        areas.add(new Area(FILTER_X, FILTER_Y, CableFilter.SIZE * 19, 16, null, c.filter.isEmpty() ? List.of(text("filter.tip")) : List.of()));
        Component keep = text(c.mode == Mode.TAKE ? "leave" : "keep");
        write(g, keep, 13, 116, TEXT, 1, 88, 0);
        areas.add(new Area(13, 112, 90, 14, null, List.of(text(c.mode == Mode.TAKE ? "leave.tip" : "keep.tip"))));
        amount(g, 104, 113, 54, c.keep == 0 ? Component.literal("-") : Component.literal(number(c.keep)), n -> send(Op.KEEP, Math.max(0, c.keep + n)), text("steps"));
    }

    private interface Change {
        void by(int amount);
    }

    private void amount(GuiGraphics g, int x, int y, int w, Component value, Change change, Component tip) {
        button(g, x, y, 14, 13, Component.literal("-"), 0xFF47416B, TEXT, b -> change.by(-stride()), tip);
        panel(g, x + 16, y + 1, w - 4, 11, 0xFF101114);
        write(g, value, x + 14 + w / 2f, y + 3, TEXT, 1, w - 6, 1);
        button(g, x + 14 + w, y, 14, 13, Component.literal("+"), 0xFF47416B, TEXT, b -> change.by(stride()), tip);
    }

    private static Component next() {
        return text("next").copy().withStyle(ChatFormatting.DARK_GRAY);
    }

    private void list(GuiGraphics g) {
        EndConfig c = menu.config;
        panel(g, 196, 28, 116, 196, CARD);
        write(g, text("line"), 201, 33, GOLD, 1, 76, 0);
        write(g, Component.literal(Integer.toString(menu.total)), 306, 33, SOFT, 1, 28, 2);
        List<Entry> entries = menu.entries;
        scroll = Mth.clamp(scroll, 0, Math.max(0, entries.size() - ROWS));
        for (int i = 0; i < ROWS && i + scroll < entries.size(); i++) {
            Entry e = entries.get(i + scroll);
            int y = 45 + i * 25;
            boolean here = e.id() == menu.selected;
            rect(g, 200, y, 105, 23, here ? 0xFF8A6D14 : ROW);
            if (mouseX >= 200 && mouseX < 305 && mouseY >= y && mouseY < y + 23) {
                rect(g, 200, y, 105, 23, 0x18FFFFFF);
            }
            icon(g, e.icon(), 202, y + 3.5f, 16);
            write(g, e.name(), 221, y + 4, TEXT, 0.75f, 82, 0);
            int color = switch (e.status()) {
                case OFF -> 0xFF6A6E76;
                case MOVING -> e.mode() == Mode.TAKE ? TAKE : PUT;
                case FULL -> GOLD;
                case WAITING -> SOFT;
            };
            rect(g, 221, y + 14, 5, 5, color);
            String status = e.status() == End.Status.MOVING ? "status." + e.mode().name().toLowerCase(Locale.ROOT) : "status." + e.status().name().toLowerCase(Locale.ROOT);
            String rate = rate(e);
            int wide = (int) (font.width(rate) * 0.75f);
            write(g, Component.literal(rate), 303, y + 13, TEXT, 0.75f, 50, 2);
            write(g, text(status), 228, y + 13, SOFT, 0.75f, 72 - wide, 0);
            List<Component> tip = new ArrayList<>(List.of(e.name(), text("mode." + e.mode().name().toLowerCase(Locale.ROOT)).copy().withStyle(ChatFormatting.GRAY),
                    Component.literal(e.pos().toShortString()).withStyle(ChatFormatting.DARK_GRAY)));
            if (e.far()) {
                tip.add(text("far").copy().withStyle(ChatFormatting.DARK_GRAY));
            }
            areas.add(new Area(200, y, 105, 23, b -> send(Op.SELECT, e.id()), tip));
        }
        if (entries.size() > ROWS) {
            int h = 123;
            int bar = Math.max(8, h * ROWS / entries.size());
            rect(g, 307, 45, 3, h, DARK);
            rect(g, 307, 45 + (h - bar) * scroll / (entries.size() - ROWS), 3, bar, 0xFF7A7E88);
        }
        if (c.mode == Mode.PUT) {
            write(g, text("priority"), 201, 175, TEXT, 1, 60, 0);
            areas.add(new Area(200, 172, 62, 14, null, List.of(text("priority.tip"))));
            amount(g, 262, 172, 18, Component.literal(Integer.toString(c.priority)), n -> send(Op.PRIORITY, c.priority + Integer.signum(n)), text("priority.tip"));
        } else {
            String order = "order." + c.order.name().toLowerCase(Locale.ROOT);
            button(g, 200, 172, 108, 14, text(order), 0xFF47416B, TEXT, b -> send(Op.ORDER, step(c.order.ordinal(), b)), text(order + ".tip"), next());
        }
        String redstone = "redstone." + c.redstone.name().toLowerCase(Locale.ROOT);
        button(g, 200, 189, 108, 14, text(redstone), 0xFF47416B, TEXT, b -> send(Op.REDSTONE, step(c.redstone.ordinal(), b)), text("redstone.tip"), next());
        Lane lane = Lane.ALL[Math.clamp(menu.lane(), 0, Lane.ALL.length - 1)];
        write(g, Component.translatable("lane.stahlhimmel." + lane.id), 201, 211, 0xFF000000 | lane.color, 0.75f, 104, 0);
    }

    private void inventory(GuiGraphics g) {
        write(g, playerInventoryTitle, 12, 138, SOFT, 0.75f, 90, 0);
        for (var slot : menu.slots) {
            panel(g, slot.x, slot.y, 16, 16, 0xFF2B2745);
        }
    }

    private static String number(long n) {
        return n >= 10_000_000 ? n / 1_000_000 + "M" : n >= 10_000 ? n / 1000 + "k" : Long.toString(n);
    }

    private static String rate(Entry e) {
        if (e.items() > 0) {
            return number(e.items()) + "/s";
        }
        if (e.fluids() > 0) {
            return e.fluids() >= 1000 ? number(e.fluids() / 1000) + " B/s" : e.fluids() + " mB/s";
        }
        return e.energy() > 0 ? number(e.energy()) + " FE/t" : "";
    }

    // ------------------------------------------------------------------ Klicken

    private int patternSlot(double x, double y) {
        if (menu.lane() == Lane.POWER.ordinal()) {
            return -1;
        }
        for (int i = 0; i < CableFilter.SIZE; i++) {
            if (x >= FILTER_X - 1 + i * 19 && x < FILTER_X + 17 + i * 19 && y >= FILTER_Y - 1 && y < FILTER_Y + 17) {
                return i;
            }
        }
        return -1;
    }

    private ItemStack patternAt(double x, double y) {
        int i = patternSlot(x, y);
        return i < 0 ? ItemStack.EMPTY : menu.config.filter.patterns.get(i);
    }

    /** Was JEI unter der Maus findet, Koordinaten im Fenster. */
    public ItemStack itemUnderMouse(double x, double y) {
        return patternAt(x - leftPos, y - topPos);
    }

    public Rect2i patternArea(int i) {
        return new Rect2i(leftPos + FILTER_X + i * 19, topPos + FILTER_Y, 16, 16);
    }

    public void setPattern(int i, ItemStack stack) {
        send(Op.FILTER, i, stack.copyWithCount(1));
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        double x = mx - leftPos;
        double y = my - topPos;
        int pattern = patternSlot(x, y);
        if (pattern >= 0) {
            setPattern(pattern, button == 1 ? ItemStack.EMPTY : menu.getCarried());
            click();
            return true;
        }
        for (Area area : areas) {
            if (area.act != null && area.has(x, y) && button <= 1) {
                area.act.run(button);
                click();
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    private void click() {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        double x = mx - leftPos;
        double y = my - topPos;
        if (x >= 196 && x < 312 && y >= 28 && y < 170) {
            scroll -= (int) Math.signum(dy);
            return true;
        }
        if (x >= 100 && x < 190 && y >= 110 && y < 130) {
            send(Op.KEEP, Math.max(0, menu.config.keep + (int) Math.signum(dy) * stride()));
            return true;
        }
        return super.mouseScrolled(mx, my, dx, dy);
    }
}
