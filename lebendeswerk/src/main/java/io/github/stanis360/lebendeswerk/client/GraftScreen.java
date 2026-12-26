package io.github.stanis360.lebendeswerk.client;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.stanis360.lebendeswerk.Content;
import io.github.stanis360.lebendeswerk.item.Living;
import io.github.stanis360.lebendeswerk.logic.Graft;
import io.github.stanis360.lebendeswerk.net.GraftAction;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/** Alle Module des getragenen Anzugs auf einen Blick. Klick schaltet um, Umschalt-Klick nimmt heraus. */
public final class GraftScreen extends Screen {
    static final KeyMapping KEY = new KeyMapping("key.lebendeswerk.suit", KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K, "itemGroup.lebendeswerk");
    private static final EquipmentSlot[] ROWS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final int WIDTH = 236;
    private static final int ROW = 44;

    private record Spot(int x, int y, EquipmentSlot slot, Graft graft) {}

    private final List<Spot> spots = new ArrayList<>();

    GraftScreen() {
        super(Component.translatable("gui.lebendeswerk.suit"));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private int left() {
        return (width - WIDTH) / 2;
    }

    private int top() {
        return (height - 4 * ROW - 54) / 2;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);
        int x = left();
        int y = top();
        int h = 4 * ROW + 54;
        g.fill(x, y, x + WIDTH, y + h, 0xFF0E0F11);
        g.fill(x + 1, y + 1, x + WIDTH - 1, y + h - 1, 0xFFC9CBD0);
        g.fill(x + 3, y + 3, x + WIDTH - 3, y + h - 3, 0xFF2A2C31);
        g.drawString(font, title, x + 9, y + 8, 0xFFFFC95A, false);
        spots.clear();
        for (int i = 0; i < ROWS.length; i++) {
            row(g, x + 8, y + 21 + i * ROW, ROWS[i]);
        }
        List<FormattedCharSequence> hint = font.split(Component.translatable("gui.lebendeswerk.suit_hint"), WIDTH - 16);
        for (int i = 0; i < Math.min(3, hint.size()); i++) {
            g.drawString(font, hint.get(i), x + 9, y + 22 + 4 * ROW + i * 9, 0xFFA9ADB6, false);
        }
    }

    private void row(GuiGraphics g, int x, int y, EquipmentSlot slot) {
        g.fill(x, y, x + WIDTH - 16, y + ROW - 3, 0xFF1B1D21);
        ItemStack stack = minecraft.player.getItemBySlot(slot);
        if (!Living.is(stack)) {
            g.drawString(font, Component.translatable("gui.lebendeswerk.not_worn", Component.translatable("part.lebendeswerk." + slot.getName())), x + 6, y + 16, 0xFF6C7078, false);
            return;
        }
        g.renderItem(stack, x + 4, y + 3);
        g.drawString(font, stack.getHoverName(), x + 25, y + 3, 0xFFF1F2F4, false);
        g.fill(x + 25, y + 14, x + 145, y + 18, 0xFF0C0D0F);
        int full = (int) Math.ceil(118.0 * Living.energy(stack) / Living.capacity(stack));
        g.fill(x + 26, y + 15, x + 26 + full, y + 17, 0xFFFF8038);
        String charge = WorkScreen.shorten(Living.energy(stack)) + " / " + WorkScreen.shorten(Living.capacity(stack)) + " FE";
        g.drawString(font, charge, x + WIDTH - 22 - font.width(charge), y + 12, 0xFFA9ADB6, false);
        int at = x + 25;
        for (Graft graft : Graft.values()) {
            if (!graft.fits(Living.part(stack))) {
                continue;
            }
            int level = Living.installed(stack, graft);
            boolean on = level > 0 && !Living.off(stack, graft);
            g.fill(at - 1, y + 21, at + 17, y + 39, on ? 0xFFFF8038 : 0xFF43464D);
            g.fill(at, y + 22, at + 16, y + 38, 0xFF26282D);
            g.renderItem(Content.GRAFT_ITEMS.get(graft).toStack(), at, y + 22);
            if (!on) {
                g.fill(net.minecraft.client.renderer.RenderType.guiOverlay(), at, y + 22, at + 16, y + 38, 200, level > 0 ? 0x90101114 : 0xC8101114);
            }
            if (graft.max > 1) {
                g.drawString(font, level + "/" + graft.max, at + 19, y + 26, level > 0 ? 0xFFF1F2F4 : 0xFF6C7078, false);
            }
            spots.add(new Spot(at, y + 22, slot, graft));
            at += graft.max > 1 ? 42 : 23;
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        Spot spot = spot(mouseX, mouseY);
        if (spot != null) {
            ItemStack stack = minecraft.player.getItemBySlot(spot.slot);
            int level = Living.installed(stack, spot.graft);
            List<FormattedCharSequence> tip = new ArrayList<>(font.split(Living.name(spot.graft, level), 200));
            tip.addAll(font.split(Component.translatable("graft.lebendeswerk." + spot.graft.id()).withStyle(ChatFormatting.GRAY), 200));
            Component state = Component.translatable(level == 0 ? "gui.lebendeswerk.missing" : Living.off(stack, spot.graft) ? "gui.lebendeswerk.off" : "gui.lebendeswerk.on");
            tip.addAll(font.split(state.copy().withStyle(level == 0 ? ChatFormatting.DARK_GRAY : Living.off(stack, spot.graft) ? ChatFormatting.RED : ChatFormatting.GREEN), 200));
            g.renderTooltip(font, tip, mouseX, mouseY);
        }
    }

    private Spot spot(double x, double y) {
        for (Spot spot : spots) {
            if (x >= spot.x - 1 && x < spot.x + 17 && y >= spot.y - 1 && y < spot.y + 17) {
                return spot;
            }
        }
        return null;
    }

    @Override
    public boolean mouseClicked(double x, double y, int key) {
        Spot spot = spot(x, y);
        if (spot != null && key == 0 && Living.installed(minecraft.player.getItemBySlot(spot.slot), spot.graft) > 0) {
            PacketDistributor.sendToServer(new GraftAction(spot.slot.ordinal(), spot.graft.ordinal(), hasShiftDown()));
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
            return true;
        }
        return super.mouseClicked(x, y, key);
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (KEY.matches(key, scan)) {
            onClose();
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }
}
