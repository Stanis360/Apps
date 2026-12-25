package io.github.stanis360.wetterwerkstatt.client;

import io.github.stanis360.wetterwerkstatt.block.CannonBlockEntity;
import io.github.stanis360.wetterwerkstatt.item.BottleItem;
import io.github.stanis360.wetterwerkstatt.logic.Weather;
import io.github.stanis360.wetterwerkstatt.logic.WeatherMath;
import io.github.stanis360.wetterwerkstatt.menu.CannonMenu;
import io.github.stanis360.wetterwerkstatt.world.WeatherCell;
import java.util.List;
import java.util.Locale;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public final class CannonScreen extends AbstractContainerScreen<CannonMenu> {
    private static final int VIEW_X = 8;
    private static final int VIEW_Y = 21;
    private static final int VIEW_WIDTH = 214;
    private static final int VIEW_HEIGHT = 52;

    private record Button(int id, String name, int x, int y, int width) {}

    private static final List<Button> BUTTONS = List.of(
            new Button(CannonMenu.SHOOT, "shoot", 8, 108, 60),
            new Button(CannonMenu.AUTO, "auto", 71, 108, 72),
            new Button(CannonMenu.NARROWER, "narrower", 147, 108, 16),
            new Button(CannonMenu.WIDER, "wider", 206, 108, 16),
            new Button(CannonMenu.FORGET, "forget", 173, 87, 49),
            new Button(CannonMenu.STOP, "stop", 164, 54, 52));

    private final CannonBlockEntity cannon;

    public CannonScreen(CannonMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        cannon = menu.machine;
        imageWidth = CannonMenu.WIDTH;
        imageHeight = CannonMenu.HEIGHT;
    }

    private boolean visible(Button button) {
        return button.id != CannonMenu.STOP || cannon.current() != null;
    }

    private boolean over(Button button, double mouseX, double mouseY) {
        return visible(button) && Style.inside(mouseX, mouseY, leftPos + button.x, topPos + button.y, button.width, 17);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        renderTooltip(g, mouseX, mouseY);
        if (!menu.getCarried().isEmpty()) {
            return;
        }
        if (hoveredSlot != null && hoveredSlot.index < CannonBlockEntity.SLOTS && !hoveredSlot.hasItem()) {
            int slot = hoveredSlot.index;
            Component text = slot >= CannonBlockEntity.STEPS ? CannonBlockEntity.upgrade(slot).getDescription()
                    : cannon.planned(slot).isEmpty() ? Component.translatable("gui.wetterwerkstatt.cannon.step")
                    : Component.translatable("gui.wetterwerkstatt.cannon.step.waiting", cannon.planned(slot).getHoverName());
            g.renderTooltip(font, text, mouseX, mouseY);
        }
        for (Button button : BUTTONS) {
            if (over(button, mouseX, mouseY)) {
                g.renderTooltip(font, font.split(Component.translatable("gui.wetterwerkstatt.cannon." + button.name + ".hint"), 180), mouseX, mouseY);
            }
        }
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        Style.panel(g, leftPos, topPos, imageWidth, imageHeight);
        view(g, leftPos + VIEW_X, topPos + VIEW_Y, partialTick);
        for (Slot slot : menu.slots) {
            Style.slot(g, leftPos + slot.x, topPos + slot.y);
        }
        int next = cannon.nextStep();
        for (int i = 0; i < CannonBlockEntity.STEPS; i++) {
            int x = leftPos + CannonMenu.STEP_X + i * 18;
            int y = topPos + CannonMenu.STEP_Y;
            if (!menu.slots.get(i).hasItem()) {
                MixerScreen.ghost(g, cannon.planned(i), x, y);
            }
            if (i == next) {
                g.fill(x - 1, y + 17, x + 17, y + 19, Style.BRASS);
            }
        }
        for (int i = CannonBlockEntity.STEPS; i < CannonBlockEntity.SLOTS; i++) {
            Slot slot = menu.slots.get(i);
            if (!slot.hasItem()) {
                MixerScreen.ghost(g, new ItemStack(CannonBlockEntity.upgrade(i)), leftPos + slot.x, topPos + slot.y);
            }
        }
        for (Button button : BUTTONS) {
            if (visible(button)) {
                boolean on = button.id == CannonMenu.AUTO && cannon.automatic();
                Component text = switch (button.id) {
                    case CannonMenu.AUTO -> Component.translatable("gui.wetterwerkstatt.cannon.auto." + (on ? "on" : "off"));
                    case CannonMenu.NARROWER -> Component.literal("-");
                    case CannonMenu.WIDER -> Component.literal("+");
                    default -> Component.translatable("gui.wetterwerkstatt.cannon." + button.name);
                };
                boolean enabled = switch (button.id) {
                    case CannonMenu.SHOOT -> next >= 0 && cannon.status() != CannonBlockEntity.Status.NO_SKY;
                    case CannonMenu.NARROWER -> cannon.radius() > WeatherMath.MIN_RADIUS;
                    case CannonMenu.WIDER -> cannon.radius() < cannon.maxRadius();
                    default -> true;
                };
                Style.button(g, leftPos + button.x, topPos + button.y, button.width, 17, text, on, over(button, mouseX, mouseY), enabled);
            }
        }
    }

    /** Fenster in den Himmel: zeigt das Wetter, das gerade über der Kanone hängt. */
    private void view(GuiGraphics g, int x, int y, float partialTick) {
        WeatherCell cell = cannon.current();
        Weather weather = cell == null ? null : cell.weather();
        int high = weather == null ? 0x23406E : weather.dark();
        int low = weather == null ? 0x5F86B8 : SkyView.mix(weather.dark(), weather.color(), 0.35f);
        g.fill(x, y, x + VIEW_WIDTH, y + VIEW_HEIGHT, Style.LINE);
        g.fillGradient(x + 1, y + 1, x + VIEW_WIDTH - 1, y + VIEW_HEIGHT - 1, 0xFF000000 | high, 0xFF000000 | low);
        g.enableScissor(x + 1, y + 1, x + VIEW_WIDTH - 1, y + VIEW_HEIGHT - 1);
        float time = Util.getMillis() % 1_000_000 / 50f;
        RandomSource random = RandomSource.create(5);
        Look look = weather == null ? null : Look.of(weather);
        int clouds = look == null ? 3 : 3 + Math.round(look.cover() * 9);
        for (int i = 0; i < clouds; i++) {
            float speed = 0.05f + (look == null ? 0 : look.drift()) * (0.6f + random.nextFloat() * 0.6f);
            int cw = 20 + random.nextInt(22);
            int cx = x + Math.floorMod(Math.round(random.nextInt(260) + time * speed), VIEW_WIDTH + 60) - 50;
            int cy = y + 1 + random.nextInt(14);
            int color = look == null ? 0xE8F0FA : SkyView.mix(look.cloud(), look.shade(), random.nextFloat() * 0.6f);
            g.fill(cx, cy + 3, cx + cw, cy + 9, 0xC0000000 | color);
            g.fill(cx + 5, cy, cx + cw - 7, cy + 3, 0xC0000000 | SkyView.mix(color, 0xFFFFFF, 0.25f));
        }
        if (look != null && look.fall() != null) {
            int fallColor = switch (look.fall()) {
                case RAIN -> 0xA9C6FF;
                case SNOW -> 0xFFFFFF;
                case GOLD -> 0xFFE27A;
                case SPARK -> 0xFFB04A;
            };
            boolean slow = look.fall() == Look.Fall.SNOW || look.fall() == Look.Fall.SPARK;
            for (int i = 0; i < 70 * look.dense(); i++) {
                int px = x + random.nextInt(VIEW_WIDTH);
                float speed = (slow ? 0.35f : 1.6f) * (0.7f + 0.6f * random.nextFloat());
                int py = Math.floorMod(Math.round(random.nextInt(VIEW_HEIGHT) + time * (look.fall().speed < 0 ? -speed : speed)), VIEW_HEIGHT);
                g.fill(px, y + py, px + 1, y + py + (slow ? 1 : 4), 0xB0000000 | fallColor);
            }
        }
        g.disableScissor();
        int middle = y + VIEW_HEIGHT / 2;
        // Hinter der Schrift dunkler, damit sie bei jedem Wetter lesbar bleibt.
        g.fill(x + 6, y + 7, x + 154, y + VIEW_HEIGHT - 7, 0xA00B101D);
        if (cell == null) {
            g.drawString(font, Component.translatable("gui.wetterwerkstatt.cannon.clear"), x + 13, middle - 9, Style.TEXT, false);
            g.drawString(font, statusText(), x + 13, middle + 2, statusColor(), false);
            return;
        }
        int left = cell.left(cannon.getLevel().getGameTime());
        Style.icon(g, weather, x + 9, middle - 16, 32);
        g.drawString(font, BottleItem.title(weather, cell.grade()), x + 47, middle - 15, Style.TEXT, false);
        g.drawString(font, Component.translatable("gui.wetterwerkstatt.cannon.left", WeatherMath.clock(left)), x + 47, middle - 4, Style.MUTED, false);
        g.drawString(font, Component.translatable("gui.wetterwerkstatt.cannon.machines", menu.driven()), x + 47, middle + 7, Style.MUTED, false);
        float share = Mth.clamp(left / (float) Math.max(1, cell.end() - cell.start()), 0, 1);
        g.fill(x + 1, y + VIEW_HEIGHT - 3, x + 1 + Math.round((VIEW_WIDTH - 2) * share), y + VIEW_HEIGHT - 1, 0xFF000000 | weather.color());
    }

    private Component statusText() {
        return Component.translatable("gui.wetterwerkstatt.cannon.status." + cannon.status().name().toLowerCase(Locale.ROOT));
    }

    private int statusColor() {
        return switch (cannon.status()) {
            case NO_SKY, EMPTY, PAUSED -> Style.WARN;
            default -> Style.GOOD;
        };
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(font, title, 9, 9, Style.BRASS, false);
        CannonBlockEntity.Status status = cannon.status();
        if (cannon.current() != null || status == CannonBlockEntity.Status.PAUSED) {
            Component text = cannon.automatic() && cannon.nextStep() < 0 ? Component.translatable("gui.wetterwerkstatt.cannon.status.empty") : statusText();
            g.drawString(font, text, imageWidth - 9 - font.width(text), 9, statusColor(), false);
        }
        g.drawString(font, Component.translatable("gui.wetterwerkstatt.cannon.program"), 9, 77, Style.MUTED, false);
        Component range = Component.translatable("gui.wetterwerkstatt.blocks", cannon.radius());
        g.drawString(font, range, 185 - font.width(range) / 2, 113, Style.TEXT, false);
        g.drawString(font, playerInventoryTitle, 9, 129, Style.MUTED, false);
        g.drawString(font, String.valueOf(cannon.maxRadius()), CannonMenu.UPGRADE_X + 20, CannonMenu.UPGRADE_Y + 4, Style.TEXT, false);
        g.drawString(font, WeatherMath.clock(cannon.duration()), CannonMenu.UPGRADE_X + 20, CannonMenu.UPGRADE_Y + 24, Style.TEXT, false);
        g.drawString(font, Math.round(cannon.saving() * 100) + " %", CannonMenu.UPGRADE_X + 20, CannonMenu.UPGRADE_Y + 44, Style.TEXT, false);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        for (Button b : BUTTONS) {
            if (over(b, mouseX, mouseY)) {
                minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, b.id);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}
