package io.github.stanis360.leviathan.client;

import io.github.stanis360.leviathan.ModContent;
import io.github.stanis360.leviathan.block.DockEntity;
import io.github.stanis360.leviathan.data.Creature;
import io.github.stanis360.leviathan.data.SpeciesOres;
import io.github.stanis360.leviathan.item.PearlItem;
import io.github.stanis360.leviathan.logic.LevMath;
import io.github.stanis360.leviathan.menu.DockMenu;
import java.util.ArrayList;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

final class DockScreen extends MachineScreen<DockEntity, DockMenu> {
    private static final int VIEW = 118;

    DockScreen(DockMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, new ItemStack[] {ModContent.PEARL.toStack(), CraneScreen.TASTE_ICONS[0], CraneScreen.TASTE_ICONS[1], CraneScreen.TASTE_ICONS[2],
                ModContent.BRUSH.toStack(), ModContent.FEEDER.toStack()}, "creature", "store");
    }

    @Override
    protected Component subtitle() {
        return Component.translatable("gui.leviathan.herd", Math.round((LevMath.herdFactor(machine.herd()) - 1) * 100));
    }

    @Override
    protected String slotKey(int index) {
        return switch (index) {
            case DockEntity.PEARL_SLOT -> "pearl";
            case DockEntity.BRUSH_SLOT -> "brush";
            case DockEntity.FEEDER_SLOT -> "feeder";
            default -> "food";
        };
    }

    @Override
    protected void rightColumn(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        autoOutput(x, y);
        stepper(g, x, y + 20, "gap", machine.gap(), DockMenu.BUTTON_CLOSER, DockMenu.BUTTON_FARTHER);
        stepper(g, x, y + 38, "height", machine.height(), DockMenu.BUTTON_LOWER, DockMenu.BUTTON_HIGHER);
        button(DockMenu.BUTTON_TURN, x, y + 56, RIGHT_WIDTH, "turn", Component.translatable("gui.leviathan.turn"), true);
    }

    private void stepper(GuiGraphics g, int x, int y, String key, int value, int less, int more) {
        button(less, x, y, 13, key, Component.literal("-"), true);
        button(more, x + RIGHT_WIDTH - 13, y, 13, key, Component.literal("+"), true);
        small(g, Component.translatable("gui.leviathan." + key, value), x + RIGHT_WIDTH / 2, y + 3, RIGHT_WIDTH - 30, TEXT);
    }

    @Override
    protected void page(GuiGraphics g, int x, int y, int mouseX, int mouseY, float time) {
        Creature creature = machine.creature();
        deep(g, x, y, VIEW, AREA_HEIGHT, 0xFF5FA8CF, 0xFF1C3F65, time);
        int left = x + VIEW + 7;
        int width = AREA_WIDTH - VIEW - 12;
        if (creature == null) {
            paragraph(g, Component.translatable("gui.leviathan.dock_empty"), left, y + 28, width);
            return;
        }
        g.enableScissor(x, y, x + VIEW, y + AREA_HEIGHT);
        creature(g, creature.species(), creature.lineage(), 1, x + VIEW / 2f, y + AREA_HEIGHT / 2f, VIEW - 10, AREA_HEIGHT - 20, time * 0.6f, time * 0.16f, false);
        g.disableScissor();
        g.drawString(font, PearlItem.speciesName(creature.species()), left, y + 4, 0xFF000000 | creature.species().color, false);
        right(g, Component.translatable("gui.leviathan.level", creature.level()), left + width, y + 4, TEXT);
        bar(g, left, y + 14, width, creature.levelProgress(), 0xFF000000 | creature.species().color);
        if (inside(mouseX, mouseY, left, y + 2, width, 18)) {
            tooltip = new ArrayList<>(wrap("gui.leviathan.level.hint"));
        }
        g.drawString(font, Component.translatable("gui.leviathan.rate", number(machine.rate() * 60)), left, y + 23, machine.hungry() ? WARN : GOOD, false);
        Component food = Component.translatable(machine.hungry() ? "gui.leviathan.hungry" : "gui.leviathan.food", number(machine.foodPerMinute()));
        right(g, food, left + width, y + 23, machine.hungry() ? WARN : MUTED);
        if (inside(mouseX, mouseY, left, y + 22, width, 10)) {
            tooltip = new ArrayList<>(wrap("gui.leviathan.food.hint"));
            tooltip.add(Component.translatable("gui.leviathan.likes", Component.translatable("taste.leviathan." + creature.species().taste.id())));
        }
        String[] genes = {"rich", "thrift", "growth"};
        int[] values = {creature.rich(), creature.thrift(), creature.growth()};
        int[] colors = {GOLD, GOOD, ACCENT};
        int each = width / 3;
        for (int i = 0; i < 3; i++) {
            int gx = left + i * each;
            small(g, Component.translatable("gui.leviathan.gene." + genes[i], values[i]), gx + each / 2 - 2, y + 35, each - 6, TEXT);
            for (int k = 0; k < LevMath.MAX_GENE; k++) {
                g.fill(gx + k * 5, y + 45, gx + k * 5 + 4, y + 48, k < values[i] ? colors[i] : EDGE);
            }
            if (inside(mouseX, mouseY, gx, y + 34, each - 2, 15)) {
                tooltip = wrap("gui.leviathan.gene." + genes[i] + ".hint");
            }
        }
        ores(g, SpeciesOres.client(creature.lineage()), LevMath.MAX_TIER, machine.rate() * 60, left, y + 53, 10, 20, mouseX, mouseY);
        int half = width / 2 - 2;
        button(DockMenu.BUTTON_RIDE, left, y + 98, half, "ride", Component.translatable("gui.leviathan.ride"), true);
        button(DockMenu.BUTTON_MOLT, left + width - half, y + 98, half, creature.canMolt() ? "molt" : "molt_not_yet",
                Component.translatable("gui.leviathan.molt", creature.molts(), LevMath.MAX_MOLTS), creature.canMolt());
        if (creature.canMolt()) {
            int glow = (int) (90 + 90 * Mth.sin(time * 0.15f));
            g.renderOutline(left + width - half - 1, y + 97, half + 2, 16, glow << 24 | 0xFFFFFF);
        }
    }
}
