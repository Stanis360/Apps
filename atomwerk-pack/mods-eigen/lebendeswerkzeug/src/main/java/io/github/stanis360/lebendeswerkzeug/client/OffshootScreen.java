package io.github.stanis360.lebendeswerkzeug.client;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.math.Axis;
import io.github.stanis360.lebendeswerkzeug.logic.LifeMath;
import io.github.stanis360.lebendeswerkzeug.logic.Trait;
import io.github.stanis360.lebendeswerkzeug.offshoot.Gene;
import io.github.stanis360.lebendeswerkzeug.offshoot.Kind;
import io.github.stanis360.lebendeswerkzeug.offshoot.OffshootBlockEntity;
import io.github.stanis360.lebendeswerkzeug.offshoot.OffshootMenu;
import io.github.stanis360.lebendeswerkzeug.offshoot.OffshootMenu.Button;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

public final class OffshootScreen extends AbstractContainerScreen<OffshootMenu> {
    private record Hit(int x, int y, int width, int height, Button button, List<Component> tip) {
        boolean at(double mouseX, double mouseY) {
            return mouseX >= x && mouseY >= y && mouseX < x + width && mouseY < y + height;
        }
    }

    private final List<Hit> hits = new ArrayList<>();

    public OffshootScreen(OffshootMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = OffshootMenu.WIDTH;
        imageHeight = OffshootMenu.HEIGHT;
        inventoryLabelY = OffshootMenu.INVENTORY_Y - 10;
    }

    private static Component text(String key, Object... args) {
        return Component.translatable("gui.lebendeswerkzeug." + key, args);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mouseX, int mouseY) {
        Panels.window(g, leftPos, topPos, imageWidth, imageHeight);
        for (Slot slot : menu.slots) {
            Panels.inset(g, leftPos + slot.x - 1, topPos + slot.y - 1, 18, 18);
        }
        int x = leftPos + 8;
        int y = topPos + 21;
        Panels.inset(g, x, y, 34, 34);
        g.fillGradient(x + 1, y + 1, x + 33, y + 33, Boxes.shade(Critter.metal(menu.stage()), 0.42f), 0xFF1F1620);
        g.pose().pushPose();
        g.pose().translate(x + 17, y + 17, 100);
        g.pose().scale(26, -26, 26);
        g.pose().mulPose(Axis.XP.rotationDegrees(18));
        g.pose().mulPose(Axis.YP.rotationDegrees(205));
        Lighting.setupFor3DItems();
        new Critter(g.pose(), g.bufferSource().getBuffer(Critter.TYPE), LightTexture.FULL_BRIGHT, menu.stage()).offshoot(menu.kind, Morph.ticks + partial, menu.stage(), 0, 0, 0);
        g.flush();
        g.pose().popPose();
        hits.clear();
        int bx = leftPos + 46;
        int pace = Math.max(LifeMath.interval(menu.stage()), OffshootBlockEntity.PACES[Math.clamp(menu.pace(), 0, OffshootBlockEntity.PACES.length - 1)]);
        Component time = pace < 20 ? text("pace.ticks", pace) : text("pace.seconds", pace / 20);
        List<Component> tip = List.of(text("pace", time), text("pace.tip").copy().withStyle(ChatFormatting.GRAY));
        button(g, bx, y, 11, "-", Button.FASTER, tip, mouseX, mouseY);
        g.drawCenteredString(font, time, bx + 28, y + 2, Panels.TEXT);
        button(g, bx + 46, y, 11, "+", Button.SLOWER, tip, mouseX, mouseY);
        button(g, bx, y + 14, 57, text("mode." + menu.mode()), Button.MODE, List.of(text("mode." + menu.mode())), mouseX, mouseY);
        if (menu.kind == Kind.TAPPER) {
            button(g, bx, y + 28, 57, text(menu.left() ? "side.left" : "side.right"), Button.SIDE, List.of(), mouseX, mouseY);
        } else {
            int size = menu.area() * 2 + 1;
            button(g, bx, y + 28, 57, text("area", size, size), Button.AREA, List.of(text("area", size, size), text("area.tip").copy().withStyle(ChatFormatting.GRAY)), mouseX, mouseY);
        }
        button(g, bx, y + 42, 57, text("turn"), Button.TURN, List.of(text("at_back").copy().withStyle(ChatFormatting.GRAY)), mouseX, mouseY);
    }

    private void button(GuiGraphics g, int x, int y, int w, Object label, Button button, List<Component> tip, int mouseX, int mouseY) {
        Hit hit = new Hit(x, y, w, 12, button, tip);
        hits.add(hit);
        Panels.tile(g, x, y, w, 12, hit.at(mouseX, mouseY), 0xFF8A5A44, 0xFF33262C);
        Component text = label instanceof Component c ? c : Component.literal(label.toString());
        float scale = Math.min(1, (w - 4f) / font.width(text));
        g.pose().pushPose();
        g.pose().translate(x + w / 2f, y + 6, 0);
        g.pose().scale(scale, scale, 1);
        g.drawString(font, text, -font.width(text) / 2, -4, Panels.TEXT, false);
        g.pose().popPose();
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(font, title, 8, 8, Panels.TEXT, false);
        Gene gene = menu.gene();
        Component stage = text("offshoot_stage", menu.stage());
        g.drawString(font, stage, 8, 59, Panels.GOLD, false);
        if (menu.kind == Kind.NIBBLER) {
            for (Trait trait : Gene.INHERITED) {
                if (gene.has(trait)) {
                    g.drawString(font, text("trait." + trait.id()), trait == Trait.DOUBLE ? 90 : 8, 77, 0xFF9FE8F0, false);
                }
            }
        }
        g.drawString(font, playerInventoryTitle, 8, inventoryLabelY, Panels.SOFT, false);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        super.render(g, mouseX, mouseY, partial);
        renderTooltip(g, mouseX, mouseY);
        for (Hit hit : hits) {
            if (hit.at(mouseX, mouseY) && !hit.tip.isEmpty()) {
                List<net.minecraft.util.FormattedCharSequence> lines = new ArrayList<>();
                hit.tip.forEach(t -> lines.addAll(font.split(t, 190)));
                g.renderTooltip(font, lines, mouseX, mouseY);
            }
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        for (Hit hit : hits) {
            if (button == 0 && hit.at(mouseX, mouseY)) {
                Panels.click();
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, hit.button.ordinal());
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}
