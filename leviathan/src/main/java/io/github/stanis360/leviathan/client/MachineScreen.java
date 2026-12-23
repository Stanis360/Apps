package io.github.stanis360.leviathan.client;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import io.github.stanis360.leviathan.block.MachineEntity;
import io.github.stanis360.leviathan.body.Body;
import io.github.stanis360.leviathan.body.Species;
import io.github.stanis360.leviathan.data.SpeciesOres;
import io.github.stanis360.leviathan.menu.MachineMenu;
import io.github.stanis360.leviathan.net.StoreClickPayload;
import io.github.stanis360.leviathan.net.StorePayload;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

/** Gemeinsamer Rahmen aller Menüs: Tiefsee-Farben, Reiter, Lager, Knöpfe und Leviathane in 3D. */
abstract class MachineScreen<T extends MachineEntity, M extends MachineMenu<T>> extends AbstractContainerScreen<M> {
    static final int BACKGROUND = 0xFF12293A;
    static final int PANEL = 0xFF0A1826;
    static final int BORDER = 0xFF4FB8B0;
    static final int SLOT = 0xFF081420;
    static final int EDGE = 0xFF2C5068;
    static final int TEXT = 0xFFE6F4F2;
    static final int MUTED = 0xFF8FB0BF;
    static final int ACCENT = 0xFF7FE8D8;
    static final int GOLD = 0xFFFFD27A;
    static final int GOOD = 0xFF9BE58A;
    static final int WARN = 0xFFFF9A7A;
    static final int ENERGY = 0xFFFFC53D;

    static final int AREA_X = 8;
    static final int AREA_Y = 35;
    static final int AREA_WIDTH = 304;
    static final int AREA_HEIGHT = 116;
    static final int RIGHT_X = 246;
    static final int RIGHT_WIDTH = 66;
    private static final int TAB_Y = 19;
    private static final int COLUMNS = 16;
    private static final int ROWS = 6;

    private record Button(int id, int x, int y, int width, @Nullable String key, Component text, boolean active) {}

    protected final T machine;
    private final String[] tabs;
    private final ItemStack[] ghosts;
    private final List<Button> buttons = new ArrayList<>();
    protected List<Component> tooltip = List.of();
    protected int tab;
    private int scroll;

    /** Der letzte Reiter ist immer das Lager, wenn es mehr als einen gibt. */
    protected MachineScreen(M menu, Inventory inventory, Component title, ItemStack[] ghosts, String... tabs) {
        super(menu, inventory, title);
        this.machine = menu.machine;
        this.ghosts = ghosts;
        this.tabs = tabs;
        imageWidth = MachineMenu.WIDTH;
        imageHeight = MachineMenu.HEIGHT;
    }

    protected abstract void page(GuiGraphics g, int x, int y, int mouseX, int mouseY, float time);

    protected abstract void rightColumn(GuiGraphics g, int x, int y, int mouseX, int mouseY);

    protected abstract Component subtitle();

    /** Schlüssel der Erklärung für einen leeren Platz. */
    protected abstract String slotKey(int index);

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        buttons.clear();
        tooltip = List.of();
        g.fill(leftPos + 1, topPos, leftPos + imageWidth - 1, topPos + imageHeight, BORDER);
        g.fill(leftPos, topPos + 1, leftPos + imageWidth, topPos + imageHeight - 1, BORDER);
        g.fillGradient(leftPos + 1, topPos + 1, leftPos + imageWidth - 1, topPos + imageHeight - 1, 0xFF1C4258, BACKGROUND);
        int tabWidth = 76;
        for (int i = 0; i < tabs.length; i++) {
            int x = leftPos + AREA_X + i * tabWidth;
            boolean hover = inside(mouseX, mouseY, x, topPos + TAB_Y, tabWidth - 2, 14);
            g.fill(x, topPos + TAB_Y, x + tabWidth - 2, topPos + TAB_Y + 15, tab == i ? BORDER : hover ? 0xFF3A6A82 : 0xFF21475C);
            Component text = Component.translatable("gui.leviathan.tab." + tabs[i]);
            g.drawString(font, text, x + (tabWidth - 2 - font.width(text)) / 2, topPos + TAB_Y + 4, tab == i ? 0xFF06201E : TEXT, false);
        }
        int x = leftPos + AREA_X;
        int y = topPos + AREA_Y;
        g.fill(x - 1, y - 1, x + AREA_WIDTH + 1, y + AREA_HEIGHT + 1, EDGE);
        g.fill(x, y, x + AREA_WIDTH, y + AREA_HEIGHT, PANEL);
        for (Slot slot : menu.slots) {
            slot(g, slot);
        }
        rightColumn(g, leftPos + RIGHT_X, topPos + MachineMenu.INVENTORY_Y - 1, mouseX, mouseY);
        if (tabs.length > 1 && tab == tabs.length - 1) {
            store(g, mouseX, mouseY);
        } else {
            page(g, x, y, mouseX, mouseY, Util.getMillis() % 3_600_000 / 50f);
        }
        g.pose().pushPose();
        g.pose().translate(0, 0, 260);
        for (Button button : buttons) {
            boolean hover = inside(mouseX, mouseY, button.x, button.y, button.width, 14);
            g.fill(button.x, button.y, button.x + button.width, button.y + 14, !button.active ? EDGE : hover ? 0xFFC8FFF6 : BORDER);
            g.fill(button.x + 1, button.y + 1, button.x + button.width - 1, button.y + 13, !button.active ? PANEL : hover ? 0xFF2A7C78 : 0xFF17504F);
            g.drawString(font, button.text, button.x + (button.width - font.width(button.text)) / 2 + 1, button.y + 3, button.active ? TEXT : MUTED, false);
            if (hover && button.key != null) {
                tooltip = wrap("gui.leviathan." + button.key + ".hint");
            }
        }
        g.pose().popPose();
    }

    private void slot(GuiGraphics g, Slot slot) {
        int x = leftPos + slot.x;
        int y = topPos + slot.y;
        g.fill(x - 1, y - 1, x + 17, y + 17, slot.index < machine.items().getSlots() ? 0xFF3C8F8C : EDGE);
        g.fill(x, y, x + 16, y + 16, SLOT);
        if (slot.index < ghosts.length && !slot.hasItem() && !ghosts[slot.index].isEmpty()) {
            g.renderFakeItem(ghosts[slot.index], x, y);
            g.pose().pushPose();
            g.pose().translate(0, 0, 200);
            g.fill(x, y, x + 16, y + 16, 0xC0081420);
            g.pose().popPose();
        }
    }

    // ---------------------------------------------------------------- Bausteine

    protected void button(int id, int x, int y, int width, @Nullable String key, Component text, boolean active) {
        buttons.add(new Button(id, x, y, width, key, text, active));
    }

    protected void autoOutput(int x, int y) {
        button(MachineMenu.BUTTON_AUTO_OUTPUT, x, y, RIGHT_WIDTH, "auto_output",
                Component.translatable("gui.leviathan.auto_output." + (machine.autoOutput() ? "on" : "off")), true);
    }

    protected void energy(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        g.drawString(font, number(machine.energy()) + " FE", x, y, machine.energy() > 0 ? ENERGY : MUTED, false);
        bar(g, x, y + 10, RIGHT_WIDTH, machine.energy() / (double) machine.energyCapacity(), ENERGY);
        if (inside(mouseX, mouseY, x, y, RIGHT_WIDTH, 15)) {
            tooltip = new ArrayList<>(List.of(Component.translatable("gui.leviathan.energy", number(machine.energy()), number(machine.energyCapacity()))));
            tooltip.addAll(wrap("gui.leviathan.energy.hint"));
        }
    }

    protected void bar(GuiGraphics g, int x, int y, int width, double share, int color) {
        g.fill(x, y, x + width, y + 5, EDGE);
        g.fill(x + 1, y + 1, x + width - 1, y + 4, SLOT);
        int filled = (int) Math.round((width - 2) * Mth.clamp(share, 0, 1));
        g.fill(x + 1, y + 1, x + 1 + filled, y + 4, color);
        g.fill(x + 1, y + 1, x + 1 + filled, y + 2, 0x50FFFFFF);
    }

    /** Leviathan in 3D. Uneingefangene erscheinen nur als Schatten. */
    protected void creature(GuiGraphics g, Species species, int lineage, float load, float x, float y, float width, float height, float angle, float swim, boolean shadow) {
        CreatureMesh mesh = CreatureMesh.get(species, lineage, load);
        if (mesh == null) {
            return;
        }
        Body body = species.body();
        g.flush();
        float turn = angle * Mth.DEG_TO_RAD;
        float wide = Math.abs(Mth.sin(turn)) * body.length() + Math.abs(Mth.cos(turn)) * body.span * 2;
        float high = body.top - body.bottom + 0.35f * (Math.abs(Mth.cos(turn)) * body.length() + Math.abs(Mth.sin(turn)) * body.span * 2);
        float scale = Math.min(width / wide, height / high);
        g.pose().pushPose();
        g.pose().translate(x, y, 120);
        g.pose().scale(scale, -scale, scale);
        g.pose().mulPose(Axis.XP.rotationDegrees(18));
        g.pose().mulPose(Axis.YP.rotationDegrees(angle));
        g.pose().translate(0, -(body.top + body.bottom) / 2, -(body.front + body.back) / 2);
        RenderSystem.enableDepthTest();
        if (shadow) {
            RenderSystem.setShaderColor(0.02f, 0.05f, 0.08f, 1);
        }
        mesh.draw(g.pose(), swim, true);
        RenderSystem.setShaderColor(1, 1, 1, 1);
        g.pose().popPose();
        Lighting.setupFor3DItems();
        RenderSystem.enableDepthTest();
    }

    /** Wasserblau, das nach unten dunkler wird, mit ein paar aufsteigenden Lichtpunkten. */
    protected void deep(GuiGraphics g, int x, int y, int width, int height, int top, int bottom, float time) {
        g.fillGradient(x, y, x + width, y + height, top, bottom);
        for (int i = 0; i < width / 9; i++) {
            float speed = 0.12f + (i * 37 % 11) * 0.02f;
            int px = x + 3 + (i * 53 + (int) (2 * Mth.sin(time * 0.05f + i))) % Math.max(1, width - 6);
            int py = y + height - 2 - (int) ((time * speed + i * 29) % (height - 4));
            g.fill(px, py, px + 1, py + 1, i % 3 == 0 ? 0x90A8FFF2 : 0x5080D8E8);
        }
    }

    protected void ores(GuiGraphics g, List<SpeciesOres.Ore> ores, int tier, double perMinute, int x, int y, int columns, int max, int mouseX, int mouseY) {
        double total = ores.stream().filter(o -> o.minTier() <= tier).mapToDouble(SpeciesOres.Ore::weight).sum();
        for (int i = 0; i < Math.min(max, ores.size()); i++) {
            SpeciesOres.Ore ore = ores.get(i);
            int ix = x + i % columns * 17;
            int iy = y + i / columns * 17;
            boolean locked = ore.minTier() > tier;
            g.renderFakeItem(new ItemStack(ore.block()), ix, iy);
            if (locked) {
                g.pose().pushPose();
                g.pose().translate(0, 0, 200);
                g.fill(ix, iy, ix + 16, iy + 16, 0xC00A1826);
                g.pose().popPose();
            }
            if (inside(mouseX, mouseY, ix, iy, 16, 16)) {
                tooltip = new ArrayList<>(List.of(ore.block().getName()));
                if (locked) {
                    tooltip.add(Component.translatable("gui.leviathan.needs_chain", ore.minTier()).withStyle(ChatFormatting.RED));
                } else {
                    double share = ore.weight() / Math.max(1e-9, total);
                    tooltip.add((perMinute > 0 ? Component.translatable("gui.leviathan.per_minute", number(perMinute * share))
                            : Component.translatable("gui.leviathan.share", Math.max(1, Math.round(share * 100)))).withStyle(ChatFormatting.GRAY));
                }
            }
        }
    }

    protected void note(GuiGraphics g, Component text, int centerX, int y, int color) {
        int width = font.width(text);
        g.pose().pushPose();
        g.pose().translate(0, 0, 260);
        g.fill(centerX - width / 2 - 5, y, centerX + width / 2 + 5, y + 12, 0xD0081420);
        g.drawString(font, text, centerX - width / 2, y + 2, color, false);
        g.pose().popPose();
    }

    protected void right(GuiGraphics g, Component text, int x, int y, int color) {
        g.drawString(font, text, x - font.width(text), y, color, false);
    }

    protected void small(GuiGraphics g, Component text, int centerX, int y, int width, int color) {
        float scale = Math.min(1, width / (float) Math.max(1, font.width(text)));
        g.pose().pushPose();
        g.pose().translate(centerX - font.width(text) * scale / 2, y + (1 - scale) * 4, 0);
        g.pose().scale(scale, scale, 1);
        g.drawString(font, text, 0, 0, color, false);
        g.pose().popPose();
    }

    protected void paragraph(GuiGraphics g, Component text, int x, int y, int width) {
        for (var line : font.split(text, width)) {
            g.drawString(font, line, x, y, MUTED, false);
            y += 10;
        }
    }

    protected List<Component> wrap(String key) {
        List<Component> lines = new ArrayList<>();
        font.getSplitter().splitLines(Component.translatable(key), 200, Style.EMPTY)
                .forEach(line -> lines.add(Component.literal(line.getString()).withStyle(lines.isEmpty() ? ChatFormatting.WHITE : ChatFormatting.GRAY)));
        return lines;
    }

    static String number(double value) {
        String[] units = {"", " k", " M", " G", " T", " P"};
        int unit = 0;
        while (value >= 1000 && unit < units.length - 1) {
            value /= 1000;
            unit++;
        }
        return (unit == 0 && value == Math.rint(value) || value >= 100 ? String.format(Locale.GERMANY, "%.0f", value)
                : String.format(Locale.GERMANY, value >= 10 ? "%.1f" : "%.2f", value)) + units[unit];
    }

    static boolean inside(double mouseX, double mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }

    // ---------------------------------------------------------------- Lager

    private void store(GuiGraphics g, int mouseX, int mouseY) {
        int x = leftPos + AREA_X + 3;
        int y = topPos + AREA_Y + 4;
        List<StorePayload.Row> rows = menu.rows();
        int lines = (rows.size() + COLUMNS - 1) / COLUMNS;
        scroll = Mth.clamp(scroll, 0, Math.max(0, lines - ROWS));
        for (int i = 0; i < COLUMNS * ROWS; i++) {
            int cx = x + i % COLUMNS * 18;
            int cy = y + i / COLUMNS * 18;
            g.fill(cx, cy, cx + 18, cy + 18, EDGE);
            g.fill(cx + 1, cy + 1, cx + 17, cy + 17, SLOT);
            int index = i + scroll * COLUMNS;
            if (index < rows.size()) {
                cell(g, rows.get(index), cx + 1, cy + 1, inside(mouseX, mouseY, cx, cy, 18, 18));
            }
        }
        int bx = x + COLUMNS * 18 + 3;
        g.fill(bx, y, bx + 7, y + ROWS * 18, SLOT);
        if (lines > ROWS) {
            int size = Math.max(10, ROWS * 18 * ROWS / lines);
            int top = y + (ROWS * 18 - size) * scroll / (lines - ROWS);
            g.fill(bx + 1, top, bx + 6, top + size, BORDER);
        }
        if (rows.isEmpty()) {
            note(g, Component.translatable("gui.leviathan.store_empty"), leftPos + AREA_X + AREA_WIDTH / 2, y + 48, MUTED);
        }
    }

    private void cell(GuiGraphics g, StorePayload.Row row, int x, int y, boolean hover) {
        g.renderItem(row.item(), x, y);
        g.pose().pushPose();
        g.pose().translate(0, 0, 250);
        if (row.discarded()) {
            g.fill(x, y, x + 16, y + 16, 0x90A01818);
        } else if (row.count() == 0) {
            g.fill(x, y, x + 16, y + 16, 0xB0081420);
        }
        if (row.count() > 0) {
            String text = row.count() < 10_000 ? Long.toString(row.count()) : number(row.count()).replace(" ", "");
            float scale = 0.6f;
            g.pose().translate(x + 16.5f - font.width(text) * scale, y + 11, 0);
            g.pose().scale(scale, scale, 1);
            g.drawString(font, text, 0, 0, 0xFFFFFFFF, true);
        }
        g.pose().popPose();
        if (hover) {
            renderSlotHighlight(g, x, y, 0);
            tooltip = new ArrayList<>(getTooltipFromItem(minecraft, row.item()));
            tooltip.add(Component.translatable("gui.leviathan.count", String.format(Locale.GERMANY, "%,d", row.count())).withStyle(ChatFormatting.GOLD));
            tooltip.add(Component.translatable("gui.leviathan.store." + (row.discarded() ? "discarded" : "keep")).withStyle(ChatFormatting.GRAY));
        }
    }

    // ---------------------------------------------------------------- Eingaben

    protected void send(int id) {
        if (minecraft != null && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
        }
    }

    protected void click() {
        if (minecraft != null) {
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int mouse) {
        for (int i = 0; i < tabs.length; i++) {
            if (inside(mouseX, mouseY, leftPos + AREA_X + i * 76, topPos + TAB_Y, 74, 15)) {
                tab = i;
                click();
                return true;
            }
        }
        for (Button button : buttons) {
            if (button.active && inside(mouseX, mouseY, button.x, button.y, button.width, 14)) {
                click();
                send(button.id);
                return true;
            }
        }
        int x = leftPos + AREA_X + 3;
        int y = topPos + AREA_Y + 4;
        if (tabs.length > 1 && tab == tabs.length - 1 && menu.getCarried().isEmpty() && inside(mouseX, mouseY, x, y, COLUMNS * 18, ROWS * 18)) {
            int index = (int) (mouseX - x) / 18 + ((int) (mouseY - y) / 18 + scroll) * COLUMNS;
            if (index < menu.rows().size()) {
                int action = mouse == GLFW.GLFW_MOUSE_BUTTON_RIGHT ? StoreClickPayload.TOGGLE_DISCARDED
                        : hasShiftDown() ? StoreClickPayload.TAKE_TO_INVENTORY : StoreClickPayload.TAKE;
                PacketDistributor.sendToServer(new StoreClickPayload(menu.containerId, menu.rows().get(index).item(), action));
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, mouse);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (tabs.length > 1 && tab == tabs.length - 1 && inside(mouseX, mouseY, leftPos + AREA_X, topPos + AREA_Y, AREA_WIDTH, AREA_HEIGHT)) {
            scroll -= (int) Math.signum(scrollY);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(font, title, 9, 7, ACCENT, false);
        right(g, subtitle(), imageWidth - 8, 7, MUTED);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        RenderSystem.enableDepthTest();
        renderTooltip(g, mouseX, mouseY);
        if (!menu.getCarried().isEmpty()) {
            return;
        }
        if (!tooltip.isEmpty()) {
            g.renderComponentTooltip(font, tooltip, mouseX, mouseY);
        } else if (hoveredSlot != null && !hoveredSlot.hasItem() && hoveredSlot.index < machine.items().getSlots()) {
            g.renderComponentTooltip(font, wrap("gui.leviathan.slot." + slotKey(hoveredSlot.index)), mouseX, mouseY);
        }
    }
}
