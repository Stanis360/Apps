package io.github.stanis360.stadtimglas.client;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.stanis360.stadtimglas.StadtImGlas;
import io.github.stanis360.stadtimglas.block.CityBlockEntity;
import io.github.stanis360.stadtimglas.craft.CityRecipe;
import io.github.stanis360.stadtimglas.craft.Cost;
import io.github.stanis360.stadtimglas.craft.Order;
import io.github.stanis360.stadtimglas.craft.Planner;
import io.github.stanis360.stadtimglas.craft.RecipeIndex;
import io.github.stanis360.stadtimglas.craft.Stock;
import io.github.stanis360.stadtimglas.logic.BuildingType;
import io.github.stanis360.stadtimglas.logic.CityGrid;
import io.github.stanis360.stadtimglas.logic.CityMath;
import io.github.stanis360.stadtimglas.logic.CityStats;
import io.github.stanis360.stadtimglas.menu.CityMenu;
import io.github.stanis360.stadtimglas.net.OrderPayload;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.locale.Language;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

/** Menü mit drei Reitern. Nur der Rahmen kommt aus einer Textur, der Rest ist gezeichnet und lässt sich leicht umbauen. */
public final class CityScreen extends AbstractContainerScreen<CityMenu> {
    private static final ResourceLocation FRAME = StadtImGlas.id("textures/gui/city.png");
    /** So weit steht der Rahmen über das Menü hinaus. */
    private static final int FRAME_WIDTH = 4;
    private static final int PANEL = 0xFF291A22;
    private static final int PANEL_EDGE = 0xFF1B1016;
    private static final int BORDER = 0xFFE0AC48;
    private static final int SLOT = 0xFF1C1118;
    private static final int SLOT_EDGE = 0xFF6B4A50;
    private static final int TEXT = 0xFFF7EBDD;
    private static final int MUTED = 0xFFC4A8A4;
    private static final int GOLD = 0xFFFFDF9E;
    private static final int GOOD = 0xFFA6E08A;
    private static final int WARN = 0xFFFFA05C;
    private static final int HOVER = 0x40FFFFFF;

    private static final int LEFT = 8;
    private static final int TOP = 51;
    private static final int CONTENT = 96;
    private static final int RIGHT = CityMenu.WIDTH - 8;
    private static final int ROW = 12;
    private static final int LIST_X = 112;
    private static final int ORDER_WIDTH = 119;
    private static final int ORDER_HEIGHT = 24;
    private static final int WISH_X = 178;
    private static final int PICK_COLUMNS = 13;
    private static final int PICK_ROWS = 4;
    private static final int POSSIBLE = 0x604FA045;
    private static final int SPECIAL = 0x80D9B23F;
    private static final int LOCKED = 0x80A03A30;
    private static final int DEMOLISH = BuildingType.values().length;

    private static final int[] COLORS = {0xFFC8553D, 0xFFB98A4F, 0xFF6A5A60, 0xFFD9B23F, 0xFF4FA045, 0xFF9A62C8, 0xFF3FA8C8};
    private static final Item[] ICONS = {Items.RED_BED, Items.CRAFTING_TABLE, Items.FURNACE, Items.WHEAT, Items.OAK_SAPLING, Items.EMERALD, Items.LIGHTNING_ROD};

    /** Das Zeichen für das ME-Netz. Ohne AE2 gibt es den Gegenstand nicht, dann bleibt die Stelle leer. */
    private static final ItemStack NETWORK = BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse("ae2:controller")).map(ItemStack::new).orElse(ItemStack.EMPTY);
    private static final int NETWORK_X = RIGHT - 101;

    private enum Tab {
        CITY(Items.FILLED_MAP), ORDERS(Items.WRITABLE_BOOK), STOCK(Items.CHEST);

        final Item icon;

        Tab(Item icon) {
            this.icon = icon;
        }
    }

    private static Tab tab = Tab.CITY;
    private static int selected;

    private final CityBlockEntity city;
    /** Ein Gegenstand zur Auswahl. Ganz vorn steht, was nur die Stadt kann, dann was sich aus dem Lager bauen lässt. */
    private record Choice(ItemStack stack, String name, boolean possible, @Nullable RecipeIndex.Source cityOnly) {}

    private final List<Choice> allChoices = new ArrayList<>();
    private final List<Choice> choices = new ArrayList<>();
    private EditBox search;
    /** Der Auftrag, für den gerade ausgesucht wird, oder -1. */
    private int picking = -1;
    private int scroll;
    private int lastPainted = -1;
    /** Wo die Werte in der Kopfzeile enden. Sie rücken zusammen, je nachdem wie lang die Zahlen sind. */
    private final int[] statEnds = new int[5];
    private int statCount;

    public CityScreen(CityMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        city = menu.city;
        imageWidth = CityMenu.WIDTH;
        imageHeight = CityMenu.HEIGHT;
    }

    @Override
    protected void init() {
        super.init();
        search = new EditBox(font, leftPos + LEFT + 1, topPos + TOP + 1, 180, 16, Component.translatable("gui.stadtimglas.search"));
        search.setHint(Component.translatable("gui.stadtimglas.search").withStyle(ChatFormatting.GRAY));
        search.setResponder(text -> filter());
        addRenderableWidget(search);
        choose(tab);
    }

    private void choose(Tab next) {
        tab = next;
        menu.showPantry = tab == Tab.STOCK;
        pick(-1);
    }

    private void pick(int slot) {
        picking = slot;
        search.visible = slot >= 0;
        search.setFocused(slot >= 0);
        if (slot >= 0) {
            setFocused(search);
            collectChoices();
            search.setValue("");
            filter();
        } else {
            setFocused(null);
        }
    }

    /** In großen Modpacks sind das zehntausende, darum nur einmal beim Öffnen und nicht bei jedem Buchstaben. */
    private void collectChoices() {
        Planner planner = new Planner(city.getLevel(), city.tier(), city.stats().count(BuildingType.SMELTER) > 0, List.of(city.stock()), city.networkGoods(), kind -> 0);
        RecipeIndex index = RecipeIndex.get(city.getLevel());
        Map<Item, RecipeIndex.Source> cityOnly = new LinkedHashMap<>();
        index.cityOnly().forEach(source -> cityOnly.putIfAbsent(source.result().getItem(), source));
        allChoices.clear();
        for (Item item : index.results()) {
            if (!cityOnly.containsKey(item)) {
                ItemStack stack = new ItemStack(item);
                allChoices.add(new Choice(stack, stack.getHoverName().getString().toLowerCase(Locale.ROOT), planner.seemsPossible(item), null));
            }
        }
        allChoices.sort(Comparator.comparing((Choice choice) -> !choice.possible()).thenComparing(Choice::name));
        List<Choice> first = new ArrayList<>();
        cityOnly.forEach((item, source) -> first.add(new Choice(source.result().copyWithCount(1),
                source.result().getHoverName().getString().toLowerCase(Locale.ROOT), planner.seemsPossible(item), source)));
        allChoices.addAll(0, first);
    }

    private void filter() {
        String text = search.getValue().toLowerCase(Locale.ROOT).trim();
        choices.clear();
        if (text.isEmpty()) {
            choices.addAll(allChoices);
        } else {
            // Erst was so heißt, dann was so anfängt, dann der Rest. Innerhalb davon bleibt die Reihenfolge.
            allChoices.stream().filter(choice -> choice.name().contains(text))
                    .sorted(Comparator.comparingInt(choice -> choice.name().equals(text) ? 0 : choice.name().startsWith(text) ? 1 : 2))
                    .forEach(choices::add);
        }
        scroll = 0;
    }

    /** Für JEI: die Felder, auf die man einen Gegenstand ziehen kann, um ihn in Auftrag zu geben. */
    public List<Rect2i> orderAreas() {
        List<Rect2i> areas = new ArrayList<>();
        if (tab == Tab.ORDERS && picking < 0) {
            for (int i = 0; i < Math.min(CityMath.orderSlots(city.tier()), city.orders().size() + 1); i++) {
                areas.add(new Rect2i(leftPos + orderX(i), topPos + orderY(i), ORDER_WIDTH, ORDER_HEIGHT - 2));
            }
        }
        return areas;
    }

    /** Für JEI: was gerade unter der Maus liegt, damit die Tasten für Rezept und Verwendung auch hier gehen. */
    @Nullable
    public ItemStack itemUnderMouse(double x, double y) {
        return tooltip(new ArrayList<>(), (int) x - leftPos, (int) y - topPos);
    }

    public void orderFromJei(int slot, ItemStack target) {
        order(slot, target);
    }

    // ---------------------------------------------------------------- Zeichnen

    @Override
    protected boolean hasClickedOutside(double x, double y, int left, int top, int button) {
        return !inside(x, y, left - FRAME_WIDTH, top - FRAME_WIDTH, imageWidth + FRAME_WIDTH * 2, imageHeight + FRAME_WIDTH * 2);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int width = imageWidth + FRAME_WIDTH * 2;
        int height = imageHeight + FRAME_WIDTH * 2;
        g.blit(FRAME, leftPos - FRAME_WIDTH, topPos - FRAME_WIDTH, 0, 0, width, height, width, height);
        for (Slot slot : menu.slots) {
            if (slot.isActive()) {
                slot(g, leftPos + slot.x, topPos + slot.y);
            }
        }
        int mx = mouseX - leftPos;
        int my = mouseY - topPos;
        g.pose().pushPose();
        g.pose().translate(leftPos, topPos, 0);
        header(g, mx, my);
        switch (tab) {
            case CITY -> renderCity(g, mx, my, partialTick);
            case ORDERS -> {
                if (picking >= 0) {
                    renderPicker(g, mx, my);
                } else {
                    renderOrders(g, mx, my);
                }
            }
            case STOCK -> renderStock(g, mx, my);
        }
        hint(g);
        g.pose().popPose();
    }

    private static void slot(GuiGraphics g, int x, int y) {
        g.fill(x - 1, y - 1, x + 17, y + 17, 0xFF120A0F);
        g.fill(x, y, x + 17, y + 17, SLOT_EDGE);
        g.fill(x, y, x + 16, y + 16, SLOT);
    }

    /** Vertiefte Fläche. */
    private static void panel(GuiGraphics g, int x0, int y0, int x1, int y1) {
        g.fill(x0, y0, x1, y1, PANEL_EDGE);
        g.fill(x0 + 1, y0 + 1, x1, y1, 0xFF573A44);
        g.fill(x0 + 1, y0 + 1, x1 - 1, y1 - 1, PANEL);
    }

    /** Erhabene Fläche mit heller Oberkante. */
    private static void raised(GuiGraphics g, int x0, int y0, int x1, int y1, int border, int top, int bottom) {
        g.fill(x0, y0, x1, y1, border);
        g.fillGradient(x0 + 1, y0 + 1, x1 - 1, y1 - 1, top, bottom);
        g.fill(x0 + 1, y0 + 1, x1 - 1, y0 + 2, 0x30FFFFFF);
        g.fill(x0 + 1, y1 - 2, x1 - 1, y1 - 1, 0x30000000);
    }

    /** Dünner Balken, share von 0 bis 1. */
    private static void bar(GuiGraphics g, int x, int y, int width, double share, int color) {
        g.fill(x, y, x + width, y + 2, 0xFF120A0F);
        g.fill(x, y, x + (int) Math.round(width * Mth.clamp(share, 0, 1)), y + 2, color);
    }

    private void button(GuiGraphics g, int x, int y, int width, int height, Component label, boolean active, boolean hover) {
        if (active) {
            raised(g, x, y, x + width, y + height, BORDER, hover ? 0xFFA9704A : 0xFF8A5638, hover ? 0xFF7E4E36 : 0xFF5F3A2A);
        } else {
            raised(g, x, y, x + width, y + height, SLOT_EDGE, 0xFF3A262F, PANEL);
        }
        g.drawString(font, label, x + (width - font.width(label)) / 2, y + (height - 7) / 2, active ? GOLD : MUTED, false);
    }

    private void header(GuiGraphics g, int mx, int my) {
        g.drawString(font, title(), LEFT, 7, GOLD, false);
        if (city.tier() < CityGrid.MAX_TIER) {
            button(g, RIGHT - 84, 4, 84, 13, Component.translatable("gui.stadtimglas.upgrade"), canUpgrade(), inside(mx, my, RIGHT - 84, 4, 84, 13));
        }
        for (Tab t : Tab.values()) {
            int x = LEFT + t.ordinal() * 80;
            boolean open = t == tab;
            boolean hover = inside(mx, my, x, 20, 78, 14);
            if (open) {
                raised(g, x, 19, x + 78, 35, BORDER, 0xFF8A5638, 0xFF5F3A2A);
            } else {
                raised(g, x, 21, x + 78, 34, SLOT_EDGE, hover ? 0xFF54363F : 0xFF3A262F, hover ? 0xFF3A262F : PANEL);
            }
            Component label = Component.translatable("gui.stadtimglas.tab." + t.name().toLowerCase(Locale.ROOT));
            int start = x + (78 - font.width(label) - 13) / 2;
            small(g, new ItemStack(t.icon), start, open ? 22 : 23, 10);
            g.drawString(font, label, start + 13, open ? 23 : 24, open ? GOLD : MUTED, false);
        }
        panel(g, LEFT, 35, RIGHT, 49);
        statCount = 0;
        int x = LEFT + 2;
        CityStats stats = city.stats();
        x = stat(g, x, Items.PLAYER_HEAD, (int) city.population() + "/" + stats.housing(), TEXT);
        x = stat(g, x, Items.CAKE, Math.round(city.happiness() * 100) + " %", city.happiness() >= 0.6 ? GOOD : WARN);
        x = stat(g, x, Items.IRON_PICKAXE, city.workers() + "/" + city.workplaces(), city.workers() < city.workplaces() ? WARN : TEXT);
        x = stat(g, x, Items.LIGHTNING_ROD, Math.round(city.poweredShare() * 100) + " %", TEXT);
        stat(g, x, Items.CHEST, number(city.madePerMinute()), TEXT);
        if (!NETWORK.isEmpty()) {
            small(g, NETWORK, NETWORK_X, 5, 12);
            g.pose().pushPose();
            g.pose().translate(0, 0, 200);
            g.fill(NETWORK_X + 8, 13, NETWORK_X + 13, 18, 0xFF120A0F);
            g.fill(NETWORK_X + 9, 14, NETWORK_X + 12, 17, switch (city.networkStatus()) {
                case NONE -> 0xFF8C7A7A;
                case NO_POWER -> 0xFFE0503C;
                case NO_CPU -> 0xFFF0B040;
                case READY -> 0xFF6DD356;
            });
            g.pose().popPose();
        }
    }

    private Component title() {
        return Component.translatable("gui.stadtimglas.tier." + city.tier());
    }

    private int stat(GuiGraphics g, int x, Item icon, String text, int color) {
        small(g, new ItemStack(icon), x + 1, 37, 10);
        g.drawString(font, text, x + 13, 38, color, false);
        int next = x + 18 + font.width(text);
        statEnds[statCount++] = next - 3;
        return next;
    }

    private static void small(GuiGraphics g, ItemStack stack, float x, float y, float size) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(size / 16, size / 16, 1);
        g.renderItem(stack, 0, 0);
        g.pose().popPose();
    }

    private void hint(GuiGraphics g) {
        String key;
        int color = WARN;
        if (city.population() < 1) {
            key = "settlers";
        } else if (city.isHungry()) {
            key = "hungry";
        } else if (city.stats().soot > 0.4) {
            key = "soot";
        } else if ((int) city.population() >= city.stats().housing() && city.workers() < city.workplaces()) {
            key = "homes";
        } else if (city.variety() < 3) {
            key = "variety";
        } else if (city.stats().green < 0.6) {
            key = "park";
        } else if (city.orders().isEmpty()) {
            key = "no_orders";
        } else {
            key = "fine";
            color = GOOD;
        }
        if (tab != Tab.STOCK) {
            g.drawString(font, Component.translatable("gui.stadtimglas.hint." + key), LEFT, 149, color, false);
        }
    }

    // ---------------------------------------------------------------- Reiter Stadt

    private double mapScale() {
        return CONTENT / 2.0 / CityGrid.radius(city.tier());
    }

    private int mapX(double world) {
        return LEFT + CONTENT / 2 + (int) Math.round(world * mapScale());
    }

    private int mapY(double world) {
        return TOP + CONTENT / 2 + (int) Math.round(world * mapScale());
    }

    /** Der Bauplatz unter der Maus oder -1. */
    private int lotAt(double mx, double my) {
        double x = (mx - LEFT - CONTENT / 2.0) / mapScale();
        double z = (my - TOP - CONTENT / 2.0) / mapScale();
        double half = CityGrid.cell(city.tier()) / 2;
        for (int lot : CityGrid.lots(city.tier())) {
            if (Math.abs(CityGrid.center(city.tier(), CityGrid.column(lot)) - x) <= half
                    && Math.abs(CityGrid.center(city.tier(), CityGrid.row(lot)) - z) <= half) {
                return lot;
            }
        }
        return -1;
    }

    private void renderCity(GuiGraphics g, int mx, int my, float partialTick) {
        int tier = city.tier();
        for (int row = 0; row < CONTENT; row++) {
            double y = row + 0.5 - CONTENT / 2.0;
            int half = (int) Math.sqrt(Math.max(0, CONTENT * CONTENT / 4.0 - y * y));
            int c = LEFT + CONTENT / 2;
            g.fill(c - half, TOP + row, c + half, TOP + row + 1, row < CONTENT / 2 ? 0xFFF2C868 : 0xFFB07F2E);
            int inner = (int) Math.sqrt(Math.max(0, Math.pow(CONTENT / 2.0 - 2, 2) - y * y));
            g.fill(c - inner, TOP + row, c + inner, TOP + row + 1, 0xFF6A4A2C);
            int lawn = (int) Math.sqrt(Math.max(0, Math.pow(CONTENT / 2.0 - 3, 2) - y * y));
            g.fill(c - lawn, TOP + row, c + lawn, TOP + row + 1, row % 4 < 2 ? 0xFF4C7F35 : 0xFF487A32);
        }
        streets(g, tier);
        int hovered = lotAt(mx, my);
        for (int lot : CityGrid.lots(tier)) {
            lot(g, lot, city.building(lot), city.progress(lot, partialTick), lot == hovered);
        }
        lot(g, CityGrid.CENTER, null, 1, false);

        CityStats stats = city.stats();
        for (int i = 0; i <= DEMOLISH; i++) {
            int y = TOP + i * ROW;
            boolean hover = inside(mx, my, LIST_X, y, RIGHT - LIST_X, ROW);
            if (i == selected) {
                raised(g, LIST_X, y, RIGHT, y + ROW, BORDER, 0xFF8A5638, 0xFF5F3A2A);
            } else if (hover) {
                g.fill(LIST_X, y, RIGHT, y + ROW, HOVER);
            }
            if (i == DEMOLISH) {
                small(g, new ItemStack(Items.TNT), LIST_X + 3, y + 1, 10);
                g.drawString(font, Component.translatable("gui.stadtimglas.demolish"), LIST_X + 17, y + 2, i == selected ? GOLD : TEXT, false);
                continue;
            }
            BuildingType type = BuildingType.values()[i];
            g.fill(LIST_X + 2, y + 1, LIST_X + 14, y + ROW - 1, COLORS[i]);
            g.fill(LIST_X + 2, y + 1, LIST_X + 14, y + 2, 0x40FFFFFF);
            small(g, new ItemStack(ICONS[i]), LIST_X + 3, y + 1, 10);
            boolean affordable = city.affordable(Cost.building(type, tier), minecraft.player.getInventory());
            g.drawString(font, name(type), LIST_X + 17, y + 2, !affordable ? 0xFFA08C88 : i == selected ? GOLD : TEXT, false);
            right(g, Component.literal(Integer.toString(stats.count(type))), RIGHT - 4, y + 2, MUTED);
        }
    }

    private void streets(GuiGraphics g, int tier) {
        double r = CityGrid.radius(tier) - 0.15;
        int width = Math.max(2, (int) Math.round(CityGrid.ROAD * mapScale()));
        for (int line = 0; line <= CityGrid.HALF; line += 2) {
            double at = CityGrid.center(tier, line) + (CityGrid.cell(tier) + CityGrid.ROAD) / 2;
            if (at > r - 0.1) {
                break;
            }
            double half = Math.sqrt(r * r - at * at);
            for (int side = -1; side <= 1; side += 2) {
                int x = mapX(side * at) - width / 2;
                int y = mapY(side * at) - width / 2;
                g.fill(x, mapY(-half), x + width, mapY(half), 0xFF7C7A78);
                g.fill(mapX(-half), y, mapX(half), y + width, 0xFF7C7A78);
            }
        }
    }

    private void lot(GuiGraphics g, int lot, BuildingType type, float progress, boolean hover) {
        double half = CityGrid.cell(city.tier()) / 2 - 0.02;
        double x = CityGrid.center(city.tier(), CityGrid.column(lot));
        double z = CityGrid.center(city.tier(), CityGrid.row(lot));
        // Alle Plätze gleich groß, sonst wackelt das Raster durch das Runden.
        int size = Math.max(3, (int) (half * 2 * mapScale()));
        int x0 = mapX(x) - size / 2;
        int y0 = mapY(z) - size / 2;
        int x1 = x0 + size;
        int y1 = y0 + size;
        int color = lot == CityGrid.CENTER ? 0xFFFFD34D : type == null ? 0xFF6FAE45 : COLORS[type.ordinal()];
        g.fill(x0, y0, x1, y1, color);
        if (size >= 5) {
            // Helle Kante oben links, dunkle unten rechts
            g.fill(x0, y0, x1, y0 + 1, 0x40FFFFFF);
            g.fill(x0, y0, x0 + 1, y1, 0x28FFFFFF);
            g.fill(x0, y1 - 1, x1, y1, 0x48000000);
            g.fill(x1 - 1, y0, x1, y1, 0x30000000);
        }
        if (lot == CityGrid.CENTER) {
            float icon = Math.min(16, size - 1);
            small(g, new ItemStack(Items.CLOCK), x0 + (size - icon) / 2, y0 + (size - icon) / 2, icon);
        }
        if (type != null && size >= 7) {
            float icon = Math.min(16, size - 1);
            small(g, new ItemStack(ICONS[type.ordinal()]), x0 + (size - icon) / 2, y0 + (size - icon) / 2, icon);
        }
        g.pose().pushPose();
        g.pose().translate(0, 0, 160);
        if (progress < 1) {
            g.fill(x0, y0, x1, y1 - (int) ((y1 - y0) * progress), 0xA0201018);
        }
        if (hover) {
            g.renderOutline(x0 - 1, y0 - 1, x1 - x0 + 2, y1 - y0 + 2, 0xFFFFFFFF);
        }
        g.pose().popPose();
    }

    private static Component name(BuildingType type) {
        return Component.translatable("gui.stadtimglas.building." + type.id());
    }

    private boolean canUpgrade() {
        return (int) city.population() >= CityMath.populationFor(city.tier() + 1)
                && city.affordable(Cost.upgrade(city.tier() + 1), minecraft.player.getInventory());
    }

    private void costLines(List<Component> lines, List<Cost> costs) {
        for (Cost cost : costs) {
            int have = city.available(cost, minecraft.player.getInventory());
            lines.add(Component.literal(number(Math.min(have, cost.count())) + "/" + number(cost.count()) + " ").append(new ItemStack(cost.example()).getHoverName())
                    .withStyle(have >= cost.count() ? ChatFormatting.GREEN : ChatFormatting.RED));
        }
    }

    // ---------------------------------------------------------------- Reiter Aufträge

    private static int orderX(int i) {
        return LEFT + i % 2 * (ORDER_WIDTH + 2);
    }

    private static int orderY(int i) {
        return TOP + i / 2 * ORDER_HEIGHT;
    }

    private void renderOrders(GuiGraphics g, int mx, int my) {
        int slots = CityMath.orderSlots(city.tier());
        for (int i = 0; i < slots; i++) {
            int x = orderX(i);
            int y = orderY(i);
            panel(g, x, y, x + ORDER_WIDTH, y + ORDER_HEIGHT - 2);
            slot(g, x + 3, y + 3);
            if (i >= city.orders().size()) {
                if (i == city.orders().size()) {
                    g.drawString(font, "+", x + 9, y + 7, GOLD, false);
                    g.drawString(font, Component.translatable("gui.stadtimglas.new_order"), x + 23, y + 7, MUTED, false);
                    if (inside(mx, my, x, y, ORDER_WIDTH, ORDER_HEIGHT - 2)) {
                        g.fill(x, y, x + ORDER_WIDTH, y + ORDER_HEIGHT - 2, HOVER);
                    }
                }
                continue;
            }
            Order order = city.orders().get(i);
            g.renderItem(order.target, x + 3, y + 3);
            int nameWidth = ORDER_WIDTH - 58;
            clipped(g, order.target.getHoverName(), x + 22, y + 2, nameWidth, TEXT);
            boolean busy = order.state == Order.State.WORKING || order.state == Order.State.WAITING;
            Component state = order.state == Order.State.MISSING && !order.missing.isEmpty()
                    ? Component.translatable("gui.stadtimglas.order.missing_item", order.missing.getHoverName())
                    : order.state == Order.State.WORKING && order.effort > 0
                    ? Component.translatable("gui.stadtimglas.order.project", (int) (order.progress * 100 / order.effort))
                    : Component.translatable("gui.stadtimglas.order." + order.state.name().toLowerCase(Locale.ROOT));
            clipped(g, state, x + 22, y + 11, nameWidth + 6, order.state == Order.State.DONE ? GOOD : busy ? GOLD : WARN);
            boolean project = order.state == Order.State.WORKING && order.effort > 0;
            double share = project ? order.progress / (double) order.effort : city.have(order) / (double) Math.max(1, order.amount);
            bar(g, x + 2, y + ORDER_HEIGHT - 4, ORDER_WIDTH - 4, share, project ? BORDER : share >= 1 ? 0xFF6DB356 : 0xFFCF8A45);
            right(g, Component.literal(amount(order.amount)), x + ORDER_WIDTH - 4, y + 2, TEXT);
            for (int side = 0; side < 2; side++) {
                int bx = x + ORDER_WIDTH - 26 + side * 13;
                button(g, bx, y + 10, 12, 10, Component.literal(side == 0 ? "-" : "+"), true, inside(mx, my, bx, y + 10, 12, 10));
            }
        }
    }

    private void clipped(GuiGraphics g, Component text, int x, int y, int width, int color) {
        FormattedCharSequence line = font.width(text) <= width ? text.getVisualOrderText()
                : Language.getInstance().getVisualOrder(FormattedText.composite(
                        font.substrByWidth(text, width - 5), FormattedText.of("…")));
        g.drawString(font, line, x, y, color, false);
    }

    private void renderPicker(GuiGraphics g, int mx, int my) {
        button(g, RIGHT - 54, TOP + 1, 54, 16, Component.translatable("gui.stadtimglas.back"), true, inside(mx, my, RIGHT - 54, TOP + 1, 54, 16));
        for (int i = 0; i < PICK_COLUMNS * PICK_ROWS; i++) {
            int x = LEFT + 4 + i % PICK_COLUMNS * 18;
            int y = TOP + 22 + i / PICK_COLUMNS * 18;
            slot(g, x, y);
            int index = scroll * PICK_COLUMNS + i;
            if (index < choices.size()) {
                Choice choice = choices.get(index);
                if (choice.cityOnly() != null) {
                    g.fill(x, y, x + 16, y + 16, choice.cityOnly().tier() > city.tier() ? LOCKED : SPECIAL);
                } else if (choice.possible()) {
                    g.fill(x, y, x + 16, y + 16, POSSIBLE);
                }
                g.renderItem(choice.stack(), x, y);
                if (inside(mx, my, x, y, 16, 16)) {
                    g.fill(x, y, x + 16, y + 16, HOVER);
                }
            }
        }
        int rows = Math.max(1, Mth.positiveCeilDiv(choices.size(), PICK_COLUMNS));
        int height = Math.max(6, 72 * PICK_ROWS / Math.max(PICK_ROWS, rows));
        int y = TOP + 21 + (72 - height) * scroll / Math.max(1, rows - PICK_ROWS);
        g.fill(RIGHT - 2, TOP + 21, RIGHT, TOP + 93, PANEL);
        g.fill(RIGHT - 2, y, RIGHT, y + height, BORDER);
    }

    private int choiceAt(double mx, double my) {
        int column = Mth.floor((mx - LEFT - 3) / 18);
        int row = Mth.floor((my - TOP - 21) / 18);
        int index = (scroll + row) * PICK_COLUMNS + column;
        return column >= 0 && column < PICK_COLUMNS && row >= 0 && row < PICK_ROWS && index < choices.size() ? index : -1;
    }

    // ---------------------------------------------------------------- Reiter Lager

    private void renderStock(GuiGraphics g, int mx, int my) {
        Stock stock = city.stock();
        for (int i = 0; i < Stock.SLOTS; i++) {
            int x = LEFT + 2 + i % 9 * 18;
            int y = TOP + 2 + i / 9 * 18;
            slot(g, x, y);
            if (stock.count(i) > 0) {
                g.renderItem(stock.kind(i), x, y);
                count(g, number(stock.count(i)), x + 17, y + 17);
                double full = stock.count(i) / (double) stock.limit();
                if (full >= 0.9) {
                    g.pose().pushPose();
                    g.pose().translate(0, 0, 200);
                    g.fill(x, y, x + 16, y + 1, full >= 1 ? 0xFFD8574A : 0xFFE0AC48);
                    g.pose().popPose();
                }
            }
            if (inside(mx, my, x - 1, y - 1, 18, 18)) {
                g.fill(x, y, x + 16, y + 16, HOVER);
            }
        }
        g.drawString(font, Component.translatable("gui.stadtimglas.pantry"), LEFT, 115, GOLD, false);
        g.drawString(font, Component.translatable("gui.stadtimglas.variety", city.variety()), LEFT + 96, 128, city.variety() >= 3 ? GOOD : WARN, false);
        g.drawString(font, Component.translatable(city.isHungry() ? "gui.stadtimglas.food.hungry" : "gui.stadtimglas.food.ok"), LEFT + 96, 138,
                city.isHungry() ? WARN : MUTED, false);

        panel(g, WISH_X, TOP, RIGHT, TOP + 74);
        Component heading = Component.translatable("gui.stadtimglas.wish");
        g.drawString(font, heading, WISH_X + (RIGHT - WISH_X - font.width(heading)) / 2, TOP + 4, GOLD, false);
        ItemStack wish = city.wish();
        if (wish.isEmpty()) {
            int y = TOP + 20;
            for (FormattedCharSequence line : font.split(Component.translatable(city.joyful() ? "gui.stadtimglas.wish.happy" : "gui.stadtimglas.wish.none"), RIGHT - WISH_X - 8)) {
                g.drawString(font, line, WISH_X + 4, y, MUTED, false);
                y += 10;
            }
            return;
        }
        int x = WISH_X + 27;
        slot(g, x, TOP + 16);
        g.renderItem(wish, x, TOP + 16);
        Cost cost = city.wishCost();
        int have = Math.min(wish.getCount(), city.available(cost, minecraft.player.getInventory()));
        Component progress = Component.literal(have + "/" + wish.getCount());
        g.drawString(font, progress, WISH_X + (RIGHT - WISH_X - font.width(progress)) / 2, TOP + 35, have >= wish.getCount() ? GOOD : TEXT, false);
        button(g, WISH_X + 4, TOP + 46, RIGHT - WISH_X - 8, 12, Component.translatable("gui.stadtimglas.wish.give"), have >= wish.getCount(),
                inside(mx, my, WISH_X + 4, TOP + 46, RIGHT - WISH_X - 8, 12));
        button(g, WISH_X + 4, TOP + 60, RIGHT - WISH_X - 8, 12, Component.translatable("gui.stadtimglas.wish.skip"), false, false);
    }

    /** Lange Zahlen werden kleiner geschrieben, damit sie in ihr Fach passen. */
    private void count(GuiGraphics g, String text, int right, int bottom) {
        float scale = text.length() > 2 ? 0.7f : 1;
        g.pose().pushPose();
        g.pose().translate(right - font.width(text) * scale, bottom - 8 * scale, 200);
        g.pose().scale(scale, scale, 1);
        g.drawString(font, text, 0, 0, 0xFFFFFFFF, true);
        g.pose().popPose();
    }

    private int stockAt(double mx, double my) {
        int column = Mth.floor((mx - LEFT - 1) / 18);
        int row = Mth.floor((my - TOP - 1) / 18);
        return column >= 0 && column < 9 && row >= 0 && row < 3 ? row * 9 + column : -1;
    }

    // ---------------------------------------------------------------- Bedienung

    private static boolean inside(double mx, double my, int x, int y, int width, int height) {
        return mx >= x && my >= y && mx < x + width && my < y + height;
    }

    private void send(int button) {
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, button);
    }

    private boolean click() {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
        return true;
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        double mx = x - leftPos;
        double my = y - topPos;
        for (Tab t : Tab.values()) {
            if (inside(mx, my, LEFT + t.ordinal() * 80, 20, 78, 14)) {
                choose(t);
                return click();
            }
        }
        if (city.tier() < CityGrid.MAX_TIER && inside(mx, my, RIGHT - 84, 4, 84, 13)) {
            send(CityMenu.UPGRADE);
            return click();
        }
        boolean handled = switch (tab) {
            case CITY -> clickCity(mx, my, button);
            case ORDERS -> picking >= 0 ? clickPicker(mx, my) : clickOrders(mx, my, button);
            case STOCK -> clickStock(mx, my, button);
        };
        return handled || super.mouseClicked(x, y, button);
    }

    private boolean clickCity(double mx, double my, int button) {
        if (inside(mx, my, LIST_X, TOP, RIGHT - LIST_X, ROW * (DEMOLISH + 1))) {
            selected = (int) (my - TOP) / ROW;
            return click();
        }
        lastPainted = -1;
        return paint(mx, my, button);
    }

    private boolean paint(double mx, double my, int button) {
        int lot = lotAt(mx, my);
        if (lot < 0 || lot == lastPainted) {
            return lot >= 0;
        }
        lastPainted = lot;
        boolean tearDown = button == 1 || selected == DEMOLISH;
        BuildingType there = city.building(lot);
        if (tearDown ? there != null : there == null) {
            if (tearDown || city.affordable(Cost.building(BuildingType.values()[selected], city.tier()), minecraft.player.getInventory())) {
                send(CityMenu.buildButton(lot, tearDown ? 0 : selected + 1));
                click();
            }
        }
        return true;
    }

    private boolean clickOrders(double mx, double my, int button) {
        for (int i = 0; i < CityMath.orderSlots(city.tier()); i++) {
            int x = orderX(i);
            int y = orderY(i);
            if (!inside(mx, my, x, y, ORDER_WIDTH, ORDER_HEIGHT - 2) || i > city.orders().size()) {
                continue;
            }
            boolean exists = i < city.orders().size();
            if (exists && inside(mx, my, x + ORDER_WIDTH - 26, y + 10, 25, 10)) {
                send((mx < x + ORDER_WIDTH - 13 ? CityMenu.ORDER_LESS : CityMenu.ORDER_MORE) + i);
            } else if (exists && button == 1) {
                order(i, ItemStack.EMPTY);
            } else if (!menu.getCarried().isEmpty()) {
                order(i, menu.getCarried());
            } else if (!exists || inside(mx, my, x + 2, y + 2, 18, 18)) {
                pick(i);
            } else {
                send(CityMenu.ORDER_RECIPE + i);
            }
            return click();
        }
        return false;
    }

    private void order(int slot, ItemStack target) {
        PacketDistributor.sendToServer(new OrderPayload(menu.containerId, slot, target.copyWithCount(1), Optional.empty()));
    }

    private boolean clickPicker(double mx, double my) {
        if (inside(mx, my, RIGHT - 54, TOP + 1, 54, 16)) {
            pick(-1);
            return click();
        }
        int choice = choiceAt(mx, my);
        if (choice >= 0) {
            order(picking, choices.get(choice).stack());
            pick(-1);
            return click();
        }
        return false;
    }

    private boolean clickStock(double mx, double my, int button) {
        int slot = stockAt(mx, my);
        if (slot >= 0 && button <= 1) {
            send((hasShiftDown() ? CityMenu.STOCK_MOVE : button == 1 ? CityMenu.STOCK_HALF : CityMenu.STOCK) + slot);
            return true;
        }
        if (!city.wish().isEmpty()) {
            if (inside(mx, my, WISH_X + 4, TOP + 46, RIGHT - WISH_X - 8, 12)) {
                send(CityMenu.WISH);
                return click();
            }
            if (inside(mx, my, WISH_X + 4, TOP + 60, RIGHT - WISH_X - 8, 12)) {
                send(CityMenu.SKIP_WISH);
                return click();
            }
        }
        return false;
    }

    @Override
    public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        if (tab == Tab.CITY && lastPainted >= 0) {
            paint(x - leftPos, y - topPos, button);
            return true;
        }
        return super.mouseDragged(x, y, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        lastPainted = -1;
        return super.mouseReleased(x, y, button);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double sx, double sy) {
        if (tab == Tab.ORDERS && picking >= 0) {
            int rows = Mth.positiveCeilDiv(choices.size(), PICK_COLUMNS);
            scroll = Mth.clamp(scroll - (int) Math.signum(sy), 0, Math.max(0, rows - PICK_ROWS));
            return true;
        }
        if (tab == Tab.ORDERS) {
            for (int i = 0; i < city.orders().size(); i++) {
                if (inside(x - leftPos, y - topPos, orderX(i), orderY(i), ORDER_WIDTH, ORDER_HEIGHT - 2)) {
                    send((sy > 0 ? CityMenu.ORDER_MORE : CityMenu.ORDER_LESS) + i);
                    return true;
                }
            }
        }
        return super.mouseScrolled(x, y, sx, sy);
    }

    /** Beim Tippen darf E nicht das Menü schließen. */
    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (picking >= 0) {
            if (key == GLFW.GLFW_KEY_ESCAPE) {
                pick(-1);
                return true;
            }
            if (search.isFocused()) {
                return search.keyPressed(key, scan, modifiers) || minecraft.options.keyInventory.matches(key, scan)
                        || InputConstants.getKey(key, scan).getNumericKeyValue().isPresent() || super.keyPressed(key, scan, modifiers);
            }
        }
        return super.keyPressed(key, scan, modifiers);
    }

    // ---------------------------------------------------------------- Texte

    private void right(GuiGraphics g, Component text, int x, int y, int color) {
        g.drawString(font, text, x - font.width(text), y, color, false);
    }

    private static String number(long value) {
        if (value >= 1_000_000) {
            return String.format(Locale.GERMANY, "%.1fM", value / 1e6);
        }
        if (value >= 10_000) {
            return value / 1000 + "k";
        }
        return value >= 1000 ? String.format(Locale.GERMANY, "%.1fk", Math.floor(value / 100.0) / 10) : Long.toString(value);
    }

    private static String amount(int amount) {
        return amount == Integer.MAX_VALUE ? "∞" : number(amount);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        // Überschrift und Texte zeichnet renderBg, das Inventar braucht keine.
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        renderTooltip(g, mouseX, mouseY);
        if (!menu.getCarried().isEmpty()) {
            return;
        }
        List<Component> lines = new ArrayList<>();
        ItemStack stack = tooltip(lines, mouseX - leftPos, mouseY - topPos);
        if (stack != null) {
            List<Component> itemLines = new ArrayList<>(getTooltipFromItem(minecraft, stack));
            itemLines.addAll(lines);
            g.renderComponentTooltip(font, itemLines, mouseX, mouseY);
        } else if (!lines.isEmpty()) {
            List<FormattedCharSequence> split = new ArrayList<>();
            lines.forEach(line -> split.addAll(font.split(line, 200)));
            g.renderTooltip(font, split, mouseX, mouseY);
        }
    }

    private static Component gray(String key, Object... args) {
        return Component.translatable("gui.stadtimglas." + key, args).withStyle(ChatFormatting.GRAY);
    }

    /** Füllt die Zeilen. Gibt einen Gegenstand zurück, wenn dessen eigener Hinweis darüber stehen soll. */
    private ItemStack tooltip(List<Component> lines, int mx, int my) {
        CityStats stats = city.stats();
        if (city.tier() < CityGrid.MAX_TIER && inside(mx, my, RIGHT - 84, 4, 84, 13)) {
            int needed = CityMath.populationFor(city.tier() + 1);
            lines.add(Component.translatable("gui.stadtimglas.upgrade.to", Component.translatable("gui.stadtimglas.tier." + (city.tier() + 1))).withStyle(ChatFormatting.GOLD));
            lines.add(Component.translatable("gui.stadtimglas.upgrade.people", (int) city.population(), needed)
                    .withStyle(city.population() >= needed ? ChatFormatting.GREEN : ChatFormatting.RED));
            costLines(lines, Cost.upgrade(city.tier() + 1));
            int width = CityGrid.reach(city.tier() + 1) * 2 + 1;
            lines.add(gray("upgrade.space", width, width));
            return null;
        }
        if (!NETWORK.isEmpty() && inside(mx, my, NETWORK_X - 1, 4, 15, 15)) {
            lines.add(Component.translatable("gui.stadtimglas.network").withStyle(ChatFormatting.GOLD));
            lines.add(gray("network." + city.networkStatus().name().toLowerCase(Locale.ROOT)));
            return null;
        }
        if (inside(mx, my, LEFT, 35, RIGHT - LEFT, 14)) {
            int which = 0;
            while (which < 4 && mx >= statEnds[which]) {
                which++;
            }
            lines.add(Component.translatable("gui.stadtimglas.stat." + which).withStyle(ChatFormatting.GOLD));
            if (which == 1) {
                lines.add(gray("mood.food", city.variety(), CityMath.VARIETY_MAX));
                lines.add(gray("mood.green", Math.round(stats.green * 100)));
                lines.add(gray("mood.soot", Math.round(stats.soot * 100)));
                lines.add(gray(city.joyful() ? "mood.joy" : "mood.no_joy"));
            } else if (which == 3) {
                lines.add(gray("stat.3.hint", number(city.energy()), number(city.energyCapacity())));
                lines.add(gray("stat.3.use", number(Math.round(Math.min(city.population(), stats.powered()) * CityMath.energyPerCitizen(city.tier())))));
            } else {
                lines.add(gray("stat." + which + ".hint"));
                if (which == 4 && city.jobCount() > 0) {
                    lines.add(gray("stat.4.jobs", city.jobCount()));
                }
            }
            return null;
        }
        return switch (tab) {
            case CITY -> cityTooltip(lines, mx, my);
            case ORDERS -> picking >= 0 ? choiceTooltip(lines, mx, my) : orderTooltip(lines, mx, my);
            case STOCK -> stockTooltip(lines, mx, my);
        };
    }

    private ItemStack cityTooltip(List<Component> lines, int mx, int my) {
        int row = inside(mx, my, LIST_X, TOP, RIGHT - LIST_X, ROW * (DEMOLISH + 1)) ? (my - TOP) / ROW : -1;
        if (row == DEMOLISH) {
            lines.add(gray("demolish.hint"));
        } else if (row >= 0) {
            BuildingType type = BuildingType.values()[row];
            lines.add(name(type).copy().withStyle(ChatFormatting.GOLD));
            int per = CityMath.perBuilding(city.tier());
            int value = switch (type) {
                case FARM -> per * 3;
                case POWER -> per * 8;
                default -> per;
            };
            lines.add(gray("building." + type.id() + ".hint", value));
            costLines(lines, Cost.building(type, city.tier()));
        }
        int lot = lotAt(mx, my);
        if (lot >= 0) {
            BuildingType type = city.building(lot);
            if (type != null) {
                lines.add(name(type).copy().withStyle(ChatFormatting.GOLD));
                lines.add(gray("lot.used"));
            } else {
                lines.add(selected == DEMOLISH ? gray("lot.empty") : gray("lot.build", name(BuildingType.values()[selected])));
            }
        }
        return null;
    }

    private ItemStack choiceTooltip(List<Component> lines, int mx, int my) {
        int index = choiceAt(mx, my);
        if (index < 0) {
            return null;
        }
        if (choices.get(index).cityOnly() != null) {
            cityRecipeLines(lines, choices.get(index).cityOnly());
        }
        return choices.get(index).stack();
    }

    /** Stufe und Material eines Rezepts, das nur die Stadt kann. */
    private void cityRecipeLines(List<Component> lines, RecipeIndex.Source source) {
        lines.add(Component.translatable("gui.stadtimglas.recipe.tier", Component.translatable("gui.stadtimglas.tier." + source.tier()))
                .withStyle(city.tier() >= source.tier() ? ChatFormatting.GREEN : ChatFormatting.RED));
        if (source.holder().value() instanceof CityRecipe recipe) {
            for (SizedIngredient sized : recipe.ingredients()) {
                ItemStack[] options = sized.ingredient().getItems();
                if (options.length > 0) {
                    int have = (int) Math.min(Integer.MAX_VALUE, city.stock().count(sized.ingredient()) + Arrays.stream(options).map(ItemStack::getItem).distinct()
                            .mapToLong(item -> city.networkGoods().getOrDefault(item, 0L)).sum());
                    lines.add(Component.literal(number(Math.min(have, sized.count())) + "/" + sized.count() + " ").append(options[0].getHoverName())
                            .withStyle(have >= sized.count() ? ChatFormatting.GREEN : ChatFormatting.RED));
                }
            }
        }
    }

    private ItemStack orderTooltip(List<Component> lines, int mx, int my) {
        for (int i = 0; i <= city.orders().size() && i < CityMath.orderSlots(city.tier()); i++) {
            if (!inside(mx, my, orderX(i), orderY(i), ORDER_WIDTH, ORDER_HEIGHT - 2)) {
                continue;
            }
            if (i == city.orders().size()) {
                lines.add(gray("new_order.hint"));
                return null;
            }
            Order order = city.orders().get(i);
            lines.add(Component.translatable("gui.stadtimglas.order.have", number(city.have(order)), amount(order.amount)).withStyle(ChatFormatting.GOLD));
            lines.add(Component.translatable("gui.stadtimglas.order." + order.state.name().toLowerCase(Locale.ROOT) + ".hint", order.state == Order.State.LOCKED
                    ? Component.translatable("gui.stadtimglas.tier." + Math.max(1, Planner.tierFor(city.getLevel(), order.target.getItem(), order.recipe)))
                    : order.missing.getHoverName()).withStyle(ChatFormatting.GRAY));
            List<RecipeIndex.Source> sources = RecipeIndex.get(city.getLevel()).of(order.target.getItem());
            int recipe = -1;
            for (int s = 0; s < sources.size(); s++) {
                recipe = sources.get(s).holder().id().equals(order.recipe) ? s : recipe;
            }
            lines.add(recipe < 0 ? gray("order.recipe.auto", sources.size()) : gray("order.recipe", recipe + 1, sources.size()));
            RecipeIndex.Source shown = recipe >= 0 ? sources.get(recipe) : sources.isEmpty() ? null : sources.getFirst();
            if (shown != null && shown.cityOnly()) {
                cityRecipeLines(lines, shown);
            } else if (recipe >= 0) {
                sources.get(recipe).grid().stream().filter(in -> !in.isEmpty() && in.getItems().length > 0)
                        .map(in -> in.getItems()[0].getHoverName().getString()).distinct()
                        .forEach(text -> lines.add(Component.literal(" · " + text).withStyle(ChatFormatting.DARK_GRAY)));
            }
            lines.add(gray("order.help"));
            return order.target;
        }
        return null;
    }

    private ItemStack stockTooltip(List<Component> lines, int mx, int my) {
        int slot = stockAt(mx, my);
        if (slot >= 0) {
            if (city.stock().count(slot) == 0) {
                lines.add(gray("stock.empty", number(city.stock().limit())));
                return null;
            }
            lines.add(Component.translatable("gui.stadtimglas.stock.count", String.format(Locale.GERMANY, "%,d", city.stock().count(slot)),
                    String.format(Locale.GERMANY, "%,d", city.stock().limit())).withStyle(ChatFormatting.GOLD));
            return city.stock().kind(slot);
        }
        if (inside(mx, my, WISH_X, TOP, RIGHT - WISH_X, 74)) {
            if (inside(mx, my, WISH_X + 26, TOP + 15, 18, 18) && !city.wish().isEmpty()) {
                return city.wish();
            }
            lines.add(gray("wish.hint"));
        } else if (inside(mx, my, LEFT, 113, 160, 12) || inside(mx, my, LEFT + 94, 124, 76, 24)) {
            lines.add(gray("pantry.hint"));
        }
        return null;
    }
}
