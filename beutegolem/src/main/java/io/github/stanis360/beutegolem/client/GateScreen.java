package io.github.stanis360.beutegolem.client;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import io.github.stanis360.beutegolem.Beutegolem;
import io.github.stanis360.beutegolem.ModContent;
import io.github.stanis360.beutegolem.block.GateBlockEntity;
import io.github.stanis360.beutegolem.block.GearStats;
import io.github.stanis360.beutegolem.data.Area;
import io.github.stanis360.beutegolem.item.Rune;
import io.github.stanis360.beutegolem.logic.GolemMath;
import io.github.stanis360.beutegolem.menu.GateMenu;
import io.github.stanis360.beutegolem.net.GatePayload;
import io.github.stanis360.beutegolem.net.LootClickPayload;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.lwjgl.glfw.GLFW;

public final class GateScreen extends AbstractContainerScreen<GateMenu> {
    private static final int PANEL = 0xFF20242A;
    private static final int SLOT = 0xFF101317;
    private static final int EDGE = 0xFF4C5662;
    private static final int TEXT = 0xFFEFF2F0;
    private static final int MUTED = 0xFFA3AEB6;
    private static final int GOLD = 0xFFFFCB6B;
    private static final int GOOD = 0xFF9BE58A;
    private static final int WARN = 0xFFFFC04D;
    private static final int BAD = 0xFFFF7B66;
    private static final int[] OUTLOOK_COLORS = {GOOD, WARN, BAD};

    private static final int PICTURE_WIDTH = 128;
    private static final int PICTURE_HEIGHT = 72;
    private static final int VIEW_X = 9;
    private static final int VIEW_Y = 20;
    private static final int VIEW_WIDTH = 142;
    private static final int VIEW_HEIGHT = 74;
    private static final int LOG_Y = 97;
    private static final int RIGHT_X = 158;
    private static final int RIGHT_WIDTH = 146;
    private static final int GRID_Y = 34;
    private static final int COLUMNS = 8;
    private static final int ROWS = 5;
    private static final int TAB_Y = 20;
    private static final int TAB_WIDTH = 47;
    private static final int TAB_HEIGHT = 14;
    private static final int LIST_Y = 36;
    private static final int LIST_ROW = 12;
    private static final int LIST_ROWS = 6;
    private static final int STAGE_Y = 110;
    private static final int FINDS_Y = 134;
    private static final int BUTTON_X = 242;
    private static final int BUTTON_WIDTH = 62;
    private static final int BUTTON_HEIGHT = 17;
    private static final String[] BUTTONS = {"go", "areas", "repeat", "output"};
    private static final ItemLike[] SLOT_GHOSTS = {Items.IRON_HELMET, Items.IRON_CHESTPLATE, Items.IRON_LEGGINGS, Items.IRON_BOOTS, Items.IRON_SWORD, Items.SHIELD};

    private final GateBlockEntity gate;
    private final List<Area.Active> areas;
    private boolean showAreas;
    private Area.World world = Area.World.OVERWORLD;
    private int lootScroll;

    public GateScreen(GateMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        gate = menu.gate;
        areas = gate.areas();
        imageWidth = GateMenu.WIDTH;
        imageHeight = GateMenu.HEIGHT;
        Area.Active chosen = gate.chosenArea();
        if (chosen != null) {
            world = chosen.area().world();
        }
        // Wer noch nie losgezogen ist, soll zuerst sehen, wohin es gehen kann.
        showAreas = gate.trips() == 0;
    }

    private void press(int button) {
        if (minecraft != null && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, button);
        }
    }

    private void clickSound() {
        if (minecraft != null) {
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
        }
    }

    private static Component text(String key, Object... args) {
        return Component.translatable("gui.beutegolem." + key, args);
    }

    private boolean away() {
        return gate.phase() == GateBlockEntity.Phase.AWAY;
    }

    @Nullable
    private Area.Active shownArea() {
        Area.Active trip = away() || gate.phase() == GateBlockEntity.Phase.LEAVING ? gate.area(gate.tripArea()) : null;
        return trip != null ? trip : gate.chosenArea();
    }

    // ---------------------------------------------------------------- Zeichnen

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        Area.Active area = shownArea();
        int accent = 0xFF000000 | (area == null ? 0x8FA3AF : GateRenderer.color(area.area().world()));
        frame(g, accent);
        view(g, area, partialTick);
        log(g);
        for (Slot slot : menu.slots) {
            slot(g, slot, accent);
        }
        levelBar(g);
        g.drawString(font, text("supplies"), leftPos + GateMenu.LEFT_X, topPos + GateMenu.SUPPLY_Y - 10, MUTED, false);
        g.drawString(font, text("runes"), leftPos + GateMenu.LEFT_X, topPos + GateMenu.RUNE_Y - 10, MUTED, false);
        for (int i = 0; i < BUTTONS.length; i++) {
            button(g, i, mouseX, mouseY, accent);
        }
        if (showAreas) {
            areaPanel(g, mouseX, mouseY);
        } else {
            lootPanel(g, mouseX, mouseY);
        }
    }

    /** Behauener Stein mit einer leuchtenden Kante in der Farbe der Zone. */
    private void frame(GuiGraphics g, int accent) {
        int right = leftPos + imageWidth;
        int bottom = topPos + imageHeight;
        g.fill(leftPos - 3, topPos - 2, right + 3, bottom + 2, 0xFF0B0D10);
        g.fill(leftPos - 2, topPos - 3, right + 2, bottom + 3, 0xFF0B0D10);
        g.fillGradient(leftPos - 2, topPos - 2, right + 2, bottom + 2, 0xFF7C8893, 0xFF3C444D);
        g.fill(leftPos, topPos, right, bottom, 0xFF15181C);
        g.fillGradient(leftPos + 1, topPos + 1, right - 1, bottom - 1, 0xFF353C44, 0xFF22272D);
        g.fillGradient(leftPos + 1, topPos + 1, right - 1, topPos + 16, 0xFF4A545E, 0xFF333A42);
        g.fill(leftPos + 1, topPos + 16, right - 1, topPos + 17, accent);
    }

    private void inset(GuiGraphics g, int x, int y, int width, int height) {
        g.fill(x - 1, y - 1, x + width + 1, y + height + 1, EDGE);
        g.fill(x, y, x + width, y + height, SLOT);
    }

    /** Der Fernblick: was der Golem gerade erlebt. */
    private void view(GuiGraphics g, @Nullable Area.Active area, float partialTick) {
        int x = leftPos + VIEW_X;
        int y = topPos + VIEW_Y;
        inset(g, x, y, VIEW_WIDTH, VIEW_HEIGHT);
        if (!gate.hasGolem() || area == null) {
            centered(g, text("no_golem"), x + VIEW_WIDTH / 2, y + 22, VIEW_WIDTH - 12, MUTED);
            return;
        }
        Scene scene = Scene.of(gate);
        g.enableScissor(x, y, x + VIEW_WIDTH, y + VIEW_HEIGHT);
        float scroll = away() ? scene.distance(partialTick) * 0.9f : 0;
        ResourceLocation picture = away() ? area.picture() : Beutegolem.id("textures/area/home.png");
        float scale = VIEW_WIDTH / (float) PICTURE_WIDTH;
        g.pose().pushPose();
        g.pose().translate(x - scroll % PICTURE_WIDTH * scale, y - 3, 0);
        g.pose().scale(scale, scale, 1);
        g.blit(picture, 0, 0, 0, 0, PICTURE_WIDTH, PICTURE_HEIGHT, PICTURE_WIDTH, PICTURE_HEIGHT);
        g.blit(picture, PICTURE_WIDTH, 0, 0, 0, PICTURE_WIDTH, PICTURE_HEIGHT, PICTURE_WIDTH, PICTURE_HEIGHT);
        g.pose().popPose();
        actors(g, scene, x + VIEW_WIDTH / 2, y + VIEW_HEIGHT - 9, partialTick);
        g.disableScissor();
        g.pose().pushPose();
        g.pose().translate(0, 0, 300);
        healthBar(g, x + 3, y + 3, 62, gate.health(), gate.maxHealth(), gate.fallen() ? BAD : GOOD, false);
        if (gate.fighting()) {
            healthBar(g, x + VIEW_WIDTH - 65, y + 3, 62, gate.mobHealth(), gate.mobMaxHealth(), BAD, true);
        }
        if (away()) {
            for (int i = 0; i < GolemMath.FIGHTS; i++) {
                boolean leader = i == GolemMath.FIGHTS - 1;
                int dot = x + VIEW_WIDTH / 2 - GolemMath.FIGHTS * 7 / 2 + i * 7;
                int color = i < gate.fight() ? GOOD : i == gate.fight() ? GOLD : 0xFF59636D;
                g.fill(dot, y + VIEW_HEIGHT - (leader ? 7 : 6), dot + (leader ? 7 : 5), y + VIEW_HEIGHT - 1, 0xFF0B0D10);
                g.fill(dot + 1, y + VIEW_HEIGHT - (leader ? 6 : 5), dot + (leader ? 6 : 4), y + VIEW_HEIGHT - 2, color);
            }
        }
        g.pose().popPose();
    }

    private void actors(GuiGraphics g, Scene scene, int x, int y, float partialTick) {
        g.flush();
        g.pose().pushPose();
        g.pose().translate(x, y, 120);
        g.pose().scale(20, -20, 20);
        Lighting.setupForEntityInInventory();
        var dispatcher = minecraft.getEntityRenderDispatcher();
        dispatcher.overrideCameraOrientation(new Quaternionf());
        scene.draw(g.pose(), g.bufferSource(), partialTick, 15728880);
        g.flush();
        Lighting.setupFor3DItems();
        g.pose().popPose();
    }

    private void healthBar(GuiGraphics g, int x, int y, int width, double value, double max, int color, boolean right) {
        double share = max <= 0 ? 0 : Mth.clamp(value / max, 0, 1);
        g.fill(x, y, x + width, y + 9, 0xD00B0D10);
        int filled = (int) Math.ceil((width - 2) * share);
        int from = right ? x + width - 1 - filled : x + 1;
        g.fill(from, y + 1, from + filled, y + 8, color);
        g.fill(from, y + 1, from + filled, y + 2, 0x60FFFFFF);
        String label = number(Math.max(0, Math.ceil(value))) + " / " + number(Math.ceil(max));
        small(g, Component.literal(label), x + width / 2f - font.width(label) * 0.375f, y + 2, 0xFFFFFFFF, true);
    }

    private void small(GuiGraphics g, Component line, float x, float y, int color, boolean shadow) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(0.75f, 0.75f, 1);
        g.drawString(font, line, 0, 0, color, shadow);
        g.pose().popPose();
    }

    private void centered(GuiGraphics g, Component line, int x, int y, int width, int color) {
        for (FormattedCharSequence part : font.split(line, width)) {
            g.drawString(font, part, x - font.width(part) / 2, y, color, false);
            y += 10;
        }
    }

    private void log(GuiGraphics g) {
        List<Component> log = gate.log();
        int shown = Math.min(3, log.size());
        for (int i = 0; i < shown; i++) {
            Component line = log.get(log.size() - shown + i);
            FormattedText cut = font.substrByWidth(line, (int) (VIEW_WIDTH / 0.75f));
            g.pose().pushPose();
            g.pose().translate(leftPos + VIEW_X, topPos + LOG_Y + i * 8, 0);
            g.pose().scale(0.75f, 0.75f, 1);
            g.drawString(font, Language.getInstance().getVisualOrder(cut), 0, 0, i == shown - 1 ? TEXT : MUTED, false);
            g.pose().popPose();
        }
    }

    private void slot(GuiGraphics g, Slot slot, int accent) {
        int x = leftPos + slot.x;
        int y = topPos + slot.y;
        int index = slot.index;
        boolean own = index < GateBlockEntity.SLOTS;
        boolean rune = index >= GateBlockEntity.FIRST_RUNE && index < GateBlockEntity.FIRST_SUPPLY;
        boolean locked = rune && index - GateBlockEntity.FIRST_RUNE >= GolemMath.runeSlots(gate.level());
        boolean worn = index <= GateBlockEntity.OFFHAND && GearStats.worn(slot.getItem());
        g.fill(x - 1, y - 1, x + 17, y + 17, worn ? BAD : index <= GateBlockEntity.BODY ? 0xFF7C8893 : EDGE);
        g.fill(x, y, x + 16, y + 16, locked ? 0xFF1A1E23 : SLOT);
        if (locked) {
            String level = String.valueOf(GolemMath.runeSlotLevel(index - GateBlockEntity.FIRST_RUNE));
            g.drawString(font, level, x + 8 - font.width(level) / 2, y + 4, 0xFF59636D, false);
        } else if (own && !slot.hasItem()) {
            ItemLike ghost = index < SLOT_GHOSTS.length ? SLOT_GHOSTS[index] : index == GateBlockEntity.BODY ? ModContent.BODIES.getFirst()
                    : rune ? ModContent.BLANK_RUNE : Items.COBBLESTONE;
            g.renderFakeItem(new ItemStack(ghost), x, y);
            g.pose().pushPose();
            g.pose().translate(0, 0, 200);
            g.fill(x, y, x + 16, y + 16, 0xC8101317);
            g.pose().popPose();
        }
    }

    private void levelBar(GuiGraphics g) {
        if (!gate.hasGolem()) {
            return;
        }
        int x = leftPos + VIEW_X;
        int y = topPos + 146;
        double share = GolemMath.levelProgress(gate.experience());
        g.fill(x - 1, y - 1, x + VIEW_WIDTH + 1, y + 4, EDGE);
        g.fill(x, y, x + VIEW_WIDTH, y + 3, SLOT);
        g.fill(x, y, x + (int) (VIEW_WIDTH * share), y + 3, 0xFF5CC8E0);
    }

    private int buttonY(int index) {
        return topPos + GateMenu.INVENTORY_Y - 1 + index * 20;
    }

    private void button(GuiGraphics g, int index, int mouseX, int mouseY, int accent) {
        int x = leftPos + BUTTON_X;
        int y = buttonY(index);
        boolean hover = inside(mouseX, mouseY, x, y, BUTTON_WIDTH, BUTTON_HEIGHT);
        boolean on = switch (index) {
            case 0 -> gate.phase() == GateBlockEntity.Phase.HOME;
            case 1 -> showAreas;
            case 2 -> gate.repeat();
            default -> gate.autoOutput();
        };
        g.fill(x, y, x + BUTTON_WIDTH, y + BUTTON_HEIGHT, hover ? 0xFFFFFFFF : on ? accent : EDGE);
        g.fillGradient(x + 1, y + 1, x + BUTTON_WIDTH - 1, y + BUTTON_HEIGHT - 1, on ? 0xFF4E5B4A : 0xFF3A424B, on ? 0xFF2C362B : 0xFF262C33);
        String key = switch (index) {
            case 0 -> gate.phase() == GateBlockEntity.Phase.HOME || !gate.hasGolem() ? "button.go" : "button.recall";
            case 1 -> showAreas ? "button.loot" : "button.areas";
            case 2 -> gate.repeat() ? "button.repeat.on" : "button.repeat.off";
            default -> gate.autoOutput() ? "button.output.on" : "button.output.off";
        };
        g.drawCenteredString(font, text(key), x + BUTTON_WIDTH / 2, y + 5, gate.hasGolem() || index > 0 ? TEXT : MUTED);
    }

    // ---------------------------------------------------------------- Beute

    private void lootPanel(GuiGraphics g, int mouseX, int mouseY) {
        int x = leftPos + RIGHT_X;
        g.drawString(font, text("loot"), x, topPos + 22, GOLD, false);
        List<GatePayload.Row> bag = menu.bag();
        if (!bag.isEmpty()) {
            Component carried = text("bag", number(bag.stream().mapToLong(GatePayload.Row::count).sum()));
            g.drawString(font, carried, x + RIGHT_WIDTH - font.width(carried), topPos + 22, MUTED, false);
        }
        List<GatePayload.Row> loot = menu.loot();
        int rows = (loot.size() + COLUMNS - 1) / COLUMNS;
        lootScroll = Mth.clamp(lootScroll, 0, Math.max(0, rows - ROWS));
        for (int i = 0; i < COLUMNS * ROWS; i++) {
            int cellX = x + i % COLUMNS * 17;
            int cellY = topPos + GRID_Y + i / COLUMNS * 18;
            g.fill(cellX, cellY, cellX + 18, cellY + 18, EDGE);
            g.fill(cellX + 1, cellY + 1, cellX + 17, cellY + 17, SLOT);
            int index = i + lootScroll * COLUMNS;
            if (index < loot.size()) {
                lootCell(g, loot.get(index), cellX + 1, cellY + 1, inside(mouseX, mouseY, cellX, cellY, 17, 18));
            }
        }
        int barX = x + RIGHT_WIDTH - 6;
        g.fill(barX, topPos + GRID_Y, barX + 6, topPos + GRID_Y + ROWS * 18, SLOT);
        if (rows > ROWS) {
            int size = ROWS * 18 * ROWS / rows;
            int top = topPos + GRID_Y + (ROWS * 18 - size) * lootScroll / (rows - ROWS);
            g.fill(barX + 1, top, barX + 5, top + size, GOLD);
        }
        if (loot.isEmpty()) {
            g.pose().pushPose();
            g.pose().translate(0, 0, 10);
            g.fill(x + 9, topPos + GRID_Y + 32, x + COLUMNS * 17 - 8, topPos + GRID_Y + 58, PANEL);
            centered(g, text("no_loot"), x + COLUMNS * 17 / 2, topPos + GRID_Y + 36, COLUMNS * 17 - 26, MUTED);
            g.pose().popPose();
        }
        if (!gate.hasGolem()) {
            return;
        }
        GearStats stats = gate.stats();
        small(g, text("stats.damage", decimal(stats.damage() * stats.strength()), decimal(stats.speed())), x, topPos + 129, TEXT, false);
        small(g, text("stats.armor", decimal(stats.armor()), decimal(stats.toughness())), x, topPos + 137, TEXT, false);
        small(g, text("stats.kills", number(gate.totalKills()), number(gate.trips())), x, topPos + 145, MUTED, false);
    }

    private void lootCell(GuiGraphics g, GatePayload.Row row, int x, int y, boolean hover) {
        g.renderItem(row.item(), x, y);
        g.pose().pushPose();
        g.pose().translate(0, 0, 250);
        if (row.ignored()) {
            g.fill(x, y, x + 16, y + 16, 0x90A01818);
        } else if (row.count() == 0) {
            g.fill(x, y, x + 16, y + 16, 0xB0101317);
        }
        if (row.count() > 0) {
            String amount = shortNumber(row.count());
            float scale = 0.6f;
            g.pose().translate(x + 16.5f - font.width(amount) * scale, y + 11, 0);
            g.pose().scale(scale, scale, 1);
            g.drawString(font, amount, 0, 0, 0xFFFFFFFF, true);
        }
        g.pose().popPose();
        if (hover) {
            renderSlotHighlight(g, x, y, 0);
        }
    }

    // ---------------------------------------------------------------- Gebiete

    private List<Area.Active> listed() {
        return areas.stream().filter(a -> a.area().world() == world).limit(LIST_ROWS).toList();
    }

    private void areaPanel(GuiGraphics g, int mouseX, int mouseY) {
        int x = leftPos + RIGHT_X;
        for (Area.World tab : Area.World.values()) {
            int tabX = x + tab.ordinal() * (TAB_WIDTH + 2);
            boolean on = tab == world;
            boolean hover = inside(mouseX, mouseY, tabX, topPos + TAB_Y, TAB_WIDTH, TAB_HEIGHT);
            int color = 0xFF000000 | GateRenderer.color(tab);
            g.fill(tabX, topPos + TAB_Y, tabX + TAB_WIDTH, topPos + TAB_Y + TAB_HEIGHT, hover ? 0xFFFFFFFF : on ? color : EDGE);
            g.fill(tabX + 1, topPos + TAB_Y + 1, tabX + TAB_WIDTH - 1, topPos + TAB_Y + TAB_HEIGHT - 1, on ? 0xFF3A424B : 0xFF23282E);
            g.drawCenteredString(font, text("world." + tab.getSerializedName()), tabX + TAB_WIDTH / 2, topPos + TAB_Y + 3, on ? color : MUTED);
        }
        Area.Active chosen = gate.chosenArea();
        List<Area.Active> listed = listed();
        for (int i = 0; i < listed.size(); i++) {
            Area.Active area = listed.get(i);
            int y = topPos + LIST_Y + i * LIST_ROW;
            boolean open = gate.unlocked(area);
            boolean hover = inside(mouseX, mouseY, x, y, RIGHT_WIDTH, LIST_ROW);
            boolean on = chosen != null && chosen.id().equals(area.id());
            g.fill(x, y, x + RIGHT_WIDTH, y + LIST_ROW - 1, on ? 0xFF4A5560 : hover && open ? 0xFF3A424B : PANEL);
            GolemMath.Outlook outlook = open ? menu.outlook(areas.indexOf(area)) : null;
            g.fill(x + 3, y + 3, x + 8, y + 8, outlook == null ? 0xFF59636D : OUTLOOK_COLORS[outlook.ordinal()]);
            g.drawString(font, area.title(), x + 12, y + 2, open ? on ? 0xFFFFFFFF : TEXT : 0xFF6C767F, false);
            Component best = open ? Component.literal(gate.clearedStage(area) + "/" + GolemMath.MAX_STAGE) : text("locked");
            g.drawString(font, best, x + RIGHT_WIDTH - 3 - font.width(best), y + 2, gate.complete(area) ? GOLD : MUTED, false);
        }
        if (chosen == null || chosen.area().world() != world) {
            return;
        }
        int y = topPos + STAGE_Y;
        int stage = gate.stage(chosen);
        g.fill(x, y - 1, x + RIGHT_WIDTH, y + 11, PANEL);
        g.drawCenteredString(font, text("stage", stage), x + RIGHT_WIDTH / 2, y + 2, TEXT);
        step(g, "−", x, y, stage > 1, mouseX, mouseY);
        step(g, "+", x + RIGHT_WIDTH - 16, y, stage < gate.openStages(chosen), mouseX, mouseY);
        long known = chosen.finds().stream().filter(f -> gate.found(chosen, f)).count();
        small(g, text("finds", known, chosen.finds().size()), x, topPos + FINDS_Y - 9, known == chosen.finds().size() ? GOLD : MUTED, false);
        for (int i = 0; i < Math.min(COLUMNS, chosen.finds().size()); i++) {
            Area.Find find = chosen.finds().get(i);
            int cellX = x + i * 18;
            int cellY = topPos + FINDS_Y;
            boolean have = gate.found(chosen, find);
            inset(g, cellX + 1, cellY, 16, 16);
            g.renderFakeItem(find.stack(), cellX + 1, cellY);
            if (!have) {
                g.pose().pushPose();
                g.pose().translate(0, 0, 200);
                g.fill(cellX + 1, cellY, cellX + 17, cellY + 16, 0xA8101317);
                g.pose().popPose();
            }
        }
    }

    private void step(GuiGraphics g, String sign, int x, int y, boolean possible, int mouseX, int mouseY) {
        g.fill(x, y - 1, x + 16, y + 11, possible && inside(mouseX, mouseY, x, y - 1, 16, 12) ? 0xFFFFFFFF : EDGE);
        g.fill(x + 1, y, x + 15, y + 10, 0xFF3A424B);
        g.drawCenteredString(font, sign, x + 8, y + 1, possible ? TEXT : 0xFF59636D);
    }

    // ---------------------------------------------------------------- Bedienung

    private static boolean inside(double mouseX, double mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseY >= y && mouseX < x + width && mouseY < y + height;
    }

    private int hoveredButton(double mouseX, double mouseY) {
        for (int i = 0; i < BUTTONS.length; i++) {
            if (inside(mouseX, mouseY, leftPos + BUTTON_X, buttonY(i), BUTTON_WIDTH, BUTTON_HEIGHT)) {
                return i;
            }
        }
        return -1;
    }

    @Nullable
    private GatePayload.Row hoveredLoot(double mouseX, double mouseY) {
        int x = leftPos + RIGHT_X;
        int y = topPos + GRID_Y;
        if (showAreas || !inside(mouseX, mouseY, x, y, COLUMNS * 17, ROWS * 18)) {
            return null;
        }
        int index = ((int) mouseX - x) / 17 + (((int) mouseY - y) / 18 + lootScroll) * COLUMNS;
        return index < menu.loot().size() ? menu.loot().get(index) : null;
    }

    @Nullable
    private Area.Active hoveredArea(double mouseX, double mouseY) {
        List<Area.Active> listed = listed();
        if (!showAreas || !inside(mouseX, mouseY, leftPos + RIGHT_X, topPos + LIST_Y, RIGHT_WIDTH, listed.size() * LIST_ROW)) {
            return null;
        }
        return listed.get(((int) mouseY - topPos - LIST_Y) / LIST_ROW);
    }

    @Nullable
    private Area.Find hoveredFind(double mouseX, double mouseY) {
        Area.Active chosen = gate.chosenArea();
        if (!showAreas || chosen == null || chosen.area().world() != world
                || !inside(mouseX, mouseY, leftPos + RIGHT_X, topPos + FINDS_Y, 18 * Math.min(COLUMNS, chosen.finds().size()), 17)) {
            return null;
        }
        return chosen.finds().get(((int) mouseX - leftPos - RIGHT_X) / 18);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int hovered = hoveredButton(mouseX, mouseY);
        if (hovered >= 0) {
            clickSound();
            switch (hovered) {
                case 0 -> press(GateMenu.BUTTON_GO);
                case 1 -> showAreas = !showAreas;
                case 2 -> press(GateMenu.BUTTON_REPEAT);
                default -> press(GateMenu.BUTTON_OUTPUT);
            }
            return true;
        }
        GatePayload.Row row = hoveredLoot(mouseX, mouseY);
        if (row != null && menu.getCarried().isEmpty()) {
            int action = button == GLFW.GLFW_MOUSE_BUTTON_RIGHT ? LootClickPayload.TOGGLE_IGNORED
                    : hasShiftDown() ? LootClickPayload.TAKE_TO_INVENTORY : LootClickPayload.TAKE;
            PacketDistributor.sendToServer(new LootClickPayload(menu.containerId, row.item(), action));
            return true;
        }
        if (showAreas) {
            int x = leftPos + RIGHT_X;
            for (Area.World tab : Area.World.values()) {
                if (inside(mouseX, mouseY, x + tab.ordinal() * (TAB_WIDTH + 2), topPos + TAB_Y, TAB_WIDTH, TAB_HEIGHT)) {
                    world = tab;
                    clickSound();
                    return true;
                }
            }
            Area.Active area = hoveredArea(mouseX, mouseY);
            if (area != null) {
                if (gate.unlocked(area)) {
                    clickSound();
                    press(GateMenu.BUTTON_AREA + areas.indexOf(area));
                }
                return true;
            }
            Area.Active chosen = gate.chosenArea();
            if (chosen != null && chosen.area().world() == world && inside(mouseX, mouseY, x, topPos + STAGE_Y - 1, RIGHT_WIDTH, 12)) {
                boolean less = mouseX < x + 16;
                if (less || mouseX >= x + RIGHT_WIDTH - 16) {
                    clickSound();
                    press(less ? GateMenu.BUTTON_LESS : GateMenu.BUTTON_MORE);
                }
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (!showAreas && inside(mouseX, mouseY, leftPos + RIGHT_X, topPos + GRID_Y, RIGHT_WIDTH, ROWS * 18)) {
            lootScroll -= (int) Math.signum(scrollY);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(font, gate.hasGolem() ? gate.displayGolemName() : title, 9, 5, TEXT, false);
        if (!gate.hasGolem()) {
            return;
        }
        Component level = text("level", gate.level());
        g.drawString(font, level, VIEW_X + VIEW_WIDTH - font.width(level), 5, 0xFF8FE3F5, false);
        Area.Active area = shownArea();
        if (area != null) {
            Component where = away() ? text("status.away", area.title(), gate.tripStage())
                    : text(gate.phase() == GateBlockEntity.Phase.LEAVING ? "status.leaving"
                            : gate.health() < gate.maxHealth() * 0.95 ? "status.resting" : "status.ready");
            g.drawString(font, where, imageWidth - 9 - font.width(where), 5, MUTED, false);
        }
    }

    // ---------------------------------------------------------------- Erklärungen

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        RenderSystem.enableDepthTest();
        renderTooltip(g, mouseX, mouseY);
        if (!menu.getCarried().isEmpty()) {
            return;
        }
        int button = hoveredButton(mouseX, mouseY);
        GatePayload.Row row = hoveredLoot(mouseX, mouseY);
        Area.Active area = hoveredArea(mouseX, mouseY);
        Area.Find find = hoveredFind(mouseX, mouseY);
        if (button >= 0) {
            hint(g, text("hint.button." + BUTTONS[button]), mouseX, mouseY);
        } else if (row != null) {
            List<Component> lines = new ArrayList<>(getTooltipFromItem(minecraft, row.item()));
            lines.add(text("loot.count", String.format(Locale.GERMANY, "%,d", row.count())).copy().withStyle(ChatFormatting.GOLD));
            lines.add(text(row.ignored() ? "loot.ignored" : "loot.keep").copy().withStyle(ChatFormatting.GRAY));
            g.renderComponentTooltip(font, lines, mouseX, mouseY);
        } else if (area != null) {
            g.renderTooltip(font, areaTooltip(area), mouseX, mouseY);
        } else if (find != null) {
            findTooltip(g, find, mouseX, mouseY);
        } else if (inside(mouseX, mouseY, leftPos + VIEW_X, topPos + LOG_Y, VIEW_WIDTH, 24) && !gate.log().isEmpty()) {
            g.renderComponentTooltip(font, gate.log(), mouseX, mouseY);
        } else if (inside(mouseX, mouseY, leftPos + VIEW_X, topPos + 144, VIEW_WIDTH, 7) && gate.hasGolem()) {
            int level = gate.level();
            hint(g, level >= GolemMath.MAX_LEVEL ? text("level.max") : text("level.next", number(GolemMath.experienceFor(level + 1) - gate.experience()), level + 1),
                    mouseX, mouseY);
        } else if (hoveredSlot != null && !hoveredSlot.hasItem() && hoveredSlot.index < GateBlockEntity.SLOTS) {
            int index = hoveredSlot.index;
            String key = index < GateBlockEntity.WEAPON ? "armor" : index == GateBlockEntity.WEAPON ? "weapon" : index == GateBlockEntity.OFFHAND ? "offhand"
                    : index == GateBlockEntity.BODY ? "body" : index < GateBlockEntity.FIRST_SUPPLY ? "rune" : "supply";
            hint(g, key.equals("rune") && index - GateBlockEntity.FIRST_RUNE >= GolemMath.runeSlots(gate.level())
                    ? text("hint.slot.locked", GolemMath.runeSlotLevel(index - GateBlockEntity.FIRST_RUNE)) : text("hint.slot." + key), mouseX, mouseY);
        }
    }

    private void hint(GuiGraphics g, Component line, int mouseX, int mouseY) {
        g.renderTooltip(font, font.split(line, 190), mouseX, mouseY);
    }

    private List<FormattedCharSequence> areaTooltip(Area.Active area) {
        List<Component> lines = new ArrayList<>();
        lines.add(area.title().copy().withStyle(ChatFormatting.WHITE));
        if (!gate.unlocked(area)) {
            lines.add(text("area.needs", Area.Active.title(area.area().requires().orElseThrow()), area.area().requiresStage()).copy().withStyle(ChatFormatting.RED));
        } else {
            GolemMath.Outlook outlook = menu.outlook(areas.indexOf(area));
            if (outlook != null) {
                String name = outlook.name().toLowerCase(Locale.ROOT);
                lines.add(text("outlook." + name, gate.stage(area)).copy().withStyle(outlook == GolemMath.Outlook.SAFE ? ChatFormatting.GREEN
                        : outlook == GolemMath.Outlook.RISKY ? ChatFormatting.GOLD : ChatFormatting.RED));
            }
        }
        lines.add(text("area.mobs", area.mobs().stream().map(m -> m.type().orElseThrow().getDescription().getString()).distinct()
                .collect(Collectors.joining(", "))).copy().withStyle(ChatFormatting.GRAY));
        lines.add(text("area.leader", area.area().leader().type().orElseThrow().getDescription()).copy().withStyle(ChatFormatting.GRAY));
        Area.Hazard hazard = area.area().hazard();
        if (hazard != Area.Hazard.NONE && gate.hasGolem()) {
            boolean safe = gate.stats().safeFrom().contains(hazard);
            lines.add(text("hazard." + hazard.getSerializedName()).copy().append(safe ? text("hazard.safe") : Component.empty())
                    .withStyle(safe ? ChatFormatting.GREEN : ChatFormatting.YELLOW));
        }
        if (gate.complete(area)) {
            lines.add(text("area.complete").copy().withStyle(ChatFormatting.GOLD));
        }
        List<FormattedCharSequence> split = new ArrayList<>();
        lines.forEach(line -> split.addAll(font.split(line, 200)));
        return split;
    }

    private void findTooltip(GuiGraphics g, Area.Find find, int mouseX, int mouseY) {
        Area.Active chosen = gate.chosenArea();
        if (chosen == null) {
            return;
        }
        List<Component> lines = new ArrayList<>(getTooltipFromItem(minecraft, find.stack()));
        double chance = find.chance() * GolemMath.stageFinds(gate.stage(chosen)) * GolemMath.luck(gate.rune(Rune.LUCK)) * 100;
        lines.add(text("find.chance", decimal(chance)).copy().withStyle(ChatFormatting.GOLD));
        lines.add(text(gate.found(chosen, find) ? "find.known" : "find.unknown").copy().withStyle(ChatFormatting.GRAY));
        g.renderComponentTooltip(font, lines, mouseX, mouseY);
    }

    // ---------------------------------------------------------------- Zahlen

    private static String decimal(double value) {
        return String.format(Locale.GERMANY, value >= 100 || Math.abs(value - Math.rint(value)) < 0.05 ? "%.0f" : "%.1f", value);
    }

    private static String number(double value) {
        String[] units = {"", " k", " M", " G", " T"};
        int unit = 0;
        while (value >= 10_000 && unit < units.length - 1) {
            value /= 1000;
            unit++;
        }
        return decimal(value) + units[unit];
    }

    private static String shortNumber(long value) {
        return value < 10_000 ? Long.toString(value) : number(value).replaceAll(",.*? | ", "");
    }
}
