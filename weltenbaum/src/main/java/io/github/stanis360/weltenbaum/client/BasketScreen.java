package io.github.stanis360.weltenbaum.client;

import io.github.stanis360.weltenbaum.ModContent;
import io.github.stanis360.weltenbaum.block.BasketBlockEntity;
import io.github.stanis360.weltenbaum.menu.BasketMenu;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public final class BasketScreen extends AbstractContainerScreen<BasketMenu> {
    public BasketScreen(BasketMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = BasketMenu.WIDTH;
        imageHeight = BasketMenu.HEIGHT;
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        Palette.window(g, leftPos, topPos, imageWidth, imageHeight, menu);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(font, title, 12, 8, Palette.GOLD, false);
        Palette.ghost(g, menu.slots.get(BasketBlockEntity.OUTPUT_SLOTS), ModContent.FIREFLIES.toStack());
        Palette.ghost(g, menu.slots.get(BasketBlockEntity.OUTPUT_SLOTS + 1), ModContent.PRESS.toStack());
        BasketMenu.State state = menu.state();
        g.drawString(font, Component.translatable("gui.weltenbaum.basket." + state.name().toLowerCase(Locale.ROOT)), 9, 80,
                state == BasketMenu.State.WORKING ? Palette.GOOD : Palette.WARN, false);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        renderTooltip(g, mouseX, mouseY);
        if (hoveredSlot != null && !hoveredSlot.hasItem() && menu.getCarried().isEmpty()
                && hoveredSlot.index >= BasketBlockEntity.OUTPUT_SLOTS && hoveredSlot.index < BasketBlockEntity.SLOTS) {
            String key = hoveredSlot.index == BasketBlockEntity.OUTPUT_SLOTS ? "fireflies" : "press";
            g.renderTooltip(font, font.split(Component.translatable("gui.weltenbaum.slot." + key), 170), mouseX, mouseY);
        }
    }
}
