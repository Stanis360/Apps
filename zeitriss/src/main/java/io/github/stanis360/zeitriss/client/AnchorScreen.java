package io.github.stanis360.zeitriss.client;

import com.mojang.blaze3d.systems.RenderSystem;
import io.github.stanis360.zeitriss.ModContent;
import io.github.stanis360.zeitriss.block.AnchorBlockEntity;
import io.github.stanis360.zeitriss.item.LoopData;
import io.github.stanis360.zeitriss.item.UpgradeType;
import io.github.stanis360.zeitriss.logic.RiftMath;
import io.github.stanis360.zeitriss.menu.AnchorMenu;
import io.github.stanis360.zeitriss.net.EpochsPayload;
import io.github.stanis360.zeitriss.net.StoreClickPayload;
import io.github.stanis360.zeitriss.net.StorePayload;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

public final class AnchorScreen extends AbstractContainerScreen<AnchorMenu> {
    enum Tab { HAUL, STORE, EPOCH, LOOPS }

    private static final int BACKGROUND = 0xFF1B1626;
    private static final int PANEL = 0xFF110D1A;
    private static final int SLOT = 0xFF0B0812;
    private static final int SLOT_EDGE = 0xFF4E4364;
    private static final int BRASS = 0xFFC9963F;
    private static final int BRASS_LIGHT = 0xFFFFE0A0;
    private static final int TEXT = 0xFFF2ECFA;
    private static final int MUTED = 0xFFADA2C4;
    private static final int GOLD = 0xFFFFD66B;
    private static final int GOOD = 0xFF6BE08A;
    private static final int WARN = 0xFFFF8A6B;
    private static final int ENERGY = 0xFFFF9F3D;

    private static final int LEFT_X = 8;
    private static final int LEFT_WIDTH = 130;
    private static final int PICTURE_Y = 19;
    private static final int PICTURE_HEIGHT = 84;
    private static final int TOGGLE_Y = 135;
    private static final int TOGGLE_HEIGHT = 16;
    private static final int RIGHT_X = 146;
    private static final int RIGHT_WIDTH = 164;
    private static final int TAB_Y = 19;
    private static final int TAB_WIDTH = 41;
    private static final int COLUMNS = 8;
    private static final int GRID_BOTTOM = 151;
    private static final int SWITCH_Y = 198;
    private static final int SWITCH_WIDTH = 58;
    private static final int SWITCH_HEIGHT = 15;
    private static final String[] SLOT_HINTS = {"frame", "clockwork", "pull", "depth", "fortune", "net", "catcher", "fuel", "igniter"};
    /** Bleibt beim nächsten Öffnen erhalten. */
    private static Tab tab = Tab.HAUL;

    private final AnchorBlockEntity anchor;
    private final ItemStack[] ghosts;
    private final List<Region> regions = new ArrayList<>();
    private int scroll;
    private int rows;

    /** Fläche, über der ein Hinweis erscheint oder die auf Klicks reagiert. */
    private record Region(int x, int y, int width, int height, List<Component> tooltip, @Nullable IntConsumer click) {
        boolean contains(double mouseX, double mouseY) {
            return mouseX >= x && mouseY >= y && mouseX < x + width && mouseY < y + height;
        }
    }

    public AnchorScreen(AnchorMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        anchor = menu.anchor;
        imageWidth = AnchorMenu.WIDTH;
        imageHeight = AnchorMenu.HEIGHT;
        ghosts = new ItemStack[] {ModContent.FRAMES.getFirst().toStack(), ModContent.CLOCKWORK.toStack(), ModContent.PULL.toStack(), ModContent.DEPTH.toStack(),
                ModContent.FORTUNE.toStack(), ModContent.NET.toStack(), ModContent.CATCHER.toStack(), new ItemStack(Items.CHARCOAL), ModContent.IGNITER.toStack()};
    }

    static void showTab(Tab wanted) {
        tab = wanted;
    }

    @Override
    protected void init() {
        super.init();
        addRenderableWidget(new Dial(topPos + 106, RiftMath.MIN_OPENING, RiftMath.MAX_OPENING, anchor.opening(), 0, "opening",
                value -> value <= RiftMath.FREE_OPENING ? GOOD : ENERGY));
        addRenderableWidget(new Dial(topPos + 120, RiftMath.MIN_THRESHOLD, RiftMath.MAX_THRESHOLD, anchor.threshold(), AnchorMenu.BUTTON_THRESHOLD, "threshold",
                RiftHud::danger));
    }

    private final class Dial extends AbstractSliderButton {
        private final int min;
        private final int max;
        private final int button;
        private final String key;
        private final IntFunction<Integer> color;
        private int sent;

        Dial(int y, int min, int max, int value, int button, String key, IntFunction<Integer> color) {
            super(leftPos + LEFT_X, y, LEFT_WIDTH, 12, Component.empty(), (value - min) / (double) (max - min));
            this.min = min;
            this.max = max;
            this.button = button;
            this.key = key;
            this.color = color;
            sent = value;
            updateMessage();
        }

        private int setting() {
            return (int) Math.round(min + value * (max - min));
        }

        @Override
        public void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            boolean idle = key.equals("threshold") && anchor.upgrades(UpgradeType.CLOCKWORK) == 0;
            int x = getX();
            int y = getY();
            int tone = color.apply(setting());
            g.fill(x, y, x + width, y + height, isHoveredOrFocused() ? BRASS_LIGHT : SLOT_EDGE);
            g.fill(x + 1, y + 1, x + width - 1, y + height - 1, PANEL);
            int handle = x + 1 + (int) ((width - 5) * value);
            g.fill(x + 1, y + 1, handle, y + height - 1, idle ? 0xFF2A2438 : 0x60000000 | tone & 0xFFFFFF);
            g.fill(handle, y + 1, handle + 3, y + height - 1, idle ? 0xFF6A6080 : tone);
            g.drawCenteredString(font, getMessage(), x + width / 2, y + 2, idle ? 0xFF7D7394 : TEXT);
            regions.add(new Region(x, y, width, height, List.of(Component.translatable("gui.zeitriss." + key + ".hint")), null));
        }

        @Override
        protected void updateMessage() {
            setMessage(Component.translatable("gui.zeitriss." + key, setting()));
        }

        @Override
        protected void applyValue() {
            if (setting() != sent) {
                sent = setting();
                press(button + sent);
            }
        }
    }

    private void press(int button) {
        if (minecraft != null && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, button);
        }
    }

    // ---------------------------------------------------------------- Zeichnen

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        regions.clear();
        int x = leftPos;
        int y = topPos;
        g.fill(x - 1, y - 1, x + imageWidth + 1, y + imageHeight + 1, 0xFF0A0710);
        g.fill(x, y, x + imageWidth, y + imageHeight, BRASS);
        g.fill(x + 1, y + 1, x + imageWidth - 1, y + imageHeight - 1, 0xFF6E4E1E);
        g.fill(x + 2, y + 2, x + imageWidth - 2, y + imageHeight - 2, BACKGROUND);
        for (int corner = 0; corner < 4; corner++) {
            int cx = corner % 2 == 0 ? x + 3 : x + imageWidth - 6;
            int cy = corner < 2 ? y + 3 : y + imageHeight - 6;
            g.fill(cx, cy, cx + 3, cy + 3, BRASS);
            g.fill(cx, cy, cx + 1, cy + 1, BRASS_LIGHT);
        }
        for (Slot slot : menu.slots) {
            slot(g, slot);
        }
        picture(g, partialTick, mouseX, mouseY);
        toggleButton(g, mouseX, mouseY);
        tabs(g, mouseX, mouseY);
        switchButton(g, 0, "auto", anchor.auto(), anchor.upgrades(UpgradeType.CLOCKWORK) > 0, AnchorMenu.BUTTON_AUTO, mouseX, mouseY);
        switchButton(g, 1, "best", anchor.keepBest(), RiftMath.loopSlots(anchor.tier()) > 0, AnchorMenu.BUTTON_BEST, mouseX, mouseY);
        Component turns = Component.translatable("gui.zeitriss.turns", anchor.turns(), RiftMath.MAX_TURNS);
        small(g, turns, leftPos + AnchorMenu.UPGRADE_X, topPos + AnchorMenu.INVENTORY_Y + 64, anchor.turns() > 0 ? GOLD : MUTED);
        region(AnchorMenu.UPGRADE_X, AnchorMenu.INVENTORY_Y + 62, 60, 10, "turns.hint");
        switch (tab) {
            case HAUL -> haul(g, partialTick, mouseX, mouseY);
            case STORE -> store(g, mouseX, mouseY);
            case EPOCH -> finds(g, mouseX, mouseY);
            case LOOPS -> loops(g);
        }
    }

    private void slot(GuiGraphics g, Slot slot) {
        int x = leftPos + slot.x;
        int y = topPos + slot.y;
        int loop = slot.index - AnchorBlockEntity.FIRST_LOOP_SLOT;
        boolean machine = slot.index < AnchorBlockEntity.SLOTS;
        boolean locked = machine && loop >= RiftMath.loopSlots(anchor.tier());
        g.fill(x - 1, y - 1, x + 17, y + 17, locked ? 0xFF332C42 : machine ? 0xFF8A6A34 : SLOT_EDGE);
        g.fill(x, y, x + 16, y + 16, SLOT);
        if (slot.hasItem()) {
            return;
        }
        if (locked) {
            lock(g, x + 5, y + 4, 0xFF5C5274);
        } else if (machine) {
            g.renderFakeItem(loop < 0 ? ghosts[slot.index] : ModContent.SPOOL.toStack(), x, y);
            shade(g, x, y, 0xB80B0812);
        }
    }

    private static void lock(GuiGraphics g, int x, int y, int color) {
        g.renderOutline(x + 1, y, 4, 4, color);
        g.fill(x, y + 3, x + 6, y + 8, color);
    }

    private static void shade(GuiGraphics g, int x, int y, int color) {
        g.pose().pushPose();
        g.pose().translate(0, 0, 200);
        g.fill(x, y, x + 16, y + 16, color);
        g.pose().popPose();
    }

    /** Die Epoche als Bild, mit Pfeilen zum Blättern. */
    private void picture(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = leftPos + LEFT_X;
        int y = topPos + PICTURE_Y;
        int tint = 0xFF000000 | anchor.epochColor();
        g.fill(x, y, x + LEFT_WIDTH, y + PICTURE_HEIGHT, anchor.isOpen() ? tint : BRASS);
        ResourceLocation id = anchor.epochId();
        ResourceLocation picture = id.withPath(p -> "textures/gui/epoch/" + p + ".png");
        int w = LEFT_WIDTH - 2;
        int h = PICTURE_HEIGHT - 2;
        if (minecraft != null && minecraft.getResourceManager().getResource(picture).isPresent()) {
            // Leichtes Schwenken, damit das Bild lebt.
            float sway = anchor.isOpen() ? 3 * Mth.sin((minecraft.level.getGameTime() % 24000 + partialTick) * 0.03f) : 0;
            g.enableScissor(x + 1, y + 1, x + 1 + w, y + 1 + h);
            g.pose().pushPose();
            g.pose().translate(sway, 0, 0);
            g.blit(picture, x - 3, y - 1, w + 8, h + 5, 0, 0, 272, 174, 272, 174);
            g.pose().popPose();
            g.disableScissor();
        } else {
            g.fillGradient(x + 1, y + 1, x + 1 + w, y + 1 + h, 0xFF14101E, tint);
        }
        if (!anchor.epochOpen()) {
            g.fill(x + 1, y + 1, x + 1 + w, y + 1 + h, 0xB0100C18);
            lock(g, x + LEFT_WIDTH / 2 - 3, y + 26, GOLD);
            int line = y + 38;
            for (var text : font.split(Component.translatable("gui.zeitriss.locked", previousName()), w - 24)) {
                g.drawCenteredString(font, text, x + LEFT_WIDTH / 2, line, TEXT);
                line += 10;
            }
        }
        g.fillGradient(x + 1, y + PICTURE_HEIGHT - 26, x + 1 + w, y + PICTURE_HEIGHT - 1, 0x00000000, 0xE0000000);
        g.drawCenteredString(font, name(id), x + LEFT_WIDTH / 2, y + PICTURE_HEIGHT - 12, tint);
        if (!anchor.isOpen()) {
            int index = anchor.epochIndex();
            arrow(g, x + 3, "<", index > 0, index - 1, mouseX, mouseY);
            arrow(g, x + LEFT_WIDTH - 15, ">", index + 1 < menu.epochs().size() && menu.epochs().get(index + 1).minTier() <= anchor.tier(), index + 1, mouseX, mouseY);
        } else if (anchor.starved()) {
            g.drawCenteredString(font, Component.translatable("gui.zeitriss.starved"), x + LEFT_WIDTH / 2, y + 4, WARN);
        }
    }

    private void arrow(GuiGraphics g, int x, String sign, boolean possible, int target, int mouseX, int mouseY) {
        int y = topPos + PICTURE_Y + 34;
        boolean exists = target >= 0 && target < menu.epochs().size();
        if (!exists) {
            return;
        }
        boolean hover = possible && inside(mouseX, mouseY, x, y, 12, 16);
        g.fill(x, y, x + 12, y + 16, hover ? BRASS_LIGHT : possible ? BRASS : SLOT_EDGE);
        g.fill(x + 1, y + 1, x + 11, y + 15, PANEL);
        g.drawCenteredString(font, sign, x + 6, y + 4, possible ? TEXT : 0xFF6A6080);
        List<Component> tip = possible ? List.of(name(menu.epochs().get(target).id()))
                : List.of(name(menu.epochs().get(target).id()), Component.translatable("gui.zeitriss.needs_tier", menu.epochs().get(target).minTier()).withStyle(ChatFormatting.RED));
        regions.add(new Region(x, y, 12, 16, tip, possible ? button -> press(AnchorMenu.BUTTON_EPOCH + target) : null));
    }

    private void toggleButton(GuiGraphics g, int mouseX, int mouseY) {
        int x = leftPos + LEFT_X;
        int y = topPos + TOGGLE_Y;
        boolean open = anchor.isOpen();
        boolean resting = !open && anchor.rest() > 0;
        boolean possible = open || !resting && anchor.epochOpen();
        boolean hover = possible && inside(mouseX, mouseY, x, y, LEFT_WIDTH, TOGGLE_HEIGHT);
        int tone = !possible ? SLOT_EDGE : open ? GOOD : BRASS;
        g.fill(x, y, x + LEFT_WIDTH, y + TOGGLE_HEIGHT, hover ? 0xFFFFFFFF : tone);
        g.fill(x + 1, y + 1, x + LEFT_WIDTH - 1, y + TOGGLE_HEIGHT - 1, !possible ? PANEL : open ? 0xFF1E4A2C : 0xFF4A3514);
        Component text = resting ? Component.translatable("gui.zeitriss.resting", (anchor.rest() + 19) / 20)
                : Component.translatable(!open ? "gui.zeitriss.open" : anchor.armed() ? "gui.zeitriss.secure_armed" : "gui.zeitriss.secure");
        g.drawCenteredString(font, text, x + LEFT_WIDTH / 2, y + 4, possible ? TEXT : MUTED);
        regions.add(new Region(x, y, LEFT_WIDTH, TOGGLE_HEIGHT, List.of(Component.translatable(open ? "gui.zeitriss.secure.hint" : "gui.zeitriss.open.hint")),
                possible ? button -> press(AnchorMenu.BUTTON_TOGGLE) : null));
    }

    private void tabs(GuiGraphics g, int mouseX, int mouseY) {
        for (Tab each : Tab.values()) {
            int x = leftPos + RIGHT_X + each.ordinal() * TAB_WIDTH;
            int y = topPos + TAB_Y;
            boolean on = each == tab;
            boolean hover = inside(mouseX, mouseY, x, y, TAB_WIDTH - 1, 13);
            g.fill(x, y, x + TAB_WIDTH - 1, y + 13, on ? 0xFF4A3514 : PANEL);
            g.fill(x, y + 12, x + TAB_WIDTH - 1, y + 13, on ? BRASS_LIGHT : hover ? BRASS : SLOT_EDGE);
            Component label = Component.translatable("gui.zeitriss.tab." + each.name().toLowerCase(Locale.ROOT));
            float scale = Math.min(1, (TAB_WIDTH - 5f) / font.width(label));
            g.pose().pushPose();
            g.pose().translate(x + TAB_WIDTH / 2f - 0.5f, y + 2 + 4 * (1 - scale), 0);
            g.pose().scale(scale, scale, 1);
            g.drawCenteredString(font, label, 0, 0, on ? TEXT : MUTED);
            g.pose().popPose();
            regions.add(new Region(x, y, TAB_WIDTH - 1, 13, List.of(), button -> {
                tab = each;
                scroll = 0;
            }));
        }
    }

    private void switchButton(GuiGraphics g, int index, String key, boolean on, boolean possible, int button, int mouseX, int mouseY) {
        int x = leftPos + AnchorMenu.LOOP_X - 1;
        int y = topPos + SWITCH_Y + index * (SWITCH_HEIGHT + 2);
        boolean hover = possible && inside(mouseX, mouseY, x, y, SWITCH_WIDTH, SWITCH_HEIGHT);
        g.fill(x, y, x + SWITCH_WIDTH, y + SWITCH_HEIGHT, hover ? BRASS_LIGHT : possible ? BRASS : SLOT_EDGE);
        g.fill(x + 1, y + 1, x + SWITCH_WIDTH - 1, y + SWITCH_HEIGHT - 1, on && possible ? 0xFF4A3514 : PANEL);
        g.fill(x + 4, y + 5, x + 9, y + 10, !possible ? 0xFF332C42 : on ? GOOD : 0xFF5A3434);
        g.drawString(font, Component.translatable("gui.zeitriss." + key), x + 12, y + 4, possible ? TEXT : 0xFF6A6080, false);
        regions.add(new Region(x, y, SWITCH_WIDTH, SWITCH_HEIGHT, List.of(Component.translatable("gui.zeitriss." + key + ".hint")), possible ? b -> press(button) : null));
    }

    // ---------------------------------------------------------------- Reiter

    private void haul(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        float depth = anchor.view.depth(partialTick);
        float unrest = anchor.view.instability(partialTick);
        boolean relic = depth >= RiftMath.RELIC_DEPTH;
        bar(g, 36, Component.translatable("gui.zeitriss.depth", (int) depth), Component.translatable("gui.zeitriss.rate", number(anchor.blockRate() * 60)),
                depth / RiftMath.RELIC_DEPTH, relic ? GOLD : 0xFF000000 | anchor.epochColor(), "depth.hint");
        bar(g, 50, Component.translatable("gui.zeitriss.instability", (int) unrest), Component.translatable("gui.zeitriss.pylons", anchor.pylons().size(), RiftMath.MAX_STABILIZERS),
                unrest / 100, RiftHud.danger(unrest), "instability.hint");
        // Weißer Strich dort, wo das Uhrwerk von selbst sichert.
        if (anchor.automatic() && !anchor.armed()) {
            int mark = leftPos + RIGHT_X + RIGHT_WIDTH * anchor.threshold() / 100;
            g.fill(mark, topPos + 58, mark + 1, topPos + 63, 0xFFFFFFFF);
        }
        bar(g, 64, Component.translatable("gui.zeitriss.energy", number(anchor.energy())), Component.translatable("gui.zeitriss.use", number(anchor.energyRate())),
                anchor.energy() / (double) anchor.energyCapacity(), ENERGY, "energy.hint");
        grid(g, menu.rows(true), 79, false, anchor.isOpen() ? "gui.zeitriss.haul.wait" : "gui.zeitriss.haul.empty", mouseX, mouseY);
    }

    private void store(GuiGraphics g, int mouseX, int mouseY) {
        small(g, Component.translatable("gui.zeitriss.store.limit", number(RiftMath.storagePerType(anchor.tier()))), leftPos + RIGHT_X, topPos + 36, MUTED);
        region(RIGHT_X, 34, RIGHT_WIDTH, 9, "store.limit.hint");
        grid(g, menu.rows(false), 43, true, "gui.zeitriss.store.empty", mouseX, mouseY);
    }

    private void bar(GuiGraphics g, int y, Component label, Component right, double fraction, int color, String hint) {
        int x = leftPos + RIGHT_X;
        g.drawString(font, label, x, topPos + y, TEXT, false);
        g.drawString(font, right, x + RIGHT_WIDTH - font.width(right), topPos + y, MUTED, false);
        int top = topPos + y + 9;
        g.fill(x, top, x + RIGHT_WIDTH, top + 3, SLOT);
        g.fill(x, top, x + (int) (RIGHT_WIDTH * Mth.clamp(fraction, 0, 1)), top + 3, color);
        region(RIGHT_X, y, RIGHT_WIDTH, 13, hint);
    }

    /** Raster bis zum unteren Rand. Rechts bleibt Platz für den Rollbalken. */
    private void grid(GuiGraphics g, List<StorePayload.Row> items, int y, boolean clickable, String empty, int mouseX, int mouseY) {
        cells(g, y, items.size(), mouseX, mouseY, (index, cell) -> {
            StorePayload.Row row = items.get(index);
            g.renderItem(row.item(), cell.x, cell.y);
            g.pose().pushPose();
            g.pose().translate(0, 0, 250);
            if (row.dropped()) {
                g.fill(cell.x, cell.y, cell.x + 16, cell.y + 16, 0x90A01818);
            } else if (row.count() == 0) {
                g.fill(cell.x, cell.y, cell.x + 16, cell.y + 16, 0xB00B0812);
            }
            if (row.count() > 0) {
                amount(g, row.count(), cell.x, cell.y);
            }
            g.pose().popPose();
            List<Component> lines = new ArrayList<>(getTooltipFromItem(minecraft, row.item()));
            lines.add(Component.translatable("gui.zeitriss.count", String.format(Locale.GERMANY, "%,d", row.count())).withStyle(ChatFormatting.GOLD));
            if (clickable) {
                lines.add(Component.translatable(row.dropped() ? "gui.zeitriss.dropped" : "gui.zeitriss.kept").withStyle(ChatFormatting.GRAY));
            }
            regions.add(new Region(cell.x - 1, cell.y - 1, 18, 18, lines, clickable ? button -> clickRow(row, button) : null));
        });
        if (items.isEmpty()) {
            int middle = topPos + (y + GRID_BOTTOM) / 2;
            var lines = font.split(Component.translatable(empty), COLUMNS * 18 - 24);
            g.fill(leftPos + RIGHT_X + 6, middle - lines.size() * 5 - 4, leftPos + RIGHT_X + COLUMNS * 18 - 6, middle + lines.size() * 5 + 3, PANEL);
            for (int i = 0; i < lines.size(); i++) {
                g.drawCenteredString(font, lines.get(i), leftPos + RIGHT_X + COLUMNS * 9, middle - lines.size() * 5 + i * 10, MUTED);
            }
        }
    }

    private void clickRow(StorePayload.Row row, int button) {
        if (menu.getCarried().isEmpty()) {
            int action = button == GLFW.GLFW_MOUSE_BUTTON_RIGHT ? StoreClickPayload.TOGGLE_DROPPED
                    : hasShiftDown() ? StoreClickPayload.TAKE_TO_INVENTORY : StoreClickPayload.TAKE;
            PacketDistributor.sendToServer(new StoreClickPayload(menu.containerId, row.item(), action));
        }
    }

    private record Cell(int x, int y) {}

    private interface CellPainter {
        void paint(int index, Cell cell);
    }

    private void cells(GuiGraphics g, int y, int size, int mouseX, int mouseY, CellPainter painter) {
        rows = (GRID_BOTTOM - y) / 18;
        int total = (size + COLUMNS - 1) / COLUMNS;
        scroll = Mth.clamp(scroll, 0, Math.max(0, total - rows));
        for (int i = 0; i < COLUMNS * rows; i++) {
            int x = leftPos + RIGHT_X + i % COLUMNS * 18;
            int top = topPos + y + i / COLUMNS * 18;
            g.fill(x, top, x + 18, top + 18, SLOT_EDGE);
            g.fill(x + 1, top + 1, x + 17, top + 17, SLOT);
            int index = i + scroll * COLUMNS;
            if (index < size) {
                painter.paint(index, new Cell(x + 1, top + 1));
                if (inside(mouseX, mouseY, x, top, 18, 18)) {
                    renderSlotHighlight(g, x + 1, top + 1, 0);
                }
            }
        }
        int bar = leftPos + RIGHT_X + COLUMNS * 18 + 6;
        int height = rows * 18;
        g.fill(bar, topPos + y, bar + 8, topPos + y + height, SLOT);
        if (total > rows) {
            int length = Math.max(8, height * rows / total);
            int top = topPos + y + (height - length) * scroll / (total - rows);
            g.fill(bar + 1, top, bar + 7, top + length, BRASS);
        }
    }

    private void amount(GuiGraphics g, long count, int x, int y) {
        String text = count < 10_000 ? Long.toString(count) : number(count).replace(" ", "");
        float scale = 0.6f;
        g.pose().pushPose();
        g.pose().translate(x + 16.5f - font.width(text) * scale, y + 11, 0);
        g.pose().scale(scale, scale, 1);
        g.drawString(font, text, 0, 0, 0xFFFFFFFF, true);
        g.pose().popPose();
    }

    /** Alles, was in der gewählten Epoche liegt, nach Tiefe sortiert. */
    private void finds(GuiGraphics g, int mouseX, int mouseY) {
        int index = anchor.epochIndex();
        if (index >= menu.epochs().size()) {
            return;
        }
        EpochsPayload.View epoch = menu.epochs().get(index);
        int tier = anchor.tier() + (anchor.turns() > 0 && anchor.tier() == RiftMath.MAX_TIER ? 1 : 0);
        double sum = epoch.finds().stream().filter(f -> !f.filler() && f.minTier() <= tier).mapToDouble(EpochsPayload.Find::weight).sum();
        List<EpochsPayload.Find> finds = epoch.finds().stream().sorted(Comparator.comparing(EpochsPayload.Find::filler)
                .thenComparingDouble(EpochsPayload.Find::depth).thenComparing(Comparator.comparingDouble(EpochsPayload.Find::weight).reversed())).toList();
        small(g, Component.translatable("gui.zeitriss.finds"), leftPos + RIGHT_X, topPos + 36, MUTED);
        cells(g, 43, finds.size(), mouseX, mouseY, (i, cell) -> {
            EpochsPayload.Find find = finds.get(i);
            g.renderItem(find.icon(), cell.x, cell.y);
            boolean locked = find.minTier() > tier;
            boolean reached = anchor.isOpen() && anchor.depth() >= find.depth();
            if (locked) {
                shade(g, cell.x, cell.y, 0xC00B0812);
            }
            g.pose().pushPose();
            g.pose().translate(0, 0, 250);
            if (locked) {
                lock(g, cell.x + 5, cell.y + 4, WARN);
            } else if (find.depth() > 0) {
                g.pose().translate(cell.x + 16.5f - font.width(Integer.toString((int) find.depth())) * 0.6f, cell.y + 11, 0);
                g.pose().scale(0.6f, 0.6f, 1);
                g.drawString(font, Integer.toString((int) find.depth()), 0, 0, reached ? GOOD : 0xFFFFFFFF, true);
            }
            g.pose().popPose();
            List<Component> lines = new ArrayList<>();
            lines.add(find.icon().getHoverName());
            lines.add(Component.translatable("gui.zeitriss.find.depth", (int) find.depth()).withStyle(ChatFormatting.AQUA));
            if (find.minTier() > 1) {
                lines.add(Component.translatable(find.minTier() > RiftMath.MAX_TIER ? "gui.zeitriss.find.turning" : "gui.zeitriss.needs_tier", find.minTier())
                        .withStyle(locked ? ChatFormatting.RED : ChatFormatting.GREEN));
            }
            if (find.filler()) {
                lines.add(Component.translatable("gui.zeitriss.find.filler").withStyle(ChatFormatting.GRAY));
            } else if (!locked) {
                lines.add(Component.translatable("gui.zeitriss.find.share", String.format(Locale.GERMANY, "%.1f", 100 * find.weight() / sum)).withStyle(ChatFormatting.GRAY));
            }
            regions.add(new Region(cell.x - 1, cell.y - 1, 18, 18, lines, null));
        });
    }

    private void loops(GuiGraphics g) {
        int x = leftPos + RIGHT_X;
        int slots = RiftMath.loopSlots(anchor.tier());
        if (slots == 0) {
            int y = topPos + 48;
            for (var line : font.split(Component.translatable("gui.zeitriss.loops.locked"), RIGHT_WIDTH - 8)) {
                g.drawString(font, line, x + 4, y, MUTED, false);
                y += 11;
            }
            return;
        }
        small(g, Component.translatable("gui.zeitriss.loops.total", number(anchor.loopRate() * 60)), x, topPos + 36, GOLD);
        for (int i = 0; i < RiftMath.MAX_LOOPS; i++) {
            int y = topPos + 43 + i * 18;
            g.fill(x, y, x + RIGHT_WIDTH, y + 17, i < slots ? SLOT_EDGE : 0xFF2A2438);
            g.fill(x + 1, y + 1, x + RIGHT_WIDTH - 1, y + 16, PANEL);
            ItemStack stack = menu.getSlot(AnchorBlockEntity.FIRST_LOOP_SLOT + i).getItem();
            LoopData loop = stack.get(ModContent.LOOP.get());
            if (i >= slots) {
                lock(g, x + 6, y + 4, 0xFF5C5274);
                g.drawString(font, Component.translatable("gui.zeitriss.needs_tier", RiftMath.MAX_TIER), x + 22, y + 5, 0xFF6A6080, false);
            } else if (loop == null) {
                g.drawString(font, Component.translatable(stack.isEmpty() ? "gui.zeitriss.loops.free" : "gui.zeitriss.loops.blank"), x + 22, y + 5, MUTED, false);
                if (!stack.isEmpty()) {
                    g.renderItem(stack, x + 2, y + 1);
                }
            } else {
                g.renderItem(stack, x + 2, y + 1);
                float layers = loop.layers() / (float) RiftMath.MAX_LAYERS;
                g.fill(x + 20, y + 14, x + 20 + (int) ((RIGHT_WIDTH - 22) * layers), y + 16, 0xFF000000 | loop.color());
                g.drawString(font, name(loop.epoch()), x + 22, y + 4, 0xFF000000 | loop.color(), false);
                Component rate = Component.translatable("gui.zeitriss.loops.row", loop.layers(), number(loop.rate() * RiftMath.LOOP_SPEED * 60));
                g.drawString(font, rate, x + RIGHT_WIDTH - 4 - font.width(rate), y + 4, TEXT, false);
                regions.add(new Region(x, y, RIGHT_WIDTH, 17, getTooltipFromItem(minecraft, stack), null));
            }
        }
    }

    // ---------------------------------------------------------------- Bedienung

    private static boolean inside(double mouseX, double mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseY >= y && mouseX < x + width && mouseY < y + height;
    }

    private void region(int x, int y, int width, int height, String hint) {
        regions.add(new Region(leftPos + x, topPos + y, width, height, List.of(Component.translatable("gui.zeitriss." + hint)), null));
    }

    @Nullable
    private Region hovered(double mouseX, double mouseY) {
        for (Region region : regions) {
            if (region.contains(mouseX, mouseY)) {
                return region;
            }
        }
        return null;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        Region region = hovered(mouseX, mouseY);
        if (region != null && region.click != null) {
            if (minecraft != null) {
                minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
            }
            region.click.accept(button);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    /** Der Container verschluckt sonst das Ziehen, bevor es beim Regler ankommt. */
    @Override
    public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        if (getFocused() instanceof Dial dial && isDragging() && button == 0) {
            return dial.mouseDragged(x, y, button, dx, dy);
        }
        return super.mouseDragged(x, y, button, dx, dy);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (inside(mouseX, mouseY, leftPos + RIGHT_X, topPos + TAB_Y, RIGHT_WIDTH, GRID_BOTTOM - TAB_Y)) {
            scroll -= (int) Math.signum(scrollY);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(font, title, 9, 7, BRASS_LIGHT, false);
        Component tier = Component.translatable("gui.zeitriss.tier", anchor.tier());
        g.drawString(font, tier, imageWidth - 9 - font.width(tier), 7, MUTED, false);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        RenderSystem.enableDepthTest();
        renderTooltip(g, mouseX, mouseY);
        if (!menu.getCarried().isEmpty()) {
            return;
        }
        Region region = hovered(mouseX, mouseY);
        if (region != null) {
            tooltip(g, region.tooltip, mouseX, mouseY);
        } else if (hoveredSlot != null && !hoveredSlot.hasItem() && hoveredSlot.index < AnchorBlockEntity.SLOTS) {
            int index = hoveredSlot.index;
            String key = index < SLOT_HINTS.length ? SLOT_HINTS[index]
                    : index - AnchorBlockEntity.FIRST_LOOP_SLOT < RiftMath.loopSlots(anchor.tier()) ? "loop" : "loop_locked";
            tooltip(g, List.of(Component.translatable("gui.zeitriss.slot." + key)), mouseX, mouseY);
        }
    }

    private void tooltip(GuiGraphics g, List<Component> lines, int mouseX, int mouseY) {
        if (!lines.isEmpty()) {
            g.renderTooltip(font, lines.stream().flatMap(line -> font.split(line, 190).stream()).toList(), mouseX, mouseY);
        }
    }

    // ---------------------------------------------------------------- Texte

    private static Component name(ResourceLocation epoch) {
        return Component.translatable(epoch.toLanguageKey("epoch"));
    }

    private Component previousName() {
        int index = anchor.epochIndex() - 1;
        return index >= 0 && index < menu.epochs().size() ? name(menu.epochs().get(index).id()) : Component.empty();
    }

    private void small(GuiGraphics g, Component text, int x, int y, int color) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(0.75f, 0.75f, 1);
        g.drawString(font, text, 0, 0, color, false);
        g.pose().popPose();
    }

    static String number(double value) {
        String[] units = {"", " k", " M", " G", " T"};
        int unit = 0;
        while (value >= 1000 && unit < units.length - 1) {
            value /= 1000;
            unit++;
        }
        boolean whole = value >= 100 || Math.abs(value - Math.rint(value)) < 0.05;
        return String.format(Locale.GERMANY, whole ? "%.0f" : "%.1f", value) + units[unit];
    }
}
