package io.github.stanis360.wetterwerkstatt.client;

import io.github.stanis360.wetterwerkstatt.block.MixerBlockEntity;
import io.github.stanis360.wetterwerkstatt.item.BottleItem;
import io.github.stanis360.wetterwerkstatt.logic.Weather;
import io.github.stanis360.wetterwerkstatt.menu.MixerMenu;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public final class MixerScreen extends AbstractContainerScreen<MixerMenu> {
    private static final int ORB_X = 88;
    private static final int ORB_Y = 47;
    private static final int ORB = 26;
    private static final int BOOK_WIDTH = 58;

    private final MixerBlockEntity mixer;

    public MixerScreen(MixerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        mixer = menu.machine;
        imageWidth = MixerMenu.WIDTH;
        imageHeight = MixerMenu.HEIGHT;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        renderTooltip(g, mouseX, mouseY);
        MixerBlockEntity.Plan plan = mixer.plan();
        if (hoveredSlot != null && hoveredSlot.index < MixerBlockEntity.SLOTS && !hoveredSlot.hasItem() && menu.getCarried().isEmpty()) {
            g.renderTooltip(font, Component.translatable("gui.wetterwerkstatt.mixer.slot." + hoveredSlot.index), mouseX, mouseY);
        } else if (plan != null && Math.hypot(mouseX - leftPos - ORB_X, mouseY - topPos - ORB_Y) < ORB) {
            g.renderTooltip(font, plan.result(), mouseX, mouseY);
        }
    }

    private boolean overBook(double mouseX, double mouseY) {
        return Style.inside(mouseX, mouseY, leftPos + imageWidth - BOOK_WIDTH - 7, topPos + 6, BOOK_WIDTH, 14);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = leftPos;
        int y = topPos;
        Style.panel(g, x, y, imageWidth, imageHeight);
        Style.button(g, x + imageWidth - BOOK_WIDTH - 7, y + 6, BOOK_WIDTH, 14, Component.translatable("gui.wetterwerkstatt.almanac"), false, overBook(mouseX, mouseY), true);
        float progress = mixer.progress();
        pipes(g, x, y, progress);
        orb(g, x + ORB_X, y + ORB_Y, progress, partialTick);
        for (Slot slot : menu.slots) {
            Style.slot(g, x + slot.x, y + slot.y);
        }
        MixerBlockEntity.Plan plan = mixer.plan();
        Slot stir = menu.slots.get(MixerBlockEntity.STIR);
        if (plan != null && !stir.hasItem()) {
            ghost(g, AlmanacScreen.first(plan.stir()), x + stir.x, y + stir.y);
        }
    }

    static void ghost(GuiGraphics g, ItemStack stack, int x, int y) {
        if (!stack.isEmpty()) {
            g.renderFakeItem(stack, x, y);
            g.pose().pushPose();
            g.pose().translate(0, 0, 200);
            g.fill(x, y, x + 16, y + 16, 0xA00B101D);
            g.pose().popPose();
        }
    }

    /** Leitungen von den Flaschen in die Kugel und weiter zum Ergebnis. */
    private void pipes(GuiGraphics g, int x, int y, float progress) {
        for (int i = 0; i < 2; i++) {
            Weather weather = BottleItem.weather(menu.slots.get(i).getItem());
            int color = weather == null ? Style.LINE : 0xFF000000 | weather.color();
            int sy = MixerMenu.SLOT[i][1] + 8;
            int ey = i == 0 ? ORB_Y - 5 : ORB_Y + 5;
            g.fill(x + 43, y + sy - 1, x + 53, y + sy + 1, color);
            g.fill(x + 51, y + Math.min(sy, ey) - 1, x + 53, y + Math.max(sy, ey) + 1, color);
            g.fill(x + 51, y + ey - 1, x + ORB_X - ORB + 2, y + ey + 1, color);
        }
        int from = ORB_X + ORB - 1;
        int to = MixerMenu.SLOT[MixerBlockEntity.RESULT][0] - 2;
        int ry = MixerMenu.SLOT[MixerBlockEntity.RESULT][1] + 8;
        g.fill(x + from, y + ry - 1, x + to, y + ry + 1, Style.LINE);
        MixerBlockEntity.Plan plan = mixer.plan();
        if (plan != null && progress > 0) {
            g.fill(x + from, y + ry - 1, x + from + Math.round((to - from) * progress), y + ry + 1, 0xFF000000 | plan.weather().color());
        }
    }

    private void orb(GuiGraphics g, int cx, int cy, float progress, float partialTick) {
        Weather a = BottleItem.weather(menu.slots.get(0).getItem());
        Weather b = BottleItem.weather(menu.slots.get(1).getItem());
        MixerBlockEntity.Plan plan = mixer.plan();
        int left = a == null ? 0x1C2740 : a.color();
        int right = b == null ? a == null || plan == null ? 0x1C2740 : a.color() : b.color();
        int target = plan == null ? 0x1C2740 : plan.weather().color();
        float time = Util.getMillis() % 100000 / 1000f * (mixer.working() ? 3.2f : 0.7f);
        for (int dy = -ORB; dy < ORB; dy++) {
            int half = (int) Math.sqrt(ORB * ORB - (dy + 0.5) * (dy + 0.5));
            g.fill(cx - half - 1, cy + dy, cx + half + 1, cy + dy + 1, Style.BRASS_DARK);
            for (int dx = -half + 1; dx < half - 1; dx += 2) {
                // Zwei Farben, die sich als Spirale umeinander drehen.
                double r = Math.sqrt(dx * dx + dy * dy) / ORB;
                double swirl = Math.sin(Math.atan2(dy, dx) + r * 4.5 - time) * 0.5 + 0.5;
                int color = SkyView.mix(SkyView.mix(left, right, (float) (swirl > 0.55 ? 1 : swirl < 0.45 ? 0 : 0.5)), target, progress);
                float shade = (float) (0.42 + 0.3 * (1 - r) + (dx + dy < -ORB * 0.7 ? 0.12 : 0));
                g.fill(cx + dx, cy + dy, Math.min(cx + dx + 2, cx + half - 1), cy + dy + 1, 0xFF000000 | SkyView.mix(0x0B101D, color, shade));
            }
        }
        // Glanz auf dem Glas
        g.fill(cx - 15, cy - 16, cx - 9, cy - 14, 0x70FFFFFF);
        g.fill(cx - 18, cy - 13, cx - 16, cy - 7, 0x50FFFFFF);
        if (plan != null) {
            Style.icon(g, plan.weather(), cx - 16, cy - 16, 32);
            if (plan.grade() > 1) {
                String grade = "I".repeat(plan.grade());
                g.drawString(font, grade, cx + 14 - font.width(grade), cy + 10, Style.TEXT, true);
            }
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(font, title, 9, 9, Style.BRASS, false);
        MixerBlockEntity.Status status = mixer.status();
        MixerBlockEntity.Plan plan = mixer.plan();
        Component text = switch (status) {
            case NEEDS_STIR -> Component.translatable("gui.wetterwerkstatt.mixer.needs_stir", AlmanacScreen.first(plan.stir()).getHoverName());
            case WORKING -> Component.translatable("gui.wetterwerkstatt.mixer.working", BottleItem.title(plan.weather(), plan.grade()), Mth.floor(mixer.progress() * 100));
            default -> Component.translatable("gui.wetterwerkstatt.mixer." + status.name().toLowerCase(java.util.Locale.ROOT));
        };
        g.drawString(font, text, (imageWidth - font.width(text)) / 2, 101, status == MixerBlockEntity.Status.WORKING ? Style.GOOD
                : status == MixerBlockEntity.Status.EMPTY ? Style.MUTED : Style.WARN, false);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (overBook(mouseX, mouseY)) {
            MixerBlockEntity.Plan plan = mixer.plan();
            if (plan != null) {
                AlmanacScreen.select(plan.weather());
            }
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1));
            minecraft.pushGuiLayer(new AlmanacScreen());
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}
