package io.github.stanis360.leviathan.client;

import io.github.stanis360.leviathan.ModContent;
import io.github.stanis360.leviathan.block.CraneEntity;
import io.github.stanis360.leviathan.block.CraneEntity.Phase;
import io.github.stanis360.leviathan.body.Species;
import io.github.stanis360.leviathan.data.Creature;
import io.github.stanis360.leviathan.data.SpeciesOres;
import io.github.stanis360.leviathan.item.PearlItem;
import io.github.stanis360.leviathan.item.UpgradeType;
import io.github.stanis360.leviathan.logic.LevMath;
import io.github.stanis360.leviathan.logic.Taste;
import io.github.stanis360.leviathan.menu.CraneMenu;
import io.github.stanis360.leviathan.net.BookPayload;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Fangkarte: links alle 21 Arten nach Tiefe, rechts die gewählte oder der Fang am Haken. */
final class CraneScreen extends MachineScreen<CraneEntity, CraneMenu> {
    static final ItemStack[] TASTE_ICONS = {new ItemStack(Items.WHEAT), new ItemStack(Items.COD), new ItemStack(Items.COBBLESTONE)};
    private static final int LABEL = 14;
    private static final int CELL_WIDTH = 26;
    private static final int CELL_HEIGHT = 29;
    private static final int GRID_WIDTH = LABEL + LevMath.ZONES * CELL_WIDTH;
    private static final int GRID_HEIGHT = 3 * CELL_HEIGHT;
    /** Farben der Tiefe, von der Dämmerung bis zum Urgrund. */
    private static final int[] DEPTH = {0xFF2F7FA6, 0xFF27688F, 0xFF215379, 0xFF1C3F65, 0xFF1B2D52, 0xFF1E1F44, 0xFF260F3C};

    CraneScreen(CraneMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, new ItemStack[] {ModContent.CHAINS.getFirst().toStack(), ModContent.MOTOR.toStack(), ModContent.LURE.toStack(),
                ModContent.HOOKS.toStack(), ModContent.CLAW.toStack(), ModContent.CHARM.toStack(), ModContent.PILOT.toStack(),
                TASTE_ICONS[0], TASTE_ICONS[1], TASTE_ICONS[2]}, "map", "store");
    }

    @Override
    protected Component subtitle() {
        return Component.translatable("gui.leviathan.chain", machine.tier());
    }

    @Override
    protected String slotKey(int index) {
        return index >= CraneEntity.BAIT_SLOT ? "bait_" + Taste.values()[index - CraneEntity.BAIT_SLOT].id()
                : CraneEntity.UPGRADES[index].name().toLowerCase(Locale.ROOT);
    }

    @Override
    protected void rightColumn(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        energy(g, x, y, mouseX, mouseY);
        autoOutput(x, y + 20);
        boolean pilot = machine.upgrades(UpgradeType.PILOT) > 0;
        button(CraneMenu.BUTTON_PILOT, x, y + 38, RIGHT_WIDTH, pilot ? "pilot" : "pilot_missing",
                Component.translatable("gui.leviathan.pilot." + (pilot && machine.pilotOn() ? "on" : "off")), pilot);
        button(CraneMenu.BUTTON_HOLD, x, y + 56, RIGHT_WIDTH, "hold", Component.translatable("gui.leviathan.hold." + (machine.hold() ? "on" : "off")), true);
    }

    @Override
    protected void page(GuiGraphics g, int x, int y, int mouseX, int mouseY, float time) {
        for (int zone = 1; zone <= LevMath.ZONES; zone++) {
            int cx = x + LABEL + (zone - 1) * CELL_WIDTH;
            deep(g, cx, y, CELL_WIDTH, GRID_HEIGHT, DEPTH[zone - 1], zone < LevMath.ZONES ? DEPTH[zone] : 0xFF12061E, time + zone * 71);
        }
        for (Taste taste : Taste.values()) {
            int cy = y + taste.ordinal() * CELL_HEIGHT;
            g.fill(x, cy, x + LABEL, cy + CELL_HEIGHT - 1, 0xFF14304A);
            g.pose().pushPose();
            g.pose().translate(x + 1, cy + 8, 0);
            g.pose().scale(0.75f, 0.75f, 1);
            g.renderFakeItem(TASTE_ICONS[taste.ordinal()], 0, 0);
            g.pose().popPose();
            if (inside(mouseX, mouseY, x, cy, LABEL, CELL_HEIGHT)) {
                tooltip = wrap("gui.leviathan.slot.bait_" + taste.id());
            }
            for (int zone = 1; zone <= LevMath.ZONES; zone++) {
                cell(g, Species.of(zone, taste), x + LABEL + (zone - 1) * CELL_WIDTH, cy, mouseX, mouseY, time);
            }
        }
        details(g, x + GRID_WIDTH + 2, y, AREA_WIDTH - GRID_WIDTH - 2, mouseX, mouseY, time);
        status(g, x, y + GRID_HEIGHT, time);
    }

    private void cell(GuiGraphics g, Species species, int x, int y, int mouseX, int mouseY, float time) {
        boolean hover = inside(mouseX, mouseY, x, y, CELL_WIDTH, CELL_HEIGHT);
        boolean reachable = LevMath.tierFor(species.zone) <= machine.tier();
        boolean known = BookPayload.count(species) > 0;
        boolean selected = machine.target() == species;
        if (selected || hover) {
            g.fill(x, y, x + CELL_WIDTH, y + CELL_HEIGHT, selected ? 0x5080FFE8 : 0x30FFFFFF);
        }
        if (selected) {
            g.renderOutline(x, y, CELL_WIDTH, CELL_HEIGHT, 0xFF000000 | species.color);
        }
        creature(g, species, 0, 1, x + CELL_WIDTH / 2f, y + CELL_HEIGHT / 2f, CELL_WIDTH - 3, CELL_HEIGHT - 6,
                hover ? 90 + time * 3 : 118, time * 0.16f + species.ordinal(), !known);
        if (!reachable) {
            g.pose().pushPose();
            g.pose().translate(0, 0, 250);
            g.fill(x, y, x + CELL_WIDTH, y + CELL_HEIGHT, 0x90081420);
            // Kleines Schloss
            int lx = x + CELL_WIDTH - 8;
            int ly = y + CELL_HEIGHT - 8;
            g.fill(lx + 1, ly, lx + 5, ly + 3, MUTED);
            g.fill(lx + 2, ly + 1, lx + 4, ly + 3, PANEL);
            g.fill(lx, ly + 3, lx + 6, ly + 7, MUTED);
            g.pose().popPose();
        }
        if (hover) {
            tooltip = describe(species, known, reachable);
        }
    }

    private List<Component> describe(Species species, boolean known, boolean reachable) {
        List<Component> lines = new ArrayList<>();
        lines.add((known ? PearlItem.speciesName(species).copy() : Component.translatable("gui.leviathan.unknown")).withStyle(s -> s.withColor(species.color)));
        lines.add(Component.translatable("gui.leviathan.zone." + species.zone).append(" · ")
                .append(Component.translatable("gui.leviathan.depth", LevMath.depth(species.zone))).withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("gui.leviathan.likes", Component.translatable("taste.leviathan." + species.taste.id())).withStyle(ChatFormatting.GRAY));
        if (known) {
            lines.add(Component.translatable("gui.leviathan.caught", BookPayload.count(species)).withStyle(ChatFormatting.GRAY));
        }
        lines.add(reachable ? Component.translatable("gui.leviathan.select").withStyle(ChatFormatting.AQUA)
                : Component.translatable("gui.leviathan.needs_chain", LevMath.tierFor(species.zone)).withStyle(ChatFormatting.RED));
        return lines;
    }

    private void details(GuiGraphics g, int x, int y, int width, int mouseX, int mouseY, float time) {
        Creature prey = machine.phase().ordinal() >= Phase.BITE.ordinal() ? machine.prey() : null;
        Species species = prey == null ? machine.target() : prey.species();
        boolean known = prey != null || BookPayload.count(species) > 0;
        deep(g, x, y, width, 41, DEPTH[species.zone - 1], 0xFF0A1826, time);
        g.enableScissor(x, y, x + width, y + 41);
        creature(g, species, prey == null ? 0 : prey.lineage(), prey == null ? 1 : (float) machine.loadShare(), x + width / 2f, y + 21, width - 12, 36,
                100 + Mth.sin(time * 0.02f) * 45, time * 0.16f, !known);
        g.disableScissor();
        g.pose().pushPose();
        g.pose().translate(0, 0, 250);
        MutableComponent name = known ? PearlItem.speciesName(species).copy() : Component.translatable("gui.leviathan.unknown");
        if (prey != null && machine.trophy()) {
            name = Component.literal("★ ").append(name);
        }
        small(g, name, x + width / 2, y + 43, width - 4, 0xFF000000 | species.color);
        g.pose().popPose();
        ores(g, SpeciesOres.client(species.bit()), machine.tier(), 0, x + 3, y + 53, 6, 12, mouseX, mouseY);
    }

    private void status(GuiGraphics g, int x, int y, float time) {
        g.fill(x, y, x + AREA_WIDTH, y + AREA_HEIGHT - GRID_HEIGHT, 0xFF0D2233);
        g.fill(x, y, x + AREA_WIDTH, y + 1, EDGE);
        Phase phase = machine.phase();
        boolean stuck = phase == Phase.IDLE && machine.problem() != CraneEntity.Problem.NONE;
        Component text = stuck ? Component.translatable("gui.leviathan.problem." + machine.problem().name().toLowerCase(Locale.ROOT))
                : phase == Phase.HOOKED ? Component.translatable("gui.leviathan.phase.hooked", machine.oresLeft(), Math.round(machine.trustShare() * 100))
                : Component.translatable("gui.leviathan.phase." + phase.name().toLowerCase(Locale.ROOT));
        g.drawString(font, text, x + 5, y + 6, stuck ? WARN : phase == Phase.BITE ? GOLD : TEXT, false);
        double share = switch (phase) {
            case SINKING, HAULING -> machine.progress();
            case HOOKED -> machine.loadShare();
            case BITE -> 0.5 + 0.5 * Mth.sin(time * 0.8f);
            default -> 0;
        };
        bar(g, x + 5, y + 18, AREA_WIDTH - 110, share, phase == Phase.HOOKED ? GOOD : phase == Phase.BITE ? GOLD : BORDER);
        String act = switch (phase) {
            case IDLE -> "cast";
            case BITE -> "strike";
            case HOOKED -> "release";
            default -> "wait";
        };
        button(CraneMenu.BUTTON_ACT, x + AREA_WIDTH - 98, y + 8, 94, "act." + act, Component.translatable("gui.leviathan.act." + act), !act.equals("wait"));
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int mouse) {
        int x = leftPos + AREA_X + LABEL;
        int y = topPos + AREA_Y;
        if (tab == 0 && inside(mouseX, mouseY, x, y, LevMath.ZONES * CELL_WIDTH, GRID_HEIGHT)) {
            Species species = Species.of((int) (mouseX - x) / CELL_WIDTH + 1, Taste.values()[(int) (mouseY - y) / CELL_HEIGHT]);
            if (LevMath.tierFor(species.zone) <= machine.tier()) {
                click();
                send(CraneMenu.BUTTON_SPECIES + species.ordinal());
            }
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, mouse);
    }
}
