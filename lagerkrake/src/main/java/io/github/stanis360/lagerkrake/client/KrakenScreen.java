package io.github.stanis360.lagerkrake.client;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.stanis360.lagerkrake.Lagerkrake;
import io.github.stanis360.lagerkrake.block.KrakenBlockEntity;
import io.github.stanis360.lagerkrake.craft.Known;
import io.github.stanis360.lagerkrake.logic.KrakenMath;
import io.github.stanis360.lagerkrake.menu.KrakenMenu;
import io.github.stanis360.lagerkrake.net.KrakenAction;
import io.github.stanis360.lagerkrake.net.KrakenAction.Op;
import io.github.stanis360.lagerkrake.store.ItemKey;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

public final class KrakenScreen extends AbstractContainerScreen<KrakenMenu> {
    private static final ResourceLocation BACKGROUND = Lagerkrake.id("textures/gui/kraken.png");
    private static final int LIGHT = 0xFFF3E6CF;
    private static final int SOFT = 0xFFA9C3C4;
    private static final int GOOD = 0xFF9BE08A;
    private static final int BAD = 0xFFFFA184;
    private static final int RIGHT = KrakenMenu.RIGHT_X;
    private static final int RIGHT_WIDTH = 108;
    private static final int RECIPES_Y = 105;
    private static final int RECIPE_COLUMNS = 6;
    private static final int RECIPE_ROWS = 2;
    private static final int DETAILS_Y = 146;
    private static final int BAR_X = 173;
    private static final int BAR_WIDTH = 7;
    private static final int ANSWER_TIME = 120;

    /** Gelten über das Fenster hinaus, bis das Spiel endet. */
    private static boolean byName;

    private record Entry(ItemStack stack, long count, @Nullable Known recipe) {}

    private record Hit(int x, int y, int width, int height, Runnable action, @Nullable Component tip) {
        boolean at(double mouseX, double mouseY) {
            return mouseX >= x && mouseY >= y && mouseX < x + width && mouseY < y + height;
        }
    }

    private EditBox search;
    private String searched = "";
    private List<Entry> shown = List.of();
    private final List<Hit> hits = new ArrayList<>();
    private int changes = -1;
    private int scroll;
    private int recipeScroll;
    private int selected;
    private boolean dragging;
    private int answers;
    private int answerTime;

    public KrakenScreen(KrakenMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = KrakenMenu.WIDTH;
        imageHeight = KrakenMenu.HEIGHT;
        answers = menu.answers;
    }

    @Override
    protected void init() {
        super.init();
        search = new EditBox(font, leftPos + 72, topPos + 7, 72, 10, Component.translatable("gui.lagerkrake.search"));
        search.setBordered(false);
        search.setTextColor(LIGHT & 0xFFFFFF);
        search.setMaxLength(60);
        search.setHint(Component.translatable("gui.lagerkrake.search").withStyle(ChatFormatting.DARK_GRAY));
        search.setValue(searched);
        search.setResponder(text -> {
            searched = text;
            scroll = 0;
            changes = -1;
        });
        addRenderableWidget(search);
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (answers != menu.answers) {
            answers = menu.answers;
            answerTime = ANSWER_TIME;
        } else if (answerTime > 0) {
            answerTime--;
        }
    }

    // ---------------------------------------------------------------- Liste

    private void sort() {
        if (changes == menu.changes || hasShiftDown() && changes >= 0) {
            // Mit gedrückter Umschalttaste bleibt die Reihenfolge stehen, sonst klickt man daneben.
            if (changes != menu.changes) {
                shown = shown.stream().map(e -> new Entry(e.stack, menu.stock.getOrDefault(ItemKey.of(e.stack), 0L), e.recipe)).toList();
            }
            return;
        }
        changes = menu.changes;
        List<Entry> all = new ArrayList<>();
        Set<ItemKey> made = new HashSet<>();
        for (Known recipe : menu.recipes) {
            ItemKey key = ItemKey.of(recipe.result);
            if (made.add(key)) {
                all.add(new Entry(key.stack, menu.stock.getOrDefault(key, 0L), recipe));
            }
        }
        menu.stock.forEach((key, count) -> {
            if (!made.contains(key)) {
                all.add(new Entry(key.stack, count, null));
            }
        });
        String text = searched.strip().toLowerCase(Locale.ROOT);
        if (!text.isEmpty()) {
            all.removeIf(entry -> !matches(entry.stack, text));
        }
        Comparator<Entry> name = Comparator.comparing(entry -> entry.stack.getHoverName().getString(), String.CASE_INSENSITIVE_ORDER);
        all.sort(byName ? name : Comparator.comparingLong(Entry::count).reversed().thenComparing(name));
        shown = all;
        scroll = Mth.clamp(scroll, 0, maxScroll());
        if (recipe() == null) {
            selected = 0;
        }
    }

    private static boolean matches(ItemStack stack, String text) {
        for (String word : text.split("\\s+")) {
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
            boolean hit = word.startsWith("@") ? id.getNamespace().contains(word.substring(1))
                    : stack.getHoverName().getString().toLowerCase(Locale.ROOT).contains(word) || id.getPath().contains(word);
            if (!hit) {
                return false;
            }
        }
        return true;
    }

    private int maxScroll() {
        return Math.max(0, Mth.positiveCeilDiv(shown.size(), KrakenMenu.COLUMNS) - KrakenMenu.ROWS);
    }

    private int maxRecipeScroll() {
        return Math.max(0, Mth.positiveCeilDiv(menu.recipes.size(), RECIPE_COLUMNS) - RECIPE_ROWS);
    }

    @Nullable
    private Known recipe() {
        return menu.recipes.stream().filter(r -> r.id == selected).findFirst().orElse(null);
    }

    @Nullable
    private CompoundTag orderFor(int recipe) {
        for (Tag tag : menu.state.getList("orders", Tag.TAG_COMPOUND)) {
            if (tag instanceof CompoundTag order && order.getInt("recipe") == recipe) {
                return order;
            }
        }
        return null;
    }

    @Nullable
    private Entry entryAt(double mouseX, double mouseY) {
        int index = cell(mouseX, mouseY, KrakenMenu.LEFT_X - 1, KrakenMenu.GRID_Y - 1, KrakenMenu.COLUMNS, KrakenMenu.ROWS);
        return index < 0 || index + scroll * KrakenMenu.COLUMNS >= shown.size() ? null : shown.get(index + scroll * KrakenMenu.COLUMNS);
    }

    @Nullable
    private Known recipeAt(double mouseX, double mouseY) {
        int index = cell(mouseX, mouseY, RIGHT, RECIPES_Y - 1, RECIPE_COLUMNS, RECIPE_ROWS);
        return index < 0 || index + recipeScroll * RECIPE_COLUMNS >= menu.recipes.size() ? null : menu.recipes.get(index + recipeScroll * RECIPE_COLUMNS);
    }

    private int cell(double mouseX, double mouseY, int x, int y, int columns, int rows) {
        double dx = mouseX - leftPos - x;
        double dy = mouseY - topPos - y;
        return dx < 0 || dy < 0 || dx >= columns * 18 || dy >= rows * 18 ? -1 : (int) (dy / 18) * columns + (int) (dx / 18);
    }

    /** Für JEI: Rezept oder Verwendung mit R und U. */
    @Nullable
    public ItemStack itemUnderMouse(double mouseX, double mouseY) {
        Entry entry = entryAt(mouseX, mouseY);
        if (entry != null) {
            return entry.stack;
        }
        Known recipe = recipeAt(mouseX, mouseY);
        return recipe == null ? null : recipe.result;
    }

    // ---------------------------------------------------------------- Zeichnen

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        sort();
        super.render(g, mouseX, mouseY, partialTick);
        renderTooltip(g, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        g.blit(BACKGROUND, leftPos, topPos, 0, 0, imageWidth, imageHeight, 512, 256);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        hits.clear();
        g.drawString(font, font.plainSubstrByWidth(title.getString(), 58), 9, 7, LIGHT, false);
        button(g, mouseX, mouseY, 149, 4, 14, 13, Component.literal(byName ? "A" : "#"), true, () -> {
            byName = !byName;
            changes = -1;
        }, Component.translatable(byName ? "gui.lagerkrake.by_name" : "gui.lagerkrake.by_count"));
        button(g, mouseX, mouseY, 166, 4, 14, 13, Component.empty(), true, () -> send(Op.DEPOSIT, 0, 0, ItemStack.EMPTY), Component.translatable("gui.lagerkrake.deposit"));
        // Pfeil nach unten in eine Kiste
        g.fill(172, 6, 174, 10, LIGHT);
        g.fill(170, 9, 176, 10, LIGHT);
        g.fill(171, 10, 175, 11, LIGHT);
        g.fill(172, 11, 174, 12, LIGHT);
        g.fill(169, 13, 177, 14, LIGHT);

        stock(g, mouseX, mouseY);
        workbench(g, mouseX, mouseY);
        recipes(g, mouseX, mouseY);
        if (answerTime > 0 && menu.answer != null) {
            answer(g);
        } else if (recipe() != null) {
            details(g, mouseX, mouseY, recipe());
        } else {
            about(g);
        }
    }

    private void stock(GuiGraphics g, int mouseX, int mouseY) {
        for (int i = 0; i < KrakenMenu.COLUMNS * KrakenMenu.ROWS; i++) {
            int index = i + scroll * KrakenMenu.COLUMNS;
            if (index >= shown.size()) {
                break;
            }
            Entry entry = shown.get(index);
            int x = KrakenMenu.LEFT_X + i % KrakenMenu.COLUMNS * 18;
            int y = KrakenMenu.GRID_Y + i / KrakenMenu.COLUMNS * 18;
            g.renderFakeItem(entry.stack, x, y);
            if (entry.count == 0) {
                g.fill(RenderType.guiGhostRecipeOverlay(), x, y, x + 16, y + 16, 0x90163038);
            }
            g.renderItemDecorations(font, entry.stack, x, y, "");
            small(g, entry.count == 0 ? "" : shorten(entry.count), x + 17, y + 11, 0xFFFFFFFF, true);
            if (entry.recipe != null) {
                small(g, "+", x, y, GOOD, false);
            }
        }
        int hovered = cell(mouseX, mouseY, KrakenMenu.LEFT_X - 1, KrakenMenu.GRID_Y - 1, KrakenMenu.COLUMNS, KrakenMenu.ROWS);
        if (hovered >= 0) {
            renderSlotHighlight(g, KrakenMenu.LEFT_X + hovered % KrakenMenu.COLUMNS * 18, KrakenMenu.GRID_Y + hovered / KrakenMenu.COLUMNS * 18, 0);
        }
        if (shown.isEmpty() && menu.state.contains("arms")) {
            Component hint = Component.translatable(menu.state.getInt("arms") == 0 ? "gui.lagerkrake.hint.point" : searched.isBlank() ? "gui.lagerkrake.hint.empty" : "gui.lagerkrake.hint.nothing");
            int y = 62;
            for (FormattedCharSequence line : font.split(hint, 140)) {
                g.drawString(font, line, 90 - font.width(line) / 2, y, LIGHT, true);
                y += 11;
            }
        }
        int max = maxScroll();
        int height = KrakenMenu.ROWS * 18 - 2;
        int knob = max == 0 ? height : Math.max(12, height * KrakenMenu.ROWS / (max + KrakenMenu.ROWS));
        int y = KrakenMenu.GRID_Y + (max == 0 ? 0 : (height - knob) * scroll / max);
        g.fill(BAR_X, y, BAR_X + BAR_WIDTH, y + knob, max == 0 ? 0xFF2A4B52 : 0xFFB98A54);
        g.fill(BAR_X, y, BAR_X + BAR_WIDTH, y + 1, max == 0 ? 0xFF365B62 : 0xFFDDB277);
    }

    private void workbench(GuiGraphics g, int mouseX, int mouseY) {
        for (int i = 0; i < 9; i++) {
            ItemStack ghost = menu.ghost(i);
            if (!ghost.isEmpty()) {
                int x = RIGHT + 1 + i % 3 * 18;
                int y = KrakenMenu.CRAFT_Y + i / 3 * 18;
                g.renderFakeItem(ghost, x, y);
                g.fill(RenderType.guiGhostRecipeOverlay(), x, y, x + 16, y + 16, 0xA0602020);
            }
        }
        boolean any = !menu.gridEmpty();
        button(g, mouseX, mouseY, RIGHT, 78, 90, 13, Component.translatable("gui.lagerkrake.learn"), any, () -> send(Op.LEARN, 0, 0, ItemStack.EMPTY),
                Component.translatable("gui.lagerkrake.learn.tip"));
        button(g, mouseX, mouseY, RIGHT + 93, 78, 15, 13, Component.literal("x"), any, () -> send(Op.CLEAR_GRID, 0, 0, ItemStack.EMPTY), Component.translatable("gui.lagerkrake.clear"));
    }

    private void recipes(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(font, Component.translatable("gui.lagerkrake.recipes", menu.recipes.size()), RIGHT, 95, SOFT, false);
        recipeScroll = Mth.clamp(recipeScroll, 0, maxRecipeScroll());
        if (maxRecipeScroll() > 0) {
            button(g, mouseX, mouseY, RIGHT + 84, 93, 11, 10, Component.literal("<"), recipeScroll > 0, () -> recipeScroll--, null);
            button(g, mouseX, mouseY, RIGHT + 97, 93, 11, 10, Component.literal(">"), recipeScroll < maxRecipeScroll(), () -> recipeScroll++, null);
        }
        for (int i = 0; i < RECIPE_COLUMNS * RECIPE_ROWS; i++) {
            int index = i + recipeScroll * RECIPE_COLUMNS;
            if (index >= menu.recipes.size()) {
                break;
            }
            Known recipe = menu.recipes.get(index);
            int x = RIGHT + 1 + i % RECIPE_COLUMNS * 18;
            int y = RECIPES_Y + i / RECIPE_COLUMNS * 18;
            CompoundTag order = orderFor(recipe.id);
            if (recipe.id == selected) {
                g.fill(x - 1, y - 1, x + 17, y + 17, 0xFFE9B949);
                g.fill(x, y, x + 16, y + 16, 0xFF24464D);
            }
            g.renderFakeItem(recipe.result, x, y);
            small(g, recipe.keep > 0 ? shorten(recipe.keep) : "", x + 17, y + 11, 0xFFFFE08A, true);
            if (order != null) {
                // Balken: wie weit der Auftrag ist
                float part = 1 - order.getInt("left") / (float) Math.max(1, order.getInt("total"));
                g.fill(RenderType.guiOverlay(), x, y + 15, x + 16, y + 16, 0xFF10262C);
                g.fill(RenderType.guiOverlay(), x, y + 15, x + Math.max(1, Math.round(16 * part)), y + 16, order.getBoolean("stuck") ? BAD : GOOD);
            }
        }
        int hovered = cell(mouseX, mouseY, RIGHT, RECIPES_Y - 1, RECIPE_COLUMNS, RECIPE_ROWS);
        if (hovered >= 0 && recipeAt(mouseX, mouseY) != null) {
            renderSlotHighlight(g, RIGHT + 1 + hovered % RECIPE_COLUMNS * 18, RECIPES_Y + hovered / RECIPE_COLUMNS * 18, 0);
        }
    }

    private void details(GuiGraphics g, int mouseX, int mouseY, Known recipe) {
        int y = DETAILS_Y;
        g.drawString(font, font.plainSubstrByWidth(recipe.result.getHoverName().getString(), RIGHT_WIDTH), RIGHT, y, LIGHT, false);
        y += 13;
        g.drawString(font, Component.translatable("gui.lagerkrake.craft"), RIGHT, y + 3, SOFT, false);
        int[] amounts = {1, 8, 64};
        int x = RIGHT + 45;
        for (int amount : amounts) {
            int width = amount == 64 ? 21 : 19;
            button(g, mouseX, mouseY, x, y, width, 13, Component.literal(String.valueOf(amount)), true, () -> send(Op.ORDER, recipe.id, amount * (hasShiftDown() ? 10 : 1), ItemStack.EMPTY),
                    Component.translatable("gui.lagerkrake.craft.tip", amount, amount * 10));
            x += width + 2;
        }
        y += 16;
        g.drawString(font, Component.translatable("gui.lagerkrake.keep"), RIGHT, y + 3, SOFT, false);
        int step = hasShiftDown() ? 64 : hasControlDown() ? 16 : 1;
        Component tip = Component.translatable("gui.lagerkrake.keep.tip");
        button(g, mouseX, mouseY, RIGHT + 45, y, 13, 13, Component.literal("-"), recipe.keep > 0, () -> keep(recipe, -step), tip);
        String amount = recipe.keep == 0 ? Component.translatable("gui.lagerkrake.off").getString() : String.valueOf(recipe.keep);
        g.drawString(font, amount, RIGHT + 77 - font.width(amount) / 2, y + 3, recipe.keep == 0 ? SOFT : 0xFFFFE08A, false);
        button(g, mouseX, mouseY, RIGHT + 95, y, 13, 13, Component.literal("+"), recipe.keep < KrakenBlockEntity.MAX_AMOUNT, () -> keep(recipe, step), tip);
        y += 18;
        CompoundTag order = orderFor(recipe.id);
        Component status;
        int color = SOFT;
        if (!menu.state.getBoolean("table")) {
            status = Component.translatable("gui.lagerkrake.status.table");
            color = BAD;
        } else if (menu.state.getBoolean("full")) {
            status = Component.translatable("gui.lagerkrake.status.full");
            color = BAD;
        } else if (order == null) {
            status = Component.translatable("gui.lagerkrake.status.idle");
        } else if (order.getBoolean("stuck")) {
            status = Component.translatable("gui.lagerkrake.status.waiting");
            color = BAD;
        } else {
            status = Component.translatable("gui.lagerkrake.status.working", order.getInt("total") - order.getInt("left"), order.getInt("total"));
            color = GOOD;
        }
        for (FormattedCharSequence line : font.split(status, RIGHT_WIDTH)) {
            g.drawString(font, line, RIGHT, y, color, false);
            y += 9;
        }
        button(g, mouseX, mouseY, RIGHT, 215, 53, 13, Component.translatable("gui.lagerkrake.stop"), order != null, () -> send(Op.CANCEL, recipe.id, 0, ItemStack.EMPTY), Component.translatable("gui.lagerkrake.stop.tip"));
        button(g, mouseX, mouseY, RIGHT + 55, 215, 53, 13, Component.translatable("gui.lagerkrake.forget"), true, () -> send(Op.FORGET, recipe.id, 0, ItemStack.EMPTY), Component.translatable("gui.lagerkrake.forget.tip"));
    }

    private void keep(Known recipe, int change) {
        // Aus 1 plus 16 wird 16 und nicht 17.
        int next = recipe.keep + change;
        if (Math.abs(change) > 1) {
            next = change > 0 ? Math.floorDiv(next, change) * change : Mth.positiveCeilDiv(Math.max(0, next), -change) * -change;
        }
        recipe.keep = Mth.clamp(next, 0, KrakenBlockEntity.MAX_AMOUNT);
        send(Op.KEEP, recipe.id, recipe.keep, ItemStack.EMPTY);
    }

    private void about(GuiGraphics g) {
        int food = menu.state.getInt("food");
        int stage = KrakenMath.stage(food);
        int y = DETAILS_Y;
        g.drawString(font, Component.translatable("gui.lagerkrake.stage", stage, KrakenMath.MAX_STAGE), RIGHT, y, LIGHT, false);
        y += 12;
        boolean grown = stage == KrakenMath.MAX_STAGE;
        float part = grown ? 1 : (food - KrakenMath.foodFor(stage)) / (float) (KrakenMath.foodFor(stage + 1) - KrakenMath.foodFor(stage));
        g.fill(RIGHT, y, RIGHT + RIGHT_WIDTH, y + 5, 0xFF10262C);
        g.fill(RIGHT + 1, y + 1, RIGHT + 1 + Math.round((RIGHT_WIDTH - 2) * part), y + 4, 0xFF000000 | menu.kraken.color());
        y += 8;
        Component growth = grown ? Component.translatable("gui.lagerkrake.grown") : Component.translatable("gui.lagerkrake.food", food, KrakenMath.foodFor(stage + 1));
        for (FormattedCharSequence line : font.split(growth, RIGHT_WIDTH)) {
            g.drawString(font, line, RIGHT, y, SOFT, false);
            y += 10;
        }
        g.drawString(font, Component.translatable("gui.lagerkrake.arms", menu.state.getInt("arms"), KrakenMath.arms(stage)), RIGHT, y, SOFT, false);
        y += 10;
        g.drawString(font, Component.translatable("gui.lagerkrake.boxes", menu.state.getInt("boxes"), KrakenMath.boxes(stage)), RIGHT, y, SOFT, false);
        y += 13;
        boolean table = menu.state.getBoolean("table");
        for (FormattedCharSequence line : font.split(Component.translatable(table ? "gui.lagerkrake.hint.learn" : "gui.lagerkrake.status.table"), RIGHT_WIDTH)) {
            if (y < 226) {
                g.drawString(font, line, RIGHT, y, table ? LIGHT : BAD, false);
            }
            y += 9;
        }
    }

    private void answer(GuiGraphics g) {
        List<FormattedCharSequence> lines = font.split(menu.answer.text(), RIGHT_WIDTH - 8);
        int color = menu.answer.good() ? GOOD : BAD;
        int height = Math.min(84, lines.size() * 10 + 8);
        g.fill(RIGHT, DETAILS_Y, RIGHT + RIGHT_WIDTH, DETAILS_Y + height, color);
        g.fill(RIGHT + 1, DETAILS_Y + 1, RIGHT + RIGHT_WIDTH - 1, DETAILS_Y + height - 1, 0xFF10262C);
        int y = DETAILS_Y + 5;
        for (FormattedCharSequence line : lines) {
            if (y < DETAILS_Y + 78) {
                g.drawString(font, line, RIGHT + 4, y, color, false);
            }
            y += 10;
        }
        hits.add(new Hit(RIGHT, DETAILS_Y, RIGHT_WIDTH, height, () -> answerTime = 0, null));
    }

    private void button(GuiGraphics g, int mouseX, int mouseY, int x, int y, int width, int height, Component text, boolean active, Runnable action, @Nullable Component tip) {
        Hit hit = new Hit(x, y, width, height, active ? action : () -> {}, tip);
        boolean over = active && hit.at(mouseX - leftPos, mouseY - topPos);
        g.fill(x, y, x + width, y + height, 0xFF22150D);
        g.fill(x + 1, y + 1, x + width - 1, y + height - 1, !active ? 0xFF4A3A2C : over ? 0xFFB07B45 : 0xFF8A5C34);
        g.fill(x + 1, y + 1, x + width - 1, y + 2, !active ? 0xFF56452F : over ? 0xFFDDAA6A : 0xFFB98A54);
        g.drawString(font, text, x + (width - font.width(text) + 1) / 2, y + (height - 7) / 2, active ? LIGHT : 0xFF8C7B66, false);
        hits.add(hit);
    }

    private void small(GuiGraphics g, String text, int x, int y, int color, boolean right) {
        if (text.isEmpty()) {
            return;
        }
        float size = text.length() > 2 ? 2 / 3f : 1;
        g.pose().pushPose();
        g.pose().translate(x, y + 7 * (1 - size) - (size == 1 ? 1 : 0), 200);
        g.pose().scale(size, size, 1);
        g.drawString(font, text, right ? -font.width(text) : 0, 0, color, true);
        g.pose().popPose();
    }

    static String shorten(long count) {
        if (count < 1000) {
            return String.valueOf(count);
        }
        String[] units = {"k", "M", "G", "T"};
        double value = count;
        int unit = -1;
        while (value >= 1000 && unit < units.length - 1) {
            value /= 1000;
            unit++;
        }
        // Abrunden, damit nie mehr dasteht, als da ist.
        return value < 10 ? String.format(Locale.getDefault(), "%.1f", Math.floor(value * 10) / 10) + units[unit] : (long) value + units[unit];
    }

    @Override
    protected void renderTooltip(GuiGraphics g, int mouseX, int mouseY) {
        super.renderTooltip(g, mouseX, mouseY);
        if (!menu.getCarried().isEmpty()) {
            return;
        }
        Entry entry = entryAt(mouseX, mouseY);
        if (entry != null) {
            List<Component> lines = new ArrayList<>(getTooltipFromItem(minecraft, entry.stack));
            lines.add(entry.count == 0 ? Component.translatable("gui.lagerkrake.none").withStyle(ChatFormatting.GRAY)
                    : Component.translatable("gui.lagerkrake.count", String.format(Locale.getDefault(), "%,d", entry.count)).withStyle(ChatFormatting.AQUA));
            if (entry.recipe != null) {
                lines.add(Component.translatable(entry.count == 0 ? "gui.lagerkrake.click" : "gui.lagerkrake.middle_click").withStyle(ChatFormatting.GREEN));
            }
            g.renderComponentTooltip(font, lines, mouseX, mouseY, entry.stack);
            return;
        }
        Known recipe = recipeAt(mouseX, mouseY);
        if (recipe != null) {
            g.renderTooltip(font, getTooltipFromItem(minecraft, recipe.result), recipe.result.getTooltipImage(), recipe.result, mouseX, mouseY);
            return;
        }
        for (Hit hit : hits) {
            if (hit.tip != null && hit.at(mouseX - leftPos, mouseY - topPos)) {
                g.renderTooltip(font, font.split(hit.tip, 190), mouseX, mouseY);
                return;
            }
        }
        for (int i = 0; i < 9; i++) {
            if (hoveredSlot == menu.slots.get(1 + i) && !menu.ghost(i).isEmpty()) {
                List<Component> lines = new ArrayList<>(getTooltipFromItem(minecraft, menu.ghost(i)));
                lines.add(Component.translatable("gui.lagerkrake.ghost").withStyle(ChatFormatting.RED));
                g.renderComponentTooltip(font, lines, mouseX, mouseY);
            }
        }
    }

    // ---------------------------------------------------------------- Bedienen

    private void send(Op op, int recipe, int value, ItemStack stack) {
        PacketDistributor.sendToServer(new KrakenAction(menu.containerId, op, recipe, value, stack));
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        double x = mouseX - leftPos;
        double y = mouseY - topPos;
        if (x >= 68 && x < 146 && y >= 4 && y < 17) {
            setFocused(search);
            if (button == InputConstants.MOUSE_BUTTON_RIGHT) {
                search.setValue("");
            }
            search.mouseClicked(mouseX, mouseY, 0);
            return true;
        }
        setFocused(null);
        for (Hit hit : List.copyOf(hits)) {
            if (hit.at(x, y)) {
                minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
                hit.action.run();
                return true;
            }
        }
        if (x >= BAR_X && x < BAR_X + BAR_WIDTH && y >= KrakenMenu.GRID_Y && y < KrakenMenu.GRID_Y + KrakenMenu.ROWS * 18) {
            dragging = true;
            drag(y);
            return true;
        }
        if (cell(mouseX, mouseY, KrakenMenu.LEFT_X - 1, KrakenMenu.GRID_Y - 1, KrakenMenu.COLUMNS, KrakenMenu.ROWS) >= 0) {
            clickStock(entryAt(mouseX, mouseY), button);
            return true;
        }
        Known recipe = recipeAt(mouseX, mouseY);
        if (recipe != null) {
            selected = selected == recipe.id ? 0 : recipe.id;
            answerTime = 0;
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void clickStock(@Nullable Entry entry, int button) {
        if (!menu.getCarried().isEmpty()) {
            send(button == InputConstants.MOUSE_BUTTON_RIGHT ? Op.STORE_ONE : Op.STORE, 0, 0, ItemStack.EMPTY);
        } else if (entry != null) {
            if (entry.recipe != null && (entry.count == 0 || button == InputConstants.MOUSE_BUTTON_MIDDLE)) {
                selected = entry.recipe.id;
                answerTime = 0;
            } else if (entry.count > 0 && button != InputConstants.MOUSE_BUTTON_MIDDLE) {
                send(hasShiftDown() ? Op.TAKE_TO_INVENTORY : button == InputConstants.MOUSE_BUTTON_RIGHT ? Op.TAKE_HALF : Op.TAKE, 0, 0, entry.stack.copyWithCount(1));
            }
        }
    }

    private void drag(double y) {
        scroll = Mth.clamp((int) Math.round((y - KrakenMenu.GRID_Y - 6) / (KrakenMenu.ROWS * 18 - 14) * maxScroll()), 0, maxScroll());
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (dragging) {
            drag(mouseY - topPos);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (dragging) {
            dragging = false;
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        double x = mouseX - leftPos;
        double y = mouseY - topPos;
        int way = (int) -Math.signum(scrollY);
        if (x >= 0 && x < RIGHT - 6 && y >= 0 && y < KrakenMenu.INVENTORY_Y - 4) {
            scroll = Mth.clamp(scroll + way, 0, maxScroll());
            return true;
        }
        if (x >= RIGHT && x < RIGHT + RIGHT_WIDTH && y >= 92 && y < RECIPES_Y + RECIPE_ROWS * 18) {
            recipeScroll = Mth.clamp(recipeScroll + way, 0, maxRecipeScroll());
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (search.isFocused() && key != InputConstants.KEY_ESCAPE) {
            // Beim Tippen darf E das Fenster nicht schließen.
            search.keyPressed(key, scan, modifiers);
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }
}
