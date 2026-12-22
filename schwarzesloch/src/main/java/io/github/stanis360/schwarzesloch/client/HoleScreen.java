package io.github.stanis360.schwarzesloch.client;

import com.mojang.blaze3d.systems.RenderSystem;
import io.github.stanis360.schwarzesloch.ModContent;
import io.github.stanis360.schwarzesloch.SchwarzesLoch;
import io.github.stanis360.schwarzesloch.block.HoleBlockEntity;
import io.github.stanis360.schwarzesloch.fusion.FusionRecipe;
import io.github.stanis360.schwarzesloch.item.ShadowItem;
import io.github.stanis360.schwarzesloch.logic.HoleMath;
import io.github.stanis360.schwarzesloch.menu.HoleMenu;
import io.github.stanis360.schwarzesloch.net.LootClickPayload;
import io.github.stanis360.schwarzesloch.net.LootListPayload;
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
import org.lwjgl.glfw.GLFW;

public final class HoleScreen extends AbstractContainerScreen<HoleMenu> {
    private static final ResourceLocation PICTURE = SchwarzesLoch.id("textures/gui/hole.png");
    private static final int PANEL = 0xFF110C16;
    private static final int BORDER = 0xFFE07A2E;
    private static final int SLOT = 0xFF0C0810;
    private static final int SLOT_EDGE = 0xFF54405F;
    private static final int TEXT = 0xFFF4ECE4;
    private static final int MUTED = 0xFFB5A3BC;
    private static final int ORANGE = 0xFFFFB36B;
    private static final int GOOD = 0xFF9BE58A;
    private static final int WARN = 0xFFFF8A6B;
    private static final int MASS_COLOR = 0xFFA45CFF;
    private static final int ENERGY_COLOR = 0xFFFFC53D;

    private static final int PICTURE_X = 8;
    private static final int PICTURE_Y = 20;
    private static final int PICTURE_WIDTH = 126;
    private static final int PICTURE_HEIGHT = 120;
    private static final int PICTURE_FRAMES = 12;
    private static final int RIGHT_X = 142;
    private static final int RIGHT_WIDTH = 154;
    private static final int GRID_Y = 63;
    private static final int COLUMNS = 8;
    private static final int ROWS = 4;
    private static final int LIST_Y = 21;
    private static final int LIST_ROW = 22;
    private static final int LIST_ROWS = 5;
    private static final int BUTTON_X = 241;
    private static final int BUTTON_WIDTH = 55;
    private static final int BUTTON_HEIGHT = 18;
    private static final String[] BUTTONS = {"auto", "experience", "fusion"};
    private static final String[] SLOT_HINTS = {"ring", "pull", "looting", "luck", "saving", "lens", "twin", "feed"};

    private final HoleBlockEntity hole;
    private final List<FusionRecipe> fusions;
    private final ItemStack[] ghosts;
    private boolean showFusions;
    private int lootScroll;
    private int fusionScroll;

    public HoleScreen(HoleMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        hole = menu.hole;
        fusions = hole.fusions();
        imageWidth = HoleMenu.WIDTH;
        imageHeight = HoleMenu.HEIGHT;
        ghosts = new ItemStack[] {ModContent.RINGS.getFirst().toStack(), ModContent.PULL.toStack(), ModContent.LOOTING.toStack(), ModContent.LUCK.toStack(),
                ModContent.SAVING.toStack(), ModContent.LENS.toStack(), ModContent.TWIN.toStack(), new ItemStack(Items.COBBLESTONE)};
    }

    @Override
    protected void init() {
        super.init();
        addRenderableWidget(new NearnessSlider(leftPos + PICTURE_X, topPos + 141));
    }

    private final class NearnessSlider extends AbstractSliderButton {
        private int sent = hole.nearness();

        NearnessSlider(int x, int y) {
            super(x, y, PICTURE_WIDTH, 13, Component.empty(), hole.nearness() / (double) HoleMath.MAX_NEARNESS);
            setTooltip(Tooltip.create(Component.translatable("gui.schwarzesloch.nearness.hint")));
            updateMessage();
        }

        private int setting() {
            return (int) Math.round(value * HoleMath.MAX_NEARNESS);
        }

        @Override
        public void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            int x = getX();
            int y = getY();
            g.fill(x, y, x + width, y + height, isHoveredOrFocused() ? 0xFFFFD9A8 : SLOT_EDGE);
            g.fill(x + 1, y + 1, x + width - 1, y + height - 1, PANEL);
            g.fill(x + 1, y + 1, x + 1 + (int) ((width - 2) * value), y + height - 1, 0xFF7A3F1C);
            int handle = x + 1 + (int) ((width - 6) * value);
            g.fill(handle, y + 1, handle + 4, y + height - 1, ORANGE);
            g.drawCenteredString(font, getMessage(), x + width / 2, y + 3, TEXT);
        }

        @Override
        protected void updateMessage() {
            setMessage(Component.translatable("gui.schwarzesloch.nearness", setting()));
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
        frame(g);
        picture(g);
        for (Slot slot : menu.slots) {
            slot(g, slot);
        }
        for (int i = 0; i < BUTTONS.length; i++) {
            button(g, i, mouseX, mouseY);
        }
        if (showFusions) {
            fusionList(g, mouseX, mouseY);
        } else {
            overview(g, mouseX, mouseY);
        }
    }

    /** Metallrahmen mit leuchtender Kante, Kopfleiste und Beschlägen an den Ecken. */
    private void frame(GuiGraphics g) {
        int right = leftPos + imageWidth;
        int bottom = topPos + imageHeight;
        g.fill(leftPos - 3, topPos - 2, right + 3, bottom + 2, 0xFF0A060E);
        g.fill(leftPos - 2, topPos - 3, right + 2, bottom + 3, 0xFF0A060E);
        g.fillGradient(leftPos - 2, topPos - 2, right + 2, bottom + 2, 0xFF6A5275, 0xFF372A42);
        g.fillGradient(leftPos, topPos, right, bottom, BORDER, 0xFF8A3CB0);
        g.fillGradient(leftPos + 1, topPos + 1, right - 1, bottom - 1, 0xFF241A2C, 0xFF140E1A);
        g.fillGradient(leftPos + 1, topPos + 1, right - 1, topPos + 17, 0xFF43304F, 0xFF2A1E34);
        g.fill(leftPos + 1, topPos + 17, right - 1, topPos + 18, 0xFF0C0810);
        for (int i = 0; i < 4; i++) {
            int x = i % 2 == 0 ? leftPos - 3 : right - 3;
            int y = i < 2 ? topPos - 3 : bottom - 3;
            g.fill(x, y, x + 6, y + 6, 0xFF0A060E);
            g.fillGradient(x + 1, y + 1, x + 5, y + 5, 0xFFFFD9A8, BORDER);
        }
    }

    private void picture(GuiGraphics g) {
        int x = leftPos + PICTURE_X;
        int y = topPos + PICTURE_Y;
        g.fill(x - 1, y - 1, x + PICTURE_WIDTH + 1, y + PICTURE_HEIGHT + 1, SLOT_EDGE);
        long time = hole.getLevel() == null ? 0 : hole.getLevel().getGameTime();
        int frame = (int) (time / 2 % PICTURE_FRAMES);
        int w = PICTURE_WIDTH / 2;
        int h = PICTURE_HEIGHT / 2;
        g.blit(PICTURE, x, y, PICTURE_WIDTH, PICTURE_HEIGHT, frame * w, hole.stage() * h, w, h, w * PICTURE_FRAMES, h * (HoleMath.MAX_STAGE + 1));
    }

    private void slot(GuiGraphics g, Slot slot) {
        int x = leftPos + slot.x;
        int y = topPos + slot.y;
        boolean orbit = slot.index < HoleMath.MAX_ORBITS;
        boolean locked = orbit && slot.index >= HoleMath.orbits(hole.ringTier());
        g.fill(x - 1, y - 1, x + 17, y + 17, locked ? 0xFF3A2C42 : orbit ? hole.active(slot.index) ? ORANGE : 0xFF8A6A98 : SLOT_EDGE);
        g.fill(x, y, x + 16, y + 16, SLOT);
        if (orbit && !locked) {
            // Heller Grund, sonst verschwinden dunkle Mobs wie das Witherskelett.
            g.fillGradient(x, y, x + 16, y + 16, 0xFF7A6690, 0xFF3A2A4A);
        } else {
            g.fill(x, y, x + 16, y + 1, 0xFF050308);
        }
        if (locked) {
            g.fill(x + 5, y + 7, x + 11, y + 12, 0xFF6A5275);
            g.renderOutline(x + 6, y + 4, 4, 4, 0xFF6A5275);
        }
        int ghost = slot.index - HoleBlockEntity.FIRST_UPGRADE_SLOT;
        if (ghost >= 0 && ghost < ghosts.length && !slot.hasItem()) {
            g.renderFakeItem(ghosts[ghost], x, y);
            g.pose().pushPose();
            g.pose().translate(0, 0, 200);
            g.fill(x, y, x + 16, y + 16, 0xB80C0810);
            g.pose().popPose();
        }
    }

    private int buttonY(int index) {
        return topPos + HoleMenu.INVENTORY_Y - 1 + index * 20;
    }

    private void button(GuiGraphics g, int index, int mouseX, int mouseY) {
        int x = leftPos + BUTTON_X;
        int y = buttonY(index);
        boolean hover = inside(mouseX, mouseY, x, y, BUTTON_WIDTH, BUTTON_HEIGHT);
        boolean on = index == 0 ? hole.autoOutput() : index == 2 && showFusions;
        g.fill(x, y, x + BUTTON_WIDTH, y + BUTTON_HEIGHT, hover ? 0xFFFFD9A8 : on ? BORDER : SLOT_EDGE);
        g.fillGradient(x + 1, y + 1, x + BUTTON_WIDTH - 1, y + BUTTON_HEIGHT - 1, on ? 0xFF7A4220 : 0xFF3A2C46, on ? 0xFF3E2012 : 0xFF1C1424);
        g.fill(x + 1, y + 1, x + BUTTON_WIDTH - 1, y + 2, on ? 0x60FFD9A8 : 0x30FFFFFF);
        Component text = switch (index) {
            case 0 -> Component.translatable("gui.schwarzesloch.auto." + (hole.autoOutput() ? "on" : "off"));
            case 1 -> Component.translatable("gui.schwarzesloch.experience", number(hole.experience()));
            default -> Component.translatable(showFusions ? "gui.schwarzesloch.back" : "gui.schwarzesloch.fusion");
        };
        g.drawCenteredString(font, text, x + BUTTON_WIDTH / 2, y + 5, index == 1 ? GOOD : TEXT);
    }

    private void overview(GuiGraphics g, int mouseX, int mouseY) {
        int x = leftPos + RIGHT_X;
        bar(g, 20, Component.translatable("gui.schwarzesloch.mass", number(hole.mass()), number(hole.massCapacity())),
                hole.mass() / (double) hole.massCapacity(), MASS_COLOR);
        // Kleiner Strich, wo die nächste Stufe beginnt.
        if (hole.stage() < hole.ringTier()) {
            int mark = x + (int) (RIGHT_WIDTH * HoleMath.threshold(hole.stage() + 1) / hole.massCapacity());
            g.fill(mark, topPos + 29, mark + 1, topPos + 34, 0xFFFFFFFF);
        }
        bar(g, 35, Component.translatable("gui.schwarzesloch.energy", number(hole.energy()), number(hole.energyCapacity())),
                hole.energy() / (double) hole.energyCapacity(), ENERGY_COLOR);
        g.drawString(font, Component.translatable("gui.schwarzesloch.kills", number(hole.killRate() * 60)), x, topPos + 51, ORANGE, false);
        Component use = Component.translatable("gui.schwarzesloch.use", number(hole.energyRate()));
        g.drawString(font, use, x + RIGHT_WIDTH - font.width(use), topPos + 51, MUTED, false);

        List<LootListPayload.Row> loot = menu.loot();
        lootScroll = Mth.clamp(lootScroll, 0, Math.max(0, (loot.size() + COLUMNS - 1) / COLUMNS - ROWS));
        for (int i = 0; i < COLUMNS * ROWS; i++) {
            int cellX = x + i % COLUMNS * 18;
            int cellY = topPos + GRID_Y + i / COLUMNS * 18;
            g.fill(cellX, cellY, cellX + 18, cellY + 18, SLOT_EDGE);
            g.fill(cellX + 1, cellY + 1, cellX + 17, cellY + 17, SLOT);
            g.fill(cellX + 1, cellY + 1, cellX + 17, cellY + 2, 0xFF050308);
            int index = i + lootScroll * COLUMNS;
            if (index < loot.size()) {
                lootCell(g, loot.get(index), cellX + 1, cellY + 1, inside(mouseX, mouseY, cellX, cellY, 18, 18));
            }
        }
        scrollBar(g, topPos + GRID_Y, ROWS * 18, lootScroll, ROWS, (loot.size() + COLUMNS - 1) / COLUMNS);
        if (loot.isEmpty()) {
            g.fill(x + 18, topPos + GRID_Y + 27, x + COLUMNS * 18 - 18, topPos + GRID_Y + 45, PANEL);
            g.drawCenteredString(font, Component.translatable("gui.schwarzesloch.no_loot"), x + COLUMNS * 9, topPos + GRID_Y + 32, MUTED);
        }
        String status = hole.status().name().toLowerCase(Locale.ROOT);
        g.drawString(font, Component.translatable("gui.schwarzesloch.status." + status), x, topPos + 141,
                hole.status() == HoleBlockEntity.Status.WORKING ? GOOD : WARN, false);
    }

    private void lootCell(GuiGraphics g, LootListPayload.Row row, int x, int y, boolean hover) {
        g.renderItem(row.item(), x, y);
        g.pose().pushPose();
        g.pose().translate(0, 0, 250);
        if (row.eaten()) {
            g.fill(x, y, x + 16, y + 16, 0x90A01818);
            g.drawString(font, "×", x + 10, y - 1, 0xFFFF9A9A, true);
        } else if (row.count() == 0) {
            g.fill(x, y, x + 16, y + 16, 0xB00C0810);
        }
        if (row.count() > 0) {
            String text = shortNumber(row.count());
            float scale = 0.55f;
            g.pose().translate(x + 16.5f - font.width(text) * scale, y + 11, 0);
            g.pose().scale(scale, scale, 1);
            g.drawString(font, text, 0, 0, 0xFFFFFFFF, true);
        }
        g.pose().popPose();
        if (hover) {
            renderSlotHighlight(g, x, y, 0);
        }
    }

    private void scrollBar(GuiGraphics g, int y, int height, int scroll, int visible, int total) {
        int x = leftPos + RIGHT_X + RIGHT_WIDTH - 6;
        g.fill(x, y, x + 6, y + height, SLOT);
        if (total > visible) {
            int size = Math.max(8, height * visible / total);
            int top = y + (height - size) * scroll / (total - visible);
            g.fill(x + 1, top, x + 5, top + size, ORANGE);
        }
    }

    private void bar(GuiGraphics g, int y, Component label, double fraction, int color) {
        int x = leftPos + RIGHT_X;
        g.drawString(font, label, x, topPos + y, TEXT, false);
        int top = topPos + y + 10;
        int filled = x + (int) (RIGHT_WIDTH * Mth.clamp(fraction, 0, 1));
        g.fill(x, top - 1, x + RIGHT_WIDTH, top + 4, SLOT_EDGE);
        g.fill(x, top, x + RIGHT_WIDTH, top + 3, SLOT);
        g.fill(x, top, filled, top + 3, color);
        g.fill(x, top, filled, top + 1, 0x70FFFFFF);
    }

    // ---------------------------------------------------------------- Kollisionen

    private void fusionList(GuiGraphics g, int mouseX, int mouseY) {
        int x = leftPos + RIGHT_X;
        fusionScroll = Mth.clamp(fusionScroll, 0, Math.max(0, fusions.size() - LIST_ROWS));
        for (int i = 0; i < LIST_ROWS && i + fusionScroll < fusions.size(); i++) {
            FusionRecipe recipe = fusions.get(i + fusionScroll);
            int y = topPos + LIST_Y + i * LIST_ROW;
            boolean ready = hole.canFuse(recipe);
            boolean hover = inside(mouseX, mouseY, x, y, RIGHT_WIDTH - 8, LIST_ROW - 2);
            g.fill(x, y, x + RIGHT_WIDTH - 8, y + LIST_ROW - 2, ready ? hover ? 0xFFFFD9A8 : BORDER : SLOT_EDGE);
            g.fill(x + 1, y + 1, x + RIGHT_WIDTH - 9, y + LIST_ROW - 3, ready ? 0xFF4A2A18 : PANEL);
            for (int k = 0; k < 3; k++) {
                g.fillGradient(x + 3 + k * 29, y + 2, x + 21 + k * 29, y + 18, 0xFF5E4C70, 0xFF2E2238);
            }
            mob(g, recipe.first(), x + 4, y + 2, hole.hasShadow(recipe.first(), recipe.level()));
            g.drawString(font, "+", x + 24, y + 6, TEXT, false);
            mob(g, recipe.second(), x + 33, y + 2, hole.hasShadow(recipe.second(), recipe.level()));
            g.drawString(font, "=", x + 53, y + 6, TEXT, false);
            mob(g, recipe.result(), x + 62, y + 2, true);
            g.drawString(font, Component.translatable("gui.schwarzesloch.fusion.level", recipe.level()), x + 83, y + 2, ready ? TEXT : MUTED, false);
            g.drawString(font, number(recipe.energy()) + " FE", x + 83, y + 11, hole.energy() >= recipe.energy() ? ENERGY_COLOR : WARN, false);
        }
        scrollBar(g, topPos + LIST_Y, LIST_ROWS * LIST_ROW - 2, fusionScroll, LIST_ROWS, fusions.size());
        g.drawString(font, Component.translatable("gui.schwarzesloch.fusion.help"), x, topPos + 141, MUTED, false);
    }

    private void mob(GuiGraphics g, ResourceLocation mob, int x, int y, boolean ready) {
        g.renderFakeItem(ShadowItem.of(mob, 0), x, y);
        if (!ready) {
            g.pose().pushPose();
            g.pose().translate(0, 0, 200);
            g.fill(x - 1, y, x + 17, y + 16, 0x90110C16);
            g.pose().popPose();
        }
    }

    private List<Component> fusionTooltip(FusionRecipe recipe) {
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable("gui.schwarzesloch.fusion.line", ShadowItem.mobName(recipe.first()), ShadowItem.mobName(recipe.second()),
                ShadowItem.mobName(recipe.result())).withStyle(ChatFormatting.GOLD));
        lines.add(need(hole.hasShadow(recipe.first(), recipe.level()), "shadow", ShadowItem.mobName(recipe.first()), recipe.level()));
        lines.add(need(hole.hasShadow(recipe.second(), recipe.level()), "shadow", ShadowItem.mobName(recipe.second()), recipe.level()));
        lines.add(need(hole.stage() >= recipe.stage(), "stage", Component.translatable("gui.schwarzesloch.stage." + recipe.stage())));
        lines.add(need(hole.energy() >= recipe.energy(), "energy", number(recipe.energy())));
        if (hole.canFuse(recipe)) {
            lines.add(Component.translatable("gui.schwarzesloch.fusion.click").withStyle(ChatFormatting.WHITE));
        }
        return lines;
    }

    private static Component need(boolean met, String key, Object... args) {
        return Component.literal(met ? "✔ " : "✘ ").append(Component.translatable("gui.schwarzesloch.fusion.need." + key, args))
                .withStyle(met ? ChatFormatting.GREEN : ChatFormatting.RED);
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

    private LootListPayload.Row hoveredLoot(double mouseX, double mouseY) {
        int x = leftPos + RIGHT_X;
        int y = topPos + GRID_Y;
        if (showFusions || !inside(mouseX, mouseY, x, y, COLUMNS * 18, ROWS * 18)) {
            return null;
        }
        int index = ((int) mouseX - x) / 18 + (((int) mouseY - y) / 18 + lootScroll) * COLUMNS;
        return index < menu.loot().size() ? menu.loot().get(index) : null;
    }

    private int hoveredFusion(double mouseX, double mouseY) {
        int y = topPos + LIST_Y;
        if (!showFusions || !inside(mouseX, mouseY, leftPos + RIGHT_X, y, RIGHT_WIDTH - 8, LIST_ROWS * LIST_ROW)) {
            return -1;
        }
        int index = ((int) mouseY - y) / LIST_ROW + fusionScroll;
        return index < fusions.size() ? index : -1;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int hovered = hoveredButton(mouseX, mouseY);
        if (hovered >= 0) {
            clickSound();
            switch (hovered) {
                case 0 -> press(HoleMenu.BUTTON_AUTO);
                case 1 -> press(HoleMenu.BUTTON_EXPERIENCE);
                default -> showFusions = !showFusions;
            }
            return true;
        }
        LootListPayload.Row row = hoveredLoot(mouseX, mouseY);
        if (row != null && menu.getCarried().isEmpty()) {
            int action = button == GLFW.GLFW_MOUSE_BUTTON_RIGHT ? LootClickPayload.TOGGLE_EATEN
                    : hasShiftDown() ? LootClickPayload.TAKE_TO_INVENTORY : LootClickPayload.TAKE;
            PacketDistributor.sendToServer(new LootClickPayload(menu.containerId, row.item(), action));
            if (action == LootClickPayload.TOGGLE_EATEN) {
                clickSound();
            }
            return true;
        }
        int fusion = hoveredFusion(mouseX, mouseY);
        if (fusion >= 0) {
            if (hole.canFuse(fusions.get(fusion))) {
                clickSound();
                press(HoleMenu.BUTTON_FUSION + fusion);
            }
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    /** Der Container verschluckt sonst das Ziehen, bevor es beim Regler ankommt. */
    @Override
    public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        if (getFocused() instanceof NearnessSlider slider && isDragging() && button == 0) {
            return slider.mouseDragged(x, y, button, dx, dy);
        }
        return super.mouseDragged(x, y, button, dx, dy);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (inside(mouseX, mouseY, leftPos + RIGHT_X, topPos + LIST_Y, RIGHT_WIDTH, 120)) {
            int step = -(int) Math.signum(scrollY);
            if (showFusions) {
                fusionScroll += step;
            } else {
                lootScroll += step;
            }
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(font, title, 9, 7, ORANGE, false);
        Component stage = Component.translatable("gui.schwarzesloch.stage." + hole.stage());
        g.drawString(font, stage, imageWidth - 8 - font.width(stage), 7, MUTED, false);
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
        LootListPayload.Row row = hoveredLoot(mouseX, mouseY);
        int fusion = hoveredFusion(mouseX, mouseY);
        if (button >= 0) {
            hint(g, "button." + BUTTONS[button], mouseX, mouseY);
        } else if (row != null) {
            List<Component> lines = new ArrayList<>(getTooltipFromItem(minecraft, row.item()));
            lines.add(Component.translatable("gui.schwarzesloch.loot.count", String.format(Locale.GERMANY, "%,d", row.count())).withStyle(ChatFormatting.GOLD));
            lines.add(Component.translatable("gui.schwarzesloch.loot." + (row.eaten() ? "eaten" : "keep")).withStyle(ChatFormatting.GRAY));
            g.renderComponentTooltip(font, lines, mouseX, mouseY);
        } else if (fusion >= 0) {
            g.renderComponentTooltip(font, fusionTooltip(fusions.get(fusion)), mouseX, mouseY);
        } else if (hoveredSlot != null && !hoveredSlot.hasItem()) {
            int index = hoveredSlot.index - HoleBlockEntity.FIRST_UPGRADE_SLOT;
            if (index < 0) {
                hint(g, hoveredSlot.index < HoleMath.orbits(hole.ringTier()) ? "slot.orbit" : "slot.locked", mouseX, mouseY);
            } else if (index < SLOT_HINTS.length) {
                hint(g, "slot." + SLOT_HINTS[index], mouseX, mouseY);
            }
        }
    }

    private void hint(GuiGraphics g, String key, int mouseX, int mouseY) {
        List<FormattedCharSequence> lines = font.split(Component.translatable("gui.schwarzesloch." + key), 180);
        g.renderTooltip(font, lines, mouseX, mouseY);
    }

    // ---------------------------------------------------------------- Zahlen

    private static String number(double value) {
        String[] units = {"", " k", " M", " G", " T"};
        int unit = 0;
        while (value >= 1000 && unit < units.length - 1) {
            value /= 1000;
            unit++;
        }
        boolean whole = value >= 100 || Math.abs(value - Math.rint(value)) < 0.05;
        return String.format(Locale.GERMANY, whole ? "%.0f" : "%.1f", value) + units[unit];
    }

    private static String shortNumber(long value) {
        return value < 10_000 ? Long.toString(value) : number(value).replaceAll(",.*? | ", "");
    }
}
