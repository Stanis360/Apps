package io.github.stanis360.vulkanzucht.client;

import io.github.stanis360.vulkanzucht.ModContent;
import io.github.stanis360.vulkanzucht.block.CoreBlockEntity;
import io.github.stanis360.vulkanzucht.logic.Layer;
import io.github.stanis360.vulkanzucht.logic.VolcanoMath;
import io.github.stanis360.vulkanzucht.menu.CoreMenu;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

/** Das Menü zeigt den Berg im Querschnitt, mit allen Schichten und dem Magma im Schlot. */
public final class CoreScreen extends AbstractContainerScreen<CoreMenu> {
    private static final int BACKGROUND = 0xFF211817;
    private static final int PANEL = 0xFF150E0E;
    private static final int BORDER = 0xFFE0662A;
    private static final int SLOT = 0xFF120C0C;
    private static final int SLOT_EDGE = 0xFF5E4640;
    private static final int LAYER_EDGE = 0xFFC98A3A;
    private static final int TEXT = 0xFFF6EDE6;
    private static final int MUTED = 0xFFBBA79D;
    private static final int TITLE = 0xFFFF9A5C;
    private static final int YELLOW = 0xFFFFD25C;
    private static final int GOOD = 0xFF9BE58A;
    private static final int WARN = 0xFFFFB45C;
    private static final int HOVER = 0xFFFFFFFF;
    private static final int DISABLED = 0xFF7A6660;

    private static final int PICTURE_X = 9;
    private static final int PICTURE_Y = 20;
    private static final int PICTURE_WIDTH = 104;
    private static final int PICTURE_HEIGHT = 86;
    private static final int RIGHT_X = 119;
    private static final int RIGHT_WIDTH = 146;
    private static final int BUTTON_HEIGHT = 12;
    private static final int VALVE_Y = 95;
    private static final String[] SLOT_HINTS = {"food", "food", "layer", "output", "output", "output", "heart", "heat", "bellows", "saving", "self_feeding"};
    private static final Set<CoreBlockEntity.Status> FINE = EnumSet.of(CoreBlockEntity.Status.WORKING, CoreBlockEntity.Status.READY, CoreBlockEntity.Status.ERUPTING);

    private enum Button {
        SITE(9, 110, 48, CoreMenu.SITE), UP(59, 110, 12, CoreMenu.UP), DOWN(73, 110, 12, CoreMenu.DOWN),
        NEARER(87, 110, 12, CoreMenu.NEARER), FARTHER(101, 110, 12, CoreMenu.FARTHER),
        RESTACK(9, 124, 104, CoreMenu.RESTACK), IGNITE(119, 110, 68, CoreMenu.IGNITE), COLLAPSE(190, 110, 75, CoreMenu.COLLAPSE);

        final int x;
        final int y;
        final int width;
        final int id;

        Button(int x, int y, int width, int id) {
            this.x = x;
            this.y = y;
            this.width = width;
            this.id = id;
        }

        String key() {
            return "gui.vulkanzucht." + name().toLowerCase(Locale.ROOT);
        }
    }

    private final CoreBlockEntity core;
    private final Map<Integer, ItemStack> ghosts;

    public CoreScreen(CoreMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        core = menu.core;
        imageWidth = CoreMenu.WIDTH;
        imageHeight = CoreMenu.HEIGHT;
        int upgrades = CoreBlockEntity.FIRST_UPGRADE_SLOT;
        ghosts = Map.of(0, new ItemStack(Items.COBBLESTONE), CoreBlockEntity.LAYER_SLOT, new ItemStack(Items.REDSTONE), upgrades, ModContent.HEARTS.getFirst().toStack(),
                upgrades + 1, ModContent.HEAT.toStack(), upgrades + 2, ModContent.BELLOWS.toStack(), upgrades + 3, ModContent.SAVING.toStack(),
                upgrades + 4, ModContent.SELF_FEEDING.toStack());
    }

    @Override
    protected void init() {
        super.init();
        addRenderableWidget(new Valve(leftPos + RIGHT_X, topPos + VALVE_Y));
    }

    private void press(int id) {
        if (minecraft != null && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
        }
    }

    /** Teilt den Druck auf: links alles für den Ausbruch, rechts alles in die Turbinen. */
    private final class Valve extends AbstractSliderButton {
        private int sent = core.valve();

        Valve(int x, int y) {
            super(x, y, RIGHT_WIDTH, BUTTON_HEIGHT, Component.empty(), core.valve() / (double) VolcanoMath.MAX_VALVE);
            setTooltip(Tooltip.create(Component.translatable("gui.vulkanzucht.valve.hint")));
            updateMessage();
        }

        private int setting() {
            return (int) Math.round(value * VolcanoMath.MAX_VALVE);
        }

        @Override
        public void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            int x = getX();
            int y = getY();
            g.fill(x, y, x + width, y + height, isHoveredOrFocused() ? HOVER : SLOT_EDGE);
            g.fill(x + 1, y + 1, x + width - 1, y + height - 1, 0xFF7A2A12);
            g.fill(x + 1, y + 1, x + 1 + (int) ((width - 2) * value), y + height - 1, 0xFF4F6E7C);
            int handle = x + 1 + (int) ((width - 5) * value);
            g.fill(handle, y + 1, handle + 3, y + height - 1, TEXT);
            g.drawCenteredString(font, getMessage(), x + width / 2, y + 2, TEXT);
        }

        @Override
        protected void updateMessage() {
            setMessage(Component.translatable("gui.vulkanzucht.valve", setting()));
        }

        @Override
        protected void applyValue() {
            if (setting() != sent) {
                sent = setting();
                press(sent);
            }
        }
    }

    /** Der Container verschluckt sonst das Ziehen, bevor es beim Regler ankommt. */
    @Override
    public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        if (getFocused() instanceof Valve valve && isDragging() && button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            return valve.mouseDragged(x, y, button, dx, dy);
        }
        return super.mouseDragged(x, y, button, dx, dy);
    }

    @Override
    public boolean mouseClicked(double x, double y, int mouse) {
        Button button = mouse == GLFW.GLFW_MOUSE_BUTTON_LEFT ? buttonAt(x, y) : null;
        if (button != null && enabled(button)) {
            if (minecraft != null) {
                minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
            }
            press(button.id);
            return true;
        }
        return super.mouseClicked(x, y, mouse);
    }

    @Nullable
    private Button buttonAt(double x, double y) {
        for (Button button : Button.values()) {
            if (inside(button.x, button.y, button.width, BUTTON_HEIGHT, x, y)) {
                return button;
            }
        }
        return null;
    }

    private boolean inside(int x, int y, int width, int height, double mouseX, double mouseY) {
        return mouseX >= leftPos + x && mouseX < leftPos + x + width && mouseY >= topPos + y && mouseY < topPos + y + height;
    }

    private boolean enabled(Button button) {
        return switch (button) {
            case IGNITE -> core.canIgnite();
            case COLLAPSE -> core.canIgnite() && VolcanoMath.canCollapse(core.tier(), core.layers().size(), core.calderas());
            case NEARER, FARTHER -> core.site().side != null;
            default -> true;
        };
    }

    // ---------------------------------------------------------------- Zeichnen

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        g.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, BORDER);
        g.fill(leftPos + 1, topPos + 1, leftPos + imageWidth - 1, topPos + imageHeight - 1, BACKGROUND);
        for (Slot slot : menu.slots) {
            int x = leftPos + slot.x;
            int y = topPos + slot.y;
            g.fill(x - 1, y - 1, x + 17, y + 17, slot.index == CoreBlockEntity.LAYER_SLOT ? LAYER_EDGE : SLOT_EDGE);
            g.fill(x, y, x + 16, y + 16, SLOT);
            ItemStack ghost = ghosts.get(slot.index);
            if (ghost != null && !slot.hasItem()) {
                g.renderFakeItem(ghost, x, y);
                g.fill(RenderType.guiGhostRecipeOverlay(), x, y, x + 16, y + 16, 0xB4120C0C);
            }
        }
        section(g, leftPos + PICTURE_X, topPos + PICTURE_Y, partialTick);
        values(g);
        for (Button button : Button.values()) {
            button(g, button, mouseX, mouseY);
        }
    }

    private void values(GuiGraphics g) {
        double share = core.pressureShare();
        bar(g, 20, Component.translatable("gui.vulkanzucht.pressure", (int) (share * 100)), remaining(), share, share >= VolcanoMath.IGNITE_AT ? 0xFFFF4A1C : 0xFFFF8A3C);
        bar(g, 38, Component.translatable("gui.vulkanzucht.energy", number(core.energy())), Component.literal(number(core.energyCapacity())),
                core.energy() / (double) core.energyCapacity(), YELLOW);
        g.drawString(font, Component.translatable("gui.vulkanzucht.output", number(core.output())), leftPos + RIGHT_X, topPos + 57, YELLOW, false);
        boolean allCaught = core.bowlCount() >= core.bowlsNeeded();
        g.drawString(font, Component.translatable("gui.vulkanzucht.taps", core.turbineCount(), core.bowlCount(), core.bowlsNeeded()), leftPos + RIGHT_X, topPos + 68,
                core.turbineCount() == 0 && core.bowlCount() == 0 ? WARN : allCaught ? TEXT : MUTED, false);
        VolcanoMath.Bonus bonus = VolcanoMath.bonus(core.layers());
        g.drawString(font, Component.translatable("gui.vulkanzucht.bonus", factor(bonus.heat()), factor(bonus.steam()), factor(bonus.force())), leftPos + RIGHT_X, topPos + 79,
                MUTED, false);
        Component status = Component.translatable("gui.vulkanzucht.status." + core.status().name().toLowerCase(Locale.ROOT));
        g.drawString(font, status, leftPos + RIGHT_X, topPos + 126, FINE.contains(core.status()) ? GOOD : WARN, false);
    }

    /** Wie lange es bei dieser Einstellung noch bis zum Ausbruch dauert. */
    private Component remaining() {
        double gain = core.heat() * (1 - core.valve() / (double) VolcanoMath.MAX_VALVE);
        if (core.status() == CoreBlockEntity.Status.HUNGRY || gain <= 0) {
            return Component.translatable("gui.vulkanzucht.never");
        }
        long seconds = Math.round(core.pressureLimit() * (1 - core.pressureShare()) / gain / 20);
        return Component.literal(String.format(Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60));
    }

    private void bar(GuiGraphics g, int y, Component label, Component right, double fraction, int color) {
        int x = leftPos + RIGHT_X;
        g.drawString(font, label, x, topPos + y, TEXT, false);
        g.drawString(font, right, x + RIGHT_WIDTH - font.width(right), topPos + y, MUTED, false);
        int top = topPos + y + 10;
        g.fill(x, top, x + RIGHT_WIDTH, top + 4, SLOT);
        g.fill(x, top, x + (int) (RIGHT_WIDTH * Mth.clamp(fraction, 0, 1)), top + 4, color);
    }

    private void button(GuiGraphics g, Button button, int mouseX, int mouseY) {
        int x = leftPos + button.x;
        int y = topPos + button.y;
        boolean on = enabled(button);
        boolean hovered = on && buttonAt(mouseX, mouseY) == button;
        boolean hot = on && (button == Button.IGNITE || button == Button.COLLAPSE);
        g.fill(x, y, x + button.width, y + BUTTON_HEIGHT, hovered ? HOVER : hot ? BORDER : SLOT_EDGE);
        g.fill(x + 1, y + 1, x + button.width - 1, y + BUTTON_HEIGHT - 1, hot ? 0xFF6E2410 : PANEL);
        Component label = switch (button) {
            case SITE -> Component.translatable("gui.vulkanzucht.site." + core.site().name().toLowerCase(Locale.ROOT));
            case RESTACK -> Component.translatable("gui.vulkanzucht.restack." + (core.restack() ? "on" : "off"));
            case COLLAPSE -> Component.translatable("gui.vulkanzucht.collapse", core.calderas(), VolcanoMath.MAX_CALDERAS);
            default -> Component.translatable(button.key());
        };
        g.drawString(font, label, x + (button.width - font.width(label) + 1) / 2, y + 2, on ? TEXT : DISABLED, false);
    }

    // ---------------------------------------------------------------- Querschnitt

    private void section(GuiGraphics g, int x0, int y0, float partialTick) {
        g.enableScissor(x0, y0, x0 + PICTURE_WIDTH, y0 + PICTURE_HEIGHT);
        g.fillGradient(x0, y0, x0 + PICTURE_WIDTH, y0 + PICTURE_HEIGHT, 0xFF2B2340, 0xFF8A4A3A);
        List<Layer> layers = core.layers();
        int n = layers.size();
        float time = core.getLevel() == null ? 0 : core.getLevel().getGameTime() % 24000 + partialTick;
        boolean cold = core.status() == CoreBlockEntity.Status.HUNGRY;
        boolean erupting = core.status() == CoreBlockEntity.Status.ERUPTING;
        int mid = x0 + PICTURE_WIDTH / 2;
        int ground = y0 + PICTURE_HEIGHT - 26;
        // Der größte Berg füllt das Bild gerade aus, kleine wirken nicht verloren.
        double height = 12 + n * 1.35;
        double widthScale = 47 / VolcanoMath.footRadius(26);
        double grown = Math.max(1, 1.6 - n * 0.03);
        smoke(g, mid, ground - (int) height, time, cold ? 0.2f : erupting ? 1 : (float) (0.35 + 0.4 * core.pressureShare()), erupting);
        for (int row = 0; row < (int) height; row++) {
            double f = (row + 0.5) / height;
            int half = (int) Math.round(VolcanoMath.radius(n, f) * widthScale * grown + (row * 7 % 3 - 1) * 0.6);
            int band = Math.min(n - 1, (int) (f * n));
            int color = 0xFF000000 | (n == 0 ? Layer.SLAG.color : layers.get(band).color);
            int y = ground - row - 1;
            g.fill(mid - half, y, mid + half, y + 1, color);
            // Dunklere Fuge zwischen zwei Schichten und Schatten rechts.
            if (n > 0 && (int) ((row + 1.5) / height * n) != band) {
                g.fill(mid - half, y, mid + half, y + 1, 0x50000000);
            }
            g.fill(mid + half / 3, y, mid + half, y + 1, 0x38000000);
        }
        // Sockel
        int foot = (int) Math.round(VolcanoMath.footRadius(n) * widthScale * grown);
        for (int row = 0; row < 22; row++) {
            int half = (int) (foot * Math.pow(1 - row / 22.0, 0.7));
            g.fill(mid - half, ground + row, mid + half, ground + row + 1, row % 5 == 0 ? 0xFF2A2228 : 0xFF352B31);
        }
        magma(g, mid, ground, height, foot, time, cold);
        g.disableScissor();
        g.renderOutline(x0 - 1, y0 - 1, PICTURE_WIDTH + 2, PICTURE_HEIGHT + 2, SLOT_EDGE);
    }

    /** Magmakammer und Schlot. Der Pegel im Schlot ist der Druck. */
    private void magma(GuiGraphics g, int mid, int ground, double height, int foot, float time, boolean cold) {
        double share = core.pressureShare();
        int hot = cold ? 0xFF5A3A34 : 0xFFFF7A1E;
        int bright = cold ? 0xFF6E4A40 : 0xFFFFD04A;
        int chamber = Math.min(foot - 3, 9 + core.layers().size() / 2);
        for (int row = 0; row < 11; row++) {
            int half = (int) (chamber * Math.sqrt(Math.max(0, 1 - Math.pow((row - 5) / 5.5, 2))));
            int wave = (int) Math.round(Math.sin(time * 0.1 + row) * 1.2);
            g.fill(mid - half, ground + 3 + row, mid + half, ground + 4 + row, hot);
            if (half > 4) {
                g.fill(mid - half / 2 + wave, ground + 3 + row, mid + half / 3 + wave, ground + 4 + row, row % 3 == 0 ? bright : hot);
            }
        }
        int pipe = 2 + core.layers().size() / 10;
        g.fill(mid - pipe - 1, ground - (int) height, mid + pipe + 1, ground + 4, 0xFF1C1214);
        int level = (int) (share * (height + 3));
        g.fill(mid - pipe, ground + 4 - level, mid + pipe, ground + 4, hot);
        for (int i = 0; i < level; i += 5) {
            int y = ground + 4 - (int) ((i + time * 0.4) % Math.max(1, level));
            g.fill(mid - pipe + i % (2 * pipe - 1), y, mid - pipe + i % (2 * pipe - 1) + 1, y + 1, bright);
        }
        g.fill(mid - pipe, ground + 4 - level, mid + pipe, ground + 5 - level, bright);
    }

    private static void smoke(GuiGraphics g, int mid, int top, float time, float strength, boolean erupting) {
        for (int i = 0; i < 16; i++) {
            float f = Mth.frac(time * 0.006f * (erupting ? 3 : 1) + i / 16f);
            int size = (int) (2 + f * 7 * strength);
            int x = mid + (int) (Math.sin(i * 2.4 + time * 0.02) * (2 + f * 14 * strength)) + (int) (f * 8);
            int y = top - (int) (f * 46 * (0.4 + strength));
            int alpha = (int) (190 * (1 - f) * Math.min(1, strength + 0.3f));
            g.fill(x - size, y - size, x + size, y + size, alpha << 24 | (erupting && f < 0.35f ? 0xFF9A3A : 0x8D8482));
        }
    }

    // ---------------------------------------------------------------- Texte

    private static String factor(double value) {
        return String.format(Locale.GERMANY, value < 9.95 ? "%.1f" : "%.0f", value);
    }

    private static String number(long value) {
        if (value >= 1_000_000_000_000L) {
            return String.format(Locale.GERMANY, "%.1f T", value / 1e12);
        }
        if (value >= 1_000_000_000) {
            return String.format(Locale.GERMANY, "%.1f G", value / 1e9);
        }
        if (value >= 1_000_000) {
            return String.format(Locale.GERMANY, "%.1f M", value / 1e6);
        }
        return value >= 10_000 ? value / 1000 + " k" : Long.toString(value);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        int stage = VolcanoMath.stage(core.layers().size());
        g.drawString(font, Component.translatable("gui.vulkanzucht.stage." + stage), 9, 7, TITLE, false);
        Component count = Component.translatable("gui.vulkanzucht.layers", core.layers().size(), core.maxLayers());
        g.drawString(font, count, imageWidth - 9 - font.width(count), 7, MUTED, false);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        renderTooltip(g, mouseX, mouseY);
        if (!menu.getCarried().isEmpty()) {
            return;
        }
        if (hoveredSlot != null) {
            if (!hoveredSlot.hasItem() && hoveredSlot.index < SLOT_HINTS.length) {
                if (hoveredSlot.index == CoreBlockEntity.LAYER_SLOT) {
                    g.renderTooltip(font, layerTable(), mouseX, mouseY);
                } else {
                    tip(g, Component.translatable("gui.vulkanzucht.slot." + SLOT_HINTS[hoveredSlot.index], foodPerMinute()), mouseX, mouseY);
                }
            }
            return;
        }
        Button button = buttonAt(mouseX, mouseY);
        if (button != null) {
            tip(g, hint(button), mouseX, mouseY);
        } else if (inside(PICTURE_X, PICTURE_Y, PICTURE_WIDTH, PICTURE_HEIGHT, mouseX, mouseY)) {
            g.renderTooltip(font, layerCounts(), mouseX, mouseY);
        } else if (inside(RIGHT_X, 57, RIGHT_WIDTH, 34, mouseX, mouseY)) {
            double steam = core.heat() * VolcanoMath.bonus(core.layers()).steam();
            double eruption = VolcanoMath.eruptionEnergy(core.pressureLimit(), core.layers());
            tip(g, Component.translatable("gui.vulkanzucht.details", number((long) steam), number((long) eruption), core.bowlsNeeded(), number(core.lastEruption())), mouseX, mouseY);
        }
    }

    private String foodPerMinute() {
        return String.format(Locale.GERMANY, "%,.0f", Math.ceil(core.hunger() * 1200));
    }

    private Component hint(Button button) {
        return switch (button) {
            case COLLAPSE -> core.calderas() >= VolcanoMath.MAX_CALDERAS ? Component.translatable("gui.vulkanzucht.collapse.done")
                    : Component.translatable("gui.vulkanzucht.collapse.hint", VolcanoMath.calderaTier(core.calderas()));
            default -> Component.translatable(button.key() + ".hint");
        };
    }

    private void tip(GuiGraphics g, Component text, int mouseX, int mouseY) {
        g.renderTooltip(font, font.split(text, 190), mouseX, mouseY);
    }

    /** Welches Material welche Schicht ergibt. */
    private List<FormattedCharSequence> layerTable() {
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable("gui.vulkanzucht.slot.layer", VolcanoMath.layerCost(Layer.BASALT, core.layers().size())));
        for (Layer layer : Layer.values()) {
            lines.add(describe(layer));
        }
        return lines.stream().flatMap(line -> font.split(line, 230).stream()).toList();
    }

    private List<FormattedCharSequence> layerCounts() {
        Map<Layer, Integer> counts = new EnumMap<>(Layer.class);
        core.layers().forEach(layer -> counts.merge(layer, 1, Integer::sum));
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable("gui.vulkanzucht.section").withStyle(ChatFormatting.GRAY));
        counts.forEach((layer, count) -> lines.add(Component.literal(count + "× ").append(describe(layer))));
        return lines.stream().flatMap(line -> font.split(line, 230).stream()).toList();
    }

    static Component describe(Layer layer) {
        List<Component> parts = new ArrayList<>();
        part(parts, "heat", layer.heat);
        part(parts, "steam", layer.steam);
        part(parts, "force", layer.force);
        part(parts, "saving", layer.saving);
        Component name = Component.translatable("layer.vulkanzucht." + layer.key()).withStyle(style -> style.withColor(layer.color));
        var line = Component.empty().append(name).append(": ");
        for (int i = 0; i < parts.size(); i++) {
            line.append(i == 0 ? "" : ", ").append(parts.get(i));
        }
        return line;
    }

    private static void part(List<Component> parts, String key, int percent) {
        if (percent > 0) {
            parts.add(Component.translatable("layer.vulkanzucht.effect." + key, percent));
        }
    }

    /** Im Menü steht bei jedem Gegenstand, was er für den Vulkan taugt. */
    @Override
    protected List<Component> getTooltipFromContainerItem(ItemStack stack) {
        List<Component> lines = new ArrayList<>(super.getTooltipFromContainerItem(stack));
        int food = ModContent.foodValue(stack);
        if (food > 0) {
            lines.add(Component.translatable("gui.vulkanzucht.food_value", food).withStyle(ChatFormatting.GOLD));
        }
        Layer layer = ModContent.layerOf(stack);
        if (layer != null) {
            lines.add(Component.translatable("gui.vulkanzucht.layer_value", VolcanoMath.layerCost(layer, core.layers().size())).withStyle(ChatFormatting.GOLD).append(" ")
                    .append(describe(layer)));
        }
        return lines;
    }
}
