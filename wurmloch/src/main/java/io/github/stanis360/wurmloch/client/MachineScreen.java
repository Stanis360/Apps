package io.github.stanis360.wurmloch.client;

import io.github.stanis360.wurmloch.Kind;
import io.github.stanis360.wurmloch.ModContent;
import io.github.stanis360.wurmloch.block.EternalWormhole;
import io.github.stanis360.wurmloch.block.Factory;
import io.github.stanis360.wurmloch.block.Machine;
import io.github.stanis360.wurmloch.block.Option;
import io.github.stanis360.wurmloch.block.Status;
import io.github.stanis360.wurmloch.menu.MachineMenu;
import io.github.stanis360.wurmloch.net.FetchPayload;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;

/** Oben steht groß, ob die Maschine läuft oder was ihr fehlt. Darunter Fächer, Auswahl und der nächste Ausbau. */
public final class MachineScreen extends AbstractContainerScreen<MachineMenu> {
    private final Machine machine;

    public MachineScreen(MachineMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        machine = menu.machine;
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
        Look.box(g, 8, 18, imageWidth - 16, 28, Look.WELL, Look.EDGE_DARK, Look.EDGE_LIGHT);
        for (Slot slot : menu.slots) {
            Look.box(g, slot.x - 1, slot.y - 1, 18, 18, Look.WELL, Look.EDGE_DARK, Look.EDGE_LIGHT);
        }
        ghosts(g);
        if (machine.kind.power != Kind.Power.NONE) {
            bar(g, energyArea(), (float) menu.energy() / Math.max(1, machine.energyCapacity()));
        }
        Rect2i arrow = arrowArea();
        if (arrow != null) {
            Look.box(g, arrow.getX(), arrow.getY(), arrow.getWidth(), arrow.getHeight(), Look.WELL, Look.EDGE_DARK, Look.EDGE_LIGHT);
            g.fill(arrow.getX() + 1, arrow.getY() + 1, arrow.getX() + 1 + (int) ((arrow.getWidth() - 2) * menu.progress()), arrow.getY() + arrow.getHeight() - 1, 0xFFE04FD6);
        }
        List<Option> options = machine.options();
        for (int i = 0; i < options.size(); i++) {
            Rect2i r = optionArea(i);
            boolean chosen = i == machine.choice();
            boolean locked = options.get(i).tier() > machine.tier();
            Look.box(g, r.getX(), r.getY(), r.getWidth(), 18, chosen ? 0xFF8A6D14 : 0xFF47416B, chosen ? Look.BRASS : Look.EDGE_LIGHT, chosen ? Look.BRASS : Look.EDGE_DARK);
            g.renderItem(options.get(i).icon(), r.getX() + 1, r.getY() + 1);
            if (locked) {
                g.fill(net.minecraft.client.renderer.RenderType.guiOverlay(), r.getX() + 1, r.getY() + 1, r.getX() + 17, r.getY() + 17, 0xB01A1630);
            }
        }
        if (machine.kind.isFactory()) {
            Look.fit(g, options.getFirst().name(), 31, MachineMenu.optionsY(machine) + 5, imageWidth - 40, Look.TEXT);
        }
        if (machine.kind.maxTier > 1) {
            upgradeRow(g, mouseX - leftPos, mouseY - topPos);
        }
        g.pose().popPose();
    }

    /** Leere Segmentfächer zeigen blass, was hineingehört. Das offene Wurmloch zeigt hier den Wunsch. */
    private void ghosts(GuiGraphics g) {
        if (machine instanceof EternalWormhole hole) {
            for (int i = 0; i < ModContent.SEGMENTS.size(); i++) {
                Slot slot = menu.slots.get(i);
                if (!slot.hasItem() && !hole.isOpen()) {
                    g.renderFakeItem(ModContent.SEGMENTS.get(i).toStack(), slot.x, slot.y);
                    g.fill(net.minecraft.client.renderer.RenderType.guiOverlay(), slot.x, slot.y, slot.x + 16, slot.y + 16, 0xA01A1630);
                }
            }
            if (hole.isOpen()) {
                Rect2i r = wishArea();
                Look.box(g, r.getX(), r.getY(), r.getWidth(), r.getHeight(), 0xFF4A1A86, Look.BRASS, Look.BRASS);
                g.renderFakeItem(hole.wish(), r.getX() + 5, r.getY() + 5);
            }
        } else if (machine.kind == Kind.WORLD_EXCAVATOR || machine.kind == Kind.STAR_HEART) {
            for (int i = 0; i < machine.kind.inputs; i++) {
                Slot slot = menu.slots.get(i);
                if (!slot.hasItem()) {
                    g.renderFakeItem(wanted(i), slot.x, slot.y);
                    g.fill(net.minecraft.client.renderer.RenderType.guiOverlay(), slot.x, slot.y, slot.x + 16, slot.y + 16, 0x901A1630);
                }
            }
        } else if (machine.kind == Kind.EXCAVATOR && !menu.slots.getFirst().hasItem()) {
            Slot slot = menu.slots.getFirst();
            g.renderFakeItem(ModContent.BLANK_LENS.toStack(), slot.x, slot.y);
            g.fill(net.minecraft.client.renderer.RenderType.guiOverlay(), slot.x, slot.y, slot.x + 16, slot.y + 16, 0x901A1630);
        }
    }

    private ItemStack wanted(int slot) {
        return machine.kind == Kind.STAR_HEART ? new ItemStack(Items.NETHER_STAR) : ModContent.LENSES.get(slot).toStack();
    }

    private void bar(GuiGraphics g, Rect2i r, float level) {
        Look.box(g, r.getX(), r.getY(), r.getWidth(), r.getHeight(), Look.WELL, Look.EDGE_DARK, Look.EDGE_LIGHT);
        if (r.getHeight() > r.getWidth()) {
            int h = Math.round((r.getHeight() - 2) * Math.min(1, level));
            g.fillGradient(r.getX() + 1, r.getY() + r.getHeight() - 1 - h, r.getX() + r.getWidth() - 1, r.getY() + r.getHeight() - 1, Look.GOOD, 0xFF13A08F);
        } else {
            g.fill(r.getX() + 1, r.getY() + 1, r.getX() + 1 + Math.round((r.getWidth() - 2) * Math.min(1, level)), r.getY() + r.getHeight() - 1, 0xFF4FE0B4);
        }
    }

    private void upgradeRow(GuiGraphics g, int mouseX, int mouseY) {
        int y = MachineMenu.upgradeY(machine);
        if (machine.tier() >= machine.kind.maxTier) {
            g.drawString(font, Component.translatable("gui.wurmloch.max"), 10, y + 6, Look.BRASS, false);
            return;
        }
        ItemStack ring = ModContent.ring(machine.tier() + 1).toStack();
        boolean ready = hasRing();
        Rect2i r = upgradeArea();
        boolean hover = inside(r, mouseX, mouseY);
        Look.box(g, r.getX(), r.getY(), r.getWidth(), r.getHeight(), ready ? hover ? 0xFFA88420 : 0xFF8A6D14 : 0xFF38335A, ready ? Look.BRASS : Look.EDGE_LIGHT, ready ? Look.BRASS : Look.EDGE_DARK);
        g.renderItem(ring, r.getX() + 2, r.getY() + 1);
        Component text = Component.translatable(ready ? "gui.wurmloch.upgrade" : "gui.wurmloch.next", ring.getHoverName());
        Look.fit(g, text, r.getX() + 21, r.getY() + 5, r.getWidth() - 24, ready ? 0xFFFFFFFF : Look.SOFT);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        Component tier = Component.translatable("gui.wurmloch.tier", machine.tier(), machine.kind.maxTier);
        int tierWidth = machine.kind.maxTier > 1 ? font.width(tier) : 0;
        Look.fit(g, title, 9, 7, imageWidth - 24 - tierWidth, Look.TEXT);
        if (tierWidth > 0) {
            g.drawString(font, tier, imageWidth - 9 - tierWidth, 7, Look.BRASS, false);
        }
        Status status = menu.status();
        boolean good = status == Status.RUNNING || status == Status.DONE;
        Component detail = machine.detail();
        Component flow = flowText();
        var wrapped = font.split(statusText(status), imageWidth - 24);
        if (wrapped.size() == 2 && detail.getString().isEmpty() && flow.getString().isEmpty()) {
            g.drawString(font, wrapped.get(0), 12, 22, good ? Look.GOOD : Look.BAD, false);
            g.drawString(font, wrapped.get(1), 12, 34, good ? Look.GOOD : Look.BAD, false);
            return;
        }
        Look.fit(g, statusText(status), 12, 22, imageWidth - 24, good ? Look.GOOD : Look.BAD);
        int flowWidth = font.width(flow);
        Look.fit(g, detail, 12, 34, imageWidth - 30 - flowWidth, Look.SOFT);
        g.drawString(font, flow, imageWidth - 12 - flowWidth, 34, Look.SOFT, false);
    }

    private Component statusText(Status status) {
        // Der Status kommt übers Menü, die Maschine auf dem Client weiß ihn erst etwas später.
        List<Option> options = machine.options();
        int needed = status == Status.NEED_TIER && machine.choice() < options.size() ? options.get(machine.choice()).tier()
                : machine instanceof Factory factory ? factory.missing().size() : 0;
        return Look.status(machine.kind, status, machine instanceof EternalWormhole hole && hole.isOpen(), needed);
    }

    private Component flowText() {
        if (machine.kind.power == Kind.Power.NONE || menu.flow() == 0) {
            return Component.empty();
        }
        return Component.literal((machine.kind.power == Kind.Power.MAKES ? "+" : "-") + Numbers.format(menu.flow()) + " FE/t");
    }

    private void extraTooltips(GuiGraphics g, int mouseX, int mouseY) {
        if (!menu.getCarried().isEmpty()) {
            return;
        }
        int x = mouseX - leftPos;
        int y = mouseY - topPos;
        List<Component> lines = new ArrayList<>();
        List<Option> options = machine.options();
        for (int i = 0; i < options.size(); i++) {
            if (inside(optionArea(i), x, y)) {
                Option option = options.get(i);
                lines.add(option.name().copy().withStyle(ChatFormatting.WHITE));
                lines.add(option.detail().copy().withStyle(ChatFormatting.GRAY));
                if (option.tier() > machine.tier()) {
                    lines.add(Component.translatable("gui.wurmloch.from_tier", option.tier()).withStyle(ChatFormatting.GOLD));
                }
            }
        }
        if (machine.kind.power != Kind.Power.NONE && inside(energyArea(), x, y)) {
            lines.add(Component.literal(Numbers.format(menu.energy()) + " / " + Numbers.format(machine.energyCapacity()) + " FE"));
        }
        if (machine.kind.maxTier > machine.tier() && inside(upgradeArea(), x, y)) {
            ItemStack ring = ModContent.ring(machine.tier() + 1).toStack();
            lines.addAll(getTooltipFromItem(minecraft, ring));
            lines.add(Component.translatable(hasRing() ? "gui.wurmloch.click" : "gui.wurmloch.missing").withStyle(ChatFormatting.GOLD));
            if (machine.kind.power != Kind.Power.NONE) {
                lines.add(Component.literal(Numbers.format(machine.kind.perTick(machine.tier())) + " > " + Numbers.format(machine.kind.perTick(machine.tier() + 1)) + " FE/t")
                        .withStyle(ChatFormatting.GRAY));
            }
        }
        if (machine.kind == Kind.WORLD_EXCAVATOR || machine.kind == Kind.STAR_HEART) {
            for (int i = 0; i < machine.kind.inputs; i++) {
                Slot slot = menu.slots.get(i);
                if (!slot.hasItem() && isHovering(slot.x, slot.y, 16, 16, mouseX, mouseY)) {
                    lines.add(wanted(i).getHoverName());
                }
            }
        }
        if (machine instanceof EternalWormhole hole) {
            if (hole.isOpen() && inside(wishArea(), x, y)) {
                lines.add(Component.translatable("gui.wurmloch.wish"));
            }
            for (int i = 0; i < ModContent.SEGMENTS.size() && !hole.isOpen(); i++) {
                Slot slot = menu.slots.get(i);
                if (!slot.hasItem() && isHovering(slot.x, slot.y, 16, 16, mouseX, mouseY)) {
                    lines.addAll(getTooltipFromItem(minecraft, ModContent.SEGMENTS.get(i).toStack()));
                }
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
        for (int i = 0; i < machine.options().size(); i++) {
            if (inside(optionArea(i), x, y)) {
                press(i);
                return true;
            }
        }
        if (machine.kind.maxTier > machine.tier() && inside(upgradeArea(), x, y)) {
            press(MachineMenu.BUTTON_UPGRADE);
            return true;
        }
        if (machine instanceof EternalWormhole hole && hole.isOpen() && inside(wishArea(), x, y)) {
            wish(button == 1 ? ItemStack.EMPTY : menu.getCarried());
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void press(int id) {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
    }

    public void wish(ItemStack stack) {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
        PacketDistributor.sendToServer(new FetchPayload(stack.copyWithCount(Math.min(1, stack.getCount()))));
    }

    private boolean hasRing() {
        return machine.isNextRing(menu.getCarried()) || minecraft.player.getInventory().items.stream().anyMatch(machine::isNextRing);
    }

    // --- Flächen, gemessen ab der Menüecke ---

    private Rect2i energyArea() {
        return machine.kind.inputs + machine.kind.outputs == 0 ? new Rect2i(8, 46, imageWidth - 16, 5) : new Rect2i(8, MachineMenu.SLOTS_Y - 1, 10, 54);
    }

    private Rect2i arrowArea() {
        int in = machine.kind.inputs;
        int out = machine.kind.outputs;
        if (in + out == 0 || machine.kind == Kind.GRADIENT_TURBINE) {
            return null;
        }
        int left = in == 0 ? MachineMenu.INPUT_X : MachineMenu.INPUT_X + 4 + 18 * (in == 8 ? 4 : Math.max(1, (in + 2) / 3));
        int right = out == 0 ? imageWidth - 8 : imageWidth - 13 - 18 * Math.max(1, (out + 2) / 3);
        return new Rect2i(left, MachineMenu.SLOTS_Y + (machine instanceof EternalWormhole hole && hole.isOpen() ? 45 : 22), Math.max(6, right - left), 8);
    }

    public Rect2i wishArea() {
        return new Rect2i(MachineMenu.INPUT_X + 80, MachineMenu.SLOTS_Y + 5, 26, 26);
    }

    /** Dieselbe Fläche in Bildschirmkoordinaten, für JEI. */
    public Rect2i wishOnScreen() {
        Rect2i r = wishArea();
        return new Rect2i(leftPos + r.getX(), topPos + r.getY(), r.getWidth(), r.getHeight());
    }

    public Machine machine() {
        return machine;
    }

    /** Rect2i zählt die Kante rechts und unten mit, dann läge der Zeiger zwischen zwei Feldern auf beiden. */
    private static boolean inside(Rect2i r, int x, int y) {
        return x >= r.getX() && y >= r.getY() && x < r.getX() + r.getWidth() && y < r.getY() + r.getHeight();
    }

    private Rect2i optionArea(int index) {
        return new Rect2i(8 + index % MachineMenu.PER_ROW * 18, MachineMenu.optionsY(machine) + index / MachineMenu.PER_ROW * 18, machine.kind.isFactory() ? imageWidth - 16 : 18, 18);
    }

    private Rect2i upgradeArea() {
        return new Rect2i(8, MachineMenu.upgradeY(machine), imageWidth - 16, 18);
    }
}
