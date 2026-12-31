package io.github.stanis360.stahlhimmel.client;

import io.github.stanis360.stahlhimmel.Kind;
import io.github.stanis360.stahlhimmel.ModContent;
import io.github.stanis360.stahlhimmel.block.Machine;
import io.github.stanis360.stahlhimmel.block.Option;
import io.github.stanis360.stahlhimmel.block.Status;
import io.github.stanis360.stahlhimmel.data.Upgrade;
import io.github.stanis360.stahlhimmel.menu.MachineMenu;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.fluids.FluidStack;

/** Oben steht groß, ob die Maschine läuft oder was ihr fehlt. Darunter Fächer, Auswahl und was der nächste Ausbau noch braucht. */
public final class MachineScreen extends AbstractContainerScreen<MachineMenu> {
    private final Machine machine;
    private final Kind kind;
    /** Erste sichtbare Reihe Knöpfe. */
    private int scroll;

    public MachineScreen(MachineMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        machine = menu.machine;
        kind = machine.kind;
        imageWidth = MachineMenu.WIDTH;
        imageHeight = MachineMenu.height(machine);
    }

    // --- Zeichnen ---

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        super.render(g, mouseX, mouseY, partial);
        renderTooltip(g, mouseX, mouseY);
        extraTooltips(g, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mouseX, int mouseY) {
        g.pose().pushPose();
        g.pose().translate(leftPos, topPos, 0);
        Look.panel(g, imageWidth, imageHeight);
        Look.well(g, 8, 18, imageWidth - 16, 28);
        for (Slot slot : menu.slots) {
            Look.well(g, slot.x - 1, slot.y - 1, 18, 18);
        }
        ghosts(g);
        if (kind.power != Kind.Power.NONE) {
            bar(g, energyArea(), (float) menu.energy() / Math.max(1, machine.energyCapacity()));
        }
        List<FluidStack> tanks = menu.tanks();
        for (int i = 0; i < tanks.size(); i++) {
            tank(g, tankArea(i), tanks.get(i));
        }
        Rect2i arrow = arrowArea();
        if (arrow != null) {
            Look.well(g, arrow.getX(), arrow.getY(), arrow.getWidth(), arrow.getHeight());
            g.fill(arrow.getX() + 1, arrow.getY() + 1, arrow.getX() + 1 + (int) ((arrow.getWidth() - 2) * menu.progress()), arrow.getY() + arrow.getHeight() - 1, Look.BRASS);
        }
        options(g);
        if (MachineMenu.canGrow(machine)) {
            upgradeRow(g, mouseX - leftPos, mouseY - topPos);
        }
        g.pose().popPose();
    }

    private void options(GuiGraphics g) {
        List<Option> options = machine.options();
        if (kind.isPlant()) {
            Rect2i r = optionArea(0);
            boolean open = !options.isEmpty();
            Look.box(g, r.getX(), r.getY(), r.getWidth(), 18, open ? 0xFF47416B : 0xFF38335A, Look.EDGE_LIGHT, Look.EDGE_DARK);
            g.renderItem(ModContent.FRAME_LIGHT.toStack(), r.getX() + 1, r.getY() + 1);
            Look.fit(g, open ? options.getFirst().name() : Component.translatable("option.stahlhimmel.frame.max"), 31, r.getY() + 5, imageWidth - 42, open ? Look.TEXT : Look.SOFT);
            return;
        }
        for (int i = scroll * MachineMenu.PER_ROW; i < Math.min(options.size(), (scroll + MachineMenu.MAX_ROWS) * MachineMenu.PER_ROW); i++) {
            Rect2i r = optionArea(i);
            boolean chosen = menu.isChosen(i) && !(kind == Kind.WORLD_MACHINE && machine.status() == Status.NEED);
            Look.box(g, r.getX(), r.getY(), r.getWidth(), 18, chosen ? 0xFF8A6D14 : 0xFF47416B, chosen ? Look.BRASS : Look.EDGE_LIGHT, chosen ? Look.BRASS : Look.EDGE_DARK);
            g.renderItem(options.get(i).icon(), r.getX() + 1, r.getY() + 1);
            if (!machine.obstacle(i).getString().isEmpty()) {
                shade(g, r.getX() + 1, r.getY() + 1, 0xB01A1630);
            }
        }
        if (kind == Kind.WORLD_MACHINE && options.isEmpty()) {
            Look.fit(g, Component.translatable("gui.stahlhimmel.world"), 10, MachineMenu.optionsY(machine) + 5, imageWidth - 20, Look.SOFT);
        }
    }

    private static void shade(GuiGraphics g, int x, int y, int color) {
        g.fill(RenderType.guiOverlay(), x, y, x + 16, y + 16, color);
    }

    /** Leere Fächer zeigen blass, was hineingehört: die Kerne der Weltmaschine und den Bohrkopf. */
    private void ghosts(GuiGraphics g) {
        for (int i = 0; i < kind.inputs; i++) {
            ItemStack wanted = wanted(i);
            Slot slot = menu.slots.get(i);
            if (!wanted.isEmpty() && !slot.hasItem()) {
                g.renderFakeItem(wanted, slot.x, slot.y);
                shade(g, slot.x, slot.y, 0xA01A1630);
            }
        }
    }

    private ItemStack wanted(int slot) {
        if (kind == Kind.WORLD_MACHINE) {
            return ModContent.CORES.get(slot).toStack();
        }
        return kind == Kind.DRILL && slot == 0 ? new ItemStack(ModContent.simple("drill_head_1")) : ItemStack.EMPTY;
    }

    private void bar(GuiGraphics g, Rect2i r, float level) {
        Look.well(g, r.getX(), r.getY(), r.getWidth(), r.getHeight());
        float full = Math.min(1, level);
        if (r.getHeight() > r.getWidth()) {
            int h = Math.round((r.getHeight() - 2) * full);
            g.fillGradient(r.getX() + 1, r.getY() + r.getHeight() - 1 - h, r.getX() + r.getWidth() - 1, r.getY() + r.getHeight() - 1, 0xFFFFE27A, 0xFFD99A1E);
        } else {
            g.fill(r.getX() + 1, r.getY() + 1, r.getX() + 1 + Math.round((r.getWidth() - 2) * full), r.getY() + r.getHeight() - 1, 0xFFFFD23F);
        }
    }

    private void tank(GuiGraphics g, Rect2i r, FluidStack fluid) {
        Look.well(g, r.getX(), r.getY(), r.getWidth(), r.getHeight());
        if (fluid.isEmpty()) {
            return;
        }
        var look = IClientFluidTypeExtensions.of(fluid.getFluid());
        var sprite = minecraft.getTextureAtlas(TextureAtlas.LOCATION_BLOCKS).apply(look.getStillTexture(fluid));
        int color = look.getTintColor(fluid);
        int left = Math.max(1, Math.round((r.getHeight() - 2) * Math.min(1, (float) fluid.getAmount() / kind.tankSize())));
        for (int bottom = r.getY() + r.getHeight() - 1; left > 0; left -= 16, bottom -= 16) {
            int h = Math.min(16, left);
            // Nur ein Streifen der Kachel, deshalb wird sie abgeschnitten statt gestaucht.
            g.enableScissor(leftPos + r.getX() + 1, topPos + bottom - h, leftPos + r.getX() + r.getWidth() - 1, topPos + bottom);
            g.blit(r.getX() + 1, bottom - 16, 0, 16, 16, sprite, (color >> 16 & 255) / 255f, (color >> 8 & 255) / 255f, (color & 255) / 255f, 1);
            g.disableScissor();
        }
    }

    /** Was der nächste Ausbau braucht: hinter jedem Teil steht, wie viele da sind. */
    private void upgradeRow(GuiGraphics g, int mouseX, int mouseY) {
        int y = MachineMenu.upgradeY(machine);
        List<Upgrade> cost = Upgrade.to(kind, machine.tier() + 1);
        if (cost.isEmpty()) {
            g.drawString(font, Component.translatable("gui.stahlhimmel.max"), 10, y + 6, Look.BRASS, false);
            return;
        }
        boolean ready = ready(cost);
        Rect2i r = upgradeArea();
        boolean hover = inside(r, mouseX, mouseY);
        Look.box(g, r.getX(), r.getY(), r.getWidth(), r.getHeight(), ready ? hover ? 0xFFA88420 : 0xFF8A6D14 : 0xFF38335A, ready ? Look.BRASS : Look.EDGE_LIGHT, ready ? Look.BRASS : Look.EDGE_DARK);
        Look.fit(g, Component.translatable("gui.stahlhimmel.upgrade", machine.tier() + 1), r.getX() + 5, r.getY() + 5, 50, ready ? 0xFFFFFFFF : Look.SOFT);
        for (int i = 0; i < cost.size(); i++) {
            Rect2i part = partArea(i);
            Upgrade need = cost.get(i);
            g.renderItem(new ItemStack(need.item()), part.getX(), part.getY());
            boolean enough = menu.have(i) >= need.count();
            Look.fit(g, Component.translatable("gui.stahlhimmel.of", Math.min(menu.have(i), need.count()), need.count()), part.getX() + 17, part.getY() + 4, 29, enough ? Look.GOOD : Look.BAD);
        }
    }

    private boolean ready(List<Upgrade> cost) {
        for (int i = 0; i < cost.size(); i++) {
            if (menu.have(i) < cost.get(i).count() && !minecraft.player.isCreative()) {
                return false;
            }
        }
        return !cost.isEmpty();
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        Component tier = Component.translatable("tier.stahlhimmel." + machine.tier()).append(machine.chipped() ? " x4" : "");
        int tierWidth = kind.power != Kind.Power.NONE ? font.width(tier) : 0;
        Look.fit(g, title, 9, 7, imageWidth - 24 - tierWidth, Look.TEXT);
        if (tierWidth > 0) {
            g.drawString(font, tier, imageWidth - 9 - tierWidth, 7, Look.BRASS, false);
        }
        Status status = menu.status();
        boolean good = status == Status.RUNNING || status == Status.CHARGING || status == Status.IDLE;
        Component text = statusText(status);
        Component detail = machine.detail();
        Component flow = flowText();
        // Der Tipp, woher etwas Fehlendes kommt, ist wichtiger als die Zeile darunter.
        var wrapped = font.split(text, imageWidth - 24);
        if (wrapped.size() > 1 && !good) {
            if (wrapped.size() == 2) {
                g.drawString(font, wrapped.get(0), 12, 22, Look.BAD, false);
                g.drawString(font, wrapped.get(1), 12, 34, Look.BAD, false);
            } else {
                float scale = 0.75f;
                g.pose().pushPose();
                g.pose().translate(12, 21, 0);
                g.pose().scale(scale, scale, 1);
                var small = font.split(text, (int) ((imageWidth - 24) / scale));
                for (int i = 0; i < Math.min(3, small.size()); i++) {
                    g.drawString(font, small.get(i), 0, i * 10, Look.BAD, false);
                }
                g.pose().popPose();
            }
            return;
        }
        Look.fit(g, text, 12, 22, imageWidth - 24, good ? Look.GOOD : Look.BAD);
        int flowWidth = font.width(flow);
        Look.fit(g, detail, 12, 34, imageWidth - 30 - flowWidth, Look.SOFT);
        g.drawString(font, flow, imageWidth - 12 - flowWidth, 34, Look.SOFT, false);
    }

    private Component statusText(Status status) {
        return Look.status(kind, status, menu.needed(), menu.missingItem(), menu.missingFluid(), machine.tier());
    }

    private Component flowText() {
        if (kind.power == Kind.Power.NONE || menu.flow() == 0) {
            return Component.empty();
        }
        return Component.literal((kind.power == Kind.Power.MAKES ? "+" : "-") + Numbers.format(menu.flow()) + " FE/t");
    }

    private void extraTooltips(GuiGraphics g, int mouseX, int mouseY) {
        if (!menu.getCarried().isEmpty()) {
            return;
        }
        int x = mouseX - leftPos;
        int y = mouseY - topPos;
        List<Component> lines = new ArrayList<>();
        int hovered = optionAt(x, y);
        List<Option> options = machine.options();
        if (hovered >= 0) {
            Option option = options.get(hovered);
            lines.add(option.name().copy().withStyle(ChatFormatting.WHITE));
            lines.add(option.detail().copy().withStyle(ChatFormatting.GRAY));
            Component obstacle = kind.isPlant() ? Component.empty() : machine.obstacle(hovered);
            if (!obstacle.getString().isEmpty()) {
                lines.add(obstacle.copy().withStyle(ChatFormatting.GOLD));
            }
            if (kind.isSource()) {
                int count = Long.bitCount(machine.selection());
                String tip = menu.isChosen(hovered) ? count == 1 ? "one" : "off" : count >= 4 ? "full" : "on";
                lines.add(Component.translatable("gui.stahlhimmel.pick." + tip).withStyle(ChatFormatting.DARK_AQUA));
            }
        }
        if (kind.power != Kind.Power.NONE && inside(energyArea(), x, y)) {
            lines.add(Component.literal(Numbers.format(menu.energy()) + " / " + Numbers.format(machine.energyCapacity()) + " FE"));
        }
        List<FluidStack> tanks = menu.tanks();
        for (int i = 0; i < tanks.size(); i++) {
            if (inside(tankArea(i), x, y)) {
                FluidStack fluid = tanks.get(i);
                lines.add(fluid.isEmpty() ? Component.translatable(i < kind.tanksIn ? "gui.stahlhimmel.tank.in" : "gui.stahlhimmel.tank.out") : fluid.getHoverName());
                lines.add(Component.literal(Numbers.format(fluid.getAmount()) + " / " + Numbers.format(kind.tankSize()) + " mB").withStyle(ChatFormatting.GRAY));
            }
        }
        List<Upgrade> cost = MachineMenu.canGrow(machine) ? Upgrade.to(kind, machine.tier() + 1) : List.of();
        if (!cost.isEmpty() && inside(upgradeArea(), x, y)) {
            for (int i = 0; i < cost.size(); i++) {
                Upgrade need = cost.get(i);
                long have = menu.have(i);
                lines.add(Component.empty().append(need.item().getDescription()).append(": ").append(Component.translatable(have >= need.count() ? "gui.stahlhimmel.part.ok" : "gui.stahlhimmel.part.open",
                        Math.min(have, need.count()), need.count(), need.count() - have)).withStyle(have >= need.count() ? ChatFormatting.GREEN : ChatFormatting.GOLD));
            }
            lines.add(Component.translatable(ready(cost) ? "gui.stahlhimmel.click" : "gui.stahlhimmel.stock").withStyle(ChatFormatting.GRAY));
            if (kind.power != Kind.Power.NONE) {
                lines.add(Component.translatable(kind.power == Kind.Power.USES && machine.tier() == Kind.FAST_TIERS ? "gui.stahlhimmel.same_speed" : "gui.stahlhimmel.faster", Numbers.format(kind.perTick(machine.tier() + 1, 1))).withStyle(ChatFormatting.GRAY));
            }
        }
        for (int i = 0; i < kind.inputs; i++) {
            Slot slot = menu.slots.get(i);
            if (!slot.hasItem() && !wanted(i).isEmpty() && isHovering(slot.x, slot.y, 16, 16, mouseX, mouseY)) {
                lines.addAll(getTooltipFromItem(minecraft, wanted(i)));
            }
        }
        if (!lines.isEmpty()) {
            g.renderComponentTooltip(font, lines, mouseX, mouseY);
        }
    }

    // --- Bedienen ---

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int x = (int) mouseX - leftPos;
        int y = (int) mouseY - topPos;
        int option = optionAt(x, y);
        if (option >= 0) {
            press(option);
            return true;
        }
        if (MachineMenu.canGrow(machine) && machine.tier() < kind.maxTier && inside(upgradeArea(), x, y)) {
            press(MachineMenu.BUTTON_UPGRADE);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double byX, double byY) {
        int rows = (machine.options().size() + MachineMenu.PER_ROW - 1) / MachineMenu.PER_ROW;
        if (rows > MachineMenu.MAX_ROWS) {
            scroll = Math.clamp(scroll - (int) Math.signum(byY), 0, rows - MachineMenu.MAX_ROWS);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, byX, byY);
    }

    private void press(int id) {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
    }

    public Machine machine() {
        return machine;
    }

    // --- Flächen, gemessen ab der Menüecke ---

    private Rect2i energyArea() {
        return MachineMenu.optionsY(machine) < MachineMenu.SLOTS_Y + 10 ? new Rect2i(8, 46, imageWidth - 16, 7) : new Rect2i(8, MachineMenu.SLOTS_Y - 1, 10, 54);
    }

    private Rect2i tankArea(int index) {
        return new Rect2i(index < kind.tanksIn ? 21 + index * MachineMenu.TANK_STEP : MachineMenu.outputEnd(kind) + 2 + (index - kind.tanksIn) * MachineMenu.TANK_STEP, MachineMenu.SLOTS_Y - 1, 11, 54);
    }

    /** Der Balken mit dem Fortschritt. Ein Klick darauf zeigt in JEI, was die Maschine kann. */
    public Rect2i arrowArea() {
        if (kind.power != Kind.Power.USES || kind.inputs + kind.outputs == 0) {
            return null;
        }
        int left = MachineMenu.inputX(kind) + 4 + 18 * MachineMenu.columns(kind.inputs);
        int right = MachineMenu.outputEnd(kind) - 5 - 18 * MachineMenu.columns(kind.outputs);
        return new Rect2i(left, MachineMenu.SLOTS_Y + 22, Math.max(6, right - left), 8);
    }

    /** Rect2i zählt die Kante rechts und unten mit, dann läge der Zeiger zwischen zwei Feldern auf beiden. */
    private static boolean inside(Rect2i r, int x, int y) {
        return x >= r.getX() && y >= r.getY() && x < r.getX() + r.getWidth() && y < r.getY() + r.getHeight();
    }

    private int optionAt(int x, int y) {
        int size = machine.options().size();
        for (int i = scroll * MachineMenu.PER_ROW; i < Math.min(size, (scroll + MachineMenu.MAX_ROWS) * MachineMenu.PER_ROW); i++) {
            if (inside(optionArea(i), x, y)) {
                return i;
            }
        }
        return -1;
    }

    private Rect2i optionArea(int index) {
        return new Rect2i(8 + index % MachineMenu.PER_ROW * 18, MachineMenu.optionsY(machine) + (index / MachineMenu.PER_ROW - scroll) * 18, kind.isPlant() ? imageWidth - 16 : 18, 18);
    }

    private Rect2i upgradeArea() {
        return new Rect2i(8, MachineMenu.upgradeY(machine), imageWidth - 16, 18);
    }

    private Rect2i partArea(int part) {
        return new Rect2i(66 + part * 48, MachineMenu.upgradeY(machine) + 1, 46, 16);
    }
}
