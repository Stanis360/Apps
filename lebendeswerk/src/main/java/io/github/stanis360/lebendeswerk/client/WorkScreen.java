package io.github.stanis360.lebendeswerk.client;

import io.github.stanis360.lebendeswerk.Content;
import io.github.stanis360.lebendeswerk.Lebendeswerk;
import io.github.stanis360.lebendeswerk.block.NestBlockEntity;
import io.github.stanis360.lebendeswerk.item.OrganItem;
import io.github.stanis360.lebendeswerk.logic.Growth;
import io.github.stanis360.lebendeswerk.logic.Organ;
import io.github.stanis360.lebendeswerk.logic.Plan;
import io.github.stanis360.lebendeswerk.logic.RoomKind;
import io.github.stanis360.lebendeswerk.logic.Style;
import io.github.stanis360.lebendeswerk.logic.WorkMath;
import io.github.stanis360.lebendeswerk.menu.WorkMenu;
import io.github.stanis360.lebendeswerk.net.WorkAction;
import io.github.stanis360.lebendeswerk.net.WorkAction.Op;
import io.github.stanis360.lebendeswerk.net.WorkState;
import io.github.stanis360.lebendeswerk.work.Guide;
import io.github.stanis360.lebendeswerk.work.Juices;
import io.github.stanis360.lebendeswerk.work.Metabolism;
import io.github.stanis360.lebendeswerk.work.Metabolism.Status;
import io.github.stanis360.lebendeswerk.work.Way;
import io.github.stanis360.lebendeswerk.work.Ways;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/**
 * Das Menü vom Haus mit vier Seiten: Räume mit den Organen, Rezepte mit dem Weg durch das Haus, Lager und das Haus selbst. Ist kein Raum gewählt,
 * steht rechts neben den Räumen, was dem Haus gerade fehlt.
 */
public final class WorkScreen extends AbstractContainerScreen<WorkMenu> {
    private enum Tab { ROOMS, RECIPES, STORAGE, HOUSE }

    private static final int PAGE_X = 8;
    private static final int PAGE_Y = 28;
    private static final int PAGE_W = 372;
    private static final int PAGE_H = 204;
    private static final int CELL_W = WorkMenu.CHAMBER_W - 2;
    private static final int CELL_H = WorkMenu.CHAMBER_H - 2;
    private static final int SIDE_X = 248;
    private static final int SIDE_Y = 32;
    private static final int SIDE_W = 128;
    private static final int SIDE_H = 196;
    private static final int STOCK_X = 13;
    private static final int STOCK_Y = 34;
    private static final int STOCK_COLS = 13;
    private static final int STOCK_ROWS = 6;
    private static final int LIST_X = 12;
    private static final int LIST_Y = 49;
    private static final int LIST_W = 110;
    private static final int LIST_ROW = 20;
    private static final int LIST_ROWS = 8;
    private static final int WAY_X = 127;
    private static final int WAY_W = 249;
    private static final int STEP_Y = 59;
    private static final int STEP_H = 47;
    private static final int STEPS = 3;

    private static final int TEXT = 0xFFF1F2F4;
    private static final int SOFT = 0xFFA9ADB6;
    private static final int GOOD = 0xFF9BE070;
    private static final int BAD = 0xFFFF7A5A;
    private static final int GOLD = 0xFFFFC95A;
    private static final int DARK = 0xFF0C0D0F;
    private static final int PAGE = 0xFF1F2125;
    private static final int CARD = 0xFF2D3036;
    private static final int KEY = 0xFF43464D;
    private static final int KEY_OVER = 0xFF7C818B;
    private static final int CHOSEN = 0xFF6A4326;

    /** Eine Fläche mit Hinweis. {@code item} ist das Ding darauf, für JEI. */
    private record Button(int x, int y, int w, int h, List<Component> tip, @Nullable ItemStack item, @Nullable Runnable click) {}

    private final List<Button> buttons = new ArrayList<>();
    private final List<AbstractWidget> hidden = new ArrayList<>();
    private Tab tab = Tab.ROOMS;
    private int floor;
    private int selected;
    private int pressed = -1;
    /** Schluckt das Loslassen nach einem Klick, der schon alles erledigt hat. */
    private boolean handled;
    private int stockScroll;
    private int juiceScroll;
    private int programScroll;
    private int needScroll;
    private int listScroll;
    private int stepScroll;
    private EditBox search;
    private String searched = "";
    @Nullable
    private Guide guide;
    @Nullable
    private Ways guided;
    private List<Guide.Goal> found = List.of();
    @Nullable
    private Guide.Goal goal;
    private final Map<Guide.Goal, Guide.Plan> plans = new HashMap<>();
    private long planned;
    private int mouseX;
    private int mouseY;

    public WorkScreen(WorkMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = WorkMenu.WIDTH;
        imageHeight = WorkMenu.HEIGHT;
        selected = menu.first;
        floor = selected >= 0 ? WorkMath.floor(selected) : 0;
    }

    @Override
    protected void init() {
        super.init();
        hidden.clear();
        search = new EditBox(font, leftPos + LIST_X + 4, topPos + 35, LIST_W - 8, 10, Component.translatable("gui.lebendeswerk.search"));
        search.setBordered(false);
        search.setMaxLength(40);
        search.setHint(Component.translatable("gui.lebendeswerk.search").withStyle(ChatFormatting.DARK_GRAY));
        search.setValue(searched);
        search.setResponder(text -> {
            searched = text;
            listScroll = 0;
            find();
        });
        addRenderableWidget(search);
        open(tab);
    }

    /** Knöpfe, die andere Mods neben das Inventar setzen, verschwinden mit ihm. */
    private void guests() {
        if (menu.shownInventory) {
            hidden.forEach(widget -> widget.visible = true);
            hidden.clear();
            return;
        }
        for (GuiEventListener child : children()) {
            if (child instanceof AbstractWidget widget && widget != search && widget.visible) {
                widget.visible = false;
                hidden.add(widget);
            }
        }
    }

    private void open(Tab next) {
        tab = next;
        search.visible = next == Tab.RECIPES;
        if (next != Tab.RECIPES) {
            setFocused(null);
        }
        menu.shownFloor = next == Tab.ROOMS ? floor : WorkMenu.NONE;
        menu.shownInventory = next == Tab.ROOMS || next == Tab.STORAGE;
    }

    private void show(int chamber) {
        selected = chamber;
        floor = WorkMath.floor(chamber);
        programScroll = 0;
        open(Tab.ROOMS);
    }

    private void show(Guide.Goal next) {
        goal = next;
        stepScroll = 0;
        open(Tab.RECIPES);
    }

    private NestBlockEntity nest() {
        return menu.nest;
    }

    private ItemStack organ(int chamber) {
        return WorkMath.open(nest().stage(), chamber) ? menu.slots.get(chamber).getItem() : ItemStack.EMPTY;
    }

    @Nullable
    private WorkState.Report report(int chamber) {
        for (WorkState.Report report : menu.state.reports()) {
            if (report.chamber() == chamber) {
                return report;
            }
        }
        return null;
    }

    private void send(Op op, int index, String program, ItemStack stack) {
        PacketDistributor.sendToServer(new WorkAction(menu.containerId, op, index, program, stack));
    }

    private void press(Op op, int index, String program) {
        send(op, index, program, ItemStack.EMPTY);
    }

    private static void click() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
    }

    // ---------------------------------------------------------------- Bausteine

    private static void panel(GuiGraphics g, int x, int y, int w, int h, int fill) {
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, DARK);
        g.fill(x, y, x + w, y + h, fill);
    }

    private boolean over(int x, int y, int w, int h) {
        return inside(mouseX, mouseY, x, y, w, h);
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && my >= y && mx < x + w && my < y + h;
    }

    private void area(int x, int y, int w, int h, List<Component> tip, @Nullable Runnable click) {
        buttons.add(new Button(x, y, w, h, tip, null, click));
    }

    /** Kleine Schrift, möglichst so groß, dass jeder Punkt auf ganze Bildpunkte fällt. */
    private float small() {
        double scale = minecraft.getWindow().getGuiScale();
        return scale >= 3 ? (float) (Math.round(scale * 0.75 - 0.01) / scale) : 0.75f;
    }

    /** Eine kleine Zeile. Passt sie nicht in {@code w}, endet sie mit Punkten. {@code align} ist 0 links, 1 mittig, 2 rechts. */
    private void small(GuiGraphics g, Component text, int x, int y, int w, int align, int color) {
        float k = small();
        FormattedCharSequence line = text.getVisualOrderText();
        if (font.width(text) * k > w) {
            // Ein paar Punkte zu breit: lieber etwas kleiner als abgeschnitten.
            if (font.width(text) * 0.5f <= w) {
                k = w / (float) font.width(text);
            } else {
                line = FormattedCharSequence.forward(font.plainSubstrByWidth(text.getString(), (int) (w / k) - 6) + "...", text.getStyle());
            }
        }
        g.pose().pushPose();
        g.pose().translate(x - align * font.width(line) * k / 2, y, 0);
        g.pose().scale(k, k, 1);
        g.drawString(font, line, 0, 0, color, false);
        g.pose().popPose();
    }

    /** Kleiner Text mit Umbruch, gibt das Ende zurück. */
    private int lines(GuiGraphics g, Component text, int x, int y, int w, int color, int most) {
        float k = small();
        int n = 0;
        for (FormattedCharSequence line : font.split(text, (int) (w / k))) {
            if (n++ == most) {
                break;
            }
            g.pose().pushPose();
            g.pose().translate(x, y, 0);
            g.pose().scale(k, k, 1);
            g.drawString(font, line, 0, 0, color, false);
            g.pose().popPose();
            y += 8;
        }
        return y;
    }

    private void line(GuiGraphics g, Component text, int x, int y, int w, int color) {
        if (font.width(text) <= w) {
            g.drawString(font, text, x, y, color, false);
        } else {
            small(g, text, x, y + 1, w, 0, color);
        }
    }

    private void dot(GuiGraphics g, int x, int y, int color) {
        g.fill(x, y, x + 5, y + 5, DARK);
        g.fill(x + 1, y + 1, x + 4, y + 4, color);
    }

    private void button(GuiGraphics g, int x, int y, int w, int h, Component text, int fill, int color, List<Component> tip, @Nullable Runnable click) {
        boolean hot = click != null && over(x, y, w, h);
        g.fill(x, y, x + w, y + h, DARK);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, hot ? KEY_OVER : fill);
        g.fill(x + 1, y + 1, x + w - 1, y + 2, 0x30FFFFFF);
        if (font.width(text) <= w - 4 && h >= 13) {
            g.drawString(font, text, x + (w - font.width(text) + 1) / 2, y + (h - 7) / 2, color, false);
        } else {
            small(g, text, x + w / 2, y + (h - 5) / 2, w - 4, 1, color);
        }
        area(x, y, w, h, tip, click);
    }

    private static void drop(GuiGraphics g, int x, int y, int color) {
        int[] from = {7, 7, 6, 6, 5, 4, 4, 3, 3, 3, 3, 4, 5};
        for (int i = 0; i < from.length; i++) {
            g.fill(x + from[i] - 1, y + i + 1, x + 17 - from[i], y + i + 3, DARK);
        }
        for (int i = 0; i < from.length; i++) {
            g.fill(x + from[i], y + i + 1, x + 16 - from[i], y + i + 2, 0xFF000000 | color);
        }
        g.fill(x + 5, y + 8, x + 7, y + 11, 0x90FFFFFF);
    }

    private static void arrow(GuiGraphics g, int x, int y) {
        g.fill(x, y + 3, x + 6, y + 5, SOFT);
        for (int i = 0; i < 4; i++) {
            g.fill(x + 5 + i, y + i, x + 6 + i, y + 8 - i, SOFT);
        }
    }

    /** Ein Ding oder ein Saft als Bild. Ein Klick zeigt, wie man es macht. */
    private void picture(GuiGraphics g, Guide.Goal thing, @Nullable ItemStack stack, int count, int x, int y) {
        List<Component> tip = new ArrayList<>();
        if (thing.juice() != null) {
            drop(g, x, y, Juices.color(thing.juice()));
            tip.add(thing.name());
            tip.add(Component.literal(count + " mB").withStyle(ChatFormatting.GRAY));
        } else {
            g.renderItem(stack, x, y);
            tip.add(Component.literal(count > 1 ? count + " × " : "").append(stack.getHoverName()));
        }
        if (Juices.WATER.equals(thing.juice())) {
            tip.add(Component.translatable("gui.lebendeswerk.water").withStyle(ChatFormatting.GRAY));
        }
        boolean known = guide().knows(thing);
        if (known && !thing.equals(goal)) {
            tip.add(Component.translatable("gui.lebendeswerk.how").withStyle(ChatFormatting.GOLD));
        }
        buttons.add(new Button(x, y, 16, 16, tip, stack, known ? () -> show(thing) : null));
    }

    /** Zutaten und Säfte, Pfeil, Ergebnis. {@code w} ist der Platz, was nicht passt, fällt weg. */
    private void flow(GuiGraphics g, Way way, int x, int y, int w) {
        int end = x + w;
        int out = Math.min(2, way.makes().size() + way.juices().size());
        int last = end - 11 - out * 17;
        for (Way.Need need : way.items()) {
            if (x > last - 16) {
                break;
            }
            ItemStack stack = shown(need.ingredient());
            picture(g, Guide.Goal.of(stack), stack, need.count(), x, y);
            x += 17;
        }
        for (Map.Entry<String, Integer> drink : way.drinks().entrySet()) {
            if (x > last - 16) {
                break;
            }
            picture(g, Guide.Goal.of(drink.getKey()), null, drink.getValue(), x, y);
            x += 17;
        }
        arrow(g, x + 1, y + 4);
        x += 12;
        for (ItemStack made : way.makes()) {
            if (x <= end - 16) {
                picture(g, Guide.Goal.of(made), made, made.getCount(), x, y);
                x += 17;
            }
        }
        for (Map.Entry<String, Integer> juice : way.juices().entrySet()) {
            if (x <= end - 16) {
                picture(g, Guide.Goal.of(juice.getKey()), null, juice.getValue(), x, y);
                x += 17;
            }
        }
    }

    /** Passt mehreres, wechselt das Bild jede Sekunde. */
    private static ItemStack shown(Ingredient ingredient) {
        ItemStack[] items = ingredient.getItems();
        return items[(int) (Minecraft.getInstance().level.getGameTime() / 20 % items.length)];
    }

    private static ResourceLocation icon(String name) {
        return Lebendeswerk.id("textures/gui/" + name + ".png");
    }

    private void big(GuiGraphics g, ItemStack stack, int x, int y, float scale) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(scale, scale, 1);
        g.renderItem(stack, 0, 0);
        g.pose().popPose();
    }

    private static int bar(GuiGraphics g, int x, int y, int h, int at, int shown, int all) {
        int max = Math.max(0, all - shown);
        at = Mth.clamp(at, 0, max);
        if (max > 0) {
            int size = Math.max(6, h * shown / all);
            int top = y + (h - size) * at / max;
            g.fill(x, y, x + 2, y + h, DARK);
            g.fill(x, top, x + 2, top + size, 0xFFE0702A);
        }
        return at;
    }

    private static Ways ways() {
        return Ways.of(Minecraft.getInstance().level);
    }

    private Guide guide() {
        Ways now = ways();
        if (guide == null || guided != now) {
            guide = new Guide(now);
            guided = now;
            plans.clear();
            find();
        }
        return guide;
    }

    private void find() {
        String text = searched.toLowerCase(Locale.ROOT).strip();
        Guide all = guide;
        found = all == null ? List.of() : text.isEmpty() ? all.goals : all.goals.stream().filter(g -> g.name().getString().toLowerCase(Locale.ROOT).contains(text)).toList();
        if (goal == null && !found.isEmpty()) {
            goal = found.getFirst();
        }
    }

    @Nullable
    private Guide.Plan plan(Guide.Goal of) {
        long now = minecraft.level.getGameTime() / 5;
        if (planned != now) {
            planned = now;
            plans.clear();
        }
        if (!plans.containsKey(of)) {
            plans.put(of, guide().plan(of, this::organ, nest().stage()));
        }
        return plans.get(of);
    }

    // ---------------------------------------------------------------- Rahmen

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mx, int my) {
        buttons.clear();
        mouseX = mx;
        mouseY = my;
        guide();
        guests();
        int x = leftPos;
        int y = topPos;
        // Weißer Rahmen mit glühenden Ecken
        g.fill(x, y, x + imageWidth, y + imageHeight, 0xFF0E0F11);
        g.fill(x + 1, y + 1, x + imageWidth - 1, y + imageHeight - 1, 0xFFC9CBD0);
        g.fill(x + 1, y + 1, x + imageWidth - 1, y + 2, 0xFFFFFFFF);
        g.fill(x + 1, y + 1, x + 2, y + imageHeight - 1, 0xFFFFFFFF);
        g.fill(x + 3, y + 3, x + imageWidth - 3, y + imageHeight - 3, 0xFF2A2C31);
        for (int[] c : new int[][] {{4, 4}, {imageWidth - 7, 4}, {4, imageHeight - 7}, {imageWidth - 7, imageHeight - 7}}) {
            g.fill(x + c[0], y + c[1], x + c[0] + 3, y + c[1] + 3, 0xFFE0702A);
            g.fill(x + c[0], y + c[1], x + c[0] + 1, y + c[1] + 1, 0xFFFFB070);
        }
        panel(g, x + PAGE_X, y + PAGE_Y, PAGE_W, PAGE_H, PAGE);
        tabs(g, x + 9, y + 6);
        power(g, x + 312, y + 8, 66);
        if (menu.shownInventory) {
            for (int i = WorkMath.CHAMBERS; i < menu.slots.size(); i++) {
                Slot slot = menu.slots.get(i);
                panel(g, x + slot.x, y + slot.y, 16, 16, 0xFF383B41);
            }
        }
        switch (tab) {
            case ROOMS -> rooms(g, x, y);
            case RECIPES -> recipes(g, x, y);
            case STORAGE -> storage(g, x, y);
            case HOUSE -> house(g, x, y);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {}

    private void tabs(GuiGraphics g, int x, int y) {
        int needs = needs().size();
        for (Tab next : Tab.values()) {
            boolean on = next == tab;
            int w = 72;
            g.fill(x, y, x + w, y + (on ? 22 : 20), DARK);
            g.fill(x + 1, y + 1, x + w - 1, y + (on ? 22 : 19), on ? PAGE : over(x, y, w, 20) ? 0xFF53575F : 0xFF3A3D44);
            if (on) {
                g.fill(x + 1, y + 1, x + w - 1, y + 3, 0xFFE0702A);
            }
            switch (next) {
                case ROOMS -> g.renderItem(Content.ORGANS.get(Organ.HEART).toStack(), x + 3, y + 3);
                case RECIPES -> g.renderItem(Content.LIVING.get(2).toStack(), x + 3, y + 3);
                case STORAGE -> g.blit(icon("store"), x + 4, y + 4, 14, 14, 0, 0, 16, 16, 16, 16);
                case HOUSE -> g.blit(icon("style_" + nest().style().id()), x + 4, y + 4, 14, 14, 0, 0, 16, 16, 16, 16);
            }
            Component name = Component.translatable("gui.lebendeswerk.tab." + next.name().toLowerCase(Locale.ROOT));
            line(g, name, x + 21, y + 8, w - 23, on ? TEXT : SOFT);
            if (next == Tab.ROOMS && needs > 0) {
                g.pose().pushPose();
                g.pose().translate(0, 0, 200);
                g.fill(x + w - 11, y - 1, x + w + 1, y + 9, DARK);
                g.fill(x + w - 10, y, x + w, y + 8, 0xFFD0482C);
                small(g, Component.literal(Integer.toString(needs)), x + w - 5, y + 2, 10, 1, 0xFFFFFFFF);
                g.pose().popPose();
            }
            area(x, y, w, 20, List.of(name, Component.translatable("gui.lebendeswerk.tab." + next.name().toLowerCase(Locale.ROOT) + ".tip").withStyle(ChatFormatting.GRAY)), () -> {
                if (next == Tab.ROOMS && tab == Tab.ROOMS) {
                    selected = -1;
                }
                open(next);
            });
            x += w + 2;
        }
    }

    private void power(GuiGraphics g, int x, int y, int w) {
        WorkState state = menu.state;
        small(g, Component.translatable("gui.lebendeswerk.power"), x, y, 30, 0, SOFT);
        small(g, Component.literal(shorten(state.energy()) + " FE"), x + w, y, 40, 2, TEXT);
        g.fill(x, y + 8, x + w, y + 15, DARK);
        int full = (int) Math.ceil((w - 2) * Math.min(1, state.energy() / (double) Math.max(1, state.energyCap())));
        g.fillGradient(x + 1, y + 9, x + 1 + full, y + 14, 0xFFFFD060, 0xFFE0802A);
        area(x, y, w, 15, List.of(Component.translatable("gui.lebendeswerk.energy", shorten(state.energy()), shorten(state.energyCap())),
                Component.translatable("gui.lebendeswerk.usage", shorten(Math.round(state.usage()))).withStyle(ChatFormatting.GRAY)), null);
    }

    // ---------------------------------------------------------------- Räume

    private boolean there(int f) {
        for (int row = 0; row < WorkMath.ROWS; row++) {
            for (int column = 0; column < WorkMath.COLUMNS; column++) {
                if (WorkMath.open(nest().stage(), f, row, column)) {
                    return true;
                }
            }
        }
        return false;
    }

    private void rooms(GuiGraphics g, int left, int top) {
        for (int f = 0; f < WorkMath.FLOORS; f++) {
            int to = f;
            boolean there = there(f);
            Component name = Component.translatable("gui.lebendeswerk.floor." + f);
            button(g, left + 12 + f * 60, top + 31, 58, 14, name, f == floor ? CHOSEN : 0xFF34373D, there ? f == floor ? TEXT : SOFT : 0xFF5C6068,
                    there ? List.of(name, Component.translatable("gui.lebendeswerk.floor.tip").withStyle(ChatFormatting.GRAY)) : List.of(Component.translatable("gui.lebendeswerk.floor.later")), there ? () -> climb(to) : null);
        }
        int stage = nest().stage();
        Organ held = OrganItem.organ(menu.getCarried());
        int[] near = WorkMath.open(stage, selected) ? WorkMath.neighbours(stage, selected) : new int[0];
        for (int c = 0; c < WorkMath.CHAMBERS; c++) {
            if (WorkMath.floor(c) != floor) {
                continue;
            }
            int x = left + menu.slots.get(c).x - WorkMenu.SLOT_X;
            int y = top + menu.slots.get(c).y - WorkMenu.SLOT_Y;
            if (!WorkMath.open(stage, c)) {
                g.renderOutline(x, y, CELL_W, CELL_H, stage < WorkMath.MAX_STAGE && WorkMath.open(stage + 1, c) ? 0x50FFFFFF : 0x18FFFFFF);
                continue;
            }
            cell(g, c, x, y, held, near);
        }
        // Rechts neben dem Inventar bleibt Platz für die Sortierknöpfe anderer Mods.
        int x = left + 190;
        int y = top + 156;
        for (Object[] row : new Object[][] {{GOOD, "working"}, {GOLD, "missing"}, {BAD, "stuck"}, {SOFT, "idle"}}) {
            dot(g, x, y, (int) row[0]);
            small(g, Component.translatable("gui.lebendeswerk.legend." + row[1]), x + 8, y, 47, 0, SOFT);
            y += 9;
        }
        small(g, Component.translatable("gui.lebendeswerk.legend.near"), x, y + 4, 55, 0, GOLD);
        area(x, y + 2, 56, 9, List.of(Component.translatable("gui.lebendeswerk.legend.near.tip")), null);
        small(g, Component.translatable("gui.lebendeswerk.legend.front"), x, y + 14, 55, 0, SOFT);
        if (OrganItem.organ(organ(selected)) != null) {
            organ(g, left + SIDE_X, top + SIDE_Y);
        } else if (WorkMath.open(stage, selected)) {
            choices(g, left + SIDE_X, top + SIDE_Y);
        } else {
            attention(g, left + SIDE_X, top + SIDE_Y);
        }
    }

    private void climb(int to) {
        floor = to;
        menu.shownFloor = to;
    }

    private void cell(GuiGraphics g, int c, int x, int y, @Nullable Organ held, int[] near) {
        int stage = nest().stage();
        Organ self = OrganItem.organ(organ(c));
        int frame = DARK;
        for (int n : near) {
            if (n == c) {
                Organ chosen = OrganItem.organ(organ(selected));
                int sum = chosen == null || self == null ? 0 : chosen.influence(self, 1) + self.influence(chosen, 1);
                boolean needed = chosen != null && self != null && (needs(stage, selected, chosen, self) || needs(stage, c, self, chosen));
                frame = sum < 0 ? BAD : needed ? GOLD : sum > 0 ? GOOD : 0xFF8D7340;
            }
        }
        if (c == selected) {
            frame = 0xFFFFFFFF;
        }
        double pulse = Metabolism.pulse(this::organ, stage, c);
        g.fill(x, y, x + CELL_W, y + CELL_H, frame);
        // Je wärmer der Hintergrund, desto mehr Blut kommt an.
        g.fill(x + 1, y + 1, x + CELL_W - 1, y + CELL_H - 1, nest().hosts(c) ? 0xFF000000 | Parts.mix(0x262024, 0x6A241C, (float) Math.min(1, pulse) * 0.7f) : 0xFF3A3228);
        if (over(x, y, CELL_W, CELL_H)) {
            g.fill(x + 1, y + 1, x + CELL_W - 1, y + CELL_H - 1, 0x18FFFFFF);
        }
        if (!nest().hosts(c)) {
            RoomKind kind = nest().room(c).kind();
            g.blit(icon("room_" + kind.id()), x + WorkMenu.SLOT_X, y + WorkMenu.SLOT_Y, 0, 0, 16, 16, 16, 16);
            small(g, Component.translatable("room.lebendeswerk." + kind.id()), x + CELL_W / 2, y + 23, CELL_W - 4, 1, SOFT);
            return;
        }
        if (self == null) {
            if (held != null) {
                // Beim Umbauen zeigt jeder freie Raum, wie gut das Organ dort sitzt.
                double fit = held.works ? pulse * Math.max(0.1, 1 + Metabolism.influence(this::organ, stage, c, held) / 100.0) : 1;
                g.fill(x + 1, y + 1, x + CELL_W - 1, y + CELL_H - 1, fit >= 1.15 ? 0x5060FF40 : fit >= 0.85 ? 0x30FFFFFF : 0x50FF3020);
            }
            small(g, Component.translatable("gui.lebendeswerk.free"), x + CELL_W / 2, y + 23, CELL_W - 4, 1, 0xFF7A7078);
            return;
        }
        small(g, Component.translatable("item.lebendeswerk." + self.id()), x + CELL_W / 2, y + 23, CELL_W - 4, 1, TEXT);
        int level = OrganItem.level(organ(c));
        for (int i = 0; i < level; i++) {
            g.fill(x + 3, y + 3 + i * 3, x + 5, y + 5 + i * 3, 0xFFFFC95A);
        }
        WorkState.Report report = report(c);
        if (report != null && report.status() != Status.PASSIVE && report.status() != Status.EMPTY) {
            dot(g, x + CELL_W - 8, y + 3, color(report.status()));
        }
    }

    private static int color(Status status) {
        return switch (status) {
            case WORKING, PASSIVE -> GOOD;
            case MISSING -> GOLD;
            case ENERGY, BLOODLESS -> BAD;
            default -> SOFT;
        };
    }

    /** Ob das Organ für einen seiner eingeschalteten Wege genau diesen Nachbarn nutzt. */
    private boolean needs(int stage, int chamber, Organ self, Organ neighbour) {
        Set<Organ> near = Metabolism.neighbours(this::organ, stage, chamber);
        for (Ways.Program program : ways().programs(self)) {
            if (OrganItem.enabled(organ(chamber), program)) {
                Way way = Metabolism.best(program.ways, near);
                if (way != null && way.near().contains(neighbour)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Das gewählte Organ: wie es ihm geht und was es tun soll. */
    private void organ(GuiGraphics g, int x, int y) {
        panel(g, x, y, SIDE_W, SIDE_H, CARD);
        ItemStack stack = organ(selected);
        Organ organ = OrganItem.organ(stack);
        int stage = nest().stage();
        int level = OrganItem.level(stack);
        int w = SIDE_W - 8;
        big(g, stack.copyWithCount(1), x + 4, y + 3, 1.25f);
        line(g, Component.translatable(stack.getDescriptionId()), x + 28, y + 5, w - 38, GOLD);
        small(g, Component.translatable("gui.lebendeswerk.level", level), x + 28, y + 16, w - 26, 0, SOFT);
        button(g, x + SIDE_W - 13, y + 3, 10, 10, Component.literal("x"), KEY, TEXT, List.of(Component.translatable("gui.lebendeswerk.close")), () -> selected = -1);
        WorkState.Report report = report(selected);
        int cy = y + 27;
        if (report != null && report.status() != Status.EMPTY) {
            String key = "status.lebendeswerk." + report.status().name().toLowerCase(Locale.ROOT);
            Component status = report.missing().isPresent() ? Component.translatable(key, report.missing().get()) : Component.translatable(key);
            cy = lines(g, status, x + 4, cy, w, color(report.status()), 2);
            Guide.Goal missing = report.status() == Status.MISSING ? Guide.Goal.parse(report.key()) : null;
            if (missing != null && guide().knows(missing)) {
                button(g, x + 4, cy, w, 12, Component.translatable("gui.lebendeswerk.how"), 0xFFB0601F, TEXT, List.of(missing.name()), () -> show(missing));
                cy += 14;
            }
        }
        if (organ.works) {
            double speed = Metabolism.speed(this::organ, stage, selected, organ, level) * Growth.pace(menu.state.growth().spent()[Growth.Branch.PACE.ordinal()]);
            Component pace = Component.translatable("gui.lebendeswerk.speed", number(speed));
            List<Component> tip = new ArrayList<>(List.of(pace, Component.translatable("gui.lebendeswerk.pulse", Math.round(Metabolism.pulse(this::organ, stage, selected) * 100)).withStyle(ChatFormatting.GRAY)));
            Map<Organ, Integer> sums = new LinkedHashMap<>();
            for (int n : WorkMath.neighbours(stage, selected)) {
                Organ other = n < 0 ? null : OrganItem.organ(organ(n));
                int percent = other == null ? 0 : organ.influence(other, OrganItem.level(organ(n)));
                if (percent != 0) {
                    sums.merge(other, percent, Integer::sum);
                }
            }
            int all = 0;
            for (var sum : sums.entrySet()) {
                all += sum.getValue();
                tip.add(Component.translatable("gui.lebendeswerk.influence", sign(sum.getValue()), Component.translatable("item.lebendeswerk." + sum.getKey().id()))
                        .withStyle(sum.getValue() > 0 ? ChatFormatting.GREEN : ChatFormatting.RED));
            }
            small(g, pace, x + 4, cy, w - 50, 0, TEXT);
            if (!sums.isEmpty()) {
                small(g, Component.translatable("gui.lebendeswerk.neighbours", sign(all)), x + 4 + w, cy, 62, 2, all >= 0 ? GOOD : BAD);
            }
            area(x + 4, cy - 1, w, 9, tip, null);
            programs(g, stack, organ, x + 3, cy + 10, y + SIDE_H - 25);
        } else {
            cy = lines(g, Component.translatable("organ.lebendeswerk." + organ.id() + ".does"), x + 4, cy + 2, w, TEXT, 6) + 4;
            lines(g, Component.translatable("organ.lebendeswerk." + organ.id() + ".near"), x + 4, cy, w, SOFT, 6);
        }
        if (level >= WorkMath.MAX_LEVEL) {
            small(g, Component.translatable("gui.lebendeswerk.best"), x + SIDE_W / 2, y + SIDE_H - 14, w, 1, GOOD);
        } else {
            price(g, x + 4, y + SIDE_H - 23, w, Component.translatable("gui.lebendeswerk.upgrade"), NestBlockEntity.upgradePrice(level), () -> press(Op.UPGRADE, selected, ""));
        }
    }

    private static String sign(int percent) {
        return (percent > 0 ? "+" : percent < 0 ? "−" : "") + Math.abs(percent);
    }

    /** Jeder Schalter mit einem Bild davon, was aus was wird. */
    private void programs(GuiGraphics g, ItemStack stack, Organ organ, int x, int y, int bottom) {
        Set<Organ> near = Metabolism.neighbours(this::organ, nest().stage(), selected);
        List<Ways.Program> all = List.copyOf(ways().programs(organ));
        int h = 32;
        int room = Math.max(1, (bottom - y) / (h + 1));
        boolean more = all.size() > room;
        programScroll = bar(g, x + SIDE_W - 7, y, room * (h + 1) - 1, programScroll, room, all.size());
        int w = SIDE_W - (more ? 9 : 6);
        for (Ways.Program program : all.subList(programScroll, Math.min(all.size(), programScroll + room))) {
            boolean on = OrganItem.enabled(stack, program);
            Way best = Metabolism.best(program.ways, near);
            boolean possible = best != null;
            g.fill(x, y, x + w, y + h, on && possible ? 0xFF3B4A34 : on ? 0xFF4A3A28 : 0xFF24262B);
            if (over(x, y, w, h)) {
                g.fill(x, y, x + w, y + h, 0x14FFFFFF);
            }
            Component name = name(program);
            line(g, name, x + 3, y + 4, w - 26, on ? TEXT : SOFT);
            int sx = x + w - 21;
            g.fill(sx, y + 2, sx + 18, y + 12, DARK);
            g.fill(sx + 1, y + 3, sx + 17, y + 11, on ? possible ? 0xFF6AB04A : 0xFFB0702A : 0xFF5A5D65);
            g.fill(sx + (on ? 10 : 2), y + 4, sx + (on ? 16 : 8), y + 10, on ? 0xFFFFFFFF : 0xFFB4B8C0);
            area(x, y, w, h, explain(program, name, possible), () -> press(Op.TOGGLE, selected, program.id));
            if (possible) {
                flow(g, example(program, best, near), x + 3, y + 14, w - 6);
            } else {
                lines(g, Component.translatable("gui.lebendeswerk.near", organs(program.ways.getLast().near())), x + 3, y + 15, w - 6, BAD, 2);
            }
            y += h + 1;
        }
    }

    /** Ein Schalter kann viele Wege haben. Gezeigt wird einer nach dem anderen, bei Erz nur der beste für Roherz. */
    private static Way example(Ways.Program program, Way best, Set<Organ> near) {
        List<Way> all = program.ways.stream().filter(way -> way.allowed(near) && (!program.id.equals(Ways.ORE) || way.rank() == best.rank() && way.id().contains("/raw/"))).toList();
        return all.isEmpty() ? best : all.get((int) (Minecraft.getInstance().level.getGameTime() / 40 % all.size()));
    }

    /** Schalter aus festen Gruppen haben einen eigenen Namen, einzelne Rezepte heißen wie ihr Ergebnis. */
    private static Component name(Ways.Program program) {
        Way way = program.ways.getFirst();
        return program.id.contains(":") && !way.makes().isEmpty() ? way.makes().getFirst().getHoverName() : Component.translatable("program.lebendeswerk." + program.id);
    }

    private static List<Component> explain(Ways.Program program, Component name, boolean possible) {
        List<Component> tip = new ArrayList<>();
        tip.add(name);
        String about = "program.lebendeswerk." + program.id + ".tip";
        if (net.minecraft.client.resources.language.I18n.exists(about)) {
            tip.add(Component.translatable(about).withStyle(ChatFormatting.GRAY));
        }
        if (program.ways.size() == 1) {
            Way way = program.ways.getFirst();
            for (Way.Need need : way.items()) {
                tip.add(Component.literal(need.count() + " × ").append(need.ingredient().getItems()[0].getHoverName()).withStyle(ChatFormatting.GRAY));
            }
            way.drinks().forEach((juice, amount) -> tip.add(Component.literal(amount + " mB ").append(Juices.name(juice)).withStyle(ChatFormatting.GRAY)));
            if (!way.near().isEmpty()) {
                tip.add(Component.translatable("gui.lebendeswerk.near", organs(way.near())).withStyle(possible ? ChatFormatting.GREEN : ChatFormatting.RED));
            }
        }
        return tip;
    }

    static Component organs(Set<Organ> organs) {
        MutableComponent out = Component.empty();
        for (Organ organ : organs) {
            out.append(out.getSiblings().isEmpty() ? "" : ", ").append(Component.translatable("item.lebendeswerk." + organ.id()));
        }
        return out;
    }

    /** Ein Raum ohne Organ: was daraus werden soll. */
    private void choices(GuiGraphics g, int x, int y) {
        panel(g, x, y, SIDE_W, SIDE_H, CARD);
        RoomKind.Use now = nest().room(selected);
        line(g, Component.translatable("gui.lebendeswerk.room"), x + 4, y + 5, SIDE_W - 20, GOLD);
        button(g, x + SIDE_W - 13, y + 3, 10, 10, Component.literal("x"), KEY, TEXT, List.of(Component.translatable("gui.lebendeswerk.close")), () -> selected = -1);
        y = lines(g, Component.translatable("gui.lebendeswerk.room.tip"), x + 4, y + 16, SIDE_W - 8, SOFT, 2) + 1;
        for (RoomKind kind : RoomKind.values()) {
            boolean on = now.kind() == kind;
            int w = SIDE_W - 6;
            g.fill(x + 3, y, x + 3 + w, y + 15, on ? CHOSEN : over(x + 3, y, w, 15) ? KEY : 0xFF24262B);
            g.blit(icon("room_" + kind.id()), x + 5, y, 15, 15, 0, 0, 16, 16, 16, 16);
            Component name = Component.translatable("room.lebendeswerk." + kind.id());
            line(g, name, x + 24, y + 4, w - 24, on ? 0xFFFFFFFF : TEXT);
            List<Component> tip = new ArrayList<>(List.of(name, Component.translatable("room.lebendeswerk." + kind.id() + ".tip").withStyle(ChatFormatting.GRAY)));
            if (on && kind.furnished()) {
                tip.add(Component.translatable("gui.lebendeswerk.room.turn").withStyle(ChatFormatting.GOLD));
            }
            // Noch ein Klick auf denselben Raum dreht die Möbel.
            String next = new RoomKind.Use(kind, on && kind.furnished() ? (now.turn() + 1) % 4 : 0).toString();
            area(x + 3, y, w, 15, tip, () -> press(Op.ROOM, selected, next));
            y += 16;
        }
    }

    /** Etwas, das dem Haus fehlt, mit allen Räumen, denen es fehlt. */
    private record Lack(Organ organ, WorkState.Report report, List<Integer> chambers) {}

    private List<Lack> needs() {
        Map<String, Lack> out = new LinkedHashMap<>();
        for (WorkState.Report report : menu.state.reports()) {
            Organ organ = OrganItem.organ(organ(report.chamber()));
            boolean stuck = report.status() == Status.MISSING || report.status() == Status.ENERGY || report.status() == Status.BLOODLESS;
            if (organ != null && stuck) {
                String key = report.status() == Status.ENERGY ? "" : report.status() == Status.MISSING ? report.key() : organ.id();
                out.computeIfAbsent(report.status() + key, k -> new Lack(organ, report, new ArrayList<>())).chambers.add(report.chamber());
            }
        }
        List<Lack> list = new ArrayList<>(out.values());
        list.sort(Comparator.comparing((Lack lack) -> lack.report.status() == Status.MISSING));
        return list;
    }

    /** Nichts gewählt: was fehlt und was läuft. */
    private void attention(GuiGraphics g, int x, int y) {
        panel(g, x, y, SIDE_W, SIDE_H, CARD);
        int w = SIDE_W - 8;
        int bottom = y + SIDE_H;
        boolean heart = false;
        Map<Organ, Integer> busy = new LinkedHashMap<>();
        for (int c = 0; c < WorkMath.CHAMBERS; c++) {
            Organ organ = OrganItem.organ(organ(c));
            heart |= organ == Organ.HEART;
            WorkState.Report report = report(c);
            if (organ != null && report != null && report.status() == Status.WORKING) {
                busy.merge(organ, 1, Integer::sum);
            }
        }
        List<Lack> needs = needs();
        boolean calm = heart && needs.isEmpty();
        line(g, Component.translatable(calm ? "gui.lebendeswerk.calm" : "gui.lebendeswerk.needs"), x + 4, y + 5, w, calm ? GOOD : GOLD);
        y += 17;
        if (!heart) {
            y = lines(g, Component.translatable("gui.lebendeswerk.no_heart"), x + 4, y, w, TEXT, 3) + 4;
        } else if (calm) {
            y = lines(g, Component.translatable("gui.lebendeswerk.empty_1"), x + 4, y, w, TEXT, 3) + 3;
            y = lines(g, Component.translatable("gui.lebendeswerk.empty_2"), x + 4, y, w, SOFT, 4) + 4;
        }
        int h = 40;
        int most = Math.max(1, (bottom - y - 32) / (h + 2));
        needScroll = bar(g, x + SIDE_W - 3, y, Math.min(most, Math.max(1, needs.size())) * (h + 2) - 2, needScroll, most, needs.size());
        for (Lack lack : needs.subList(needScroll, Math.min(needs.size(), needScroll + most))) {
            lack(g, lack, x + 3, y, w + 1, h);
            y += h + 2;
        }
        if (busy.isEmpty() || y > bottom - 26) {
            return;
        }
        line(g, Component.translatable("gui.lebendeswerk.busy"), x + 4, y + 3, w, GOOD);
        y += 14;
        int at = 0;
        for (var one : busy.entrySet()) {
            int bx = x + 4 + at % 3 * 40;
            int by = y + at / 3 * 18;
            if (by + 16 > bottom) {
                break;
            }
            ItemStack stack = Content.ORGANS.get(one.getKey()).toStack();
            g.renderItem(stack, bx, by);
            small(g, Component.literal("× " + one.getValue()), bx + 18, by + 6, 20, 0, TEXT);
            area(bx, by, 36, 16, List.of(stack.getHoverName()), null);
            at++;
        }
    }

    private void lack(GuiGraphics g, Lack lack, int x, int y, int w, int h) {
        Status status = lack.report.status();
        int room = lack.chambers.getFirst();
        g.fill(x, y, x + w, y + h, over(x, y, w, h) ? 0xFF34373D : 0xFF24262B);
        g.fill(x, y, x + 2, y + h, color(status));
        g.renderItem(Content.ORGANS.get(lack.organ).toStack(), x + 4, y + 3);
        Component name = Component.translatable("item.lebendeswerk." + lack.organ.id());
        line(g, lack.chambers.size() > 1 ? Component.empty().append(name).append(" × " + lack.chambers.size()) : name, x + 23, y + 3, w - 26, TEXT);
        String key = "status.lebendeswerk." + status.name().toLowerCase(Locale.ROOT);
        Component text = lack.report.missing().isPresent() ? Component.translatable(key, lack.report.missing().get()) : Component.translatable(key);
        area(x, y, w, h, List.of(text, Component.translatable("gui.lebendeswerk.go").withStyle(ChatFormatting.GRAY)), () -> show(room));
        Guide.Goal missing = status == Status.MISSING ? Guide.Goal.parse(lack.report.key()) : null;
        if (missing != null && guide().knows(missing)) {
            lines(g, text, x + 23, y + 14, w - 25, SOFT, 1);
            button(g, x + 23, y + h - 15, w - 26, 12, Component.translatable("gui.lebendeswerk.how"), 0xFFB0601F, TEXT, List.of(missing.name()), () -> show(missing));
            return;
        }
        // Zum Wasser, Strom und Herz gibt es kein Rezept, dafür einen Satz, was zu tun ist.
        boolean water = missing != null && Juices.WATER.equals(missing.juice());
        int ty = lines(g, text, x + 23, y + 14, w - 25, SOFT, water ? 1 : 2);
        if (status != Status.MISSING || water) {
            lines(g, Component.translatable("gui.lebendeswerk." + (water ? "water" : status == Status.ENERGY ? "power.tip" : "blood.tip")), x + 23, ty, w - 25, TEXT, (y + h - ty) / 8);
        }
    }

    // ---------------------------------------------------------------- Rezepte

    private static int color(@Nullable Guide.Plan plan) {
        return plan == null ? BAD : switch (plan.worst()) {
            case ON -> GOOD;
            case OFF -> GOLD;
            default -> BAD;
        };
    }

    private void recipes(GuiGraphics g, int left, int top) {
        panel(g, left + LIST_X + 1, top + 33, LIST_W - 2, 12, 0xFF101114);
        int x = left + LIST_X;
        int y = top + LIST_Y;
        listScroll = bar(g, x + LIST_W + 1, y, LIST_ROWS * LIST_ROW - 1, listScroll, LIST_ROWS, found.size());
        for (Guide.Goal next : found.subList(listScroll, Math.min(found.size(), listScroll + LIST_ROWS))) {
            g.fill(x, y, x + LIST_W, y + LIST_ROW - 1, next.equals(goal) ? CHOSEN : over(x, y, LIST_W, LIST_ROW - 1) ? KEY : CARD);
            ItemStack stack = next.item() == null ? null : new ItemStack(next.item());
            if (stack == null) {
                drop(g, x + 2, y + 1, Juices.color(next.juice()));
            } else {
                g.renderItem(stack, x + 2, y + 1);
            }
            small(g, next.name(), x + 21, y + 7, LIST_W - 32, 0, TEXT);
            dot(g, x + LIST_W - 8, y + 7, color(plan(next)));
            buttons.add(new Button(x, y, LIST_W, LIST_ROW - 1, List.of(next.name()), stack, () -> {
                goal = next;
                stepScroll = 0;
            }));
            y += LIST_ROW;
        }
        if (found.isEmpty()) {
            lines(g, Component.translatable("gui.lebendeswerk.nothing"), x + 3, y + 4, LIST_W - 6, SOFT, 4);
        }
        small(g, Component.translatable("gui.lebendeswerk.guide.legend_1"), x, top + 212, LIST_W + 3, 0, SOFT);
        small(g, Component.translatable("gui.lebendeswerk.guide.legend_2"), x, top + 221, LIST_W + 3, 0, SOFT);
        panel(g, left + WAY_X, top + SIDE_Y, WAY_W, SIDE_H, CARD);
        if (goal != null) {
            way(g, goal, plan(goal), left + WAY_X, top);
        }
    }

    private void way(GuiGraphics g, Guide.Goal of, @Nullable Guide.Plan plan, int x, int top) {
        if (of.item() == null) {
            drop(g, x + 6, top + 36, Juices.color(of.juice()));
        } else {
            big(g, new ItemStack(of.item()), x + 4, top + 34, 1.25f);
            buttons.add(new Button(x + 4, top + 34, 20, 20, List.of(of.name()), new ItemStack(of.item()), null));
        }
        line(g, of.name(), x + 28, top + 37, WAY_W - 92, GOLD);
        if (plan == null) {
            small(g, Component.translatable("gui.lebendeswerk.guide.never"), x + 28, top + 48, WAY_W - 32, 0, BAD);
            return;
        }
        List<Guide.Step> off = plan.steps().stream().filter(step -> step.state() == Guide.State.OFF).toList();
        long rooms = plan.steps().stream().filter(step -> step.state().compareTo(Guide.State.OFF) > 0).count();
        Component how = rooms > 0 ? Component.translatable("gui.lebendeswerk.guide.rooms", rooms) : off.isEmpty() ? Component.translatable("gui.lebendeswerk.guide.ready")
                : Component.translatable("gui.lebendeswerk.guide.switches", off.size());
        small(g, how, x + 28, top + 48, WAY_W - 92, 0, color(plan));
        if (!off.isEmpty()) {
            button(g, x + WAY_W - 62, top + 37, 58, 14, Component.translatable("gui.lebendeswerk.guide.turn_all"), 0xFFB0601F, TEXT, List.of(Component.translatable("gui.lebendeswerk.guide.turn_all")),
                    () -> off.forEach(this::turnOn));
        }
        List<Guide.Step> steps = plan.steps();
        stepScroll = bar(g, x + WAY_W - 3, top + STEP_Y, STEPS * (STEP_H + 4) - 4, stepScroll, STEPS, steps.size());
        int y = top + STEP_Y;
        for (int i = stepScroll; i < Math.min(steps.size(), stepScroll + STEPS); i++) {
            step(g, i + 1, steps.get(i), x + 4, y, WAY_W - 9);
            y += STEP_H + 4;
            if (i + 1 < Math.min(steps.size(), stepScroll + STEPS)) {
                g.fill(x + 16, y - 4, x + 18, y - 2, SOFT);
                g.fill(x + 14, y - 2, x + 20, y - 1, SOFT);
                g.fill(x + 16, y - 1, x + 18, y, SOFT);
            }
        }
        small(g, Component.translatable("gui.lebendeswerk.guide.hint_1"), x + 4, top + 212, WAY_W - 8, 0, SOFT);
        small(g, Component.translatable("gui.lebendeswerk.guide.hint_2"), x + 4, top + 220, WAY_W - 8, 0, SOFT);
    }

    private void turnOn(Guide.Step step) {
        press(Op.TOGGLE, step.chamber(), step.way().program());
    }

    private void step(GuiGraphics g, int number, Guide.Step step, int x, int y, int w) {
        Way way = step.way();
        int color = switch (step.state()) {
            case ON -> GOOD;
            case OFF -> GOLD;
            default -> BAD;
        };
        boolean room = step.chamber() >= 0;
        g.fill(x, y, x + w, y + STEP_H, room && over(x, y, w, STEP_H) ? 0xFF34373D : 0xFF24262B);
        g.fill(x, y, x + 3, y + STEP_H, color);
        big(g, Content.ORGANS.get(way.organ()).toStack(), x + 6, y + 3, 1.25f);
        Component organ = Component.translatable("item.lebendeswerk." + way.organ().id());
        area(x, y, w, STEP_H, room ? List.of(organ, Component.translatable("gui.lebendeswerk.go").withStyle(ChatFormatting.GRAY)) : List.of(organ), room ? () -> show(step.chamber()) : null);
        line(g, Component.literal(number + ". ").append(organ), x + 30, y + 4, 90, TEXT);
        Ways.Program program = ways().program(way.organ(), way.program());
        small(g, name(program), x + 30, y + 15, 88, 0, SOFT);
        flow(g, way, x + 122, y + 4, w - 124);
        int ty = y + 27;
        List<Component> made = new ArrayList<>();
        way.makes().forEach(stack -> made.add(stack.getHoverName()));
        way.juices().keySet().forEach(juice -> made.add(Juices.name(juice)));
        small(g, Component.translatable("gui.lebendeswerk.guide.makes", made.getFirst()), x + 30, ty, w - 34, 0, TEXT);
        ty += 10;
        switch (step.state()) {
            case NO_ORGAN -> small(g, Component.translatable("gui.lebendeswerk.guide.no_organ", organ), x + 30, ty, w - 34, 0, BAD);
            case NEAR -> small(g, Component.translatable("gui.lebendeswerk.near", organs(way.near())), x + 30, ty, w - 34, 0, BAD);
            case OFF -> {
                small(g, Component.translatable("gui.lebendeswerk.guide.off"), x + 30, ty, w - 90, 0, GOLD);
                button(g, x + w - 56, y + STEP_H - 17, 52, 14, Component.translatable("gui.lebendeswerk.guide.turn_on"), 0xFFB0601F, TEXT, List.of(name(program)), () -> turnOn(step));
            }
            case ON -> {
                WorkState.Report report = report(step.chamber());
                boolean missing = report != null && report.status() == Status.MISSING && report.missing().isPresent();
                small(g, missing ? Component.translatable("status.lebendeswerk.missing", report.missing().get()) : Component.translatable("gui.lebendeswerk.guide.on"), x + 30, ty, w - 34, 0,
                        missing ? GOLD : GOOD);
            }
        }
    }

    // ---------------------------------------------------------------- Lager

    private void storage(GuiGraphics g, int left, int top) {
        List<WorkState.Thing> things = menu.state.stock();
        int rows = (things.size() + STOCK_COLS - 1) / STOCK_COLS;
        stockScroll = bar(g, left + STOCK_X + STOCK_COLS * 18 - 1, top + STOCK_Y - 1, STOCK_ROWS * 18, stockScroll, STOCK_ROWS, rows);
        for (int i = 0; i < STOCK_COLS * STOCK_ROWS; i++) {
            int x = left + STOCK_X + i % STOCK_COLS * 18;
            int y = top + STOCK_Y + i / STOCK_COLS * 18;
            panel(g, x, y, 16, 16, 0xFF383B41);
            int at = i + stockScroll * STOCK_COLS;
            if (at >= things.size()) {
                continue;
            }
            WorkState.Thing thing = things.get(at);
            g.renderItem(thing.item(), x, y);
            g.pose().pushPose();
            g.pose().translate(0, 0, 200);
            String count = shorten(thing.count());
            float s = count.length() > 2 ? small() : 1;
            g.pose().translate(x + 17, y + 17, 0);
            g.pose().scale(s, s, 1);
            g.drawString(font, count, -font.width(count), -8, thing.spare() > 0 ? 0xFFFFFFFF : 0xFFB4B8C0);
            g.pose().popPose();
        }
        lines(g, Component.translatable("gui.lebendeswerk.stock.help"), left + 190, top + 156, 55, SOFT, 9);
        // Alle Säfte mit Namen
        int x = left + SIDE_X;
        int y = top + SIDE_Y;
        panel(g, x, y, SIDE_W, SIDE_H, CARD);
        line(g, Component.translatable("gui.lebendeswerk.juices"), x + 4, y + 5, SIDE_W - 8, GOLD);
        WorkState state = menu.state;
        List<Map.Entry<String, Integer>> juices = new ArrayList<>(state.juices().entrySet());
        juices.sort(Comparator.comparing((Map.Entry<String, Integer> e) -> e.getKey().contains(":")).thenComparing(e -> -e.getValue()));
        if (juices.isEmpty()) {
            lines(g, Component.translatable("gui.lebendeswerk.no_juice"), x + 4, y + 18, SIDE_W - 8, SOFT, 3);
        }
        y += 17;
        int shown = 9;
        juiceScroll = bar(g, x + SIDE_W - 3, y, shown * 19 - 1, juiceScroll, shown, juices.size());
        for (var juice : juices.subList(juiceScroll, Math.min(juices.size(), juiceScroll + shown))) {
            int w = SIDE_W - 8;
            Guide.Goal of = Guide.Goal.of(juice.getKey());
            boolean known = guide().knows(of);
            if (known && over(x + 3, y, w, 18)) {
                g.fill(x + 3, y, x + 3 + w, y + 18, 0x18FFFFFF);
            }
            drop(g, x + 3, y, Juices.color(juice.getKey()));
            small(g, of.name(), x + 21, y + 2, 66, 0, TEXT);
            small(g, Component.literal(shorten(juice.getValue())), x + 2 + w, y + 2, 30, 2, SOFT);
            g.fill(x + 21, y + 10, x + 2 + w, y + 15, DARK);
            g.fill(x + 22, y + 11, x + 22 + (int) Math.ceil((w - 21) * Math.min(1, juice.getValue() / (double) Math.max(1, state.juiceCap()))), y + 14, 0xFF000000 | Juices.color(juice.getKey()));
            List<Component> tip = new ArrayList<>(List.of(of.name(), Component.translatable("gui.lebendeswerk.juice", shorten(juice.getValue()), shorten(state.juiceCap())).withStyle(ChatFormatting.GRAY)));
            if (known) {
                tip.add(Component.translatable("gui.lebendeswerk.how").withStyle(ChatFormatting.GOLD));
            }
            area(x + 3, y, w, 18, tip, known ? () -> show(of) : null);
            y += 19;
        }
    }

    private boolean overStock(double x, double y) {
        return tab == Tab.STORAGE && inside(x, y, leftPos + STOCK_X, topPos + STOCK_Y, STOCK_COLS * 18 - 2, STOCK_ROWS * 18);
    }

    @Nullable
    private WorkState.Thing thing(double x, double y) {
        if (!overStock(x, y)) {
            return null;
        }
        int at = (int) (x - leftPos - STOCK_X) / 18 + ((int) (y - topPos - STOCK_Y) / 18 + stockScroll) * STOCK_COLS;
        return at < menu.state.stock().size() ? menu.state.stock().get(at) : null;
    }

    /** Für JEI: welches Ding gerade unter der Maus liegt. */
    @Nullable
    public ItemStack stockUnderMouse(double x, double y) {
        WorkState.Thing thing = thing(x, y);
        Button button = thing == null ? buttonAt(x, y) : null;
        return thing != null ? thing.item() : button == null ? null : button.item;
    }

    // ---------------------------------------------------------------- Haus

    private void house(GuiGraphics g, int left, int top) {
        int stage = nest().stage();
        int x = left + 12;
        int y = top + SIDE_Y;
        int w = 180;
        panel(g, x, y, w, SIDE_H, CARD);
        g.blit(icon("style_" + nest().style().id()), x + 5, y + 5, 32, 32, 0, 0, 16, 16, 16, 16);
        line(g, Component.translatable("stage.lebendeswerk." + stage), x + 43, y + 7, w - 47, GOLD);
        small(g, Component.translatable("gui.lebendeswerk.size", stage, WorkMath.MAX_STAGE, WorkMath.rooms(stage)), x + 43, y + 19, w - 47, 0, SOFT);
        int cy = y + 44;
        if (stage >= WorkMath.MAX_STAGE) {
            lines(g, Component.translatable("gui.lebendeswerk.grown"), x + 5, cy, w - 10, GOOD, 2);
        } else {
            Component next = stage + 1 == Plan.WING ? Component.translatable("gui.lebendeswerk.next_wing") : Component.translatable("gui.lebendeswerk.next", WorkMath.rooms(stage + 1));
            lines(g, next, x + 5, cy, w - 10, SOFT, 2);
            price(g, x + 5, cy + 12, w - 10, Component.translatable("gui.lebendeswerk.grow"), NestBlockEntity.growPrice(stage), () -> press(Op.GROW, 0, ""));
        }
        cy = y + 82;
        line(g, Component.translatable("gui.lebendeswerk.wing"), x + 5, cy, w - 10, GOLD);
        Plan plan = nest().body().plan();
        if (plan.wing) {
            int slots = plan.bays.stream().mapToInt(List::size).filter(size -> size < Plan.NICHE * Plan.NICHE).sum();
            int niches = (int) plan.bays.stream().filter(bay -> bay.size() > Plan.NICHE * Plan.NICHE).count();
            lines(g, Component.translatable("gui.lebendeswerk.wing.has", slots, niches), x + 5, cy + 11, w - 10, TEXT, 1);
            if (nest().lacksNiches()) {
                price(g, x + 5, cy + 19, w - 10, Component.translatable("gui.lebendeswerk.wing.niches"), ItemStack.EMPTY, () -> press(Op.WING, 0, ""));
            } else {
                lines(g, Component.translatable(stage < Plan.WING ? "gui.lebendeswerk.wing.grows" : "gui.lebendeswerk.wing.full"), x + 5, cy + 19, w - 10, SOFT, 2);
            }
        } else if (stage < Plan.FIRST_WING) {
            lines(g, Component.translatable("gui.lebendeswerk.wing.later"), x + 5, cy + 11, w - 10, SOFT, 2);
        } else {
            price(g, x + 5, cy + 11, w - 10, Component.translatable("gui.lebendeswerk.wing.add"), NestBlockEntity.wingPrice(), () -> press(Op.WING, 0, ""));
        }
        cy = y + 124;
        line(g, Component.translatable("gui.lebendeswerk.style"), x + 5, cy, w - 10, GOLD);
        int sx = x + 5;
        for (Style style : Style.values()) {
            boolean on = nest().style() == style;
            g.fill(sx, cy + 12, sx + 38, cy + 50, on ? 0xFFFF9A4A : over(sx, cy + 12, 38, 38) ? 0xFFFFFFFF : DARK);
            g.blit(icon("style_" + style.id()), sx + 1, cy + 13, 36, 36, 0, 0, 16, 16, 16, 16);
            Component name = Component.translatable("style.lebendeswerk." + style.id());
            small(g, name, sx + 19, cy + 53, 42, 1, on ? TEXT : SOFT);
            area(sx, cy + 12, 38, 48, List.of(name, Component.translatable("gui.lebendeswerk.style.tip").withStyle(ChatFormatting.GRAY)), () -> press(Op.STYLE, 0, style.id()));
            sx += 44;
        }
        x = left + 197;
        w = 179;
        panel(g, x, y, w, SIDE_H, CARD);
        if (menu.state.orders() == -1) {
            line(g, Component.literal("Applied Energistics 2"), x + 5, y + 6, w - 10, SOFT);
            lines(g, Component.translatable("gui.lebendeswerk.no_ae2"), x + 5, y + 19, w - 10, SOFT, 4);
            return;
        }
        network(g, x + 5, y + 5, w - 10);
        feast(g, x + 5, y + 69, w - 10);
    }

    /** Die Verbindung zu AE2 und welche Aufträge das Haus von dort annimmt. */
    private void network(GuiGraphics g, int x, int y, int w) {
        boolean linked = menu.state.orders() >= 0;
        line(g, Component.translatable("gui.lebendeswerk.network"), x, y, w, GOLD);
        dot(g, x, y + 12, linked ? GOOD : BAD);
        small(g, linked ? Component.translatable("gui.lebendeswerk.jobs.open", menu.state.orders()) : Component.translatable("gui.lebendeswerk.jobs.unlinked"), x + 8, y + 12, w - 8, 0, linked ? TEXT : SOFT);
        String mode = "gui.lebendeswerk.jobs." + menu.state.jobs();
        button(g, x, y + 22, w, 15, Component.translatable(mode), KEY, TEXT, List.of(Component.translatable(mode), Component.translatable(mode + ".tip").withStyle(ChatFormatting.GRAY)), () -> press(Op.JOBS, 0, ""));
        button(g, x, y + 39, w, 15, Component.translatable("gui.lebendeswerk.store"), KEY, linked ? TEXT : SOFT, List.of(Component.translatable("gui.lebendeswerk.store"),
                Component.translatable("gui.lebendeswerk.store.tip").withStyle(ChatFormatting.GRAY)), linked ? () -> press(Op.STORE, 0, "") : null);
        g.fill(x, y + 59, x + w, y + 60, 0x30FFFFFF);
    }

    /** Der Überfluss: was das Haus fressen darf und wofür es die Stufen nutzt. */
    private void feast(GuiGraphics g, int x, int y, int w) {
        Growth.View growth = menu.state.growth();
        line(g, Component.translatable("gui.lebendeswerk.feast.row", growth.level()), x, y, w, GOLD);
        area(x, y, w, 18, List.of(Component.translatable("gui.lebendeswerk.feast.tip")), null);
        g.fill(x, y + 10, x + w, y + 16, DARK);
        g.fill(x + 1, y + 11, x + 1 + (int) ((w - 2) * Mth.clamp(growth.progress(), 0, 1)), y + 15, 0xFFFF9A4A);
        small(g, Component.translatable("gui.lebendeswerk.feast.sorts", growth.sorts()), x, y + 19, w / 2, 0, SOFT);
        small(g, Component.translatable("gui.lebendeswerk.feast.free", growth.free()), x + w, y + 19, w / 2, 2, growth.free() > 0 ? GOLD : SOFT);
        long limit = Growth.limit(growth.limit());
        Component keep = limit == 0 ? Component.translatable("gui.lebendeswerk.feast.off") : Component.translatable("gui.lebendeswerk.feast.limit", shorten(limit));
        button(g, x, y + 28, w, 15, keep, KEY, TEXT, List.of(keep, Component.translatable("gui.lebendeswerk.feast.limit.tip").withStyle(ChatFormatting.GRAY)), () -> press(Op.GROWTH, 2 * Growth.Branch.values().length, ""));
        y += 47;
        for (Growth.Branch branch : Growth.Branch.values()) {
            int i = branch.ordinal();
            int spent = growth.spent()[i];
            String key = "gui.lebendeswerk.feast." + branch.name().toLowerCase(Locale.ROOT);
            Component name = Component.translatable(key, spent);
            List<Component> tip = List.of(name, effect(branch, spent, key).withStyle(ChatFormatting.GREEN), Component.translatable(key + ".tip").withStyle(ChatFormatting.GRAY));
            button(g, x, y, 16, 16, Component.literal("−"), KEY, spent > 0 ? TEXT : SOFT, tip, spent > 0 ? () -> press(Op.GROWTH, i + Growth.Branch.values().length, "") : null);
            button(g, x + w - 16, y, 16, 16, Component.literal("+"), KEY, growth.free() > 0 ? GOLD : SOFT, tip, growth.free() > 0 ? () -> press(Op.GROWTH, i, "") : null);
            line(g, name, x + 21, y, w - 42, spent > 0 ? TEXT : SOFT);
            small(g, effect(branch, spent, key), x + 21, y + 10, w - 42, 0, spent > 0 ? GOOD : SOFT);
            area(x + 17, y, w - 34, 16, tip, null);
            y += 19;
        }
    }

    private static MutableComponent effect(Growth.Branch branch, int level, String key) {
        return switch (branch) {
            case PACE -> Component.translatable(key + ".now", percent(Growth.pace(level) - 1));
            case YIELD -> Component.translatable(key + ".now", percent(Growth.yield(level)), percent(Growth.oreYield(level)));
            case SUIT, HOUSE -> Component.translatable(key + ".now", percent(Growth.room(level) - 1), percent(1 - Growth.thrift(level)));
        };
    }

    private static String percent(double part) {
        return part < 0.1 ? String.format("%.1f", part * 100) : Long.toString(Math.round(part * 100));
    }

    private void price(GuiGraphics g, int x, int y, int w, Component label, ItemStack price, Runnable click) {
        int have = minecraft.player.getInventory().countItem(price.getItem());
        for (WorkState.Thing thing : menu.state.stock()) {
            have += thing.item().is(price.getItem()) ? thing.count() : 0;
        }
        boolean free = price.isEmpty();
        boolean enough = free || have >= price.getCount() || minecraft.player.hasInfiniteMaterials();
        g.fill(x, y, x + w, y + 20, DARK);
        g.fill(x + 1, y + 1, x + w - 1, y + 19, enough ? over(x, y, w, 20) ? KEY_OVER : 0xFF5C6069 : KEY);
        g.fill(x + 1, y + 1, x + w - 1, y + 2, enough ? 0xFFFFFFFF : 0xFF55585F);
        g.renderItem(price, x + w - 19, y + 2);
        g.renderItemDecorations(font, price, x + w - 19, y + 2);
        line(g, label, x + 5, y + 7, w - 28, enough ? 0xFFFFFFFF : SOFT);
        if (free) {
            buttons.add(new Button(x, y, w, 20, List.of(label), price, click));
            return;
        }
        Guide.Goal of = Guide.Goal.of(price);
        List<Component> tip = new ArrayList<>(List.of(label, Component.literal(have + " / " + price.getCount() + " ").append(price.getHoverName()).withStyle(enough ? ChatFormatting.GREEN : ChatFormatting.RED)));
        if (!enough) {
            tip.add(Component.translatable("gui.lebendeswerk.how").withStyle(ChatFormatting.GOLD));
        }
        // Reicht es nicht, führt der Knopf zum Rezept.
        buttons.add(new Button(x, y, w, 20, tip, price, enough ? click : () -> show(of)));
    }

    // ---------------------------------------------------------------- Maus

    @Nullable
    private Button buttonAt(double x, double y) {
        for (int i = buttons.size() - 1; i >= 0; i--) {
            Button button = buttons.get(i);
            if (inside(x, y, button.x, button.y, button.w, button.h)) {
                return button;
            }
        }
        return null;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        if (menu.getCarried().isEmpty()) {
            Button button = buttonAt(mouseX, mouseY);
            WorkState.Thing thing = thing(mouseX, mouseY);
            if (button != null) {
                List<FormattedCharSequence> lines = new ArrayList<>();
                button.tip.forEach(t -> lines.addAll(font.split(t, 200)));
                g.renderTooltip(font, lines, mouseX, mouseY);
            } else if (thing != null) {
                List<Component> tip = new ArrayList<>(getTooltipFromItem(minecraft, thing.item()));
                tip.add(Component.translatable("gui.lebendeswerk.stock", thing.count(), thing.spare()).withStyle(ChatFormatting.GOLD));
                tip.add(Component.translatable("gui.lebendeswerk.stock.tip").withStyle(ChatFormatting.GRAY));
                g.renderTooltip(font, tip, thing.item().getTooltipImage(), thing.item(), mouseX, mouseY);
            } else if (overStock(mouseX, mouseY)) {
                g.renderTooltip(font, Component.translatable("gui.lebendeswerk.feed"), mouseX, mouseY);
            }
        }
        renderTooltip(g, mouseX, mouseY);
    }

    static String number(double value) {
        return String.format(Minecraft.getInstance().getLocale(), value < 10 ? "%.1f" : "%.0f", value);
    }

    static String shorten(long value) {
        String[] units = {"", "k", "M", "G", "T"};
        double v = value;
        int unit = 0;
        while (v >= 1000 && unit < units.length - 1) {
            v /= 1000;
            unit++;
        }
        return unit == 0 ? Long.toString(value) : number(v) + units[unit];
    }

    private int chamberAt(double x, double y) {
        if (tab == Tab.ROOMS) {
            for (int c = 0; c < WorkMath.CHAMBERS; c++) {
                Slot slot = menu.slots.get(c);
                if (WorkMath.floor(c) == floor && WorkMath.open(nest().stage(), c) && inside(x, y, leftPos + slot.x - WorkMenu.SLOT_X, topPos + slot.y - WorkMenu.SLOT_Y, CELL_W, CELL_H)) {
                    return c;
                }
            }
        }
        return -1;
    }

    @Override
    public boolean mouseClicked(double x, double y, int key) {
        handled = false;
        if (search.isFocused() && !search.isMouseOver(x, y)) {
            setFocused(null);
        }
        Button button = buttonAt(x, y);
        if (button != null && button.click != null && key == 0) {
            click();
            button.click.run();
            handled = true;
            return true;
        }
        if (overStock(x, y)) {
            WorkState.Thing thing = thing(x, y);
            if (!menu.getCarried().isEmpty()) {
                send(Op.PUT, 0, "", ItemStack.EMPTY);
            } else if (thing != null) {
                send(Op.TAKE, hasShiftDown() ? 1 : 0, "", thing.item());
            }
            handled = true;
            return true;
        }
        int chamber = chamberAt(x, y);
        if (chamber >= 0 && key == 0) {
            if (!menu.getCarried().isEmpty()) {
                slotClicked(menu.slots.get(chamber), chamber, 0, ClickType.PICKUP);
                selected = chamber;
                handled = true;
            } else if (hasShiftDown()) {
                slotClicked(menu.slots.get(chamber), chamber, 0, ClickType.QUICK_MOVE);
                handled = true;
            } else {
                // Ein Klick wählt aus, erst Ziehen hebt das Organ hoch.
                selected = chamber;
                programScroll = 0;
                pressed = organ(chamber).isEmpty() ? -1 : chamber;
                handled = true;
            }
            return true;
        }
        return super.mouseClicked(x, y, key);
    }

    @Override
    public boolean mouseDragged(double x, double y, int key, double dx, double dy) {
        if (pressed >= 0) {
            if (chamberAt(x, y) != pressed && menu.getCarried().isEmpty()) {
                slotClicked(menu.slots.get(pressed), pressed, 0, ClickType.PICKUP);
            }
            // Über dem Namen eines Stockwerks geht es mit dem Organ dorthin.
            for (int f = 0; f < WorkMath.FLOORS; f++) {
                if (f != floor && there(f) && inside(x, y, leftPos + 12 + f * 60, topPos + 31, 58, 14)) {
                    climb(f);
                }
            }
            return true;
        }
        return handled || super.mouseDragged(x, y, key, dx, dy);
    }

    @Override
    public boolean mouseReleased(double x, double y, int key) {
        if (pressed >= 0) {
            int from = pressed;
            pressed = -1;
            handled = false;
            if (!menu.getCarried().isEmpty()) {
                int to = chamberAt(x, y);
                if (to >= 0) {
                    slotClicked(menu.slots.get(to), to, 0, ClickType.PICKUP);
                    selected = to;
                    if (!menu.getCarried().isEmpty()) {
                        // Zwei Organe tauschen die Plätze.
                        slotClicked(menu.slots.get(from), from, 0, ClickType.PICKUP);
                    }
                }
            }
            return true;
        }
        if (handled) {
            handled = false;
            return true;
        }
        return super.mouseReleased(x, y, key);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double dx, double dy) {
        int by = -(int) Math.signum(dy);
        boolean right = x >= leftPos + (tab == Tab.RECIPES ? WAY_X : SIDE_X);
        if (!inside(x, y, leftPos + PAGE_X, topPos + PAGE_Y, PAGE_W, PAGE_H)) {
            return super.mouseScrolled(x, y, dx, dy);
        }
        switch (tab) {
            case ROOMS -> {
                if (right && OrganItem.organ(organ(selected)) != null) {
                    programScroll += by;
                } else if (right) {
                    needScroll += by;
                } else if (there(Mth.clamp(floor - by, 0, WorkMath.FLOORS - 1))) {
                    climb(Mth.clamp(floor - by, 0, WorkMath.FLOORS - 1));
                }
            }
            case RECIPES -> {
                if (right) {
                    stepScroll += by;
                } else {
                    listScroll += by * 2;
                }
            }
            case STORAGE -> {
                if (right) {
                    juiceScroll += by;
                } else {
                    stockScroll += by;
                }
            }
            default -> {}
        }
        return true;
    }

    @Override
    public boolean keyPressed(int key, int code, int modifiers) {
        // Beim Suchen schließt die Inventar-Taste das Menü nicht.
        if (search.isFocused() && key != org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE) {
            search.keyPressed(key, code, modifiers);
            return true;
        }
        return super.keyPressed(key, code, modifiers);
    }
}
