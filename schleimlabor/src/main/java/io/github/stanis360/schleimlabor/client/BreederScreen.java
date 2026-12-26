package io.github.stanis360.schleimlabor.client;

import io.github.stanis360.schleimlabor.Content;
import io.github.stanis360.schleimlabor.block.BreederBlockEntity;
import io.github.stanis360.schleimlabor.item.SlimeItem;
import io.github.stanis360.schleimlabor.logic.Genes;
import io.github.stanis360.schleimlabor.logic.SlimeMath;
import io.github.stanis360.schleimlabor.logic.Species;
import io.github.stanis360.schleimlabor.menu.BreederMenu;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public final class BreederScreen extends LabScreen<BreederMenu> {
    private final BreederBlockEntity breeder;

    public BreederScreen(BreederMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        breeder = menu.breeder;
        imageWidth = BreederMenu.WIDTH;
        imageHeight = BreederMenu.HEIGHT;
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        spots.clear();
        frame(g, title, GOO);
        playerSlots(g, 0);
        float beat = breeder.age + partialTick;
        for (int i = 0; i < 2; i++) {
            parent(g, i, beat);
        }
        Slot gel = menu.slots.get(BreederBlockEntity.GEL);
        if (!gel.hasItem()) {
            ghost(g, Content.GEL.toStack(), leftPos + gel.x, topPos + gel.y);
        }
        path(g);
        outlook(g);
        button(g, leftPos + 9, topPos + 108, 60, 15, text("cross"), breeder.busy(), breeder.canStart(), mouseX, mouseY,
                List.of(text("cross"), gray(text("cross.tip", SlimeMath.CROSS_GEL))), b -> press(0));
        button(g, leftPos + 73, topPos + 108, 98, 15, breeder.program() ? text("program.on", breeder.crossings()) : text("program"), breeder.program(), true, mouseX, mouseY,
                List.of(text("program"), gray(text("program.tip1")), gray(text("program.tip2"))), b -> press(1));
    }

    private void press(int button) {
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, button);
    }

    private static void ghost(GuiGraphics g, ItemStack stack, int x, int y) {
        g.renderFakeItem(stack, x, y);
        g.pose().pushPose();
        g.pose().translate(0, 0, 200);
        g.fill(x, y, x + 16, y + 16, 0xB00B1716);
        g.pose().popPose();
    }

    private void parent(GuiGraphics g, int slot, float beat) {
        int x = leftPos + (slot == 0 ? 10 : 120);
        int y = topPos + 21;
        inset(g, x, y, 50, 42, EDGE);
        g.fillGradient(x, y, x + 50, y + 42, 0xFF17302E, 0xFF24514A);
        ItemStack stack = breeder.items().getStackInSlot(slot);
        Species species = SlimeItem.species(stack);
        if (species == null) {
            small(g, text("parent"), x + 25 - Math.min(44, font.width(text("parent")) * 0.75f) / 2, y + 18, MUTED, 44);
            return;
        }
        portrait(g, species, x + 25, y + 36, 21, slot == 0 ? 35 : -35, beat + slot * 11, breeder.busy(), ItemStack.EMPTY);
        Genes genes = Content.genes(stack);
        Component line = genes.pure() ? text("pure") : text("genes", genes.tempo(), genes.yield(), genes.thrift());
        small(g, line, x + 25 - Math.min(54, font.width(line) * 0.75f) / 2, topPos + 86, genes.pure() ? GOLD : TEXT, 54);
    }

    /** Zwei Schleimfäden laufen zum Kind. */
    private void path(GuiGraphics g) {
        int y = topPos + 73;
        int length = 31;
        int filled = Math.round(length * (breeder.busy() ? breeder.progress() : 0));
        for (int i = 0; i < length; i++) {
            int color = i < filled ? GOO : DARK;
            int half = i % 7 == 3 ? 2 : 1;
            g.fill(leftPos + 47 + i, y - half, leftPos + 48 + i, y + half + 1, color);
            g.fill(leftPos + 132 - i, y - half, leftPos + 133 - i, y + half + 1, color);
        }
    }

    private void outlook(GuiGraphics g) {
        Species a = SlimeItem.species(breeder.items().getStackInSlot(BreederBlockEntity.MOTHER));
        Species b = SlimeItem.species(breeder.items().getStackInSlot(BreederBlockEntity.FATHER));
        Component line;
        int color = MUTED;
        if (a == null || b == null) {
            line = text("outlook.missing");
        } else {
            Species cross = Species.cross(a, b);
            if (cross != null) {
                line = text("outlook.new", SlimeMath.NEW_SPECIES, Component.translatable("item.schleimlabor.slime_" + cross.id()));
                color = 0xFF000000 | cross.body;
            } else {
                line = text(a == b ? "outlook.same" : "outlook.none");
            }
        }
        float width = Math.min(162, font.width(line) * 0.75f);
        small(g, line, leftPos + 90 - width / 2, topPos + 97, color, 162);
    }
}
