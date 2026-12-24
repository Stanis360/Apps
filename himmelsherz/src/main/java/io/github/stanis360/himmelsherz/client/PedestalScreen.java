package io.github.stanis360.himmelsherz.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.stanis360.himmelsherz.HeartConfig;
import io.github.stanis360.himmelsherz.block.PedestalBlockEntity;
import io.github.stanis360.himmelsherz.block.PedestalBlockEntity.Phase;
import io.github.stanis360.himmelsherz.data.Goal;
import io.github.stanis360.himmelsherz.logic.HeartMath;
import io.github.stanis360.himmelsherz.menu.PedestalMenu;
import io.github.stanis360.himmelsherz.net.EndlessPayload;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/** Links das Herz mit allen Aufgaben im Kreis, rechts die gewählte Aufgabe. Brennt es, stehen rechts die endlosen Rohstoffe. */
public final class PedestalScreen extends AbstractContainerScreen<PedestalMenu> {
    private static final int BACKGROUND = 0xFF10142A;
    private static final int PANEL = 0xFF1A2040;
    private static final int BORDER = 0xFFE7B75A;
    private static final int SLOT = 0xFF0A0D1C;
    private static final int SLOT_EDGE = 0xFF3D4675;
    private static final int TEXT = 0xFFEDF0FF;
    private static final int MUTED = 0xFFA3ACD6;
    private static final int GOOD = 0xFF8CF29A;
    private static final int WARN = 0xFFFFC04D;
    private static final int ENERGY_COLOR = 0xFFD84D;

    private static final int WHEEL_X = 8;
    private static final int WHEEL_Y = 19;
    private static final int WHEEL_WIDTH = 142;
    private static final int WHEEL_HEIGHT = 130;
    private static final int DETAIL_X = 156;
    private static final int DETAIL_WIDTH = 152;
    private static final int RAY_RING = 31;
    private static final int GEM_RING = 54;
    private static final int NODE = 9;
    private static final int BUTTON_HEIGHT = 14;

    /** Ein Punkt im Kreis. Ohne Aufgabe steht er für den Strom. */
    private record Node(int x, int y, @Nullable Goal.Active goal) {}

    private final PedestalBlockEntity pedestal;
    private int selected = -1;

    public PedestalScreen(PedestalMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        pedestal = menu.pedestal;
        imageWidth = PedestalMenu.WIDTH;
        imageHeight = PedestalMenu.HEIGHT;
    }

    // ---------------------------------------------------------------- Anordnung

    private List<Node> nodes() {
        int cx = leftPos + WHEEL_X + WHEEL_WIDTH / 2;
        int cy = topPos + WHEEL_Y + WHEEL_HEIGHT / 2;
        List<Goal.Active> goals = pedestal.goals();
        long rays = goals.stream().filter(g -> g.goal().kind() == Goal.Kind.RAY).count();
        long gems = goals.stream().filter(g -> g.goal().kind() == Goal.Kind.GEM).count();
        int ray = 0;
        int gem = 0;
        int shell = 0;
        List<Node> nodes = new ArrayList<>();
        for (Goal.Active goal : goals) {
            switch (goal.goal().kind()) {
                case RAY -> nodes.add(around(cx, cy, RAY_RING, ray++ / (double) rays + 1 / 12.0, goal));
                case GEM -> nodes.add(around(cx, cy, GEM_RING, gem++ / (double) gems, goal));
                case SHELL -> nodes.add(new Node(leftPos + WHEEL_X + 11 + 21 * shell++, topPos + WHEEL_Y + WHEEL_HEIGHT - 11, goal));
            }
        }
        nodes.add(new Node(leftPos + WHEEL_X + WHEEL_WIDTH - 11, topPos + WHEEL_Y + WHEEL_HEIGHT - 11, null));
        return nodes;
    }

    private static Node around(int cx, int cy, int radius, double turn, Goal.Active goal) {
        double angle = Math.PI * 2 * turn - Math.PI / 2;
        return new Node(cx + (int) Math.round(Math.cos(angle) * radius), cy + (int) Math.round(Math.sin(angle) * radius), goal);
    }

    private double progress(Node node) {
        return node.goal == null ? Math.min(1, pedestal.charge() / (double) HeartConfig.energy()) : pedestal.progress(node.goal);
    }

    private static int color(Node node) {
        return node.goal == null ? ENERGY_COLOR : node.goal.goal().color();
    }

    /** Ohne eigene Wahl die erste Aufgabe, die noch offen ist. */
    private int shown(List<Node> nodes) {
        if (selected >= 0 && selected < nodes.size()) {
            return selected;
        }
        for (int i = 0; i < nodes.size(); i++) {
            if (progress(nodes.get(i)) < 1) {
                return i;
            }
        }
        return nodes.size() - 1;
    }

    private Rect2i depositButton() {
        return new Rect2i(leftPos + DETAIL_X + 6, topPos + WHEEL_Y + WHEEL_HEIGHT - BUTTON_HEIGHT - 4, DETAIL_WIDTH - 12, BUTTON_HEIGHT);
    }

    private Rect2i igniteButton() {
        return new Rect2i(leftPos + 8, topPos + PedestalMenu.HEIGHT - 26, 64, 18);
    }

    public List<Rect2i> endlessAreas() {
        List<Rect2i> areas = new ArrayList<>();
        if (pedestal.phase() == Phase.ALIGHT) {
            int x = leftPos + DETAIL_X + (DETAIL_WIDTH - 3 * 22) / 2;
            for (int i = 0; i < HeartMath.ENDLESS_SLOTS; i++) {
                areas.add(new Rect2i(x + i % 3 * 22 + 2, topPos + WHEEL_Y + 54 + i / 3 * 22, 18, 18));
            }
        }
        return areas;
    }

    // ---------------------------------------------------------------- Zeichnen

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        g.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, BORDER);
        g.fill(leftPos + 1, topPos + 1, leftPos + imageWidth - 1, topPos + imageHeight - 1, BACKGROUND);
        for (Slot slot : menu.slots) {
            if (slot.isActive()) {
                slot(g, leftPos + slot.x - 1, topPos + slot.y - 1, slot.index == 0 ? BORDER : SLOT_EDGE);
            }
        }
        wheel(g, mouseX, mouseY);
        g.fill(leftPos + DETAIL_X, topPos + WHEEL_Y, leftPos + DETAIL_X + DETAIL_WIDTH, topPos + WHEEL_Y + WHEEL_HEIGHT, PANEL);
        switch (pedestal.phase()) {
            case ALIGHT -> endless(g);
            case DARK -> paragraph(g, Component.translatable("gui.himmelsherz.dark"), topPos + WHEEL_Y + 8, 8, TEXT);
            case RITUAL -> ritual(g);
            default -> details(g, mouseX, mouseY);
        }
        footer(g, mouseX, mouseY);
    }

    private static void slot(GuiGraphics g, int x, int y, int edge) {
        g.fill(x, y, x + 18, y + 18, edge);
        g.fill(x + 1, y + 1, x + 17, y + 17, SLOT);
    }

    private void wheel(GuiGraphics g, int mouseX, int mouseY) {
        int x0 = leftPos + WHEEL_X;
        int y0 = topPos + WHEEL_Y;
        g.fill(x0, y0, x0 + WHEEL_WIDTH, y0 + WHEEL_HEIGHT, 0xFF070914);
        for (int i = 0; i < 46; i++) {
            int x = x0 + (i * 61 + 13) % (WHEEL_WIDTH - 1);
            int y = y0 + (i * 47 + 9) % (WHEEL_HEIGHT - 1);
            g.fill(x, y, x + 1, y + 1, i % 5 == 0 ? 0xFFBFC8F5 : 0xFF4C5588);
        }
        boolean alight = pedestal.phase() == Phase.ALIGHT;
        double time = Util.getMillis() / 50.0 % 1_728_000;
        stage(g, x0 + WHEEL_WIDTH / 2, y0 + WHEEL_HEIGHT / 2, pose -> {
            float total = alight ? 1 : (float) pedestal.totalProgress();
            float size = alight ? 24 : 6 + 8 * total;
            size *= 1 + 0.05f * HeartRenderer.beat(time, 50);
            if (pedestal.phase() == Phase.DARK) {
                Crystal.core(pose, g.bufferSource(), 7, 0, time);
                return;
            }
            if (alight) {
                HeartItemRenderer.flat(pose, g.bufferSource(), size, time);
                Crystal.shell(pose, g.bufferSource(), size * 1.35f, 1, 0.25f, time, 1);
                return;
            }
            float heat = 0.15f + 0.85f * total;
            int glow = Crystal.mix(0x4A6BE0, 0xFF9A3A, heat);
            Glow.band(pose, g.bufferSource(), GlowTypes.HAZE, size * 0.8f, size * 1.9f, Glow.argb(0.6f, glow), glow, true);
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees((float) (time * 1.2 % 360)));
            pose.mulPose(Axis.XP.rotationDegrees(18));
            Crystal.core(pose, g.bufferSource(), size, heat, time);
            pose.popPose();
        });
        if (alight || pedestal.phase() == Phase.DARK) {
            return;
        }
        List<Node> nodes = nodes();
        int shown = shown(nodes);
        for (int i = 0; i < nodes.size(); i++) {
            node(g, nodes.get(i), i == shown, over(nodes.get(i), mouseX, mouseY));
        }
    }

    private static void stage(GuiGraphics g, int x, int y, java.util.function.Consumer<PoseStack> scene) {
        g.flush();
        PoseStack pose = g.pose();
        pose.pushPose();
        pose.translate(x, y, 60);
        pose.scale(1, -1, 1);
        scene.accept(pose);
        g.flush();
        pose.popPose();
    }

    private static boolean over(Node node, double x, double y) {
        return Math.abs(x - node.x) <= NODE && Math.abs(y - node.y) <= NODE;
    }

    private void node(GuiGraphics g, Node node, boolean active, boolean hovered) {
        double progress = progress(node);
        int color = 0xFF000000 | color(node);
        g.pose().pushPose();
        g.pose().translate(0, 0, 120);
        int x = node.x - NODE;
        int y = node.y - NODE;
        if (active || hovered) {
            g.fill(x - 2, y - 2, x + 20, y + 20, active ? 0xFFFFFFFF : MUTED);
        }
        g.fill(x - 1, y - 1, x + 19, y + 19, Crystal.mix(0x10142A, color, 0.35f) | 0xFF000000);
        frame(g, x - 1, y - 1, 20, progress, color);
        g.fill(x + 1, y + 1, x + 17, y + 17, SLOT);
        if (node.goal != null) {
            g.renderItem(node.goal.icon(), x + 1, y + 1);
        } else {
            bolt(g, x + 1, y + 1, color);
        }
        if (progress >= 1) {
            g.pose().translate(0, 0, 200);
            g.drawString(font, "✔", x + 11, y + 11, GOOD, true);
        }
        g.pose().popPose();
    }

    /** Rahmen, der sich im Uhrzeigersinn füllt. */
    private static void frame(GuiGraphics g, int x, int y, int size, double share, int color) {
        int left = (int) Math.round(Mth.clamp(share, 0, 1) * size * 4);
        int part = Math.min(left, size);
        g.fill(x, y, x + part, y + 2, color);
        part = Mth.clamp(left - size, 0, size);
        g.fill(x + size - 2, y, x + size, y + part, color);
        part = Mth.clamp(left - 2 * size, 0, size);
        g.fill(x + size - part, y + size - 2, x + size, y + size, color);
        part = Mth.clamp(left - 3 * size, 0, size);
        g.fill(x, y + size - part, x + 2, y + size, color);
    }

    private static void bolt(GuiGraphics g, int x, int y, int color) {
        int[][] rows = {{8, 12}, {7, 11}, {6, 10}, {5, 9}, {4, 8}, {4, 12}, {5, 11}, {7, 10}, {6, 9}, {5, 8}, {5, 7}, {4, 6}};
        for (int i = 0; i < rows.length; i++) {
            g.fill(x + rows[i][0], y + 2 + i, x + rows[i][1], y + 3 + i, color);
        }
    }

    private int paragraph(GuiGraphics g, Component text, int y, int inset, int color) {
        for (FormattedCharSequence line : font.split(text, DETAIL_WIDTH - 2 * inset)) {
            g.drawString(font, line, leftPos + DETAIL_X + inset, y, color, false);
            y += 10;
        }
        return y;
    }

    private void details(GuiGraphics g, int mouseX, int mouseY) {
        List<Node> nodes = nodes();
        Node node = nodes.get(shown(nodes));
        int x = leftPos + DETAIL_X + 6;
        int right = leftPos + DETAIL_X + DETAIL_WIDTH - 6;
        int y = topPos + WHEEL_Y + 5;
        Component title = node.goal == null ? Component.translatable("gui.himmelsherz.energy") : node.goal.title();
        g.drawString(font, font.plainSubstrByWidth(title.getString(), DETAIL_WIDTH - 12), x, y, 0xFF000000 | Crystal.mix(color(node), 0xFFFFFF, 0.25f), false);
        y += 12;
        if (node.goal == null) {
            y = paragraph(g, Component.translatable("gui.himmelsherz.energy.hint", HeartMath.brief(HeartConfig.ritualPower())), y, 6, MUTED) + 4;
            line(g, x, right, y, Component.literal("FE"), pedestal.charge(), HeartConfig.energy(), 0xFF000000 | ENERGY_COLOR);
            y += 16;
            bar(g, x, right, y + 10, pedestal.bufferShare(), 0xFF7FD6FF);
            g.drawString(font, Component.translatable("gui.himmelsherz.buffer", (int) (pedestal.bufferShare() * 100)), x, y, TEXT, false);
            return;
        }
        List<Goal.Need> needs = node.goal.needs();
        // Viele Zeilen brauchen den ganzen Platz, der Hinweis steht dann beim Darüberfahren.
        if (needs.size() <= 4) {
            y = paragraph(g, node.goal.hint(), y, 6, MUTED) + 3;
        }
        int step = needs.size() > 8 ? 10 : needs.size() > 5 ? 11 : 15;
        for (Goal.Need need : needs) {
            long goal = HeartConfig.needed(need);
            long have = Math.min(goal, pedestal.given(node.goal, need));
            line(g, x, right, y, need.get().getDescription(), have, goal, 0xFF000000 | color(node));
            y += step;
        }
        if (progress(node) < 1) {
            button(g, depositButton(), Component.translatable("gui.himmelsherz.deposit"), true, mouseX, mouseY);
        }
    }

    private void line(GuiGraphics g, int x, int right, int y, Component name, long have, long goal, int color) {
        String amount = have >= goal ? "✔" : HeartMath.brief(have) + " / " + HeartMath.brief(goal);
        int width = font.width(amount);
        String label = name.getString();
        int room = right - x - width - 4;
        if (font.width(label) > room) {
            label = font.plainSubstrByWidth(label, room - 4) + "…";
        }
        g.drawString(font, label, x, y, have >= goal ? GOOD : TEXT, false);
        g.drawString(font, amount, right - width, y, have >= goal ? GOOD : MUTED, false);
        bar(g, x, right, y + 8, have / (double) goal, color);
    }

    private static void bar(GuiGraphics g, int x, int right, int y, double share, int color) {
        g.fill(x, y, right, y + 1, SLOT);
        g.fill(x, y, x + (int) ((right - x) * Mth.clamp(share, 0, 1)), y + 1, color);
    }

    private void button(GuiGraphics g, Rect2i at, Component label, boolean enabled, int mouseX, int mouseY) {
        boolean hovered = enabled && at.contains(mouseX, mouseY);
        g.fill(at.getX(), at.getY(), at.getX() + at.getWidth(), at.getY() + at.getHeight(), hovered ? BORDER : SLOT_EDGE);
        g.fill(at.getX() + 1, at.getY() + 1, at.getX() + at.getWidth() - 1, at.getY() + at.getHeight() - 1, enabled ? 0xFF2A3263 : PANEL);
        g.drawCenteredString(font, label, at.getX() + at.getWidth() / 2, at.getY() + (at.getHeight() - 8) / 2, enabled ? hovered ? BORDER : TEXT : SLOT_EDGE);
    }

    private void ritual(GuiGraphics g) {
        int x = leftPos + DETAIL_X + 6;
        int right = leftPos + DETAIL_X + DETAIL_WIDTH - 6;
        int y = topPos + WHEEL_Y + 5;
        g.drawString(font, Component.translatable("gui.himmelsherz.ritual", (int) (pedestal.ritual() * 100)), x, y, BORDER, false);
        g.fill(x, y + 11, right, y + 15, SLOT);
        g.fill(x, y + 11, x + (int) ((right - x) * pedestal.ritual()), y + 15, BORDER);
        g.drawString(font, Component.translatable("gui.himmelsherz.buffer", (int) (pedestal.bufferShare() * 100)), x, y + 21, TEXT, false);
        bar(g, x, right, y + 31, pedestal.bufferShare(), 0xFF7FD6FF);
        y = paragraph(g, Component.translatable("gui.himmelsherz.ritual.hint"), y + 38, 6, MUTED);
        if (!pedestal.powered()) {
            paragraph(g, Component.translatable(pedestal.pillars().size() < HeartMath.PILLARS ? "gui.himmelsherz.pillars_missing" : "gui.himmelsherz.unpowered"), y + 3, 6, WARN);
        }
    }

    private void endless(GuiGraphics g) {
        int y = topPos + WHEEL_Y + 5;
        g.drawString(font, Component.translatable("gui.himmelsherz.endless"), leftPos + DETAIL_X + 6, y, BORDER, false);
        paragraph(g, Component.translatable("gui.himmelsherz.endless.hint"), y + 12, 6, MUTED);
        List<Rect2i> areas = endlessAreas();
        for (int i = 0; i < areas.size(); i++) {
            Rect2i at = areas.get(i);
            slot(g, at.getX(), at.getY(), 0xFF8A6FD0);
            ItemStack stack = pedestal.endless(i);
            if (!stack.isEmpty()) {
                g.renderItem(stack, at.getX() + 1, at.getY() + 1);
                g.pose().pushPose();
                g.pose().translate(0, 0, 200);
                g.drawString(font, "∞", at.getX() + 10, at.getY() + 9, 0xFFFFFFFF, true);
                g.pose().popPose();
            }
        }
    }

    private void footer(GuiGraphics g, int mouseX, int mouseY) {
        int x = leftPos + 8;
        int y = topPos + PedestalMenu.INVENTORY_Y;
        Phase phase = pedestal.phase();
        if (phase == Phase.ALIGHT || phase == Phase.DARK) {
            g.drawCenteredString(font, Component.translatable("gui.himmelsherz.heart"), leftPos + PedestalMenu.HEART_X + 8, y + 2, MUTED);
        } else {
            int found = pedestal.pillars().size();
            g.drawString(font, Component.translatable("gui.himmelsherz.pillars"), x, y, MUTED, false);
            g.drawString(font, found + " / " + HeartMath.PILLARS, x, y + 10, found == HeartMath.PILLARS ? GOOD : WARN, false);
            g.drawString(font, Component.translatable("gui.himmelsherz.total"), x, y + 25, MUTED, false);
            // Abgerundet, damit 100 % wirklich fertig heißt.
            g.drawString(font, (int) (pedestal.totalProgress() * 100) + " %", x, y + 35, TEXT, false);
            if (phase != Phase.RITUAL) {
                button(g, igniteButton(), Component.translatable("gui.himmelsherz.ignite"), pedestal.obstacle() == null, mouseX, mouseY);
            }
        }
        int side = leftPos + PedestalMenu.INVENTORY_X + 9 * 18 + 6;
        if (phase == Phase.ALIGHT) {
            g.drawString(font, Component.translatable("gui.himmelsherz.power"), side, y, MUTED, false);
            g.drawString(font, "∞ FE", side, y + 10, 0xFF000000 | ENERGY_COLOR, false);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(font, title, 8, 6, BORDER, false);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        renderTooltip(g, mouseX, mouseY);
        Phase phase = pedestal.phase();
        if (phase == Phase.COLLECT || phase == Phase.READY) {
            for (Node node : nodes()) {
                if (over(node, mouseX, mouseY)) {
                    List<FormattedCharSequence> lines = new ArrayList<>();
                    lines.add((node.goal == null ? Component.translatable("gui.himmelsherz.energy") : node.goal.title().copy())
                            .append(" " + (int) (progress(node) * 100) + " %").withColor(color(node)).getVisualOrderText());
                    if (node.goal != null) {
                        lines.addAll(font.split(node.goal.hint(), 180));
                    }
                    g.renderTooltip(font, lines, mouseX, mouseY);
                }
            }
            String obstacle = pedestal.obstacle();
            if (obstacle != null && igniteButton().contains(mouseX, mouseY)) {
                g.renderTooltip(font, font.split(Component.translatable("gui.himmelsherz.obstacle." + obstacle), 180), mouseX, mouseY);
            }
        }
        ItemStack under = itemUnderMouse(mouseX, mouseY);
        if (!under.isEmpty() && menu.getCarried().isEmpty()) {
            g.renderTooltip(font, under, mouseX, mouseY);
        }
    }

    /** Der endlose Rohstoff unter der Maus, auch für JEI. */
    public ItemStack itemUnderMouse(double x, double y) {
        List<Rect2i> areas = endlessAreas();
        for (int i = 0; i < areas.size(); i++) {
            if (areas.get(i).contains((int) x, (int) y)) {
                return pedestal.endless(i);
            }
        }
        return ItemStack.EMPTY;
    }

    // ---------------------------------------------------------------- Bedienen

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        int px = (int) x;
        int py = (int) y;
        Phase phase = pedestal.phase();
        if (phase == Phase.COLLECT || phase == Phase.READY) {
            List<Node> nodes = nodes();
            for (int i = 0; i < nodes.size(); i++) {
                if (over(nodes.get(i), x, y)) {
                    selected = i;
                    click();
                    return true;
                }
            }
            Node node = nodes.get(shown(nodes));
            if (node.goal != null && progress(node) < 1 && depositButton().contains(px, py)) {
                press(PedestalMenu.FIRST_GOAL + pedestal.goals().indexOf(node.goal));
                return true;
            }
            if (igniteButton().contains(px, py)) {
                if (pedestal.obstacle() == null) {
                    press(PedestalMenu.IGNITE);
                }
                return true;
            }
        }
        List<Rect2i> areas = endlessAreas();
        for (int i = 0; i < areas.size(); i++) {
            if (areas.get(i).contains(px, py)) {
                setEndless(i, button == 1 ? ItemStack.EMPTY : menu.getCarried());
                return true;
            }
        }
        return super.mouseClicked(x, y, button);
    }

    /** Mit leerer Hand oder Rechtsklick wird das Feld wieder frei. */
    public void setEndless(int slot, ItemStack stack) {
        if (stack.isEmpty() || PedestalBlockEntity.canBeEndless(stack)) {
            PacketDistributor.sendToServer(new EndlessPayload(menu.containerId, slot, stack.isEmpty() ? ItemStack.EMPTY : new ItemStack(stack.getItem())));
            click();
        } else if (minecraft != null && minecraft.player != null) {
            minecraft.player.displayClientMessage(Component.translatable("message.himmelsherz.not_endless"), true);
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.VILLAGER_NO, 1));
        }
    }

    private void press(int id) {
        if (minecraft != null && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
            click();
        }
    }

    private void click() {
        if (minecraft != null) {
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
        }
    }
}
