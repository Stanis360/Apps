package io.github.stanis360.leviathan.client;

import io.github.stanis360.leviathan.ModContent;
import io.github.stanis360.leviathan.block.NestEntity;
import io.github.stanis360.leviathan.data.Creature;
import io.github.stanis360.leviathan.item.PearlItem;
import io.github.stanis360.leviathan.logic.LevMath;
import io.github.stanis360.leviathan.menu.NestMenu;
import java.util.ArrayList;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

final class NestScreen extends MachineScreen<NestEntity, NestMenu> {
    private static final int SIDE = 104;

    NestScreen(NestMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, new ItemStack[] {ModContent.PEARL.toStack(), ModContent.PEARL.toStack(), CraneScreen.TASTE_ICONS[0], CraneScreen.TASTE_ICONS[1],
                ItemStack.EMPTY}, "breed");
    }

    @Override
    protected Component subtitle() {
        return Component.empty();
    }

    @Override
    protected String slotKey(int index) {
        return switch (index) {
            case NestEntity.FIRST_SLOT -> "first_parent";
            case NestEntity.SECOND_SLOT -> "second_parent";
            case NestEntity.CHILD_SLOT -> "child";
            default -> "food";
        };
    }

    @Override
    protected void rightColumn(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        autoOutput(x, y);
        paragraph(g, Component.translatable("gui.leviathan.nest_tip"), x, y + 20, RIGHT_WIDTH + 2);
    }

    @Override
    protected void page(GuiGraphics g, int x, int y, int mouseX, int mouseY, float time) {
        Creature first = machine.parent(NestEntity.FIRST_SLOT);
        Creature second = machine.parent(NestEntity.SECOND_SLOT);
        parent(g, first, x, y, mouseX, mouseY, time, 60);
        parent(g, second, x + AREA_WIDTH - SIDE, y, mouseX, mouseY, time, -60);
        int middle = x + AREA_WIDTH / 2;
        Creature child = machine.child();
        if (child != null) {
            creature(g, child.species(), child.lineage(), 1, middle, y + 40, 84, 60, time * 1.2f, time * 0.2f, false);
            note(g, Component.translatable("gui.leviathan.hatched"), middle, y + 80, GOOD);
            return;
        }
        if (first == null || second == null) {
            int line = y + 26;
            for (var text : font.split(Component.translatable("gui.leviathan.nest_empty"), 88)) {
                g.drawString(font, text, middle - font.width(text) / 2, line, MUTED, false);
                line += 10;
            }
            return;
        }
        egg(g, middle, y + 42, first, second, time);
        bar(g, middle - 40, y + 80, 80, machine.progress(), GOLD);
        Component state = Component.translatable(machine.hungry() ? "gui.leviathan.nest_hungry" : "gui.leviathan.breeding", Math.round(machine.progress() * 100));
        small(g, state, middle, y + 89, 92, machine.hungry() ? WARN : TEXT);
        small(g, Component.translatable("gui.leviathan.nest_food", LevMath.breedFood(first.species().zone)), middle, y + 101, 92, MUTED);
        if (inside(mouseX, mouseY, middle - 46, y, 92, AREA_HEIGHT)) {
            tooltip = wrap("gui.leviathan.breed.hint");
        }
    }

    private void parent(GuiGraphics g, Creature creature, int x, int y, int mouseX, int mouseY, float time, float angle) {
        deep(g, x, y, SIDE, AREA_HEIGHT, 0xFF27688F, 0xFF1B2D52, time);
        if (creature == null) {
            g.drawString(font, "?", x + SIDE / 2 - 2, y + 40, EDGE, false);
            return;
        }
        creature(g, creature.species(), creature.lineage(), 1, x + SIDE / 2f, y + 42, SIDE - 12, 66, angle + Mth.sin(time * 0.03f) * 20, time * 0.16f, false);
        small(g, PearlItem.speciesName(creature.species()), x + SIDE / 2, y + 84, SIDE - 6, 0xFF000000 | creature.species().color);
        small(g, Component.translatable("gui.leviathan.genes", creature.rich(), creature.thrift(), creature.growth()), x + SIDE / 2, y + 98, SIDE - 10, TEXT);
        if (inside(mouseX, mouseY, x, y, SIDE, AREA_HEIGHT)) {
            tooltip = new ArrayList<>();
            tooltip.add(PearlItem.speciesName(creature.species()));
            PearlItem.describe(creature, tooltip);
        }
    }

    /** Ei in den Farben beider Eltern. Kurz vor dem Schlüpfen wackelt es. */
    private void egg(GuiGraphics g, int x, int y, Creature a, Creature b, float time) {
        float ripe = (float) machine.progress();
        float wobble = ripe > 0.6f ? Mth.sin(time * 0.9f) * (ripe - 0.6f) * 6 : 0;
        int light = 0xFF000000 | a.species().color;
        int band = 0xFF000000 | b.species().color;
        for (int row = -24; row <= 22; row++) {
            double k = row < 4 ? (row - 4) / 28.0 : (row - 4) / 18.5;
            int half = (int) Math.round(17 * Math.sqrt(Math.max(0, 1 - k * k)));
            int shift = Math.round(wobble * -row / 24f);
            boolean stripe = Math.floorMod(row + 24, 12) < 4;
            g.fill(x - half + shift, y + row, x + half + shift, y + row + 1, stripe ? band : light);
            g.fill(x + half / 2 + shift, y + row, x + half + shift, y + row + 1, 0x38000020);
            g.fill(x - half + 3 + shift, y + row, x - half + 3 + shift + Math.max(0, half / 4), y + row + 1, 0x38FFFFFF);
        }
    }
}
