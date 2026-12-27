package io.github.stanis360.spiegelinsel.client;

import com.mojang.blaze3d.systems.RenderSystem;
import io.github.stanis360.spiegelinsel.ModContent;
import io.github.stanis360.spiegelinsel.Spiegelinsel;
import io.github.stanis360.spiegelinsel.block.MirrorBlockEntity;
import io.github.stanis360.spiegelinsel.item.UpgradeType;
import io.github.stanis360.spiegelinsel.logic.MirrorMath;
import io.github.stanis360.spiegelinsel.menu.MirrorMenu;
import io.github.stanis360.spiegelinsel.net.StoreClickPayload;
import io.github.stanis360.spiegelinsel.net.StoreListPayload;
import io.github.stanis360.spiegelinsel.reverse.Kind;
import io.github.stanis360.spiegelinsel.reverse.Reversal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

public final class MirrorScreen extends AbstractContainerScreen<MirrorMenu> {
    private static final ResourceLocation PICTURE = Spiegelinsel.id("textures/gui/mirror.png");
    private static final int BACKGROUND_TOP = 0xFF272145;
    private static final int BACKGROUND_BOTTOM = 0xFF151228;
    private static final int FRAME_DARK = 0xFF120E20;
    private static final int FRAME_TOP = 0xFFE8B648;
    private static final int FRAME_BOTTOM = 0xFF9C7CF0;
    private static final int PANEL = 0xFF131124;
    private static final int SLOT = 0xFF0D0B1A;
    private static final int SLOT_EDGE = 0xFF4B4478;
    private static final int TEXT = 0xFFF1F4FF;
    private static final int MUTED = 0xFFA9A4CC;
    private static final int CYAN = 0xFF8FF5EA;
    private static final int GOOD = 0xFF9BE58A;
    private static final int WARN = 0xFFFFA06B;
    private static final int OFF = 0xFF6B4456;
    private static final int SHIMMER_COLOR = 0xFFB79BFF;
    private static final int ENERGY_COLOR = 0xFFFFC53D;
    private static final int HOVER = 0xFFFFFFFF;

    private static final int LEFT_X = 8;
    private static final int LEFT_WIDTH = 126;
    private static final int PICTURE_Y = 20;
    private static final int PICTURE_HEIGHT = 60;
    private static final int KIND_Y = 84;
    private static final int KIND_WIDTH = 62;
    private static final int KIND_STEP = 19;
    private static final int SLIDER_Y = 184;
    private static final int BUTTON_Y = 201;
    private static final int SHARDS_WIDTH = 74;
    private static final int AUTO_WIDTH = 50;
    private static final int RIGHT_X = MirrorMenu.RIGHT_X;
    private static final int RIGHT_WIDTH = 162;
    private static final int ACTION_X = RIGHT_X + 23;
    private static final int ACTION_STEP = 20;
    private static final int PREVIEW_Y = 73;
    private static final int GRID_Y = 86;
    private static final int COLUMNS = 8;
    private static final int ROWS = 3;
    private static final String[] SLOT_HINTS = {"frame", "polish", "tempo", "gleam", "saving", "twin", "hand", "feed"};

    private final MirrorBlockEntity mirror;
    private final ItemStack[] ghosts;
    private int scroll;

    public MirrorScreen(MirrorMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        mirror = menu.mirror;
        imageWidth = MirrorMenu.WIDTH;
        imageHeight = MirrorMenu.HEIGHT;
        ghosts = new ItemStack[] {ModContent.FRAMES.getFirst().toStack(), ModContent.POLISH.toStack(), ModContent.TEMPO.toStack(), ModContent.GLEAM.toStack(),
                ModContent.SAVING.toStack(), ModContent.TWIN.toStack(), ItemStack.EMPTY, new ItemStack(Items.HOPPER)};
    }

    @Override
    protected void init() {
        super.init();
        addRenderableWidget(new ReturnSlider(leftPos + LEFT_X, topPos + SLIDER_Y));
    }

    private final class ReturnSlider extends AbstractSliderButton {
        private int sent = mirror.returnSetting();

        ReturnSlider(int x, int y) {
            super(x, y, LEFT_WIDTH, 14, Component.empty(), mirror.returnSetting() / (double) MirrorMath.MAX_RETURN_SETTING);
            setTooltip(Tooltip.create(Component.translatable("gui.spiegelinsel.return.hint")));
            updateMessage();
        }

        private int setting() {
            return (int) Math.round(value * MirrorMath.MAX_RETURN_SETTING);
        }

        @Override
        public void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            updateMessage();
            int x = getX();
            int y = getY();
            g.fill(x, y, x + width, y + height, isHoveredOrFocused() ? HOVER : SLOT_EDGE);
            g.fill(x + 1, y + 1, x + width - 1, y + height - 1, PANEL);
            g.fill(x + 1, y + 1, x + 1 + (int) ((width - 2) * value), y + height - 1, 0xFF2C6E78);
            int handle = x + 1 + (int) ((width - 6) * value);
            g.fill(handle, y + 1, handle + 4, y + height - 1, CYAN);
            g.drawCenteredString(font, getMessage(), x + width / 2, y + 3, TEXT);
        }

        @Override
        protected void updateMessage() {
            double share = MirrorMath.yield(mirror.tier(), mirror.upgrades(UpgradeType.POLISH), setting());
            setMessage(Component.translatable("gui.spiegelinsel.return", Math.round(share * 100)));
        }

        @Override
        protected void applyValue() {
            if (setting() != sent) {
                sent = setting();
                press(sent);
            }
        }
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

    // ---------------------------------------------------------------- Zeichnen

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        window(g);
        picture(g, mouseX, mouseY);
        for (int i = 0; i < Kind.COUNT; i++) {
            kind(g, Kind.values()[i], mouseX, mouseY);
        }
        for (Slot slot : menu.slots) {
            slot(g, slot);
        }
        button(g, LEFT_X, SHARDS_WIDTH, Component.translatable("gui.spiegelinsel.shards"), CYAN, false, mouseX, mouseY);
        button(g, LEFT_X + LEFT_WIDTH - AUTO_WIDTH, AUTO_WIDTH, Component.translatable("gui.spiegelinsel.auto." + (mirror.autoOutput() ? "on" : "off")), TEXT, mirror.autoOutput(), mouseX, mouseY);
        bars(g);
        actions(g, mouseX, mouseY);
        grid(g, mouseX, mouseY);
        String status = mirror.status().name().toLowerCase(Locale.ROOT);
        boolean fine = mirror.status() == MirrorBlockEntity.Status.WORKING || mirror.status() == MirrorBlockEntity.Status.IDLE;
        g.drawString(font, Component.translatable("gui.spiegelinsel.status." + status), leftPos + RIGHT_X, topPos + 144, fine ? GOOD : WARN, false);
    }

    /** Der Rahmen ist oben golden wie der Kern und geht nach unten in die Gegenfarbe über. */
    private void window(GuiGraphics g) {
        int right = leftPos + imageWidth;
        int bottom = topPos + imageHeight;
        g.fill(leftPos - 3, topPos - 3, right + 3, bottom + 3, FRAME_DARK);
        g.fillGradient(leftPos - 2, topPos - 2, right + 2, bottom + 2, FRAME_TOP, FRAME_BOTTOM);
        g.fill(leftPos - 1, topPos - 2, right + 1, topPos - 1, 0xFFFFF0B8);
        g.fill(leftPos, topPos, right, bottom, FRAME_DARK);
        g.fillGradient(leftPos + 1, topPos + 1, right - 1, bottom - 1, BACKGROUND_TOP, BACKGROUND_BOTTOM);
        for (int i = 0; i < 4; i++) {
            gem(g, i % 2 == 0 ? leftPos - 1 : right, i < 2 ? topPos - 1 : bottom, i < 2 ? CYAN : SHIMMER_COLOR);
        }
    }

    private static void gem(GuiGraphics g, int x, int y, int color) {
        for (int row = -4; row <= 4; row++) {
            int half = 4 - Math.abs(row);
            g.fill(x - half, y + row, x + half + 1, y + row + 1, FRAME_DARK);
        }
        for (int row = -3; row <= 3; row++) {
            int half = 3 - Math.abs(row);
            g.fill(x - half, y + row, x + half + 1, y + row + 1, row < 0 ? 0xFFFFFFFF : color);
        }
        g.fill(x, y - 1, x + 3, y, color);
    }

    private void picture(GuiGraphics g, int mouseX, int mouseY) {
        int x = leftPos + LEFT_X;
        int y = topPos + PICTURE_Y;
        g.fill(x - 1, y - 1, x + LEFT_WIDTH + 1, y + PICTURE_HEIGHT + 1, SLOT_EDGE);
        g.blit(PICTURE, x, y, LEFT_WIDTH, PICTURE_HEIGHT, 0, (mirror.tier() - 1) * PICTURE_HEIGHT, LEFT_WIDTH, PICTURE_HEIGHT, LEFT_WIDTH, PICTURE_HEIGHT * MirrorMath.MAX_TIER);
        for (int i = 0; i < 2; i++) {
            int top = y + 2 + i * 12;
            int left = x + LEFT_WIDTH - 13;
            g.fill(left, top, left + 11, top + 11, inside(mouseX, mouseY, left, top, 11, 11) ? HOVER : SLOT_EDGE);
            g.fill(left + 1, top + 1, left + 10, top + 10, PANEL);
            for (int row = 0; row < 3; row++) {
                int line = i == 0 ? top + 4 + row : top + 6 - row;
                g.fill(left + 5 - row, line, left + 6 + row, line + 1, CYAN);
            }
        }
    }

    private int kindX(int index) {
        return leftPos + LEFT_X + index % 2 * (KIND_WIDTH + 2);
    }

    private int kindY(int index) {
        return topPos + KIND_Y + index / 2 * KIND_STEP;
    }

    private void kind(GuiGraphics g, Kind kind, int mouseX, int mouseY) {
        int x = kindX(kind.ordinal());
        int y = kindY(kind.ordinal());
        int count = mirror.machineCount(kind);
        boolean on = mirror.enabled(kind) || kind == Kind.COPY;
        int edge = inside(mouseX, mouseY, x, y, KIND_WIDTH, KIND_STEP - 1) ? HOVER : mirror.active(kind) ? CYAN : SLOT_EDGE;
        g.fill(x, y, x + KIND_WIDTH, y + KIND_STEP - 1, edge);
        g.fill(x + 1, y + 1, x + KIND_WIDTH - 1, y + KIND_STEP - 2, mirror.active(kind) ? 0xFF1F3F4C : PANEL);
        g.renderFakeItem(kind.icon(), x + 2, y + 1);
        if (count == 0) {
            shade(g, x + 2, y + 1, 0xB0131124);
        }
        g.drawString(font, count + "/" + MirrorMath.machineLimit(mirror.tier()), x + 21, y + 5, count == 0 ? MUTED : TEXT, false);
        g.fill(x + KIND_WIDTH - 8, y + 6, x + KIND_WIDTH - 3, y + 11, count == 0 ? SLOT_EDGE : on ? GOOD : OFF);
    }

    private void shade(GuiGraphics g, int x, int y, int color) {
        g.pose().pushPose();
        g.pose().translate(0, 0, 200);
        g.fill(x, y, x + 16, y + 16, color);
        g.pose().popPose();
    }

    private void slot(GuiGraphics g, Slot slot) {
        int x = leftPos + slot.x;
        int y = topPos + slot.y;
        boolean hand = slot.index == MirrorBlockEntity.HAND_SLOT;
        g.fill(x - 1, y - 1, x + 17, y + 17, hand ? CYAN : SLOT_EDGE);
        g.fill(x, y, x + 16, y + 16, hand ? 0xFF24324E : SLOT);
        if (slot.index < ghosts.length && !slot.hasItem() && !ghosts[slot.index].isEmpty()) {
            g.renderFakeItem(ghosts[slot.index], x, y);
            shade(g, x, y, 0xB80D0B1A);
        }
    }

    private void button(GuiGraphics g, int offset, int width, Component text, int color, boolean on, int mouseX, int mouseY) {
        int x = leftPos + offset;
        int y = topPos + BUTTON_Y;
        g.fill(x, y, x + width, y + 16, inside(mouseX, mouseY, x, y, width, 16) ? HOVER : on ? CYAN : SLOT_EDGE);
        g.fill(x + 1, y + 1, x + width - 1, y + 15, on ? 0xFF1F3F4C : PANEL);
        g.drawCenteredString(font, text, x + width / 2, y + 4, color);
    }

    private void bars(GuiGraphics g) {
        bar(g, 20, Component.translatable("gui.spiegelinsel.shimmer", number(mirror.shimmer()), number(mirror.shimmerCapacity())),
                mirror.shimmer() / mirror.shimmerCapacity(), SHIMMER_COLOR, Component.literal("+" + number(mirror.shimmerRate() * 1200) + "/min"));
        bar(g, 35, Component.translatable("gui.spiegelinsel.energy", number(mirror.energy()), number(mirror.energyCapacity())),
                mirror.energy() / (double) mirror.energyCapacity(), ENERGY_COLOR, Component.literal(number(mirror.energyRate()) + " FE/t"));
    }

    private void bar(GuiGraphics g, int y, Component label, double fraction, int color, Component rate) {
        int x = leftPos + RIGHT_X;
        g.drawString(font, label, x, topPos + y, TEXT, false);
        g.drawString(font, rate, x + RIGHT_WIDTH - font.width(rate), topPos + y, MUTED, false);
        int top = topPos + y + 10;
        g.fill(x, top, x + RIGHT_WIDTH, top + 3, SLOT);
        g.fill(x, top, x + (int) (RIGHT_WIDTH * Mth.clamp(fraction, 0, 1)), top + 3, color);
    }

    // ---------------------------------------------------------------- Vor dem Spiegel

    private void actions(GuiGraphics g, int mouseX, int mouseY) {
        ItemStack hand = mirror.hand();
        for (int i = 0; i < Kind.ACTIONS.size(); i++) {
            Kind kind = Kind.ACTIONS.get(i);
            int x = leftPos + ACTION_X + i * ACTION_STEP;
            int y = topPos + MirrorMenu.HAND_Y - 1;
            boolean possible = canAct(kind);
            boolean running = mirror.action() == kind;
            g.fill(x, y, x + 18, y + 18, possible && inside(mouseX, mouseY, x, y, 18, 18) ? HOVER : running ? CYAN : possible ? SHIMMER_COLOR : SLOT_EDGE);
            g.fill(x + 1, y + 1, x + 17, y + 17, running ? 0xFF2C6E78 : PANEL);
            g.renderFakeItem(kind.icon(), x + 1, y + 1);
            if (!possible) {
                shade(g, x + 1, y + 1, 0xC0131124);
            }
        }
        Kind shown = hoveredAction(mouseX, mouseY);
        if (shown == null || !canAct(shown)) {
            shown = mirror.action();
        }
        Reversal reversal = shown == null ? null : mirror.reversal(hand, shown);
        if (reversal == null) {
            Component text = Component.translatable(hand.isEmpty() ? "gui.spiegelinsel.hand.empty" : possibleActions() ? "gui.spiegelinsel.hand.choose" : "gui.spiegelinsel.hand.nothing");
            g.drawString(font, text, leftPos + RIGHT_X, topPos + PREVIEW_Y + 1, MUTED, false);
        } else {
            preview(g, reversal);
        }
    }

    private boolean canAct(Kind kind) {
        return mirror.machineCount(kind) > 0 && mirror.reversal(mirror.hand(), kind) != null;
    }

    private boolean possibleActions() {
        return Kind.ACTIONS.stream().anyMatch(this::canAct);
    }

    /** Kleine Bilder von dem, was herauskommt. */
    private void preview(GuiGraphics g, Reversal reversal) {
        int x = leftPos + RIGHT_X;
        int y = topPos + PREVIEW_Y;
        g.drawString(font, "→", x, y + 1, CYAN, false);
        x += 10;
        List<Component> labels = new ArrayList<>();
        List<ItemStack> icons = new ArrayList<>();
        reversal.kept().forEach(stack -> {
            icons.add(stack);
            labels.add(Component.literal(stack.getCount() > 1 ? Integer.toString(stack.getCount()) : ""));
        });
        reversal.parts().forEach(part -> {
            icons.add(part.item());
            labels.add(Component.literal(amount(part.amount() * mirror.returnShare())));
        });
        for (int i = 0; i < icons.size() && x < leftPos + RIGHT_X + RIGHT_WIDTH - 40; i++) {
            g.pose().pushPose();
            g.pose().translate(x, y - 1, 0);
            g.pose().scale(0.7f, 0.7f, 1);
            g.renderFakeItem(icons.get(i), 0, 0);
            g.pose().popPose();
            g.drawString(font, labels.get(i), x + 12, y + 1, TEXT, false);
            x += 15 + font.width(labels.get(i));
        }
        double shimmer = reversal.cost() > 0 ? -reversal.cost()
                : reversal.shimmer() * MirrorMath.gleamFactor(mirror.upgrades(UpgradeType.GLEAM))
                        + MirrorMath.shimmerForLoss(reversal.units(), mirror.returnShare(), mirror.upgrades(UpgradeType.GLEAM));
        if (shimmer != 0) {
            Component text = Component.literal((shimmer > 0 ? "+" : "-") + amount(Math.abs(shimmer)) + " ✦");
            g.drawString(font, text, leftPos + RIGHT_X + RIGHT_WIDTH - font.width(text), y + 1, shimmer < -mirror.shimmer() ? WARN : SHIMMER_COLOR, false);
        }
    }

    private static String amount(double value) {
        return value >= 1000 ? number(value) : value == Math.rint(value) ? Long.toString((long) value) : String.format(Locale.GERMANY, "%.1f", value);
    }

    // ---------------------------------------------------------------- Lager

    private void grid(GuiGraphics g, int mouseX, int mouseY) {
        int x = leftPos + RIGHT_X;
        List<StoreListPayload.Row> rows = menu.stored();
        int total = (rows.size() + COLUMNS - 1) / COLUMNS;
        scroll = Mth.clamp(scroll, 0, Math.max(0, total - ROWS));
        for (int i = 0; i < COLUMNS * ROWS; i++) {
            int cellX = x + i % COLUMNS * 19;
            int cellY = topPos + GRID_Y + i / COLUMNS * 19;
            g.fill(cellX, cellY, cellX + 18, cellY + 18, SLOT_EDGE);
            g.fill(cellX + 1, cellY + 1, cellX + 17, cellY + 17, SLOT);
            int index = i + scroll * COLUMNS;
            if (index < rows.size()) {
                cell(g, rows.get(index), cellX + 1, cellY + 1, inside(mouseX, mouseY, cellX, cellY, 18, 18));
            }
        }
        int barX = x + RIGHT_WIDTH - 7;
        int height = ROWS * 19 - 1;
        g.fill(barX, topPos + GRID_Y, barX + 7, topPos + GRID_Y + height, SLOT);
        if (total > ROWS) {
            int size = Math.max(8, height * ROWS / total);
            int top = topPos + GRID_Y + (height - size) * scroll / (total - ROWS);
            g.fill(barX + 1, top, barX + 6, top + size, CYAN);
        }
        if (rows.isEmpty()) {
            g.fill(x + 10, topPos + GRID_Y + 20, x + COLUMNS * 19 - 11, topPos + GRID_Y + 37, PANEL);
            g.drawCenteredString(font, Component.translatable("gui.spiegelinsel.no_items"), x + COLUMNS * 19 / 2, topPos + GRID_Y + 24, MUTED);
        }
    }

    private void cell(GuiGraphics g, StoreListPayload.Row row, int x, int y, boolean hover) {
        g.renderItem(row.item(), x, y);
        g.pose().pushPose();
        g.pose().translate(0, 0, 250);
        if (row.discarded()) {
            g.fill(x, y, x + 16, y + 16, 0x907A4CE0);
            g.drawString(font, "✦", x + 9, y - 1, 0xFFE4D6FF, true);
        } else if (row.count() == 0) {
            g.fill(x, y, x + 16, y + 16, 0xB00D0B1A);
        }
        if (row.count() > 0) {
            String text = row.count() < 10_000 ? Long.toString(row.count()) : number(row.count());
            float scale = 0.6f;
            g.pose().translate(x + 16.5f - font.width(text) * scale, y + 11, 0);
            g.pose().scale(scale, scale, 1);
            g.drawString(font, text, 0, 0, 0xFFFFFFFF, true);
        }
        g.pose().popPose();
        if (hover) {
            renderSlotHighlight(g, x, y, 0);
        }
    }

    // ---------------------------------------------------------------- Bedienung

    private static boolean inside(double mouseX, double mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseY >= y && mouseX < x + width && mouseY < y + height;
    }

    @Nullable
    private Kind hoveredKind(double mouseX, double mouseY) {
        for (int i = 0; i < Kind.COUNT; i++) {
            if (inside(mouseX, mouseY, kindX(i), kindY(i), KIND_WIDTH, KIND_STEP - 1)) {
                return Kind.values()[i];
            }
        }
        return null;
    }

    @Nullable
    private Kind hoveredAction(double mouseX, double mouseY) {
        for (int i = 0; i < Kind.ACTIONS.size(); i++) {
            if (inside(mouseX, mouseY, leftPos + ACTION_X + i * ACTION_STEP, topPos + MirrorMenu.HAND_Y - 1, 18, 18)) {
                return Kind.ACTIONS.get(i);
            }
        }
        return null;
    }

    @Nullable
    private StoreListPayload.Row hoveredRow(double mouseX, double mouseY) {
        int x = leftPos + RIGHT_X;
        int y = topPos + GRID_Y;
        if (!inside(mouseX, mouseY, x, y, COLUMNS * 19, ROWS * 19)) {
            return null;
        }
        int index = ((int) mouseX - x) / 19 + (((int) mouseY - y) / 19 + scroll) * COLUMNS;
        return index < menu.stored().size() ? menu.stored().get(index) : null;
    }

    /** Knopfnummer unter der Maus, oder -1. */
    private int hoveredButton(double mouseX, double mouseY) {
        int y = topPos + BUTTON_Y;
        int arrow = leftPos + LEFT_X + LEFT_WIDTH - 13;
        if (inside(mouseX, mouseY, leftPos + LEFT_X, y, SHARDS_WIDTH, 16)) {
            return MirrorMenu.BUTTON_SHARDS;
        }
        if (inside(mouseX, mouseY, leftPos + LEFT_X + LEFT_WIDTH - AUTO_WIDTH, y, AUTO_WIDTH, 16)) {
            return MirrorMenu.BUTTON_AUTO;
        }
        if (inside(mouseX, mouseY, arrow, topPos + PICTURE_Y + 2, 11, 11)) {
            return MirrorMenu.BUTTON_HIGHER;
        }
        return inside(mouseX, mouseY, arrow, topPos + PICTURE_Y + 14, 11, 11) ? MirrorMenu.BUTTON_LOWER : -1;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int pressed = hoveredButton(mouseX, mouseY);
        Kind kind = hoveredKind(mouseX, mouseY);
        Kind action = hoveredAction(mouseX, mouseY);
        if (kind != null && kind != Kind.COPY) {
            pressed = MirrorMenu.BUTTON_TOGGLE + kind.ordinal();
        } else if (action != null && canAct(action)) {
            pressed = MirrorMenu.BUTTON_ACT + action.ordinal();
        }
        if (pressed >= 0) {
            clickSound();
            press(pressed);
            return true;
        }
        StoreListPayload.Row row = hoveredRow(mouseX, mouseY);
        if (row != null && menu.getCarried().isEmpty()) {
            int click = button == GLFW.GLFW_MOUSE_BUTTON_RIGHT ? StoreClickPayload.TOGGLE_DISCARDED
                    : hasShiftDown() ? StoreClickPayload.TAKE_TO_INVENTORY : StoreClickPayload.TAKE;
            PacketDistributor.sendToServer(new StoreClickPayload(menu.containerId, row.item(), click));
            if (click == StoreClickPayload.TOGGLE_DISCARDED) {
                clickSound();
            }
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    /** Der Container verschluckt sonst das Ziehen, bevor es beim Regler ankommt. */
    @Override
    public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        if (getFocused() instanceof ReturnSlider slider && isDragging() && button == 0) {
            return slider.mouseDragged(x, y, button, dx, dy);
        }
        return super.mouseDragged(x, y, button, dx, dy);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (inside(mouseX, mouseY, leftPos + RIGHT_X, topPos + GRID_Y, RIGHT_WIDTH, ROWS * 19)) {
            scroll -= (int) Math.signum(scrollY);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(font, Component.translatable("gui.spiegelinsel.tier." + mirror.tier()), LEFT_X, 7, CYAN, false);
        if (mirror.waiting() > 0) {
            Component waiting = Component.translatable("gui.spiegelinsel.waiting", mirror.waiting());
            g.drawString(font, waiting, LEFT_X, 222, MUTED, false);
        }
        Component rate = Component.translatable("gui.spiegelinsel.rate", number(mirror.workRate() * 1200));
        g.drawString(font, rate, imageWidth - 8 - font.width(rate), 7, TEXT, false);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        RenderSystem.enableDepthTest();
        renderTooltip(g, mouseX, mouseY);
        if (!menu.getCarried().isEmpty()) {
            return;
        }
        int button = hoveredButton(mouseX, mouseY);
        Kind kind = hoveredKind(mouseX, mouseY);
        Kind action = hoveredAction(mouseX, mouseY);
        StoreListPayload.Row row = hoveredRow(mouseX, mouseY);
        if (button >= 0) {
            hint(g, switch (button) {
                case MirrorMenu.BUTTON_AUTO -> "button.auto";
                case MirrorMenu.BUTTON_SHARDS -> "button.shards";
                default -> "button.plane";
            }, mouseX, mouseY);
        } else if (kind != null) {
            kindTooltip(g, kind, true, mouseX, mouseY);
        } else if (action != null) {
            kindTooltip(g, action, false, mouseX, mouseY);
        } else if (row != null) {
            List<Component> lines = new ArrayList<>(getTooltipFromItem(minecraft, row.item()));
            lines.add(Component.translatable("gui.spiegelinsel.store.count", String.format(Locale.GERMANY, "%,d", row.count())).withStyle(ChatFormatting.AQUA));
            lines.add(Component.translatable("gui.spiegelinsel.store." + (row.discarded() ? "discarded" : "keep")).withStyle(ChatFormatting.GRAY));
            g.renderComponentTooltip(font, lines, mouseX, mouseY);
        } else if (hoveredSlot != null && !hoveredSlot.hasItem() && hoveredSlot.index < SLOT_HINTS.length) {
            hint(g, "slot." + SLOT_HINTS[hoveredSlot.index], mouseX, mouseY);
        }
    }

    private void kindTooltip(GuiGraphics g, Kind kind, boolean overview, int mouseX, int mouseY) {
        List<FormattedCharSequence> lines = new ArrayList<>();
        String key = "gui.spiegelinsel.kind." + kind.key();
        lines.add(Component.translatable(key).withStyle(ChatFormatting.AQUA).getVisualOrderText());
        lines.addAll(font.split(Component.translatable(key + ".hint").withStyle(ChatFormatting.GRAY), 190));
        if (mirror.machineCount(kind) == 0) {
            lines.addAll(font.split(Component.translatable("gui.spiegelinsel.kind.missing", kind.icon().getHoverName()).withStyle(ChatFormatting.GOLD), 190));
        } else if (overview) {
            String state = kind == Kind.COPY ? "hand_only" : mirror.enabled(kind) ? "on" : "off";
            lines.addAll(font.split(Component.translatable("gui.spiegelinsel.kind." + state).withStyle(ChatFormatting.WHITE), 190));
        } else if (canAct(kind)) {
            lines.add(Component.translatable(mirror.action() == kind ? "gui.spiegelinsel.action.stop" : "gui.spiegelinsel.action.start").withStyle(ChatFormatting.WHITE).getVisualOrderText());
        }
        g.renderTooltip(font, lines, mouseX, mouseY);
    }

    private void hint(GuiGraphics g, String key, int mouseX, int mouseY) {
        g.renderTooltip(font, font.split(Component.translatable("gui.spiegelinsel." + key), 190), mouseX, mouseY);
    }

    // ---------------------------------------------------------------- Zahlen

    private static String number(double value) {
        String[] units = {"", "k", "M", "G", "T"};
        int unit = 0;
        while (value >= 1000 && unit < units.length - 1) {
            value /= 1000;
            unit++;
        }
        boolean whole = value >= 100 || Math.abs(value - Math.rint(value)) < 0.05;
        return String.format(Locale.GERMANY, whole ? "%.0f" : "%.1f", value) + units[unit];
    }
}
