package io.github.stanis360.schleimlabor.client;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.stanis360.schleimlabor.logic.Species;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import org.jetbrains.annotations.Nullable;

/** Gemeinsames Aussehen der beiden Menüs: dunkles Glas mit grünem Rand. */
public abstract class LabScreen<M extends AbstractContainerMenu> extends AbstractContainerScreen<M> {
    static final int DARK = 0xFF0B1716;
    static final int EDGE = 0xFF3C6F66;
    static final int TEXT = 0xFFE9F7EE;
    static final int MUTED = 0xFF93B5AB;
    static final int GOO = 0xFF8EE05A;
    static final int GOLD = 0xFFFFD267;
    static final int BAD = 0xFFFF8A73;

    /** Eine anklickbare Fläche des letzten Bildes. {@code item} zeigt JEI, was unter der Maus liegt. */
    public record Spot(int x, int y, int w, int h, @Nullable Click click, @Nullable List<Component> tip, ItemStack item, FluidStack fluid) {
        boolean holds(double mx, double my) {
            return mx >= x && my >= y && mx < x + w && my < y + h;
        }
    }

    public interface Click {
        void run(int button);
    }

    final List<Spot> spots = new ArrayList<>();

    LabScreen(M menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    static Component text(String key, Object... args) {
        return Component.translatable("gui.schleimlabor." + key, args);
    }

    static Component gray(Component text) {
        return text.copy().withStyle(ChatFormatting.GRAY);
    }

    /** 1234 wird zu 1,2k. */
    static String brief(long n) {
        if (n < 1000) {
            return Long.toString(n);
        }
        double v = n;
        String unit = "";
        for (String u : new String[] {"k", "M", "G"}) {
            if (v < 1000) {
                break;
            }
            v /= 1000;
            unit = u;
        }
        String number = v < 10 ? String.format(Locale.ROOT, "%.1f", v) : Long.toString((long) v);
        return (number.endsWith(".0") ? number.substring(0, number.length() - 2) : number.replace('.', ',')) + unit;
    }

    // ---------------------------------------------------------------- Zeichnen

    void frame(GuiGraphics g, Component heading, int accent) {
        int r = leftPos + imageWidth;
        int b = topPos + imageHeight;
        g.fill(leftPos - 3, topPos - 2, r + 3, b + 2, DARK);
        g.fill(leftPos - 2, topPos - 3, r + 2, b + 3, DARK);
        g.fillGradient(leftPos - 2, topPos - 2, r + 2, b + 2, 0xFF7FC8B4, 0xFF2D5A54);
        g.fill(leftPos, topPos, r, b, DARK);
        g.fillGradient(leftPos + 1, topPos + 1, r - 1, b - 1, 0xFF1F3B39, 0xFF142827);
        g.fillGradient(leftPos + 1, topPos + 1, r - 1, topPos + 14, 0xFF2F5C56, 0xFF234743);
        // Schleim tropft vom Kopf des Fensters.
        g.fill(leftPos + 1, topPos + 14, r - 1, topPos + 15, accent);
        for (int i = 0; i < imageWidth / 9; i++) {
            int x = leftPos + 5 + i * 9 + (i * 7919 >> 2) % 4;
            int drop = 1 + (i * 31 + 3) % 5 / 2;
            if (x + 2 < r - 2) {
                g.fill(x, topPos + 15, x + 2, topPos + 15 + drop, accent);
            }
        }
        g.drawString(font, heading, leftPos + 7, topPos + 4, TEXT, false);
    }

    void inset(GuiGraphics g, int x, int y, int w, int h, int edge) {
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, edge);
        g.fill(x, y, x + w, y + h, DARK);
    }

    void playerSlots(GuiGraphics g, int from) {
        for (int i = from; i < menu.slots.size(); i++) {
            Slot slot = menu.slots.get(i);
            inset(g, leftPos + slot.x, topPos + slot.y, 16, 16, 0xFF2C524C);
        }
    }

    /** Kleine Schrift. Zu lange Zeilen werden noch kleiner, statt abgeschnitten zu werden. */
    void small(GuiGraphics g, Component line, float x, float y, int color, int width) {
        float scale = Math.min(0.75f, width / (float) Math.max(1, font.width(line)));
        g.pose().pushPose();
        g.pose().translate(x, y + (0.75f - scale) * 4, 0);
        g.pose().scale(scale, scale, 1);
        g.drawString(font, line, 0, 0, color, false);
        g.pose().popPose();
    }

    void button(GuiGraphics g, int x, int y, int w, int h, Component label, boolean on, boolean enabled, int mouseX, int mouseY, @Nullable List<Component> tip, Click click) {
        boolean hover = enabled && mouseX >= x && mouseY >= y && mouseX < x + w && mouseY < y + h;
        g.fill(x, y, x + w, y + h, hover ? 0xFFF2FFF0 : on ? GOO : EDGE);
        g.fillGradient(x + 1, y + 1, x + w - 1, y + h - 1, on ? 0xFF4C8A35 : 0xFF2F5953, on ? 0xFF2F5F20 : 0xFF1D3B37);
        float scale = Math.min(1, (w - 5) / (float) Math.max(1, font.width(label)));
        g.pose().pushPose();
        g.pose().translate(x + w / 2f - font.width(label) * scale / 2, y + h / 2f - 4 * scale + (scale < 1 ? 0.5f : 0), 0);
        g.pose().scale(scale, scale, 1);
        g.drawString(font, label, 0, 0, enabled ? TEXT : 0xFF6F8C84, true);
        g.pose().popPose();
        spots.add(new Spot(x, y, w, h, enabled ? click : null, tip, ItemStack.EMPTY, FluidStack.EMPTY));
    }

    /** Ein Gegenstand mit beliebig großer Zahl darunter. */
    void item(GuiGraphics g, ItemStack stack, int count, int x, int y) {
        if (stack.isEmpty()) {
            return;
        }
        g.renderItem(stack, x, y);
        g.renderItemDecorations(font, stack, x, y, "");
        if (count > 1) {
            String number = brief(count);
            float scale = number.length() > 2 ? 0.66f : 1;
            g.pose().pushPose();
            g.pose().translate(x + 17 - font.width(number) * scale, y + 17 - 8 * scale, 200);
            g.pose().scale(scale, scale, 1);
            g.drawString(font, number, 0, 0, 0xFFFFFFFF, true);
            g.pose().popPose();
        }
    }

    void portrait(GuiGraphics g, Species species, int x, int y, float pixels, float turn, float beat, boolean busy, ItemStack inside) {
        PoseStack pose = g.pose();
        pose.pushPose();
        pose.translate(x, y, 150);
        pose.scale(pixels, -pixels, pixels);
        pose.mulPose(Axis.XP.rotationDegrees(14));
        pose.mulPose(Axis.YP.rotationDegrees(turn));
        Lighting.setupForEntityInInventory();
        SlimeModel.draw(pose, g.bufferSource(), species, 1, beat, busy, LightTexture.FULL_BRIGHT, inside);
        g.flush();
        Lighting.setupFor3DItems();
        pose.popPose();
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        if (menu.getCarried().isEmpty() || hoveredSlot == null) {
            for (int i = spots.size() - 1; i >= 0; i--) {
                Spot spot = spots.get(i);
                if (spot.holds(mouseX, mouseY) && spot.tip() != null) {
                    g.renderTooltip(font, spot.tip(), Optional.empty(), mouseX, mouseY);
                    return;
                }
            }
        }
        renderTooltip(g, mouseX, mouseY);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {}

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        for (int i = spots.size() - 1; i >= 0; i--) {
            Spot spot = spots.get(i);
            if (spot.click() != null && button < 2 && spot.holds(x, y)) {
                minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK.value(), 1.2f, 0.12f));
                spot.click().run(button);
                return true;
            }
        }
        return super.mouseClicked(x, y, button);
    }

    /** Für JEI. */
    @Nullable
    public Spot spotAt(double x, double y) {
        for (int i = spots.size() - 1; i >= 0; i--) {
            Spot spot = spots.get(i);
            if (spot.holds(x, y) && (!spot.item().isEmpty() || !spot.fluid().isEmpty())) {
                return spot;
            }
        }
        return null;
    }
}
