package io.github.stanis360.waldriese.client;

import com.mojang.blaze3d.platform.Lighting;
import io.github.stanis360.waldriese.Upgrade;
import io.github.stanis360.waldriese.WaldContent;
import io.github.stanis360.waldriese.Waldriese;
import io.github.stanis360.waldriese.block.NestBlockEntity.Status;
import io.github.stanis360.waldriese.block.SeedHandler;
import io.github.stanis360.waldriese.entity.GiantEntity;
import io.github.stanis360.waldriese.logic.GiantMath;
import io.github.stanis360.waldriese.menu.NestMenu;
import io.github.stanis360.waldriese.net.NestAction;
import io.github.stanis360.waldriese.net.NestAction.Op;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;

public final class NestScreen extends AbstractContainerScreen<NestMenu> {
    private static final ResourceLocation BACKGROUND = Waldriese.id("textures/gui/nest.png");
    private static final int LIGHT = 0xFFF2EBD3;
    private static final int SOFT = 0xFFB3BF9A;
    private static final int GOOD = 0xFF9BE08A;
    private static final int WARN = 0xFFFFC96B;
    private static final int PORTRAIT_X = 9;
    private static final int PORTRAIT_Y = 18;
    private static final int PORTRAIT_WIDTH = 52;
    private static final int PORTRAIT_HEIGHT = 86;
    private static final int INFO_X = 67;
    private static final int BAR_WIDTH = 79;
    private static final int TAB_Y = 107;
    private static final int TAB_STEP = 23;
    private static final int TAB_WIDTH = 21;
    private static final int TAB_HEIGHT = 16;
    private static final int SWITCH_X = 157;
    private static final int SWITCH_Y = 70;
    private static final int SWITCH_WIDTH = 90;
    private static final int SWITCH_HEIGHT = 12;
    private static final Op[] SWITCHES = {Op.LEAVES, Op.THICK, Op.PAUSE, Op.SHOW};

    private int selected;

    public NestScreen(NestMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = NestMenu.WIDTH;
        imageHeight = NestMenu.HEIGHT;
        titleLabelX = 9;
        titleLabelY = 6;
    }

    private ListTag herd() {
        return menu.state().getList("Herd", Tag.TAG_COMPOUND);
    }

    private int eldest() {
        int eldest = 0;
        for (Tag giant : herd()) {
            eldest = Math.max(eldest, GiantMath.stage(((CompoundTag) giant).getInt("Growth")));
        }
        return eldest;
    }

    @Nullable
    private CompoundTag giant() {
        ListTag herd = herd();
        return herd.isEmpty() ? null : herd.getCompound(Math.min(selected, herd.size() - 1));
    }

    private static Component stage(int stage) {
        return Component.translatable("stage.waldriese." + (stage + 1));
    }

    private static String number(int value) {
        return String.format(Locale.GERMANY, "%,d", value);
    }

    private static String shortNumber(int value) {
        return value < 10000 ? number(value) : value < 1000000 ? number(value / 1000) + "k" : String.format(Locale.GERMANY, "%.1fM", value / 1e6);
    }

    // ---------------------------------------------------------------- Zeichnen

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        super.render(g, mouseX, mouseY, partial);
        renderTooltip(g, mouseX, mouseY);
        List<Component> tip = tip(mouseX - leftPos, mouseY - topPos);
        if (!tip.isEmpty() && (hoveredSlot == null || !hoveredSlot.hasItem())) {
            g.renderTooltip(font, tip.stream().flatMap(line -> font.split(line, 190).stream()).toList(), mouseX, mouseY);
        }
    }

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mouseX, int mouseY) {
        g.blit(BACKGROUND, leftPos, topPos, 0, 0, imageWidth, imageHeight, 512, 256);
        portrait(g, partial);
        tabs(g, mouseX, mouseY);
        ghosts(g);
        switches(g, mouseX, mouseY);
    }

    private void portrait(GuiGraphics g, float partial) {
        CompoundTag giant = giant();
        int left = leftPos + PORTRAIT_X;
        int top = topPos + PORTRAIT_Y;
        if (giant == null || minecraft == null || minecraft.level == null || !(minecraft.level.getEntity(giant.getInt("Entity")) instanceof GiantEntity entity)) {
            return;
        }
        int stage = entity.stage();
        // Kleine Riesen sollen im Bild auch klein aussehen, große trotzdem hineinpassen.
        float height = 2.2f + stage * 0.32f;
        float size = Math.min(34, 78 / height) * (0.8f + stage * 0.05f) / GiantMath.scale(stage);
        g.enableScissor(left, top, left + PORTRAIT_WIDTH, top + PORTRAIT_HEIGHT);
        g.pose().pushPose();
        g.pose().translate(left + PORTRAIT_WIDTH / 2f, top + PORTRAIT_HEIGHT - 6, 100);
        g.pose().scale(size, size, -size);
        g.pose().mulPose(new Quaternionf().rotateZ((float) Math.PI).rotateX(-0.12f));
        Lighting.setupForEntityInInventory();
        var dispatcher = minecraft.getEntityRenderDispatcher();
        dispatcher.setRenderShadow(false);
        GiantRenderer.portrait = true;
        g.drawManaged(() -> dispatcher.getRenderer(entity).render(entity, 180 + 24, partial, g.pose(), g.bufferSource(), LightTexture.FULL_BRIGHT));
        GiantRenderer.portrait = false;
        dispatcher.setRenderShadow(true);
        g.pose().popPose();
        Lighting.setupFor3DItems();
        g.disableScissor();
    }

    private void tabs(GuiGraphics g, int mouseX, int mouseY) {
        int count = herd().size();
        int room = GiantMath.herdRoom(eldest());
        for (int i = 0; i < GiantMath.HERD; i++) {
            int x = leftPos + PORTRAIT_X + i * TAB_STEP;
            int y = topPos + TAB_Y;
            boolean mine = i < count;
            boolean chosen = mine && i == Math.min(selected, count - 1);
            boolean hover = mine && inside(mouseX - leftPos, mouseY - topPos, PORTRAIT_X + i * TAB_STEP, TAB_Y, TAB_WIDTH, TAB_HEIGHT);
            g.fill(x, y, x + TAB_WIDTH, y + TAB_HEIGHT, 0xFF1A130C);
            g.fill(x + 1, y + 1, x + TAB_WIDTH - 1, y + TAB_HEIGHT - 1, chosen ? 0xFF5E8A3A : hover ? 0xFF4A5E34 : mine ? 0xFF37462A : i < room ? 0xFF2A2F20 : 0xFF241D15);
            if (mine) {
                int stage = GiantMath.stage(herd().getCompound(i).getInt("Growth"));
                g.drawCenteredString(font, String.valueOf(stage + 1), x + TAB_WIDTH / 2 + 1, y + 4, chosen ? LIGHT : SOFT);
            } else {
                g.drawCenteredString(font, i < room ? "+" : "-", x + TAB_WIDTH / 2 + 1, y + 4, i < room ? GOOD : 0xFF5D5140);
            }
        }
    }

    /** Leere Saatfächer zeigen blass, was hineingehört, leere Ausbaufächer, was hineinpasst. */
    private void ghosts(GuiGraphics g) {
        for (int i = 0; i < SeedHandler.SLOTS + Upgrade.values().length; i++) {
            var slot = menu.slots.get(i);
            if (slot.hasItem()) {
                continue;
            }
            ItemStack ghost = i < SeedHandler.SLOTS ? menu.remembered(i) : WaldContent.UPGRADES.get(Upgrade.values()[i - SeedHandler.SLOTS]).toStack();
            if (!ghost.isEmpty()) {
                int x = leftPos + slot.x;
                int y = topPos + slot.y;
                g.renderFakeItem(ghost, x, y);
                g.fill(RenderType.guiGhostRecipeOverlay(), x, y, x + 16, y + 16, 0xA0303A26);
            }
        }
    }

    private void switches(GuiGraphics g, int mouseX, int mouseY) {
        for (int i = 0; i < SWITCHES.length; i++) {
            int x = leftPos + SWITCH_X;
            int y = topPos + SWITCH_Y + i * (SWITCH_HEIGHT + 1);
            boolean hover = inside(mouseX - leftPos, mouseY - topPos, SWITCH_X, SWITCH_Y + i * (SWITCH_HEIGHT + 1), SWITCH_WIDTH, SWITCH_HEIGHT);
            g.fill(x, y, x + SWITCH_WIDTH, y + SWITCH_HEIGHT, 0xFF1A130C);
            g.fill(x + 1, y + 1, x + SWITCH_WIDTH - 1, y + SWITCH_HEIGHT - 1, hover ? 0xFF4F6238 : 0xFF38452A);
            Op op = SWITCHES[i];
            if (op != Op.SHOW) {
                boolean on = isOn(op);
                g.fill(x + 3, y + 3, x + 9, y + 9, 0xFF14100A);
                g.fill(x + 4, y + 4, x + 8, y + 8, on ? op == Op.PAUSE ? WARN : GOOD : 0xFF2B2A1C);
            }
            g.drawString(font, Component.translatable("gui.waldriese.switch." + op.name().toLowerCase(Locale.ROOT)), x + (op == Op.SHOW ? 4 : 12), y + 2, LIGHT, false);
        }
    }

    private boolean isOn(Op op) {
        return menu.state().getBoolean(switch (op) {
            case LEAVES -> "Leaves";
            case THICK -> "Thick";
            default -> "Paused";
        });
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(font, title, titleLabelX, titleLabelY, LIGHT, true);
        g.drawString(font, Component.translatable("gui.waldriese.seeds"), NestMenu.SEED_X, 20, SOFT, false);
        g.drawString(font, Component.translatable("gui.waldriese.upgrades"), NestMenu.UPGRADE_X, 20, SOFT, false);
        CompoundTag state = menu.state();
        if (!state.contains("Status")) {
            return;
        }
        CompoundTag giant = giant();
        if (giant != null) {
            int growth = giant.getInt("Growth");
            int stage = GiantMath.stage(growth);
            g.drawString(font, font.plainSubstrByWidth(giant.getString("Name"), BAR_WIDTH), INFO_X, 22, LIGHT, false);
            g.drawString(font, stage(stage), INFO_X, 32, GOOD, false);
            boolean grown = stage == GiantMath.STAGES - 1;
            float part = grown ? 1 : (growth - GiantMath.growthFor(stage)) / (float) (GiantMath.growthFor(stage + 1) - GiantMath.growthFor(stage));
            bar(g, 43, part, 0xFF7FC25A);
            g.drawString(font, grown ? Component.translatable("gui.waldriese.grown") : Component.translatable("gui.waldriese.missing", number(GiantMath.growthFor(stage + 1) - growth)),
                    INFO_X, 50, SOFT, false);
            int cargo = giant.getInt("Cargo");
            bar(g, 62, Math.min(1, cargo / (float) GiantMath.capacity(stage)), 0xFFC08A4E);
            g.drawString(font, Component.translatable("gui.waldriese.basket", number(cargo)), INFO_X, 69, SOFT, false);
        } else {
            int y = 24;
            for (var line : font.split(Component.translatable("gui.waldriese.nobody"), BAR_WIDTH)) {
                g.drawString(font, line, INFO_X, y, SOFT, false);
                y += 10;
            }
        }
        int soil = state.getInt("Soil");
        g.drawString(font, Component.translatable("gui.waldriese.soil", soil, state.getInt("SoilMax")), INFO_X, 83, soil == 0 ? WARN : LIGHT, false);
        g.drawString(font, Component.translatable("gui.waldriese.rate", shortNumber(state.getInt("Rate"))), INFO_X, 93, LIGHT, false);
        Status status = Status.values()[state.getInt("Status")];
        g.drawString(font, Component.translatable("status.waldriese." + status.name().toLowerCase(Locale.ROOT)), 13, 130, status == Status.FINE ? GOOD : WARN, false);
    }

    private void bar(GuiGraphics g, int y, float part, int color) {
        g.fill(INFO_X, y, INFO_X + BAR_WIDTH, y + 5, 0xFF14100A);
        g.fill(INFO_X + 1, y + 1, INFO_X + 1 + Math.round((BAR_WIDTH - 2) * part), y + 4, color);
    }

    // ---------------------------------------------------------------- Erklärungen und Klicks

    private static boolean inside(double x, double y, int left, int top, int width, int height) {
        return x >= left && y >= top && x < left + width && y < top + height;
    }

    private List<Component> tip(int x, int y) {
        List<Component> lines = new ArrayList<>();
        for (int i = 0; i < SWITCHES.length; i++) {
            if (inside(x, y, SWITCH_X, SWITCH_Y + i * (SWITCH_HEIGHT + 1), SWITCH_WIDTH, SWITCH_HEIGHT)) {
                lines.add(Component.translatable("gui.waldriese.switch." + SWITCHES[i].name().toLowerCase(Locale.ROOT) + ".tip"));
            }
        }
        for (int i = 0; i < GiantMath.HERD; i++) {
            if (inside(x, y, PORTRAIT_X + i * TAB_STEP, TAB_Y, TAB_WIDTH, TAB_HEIGHT)) {
                if (i < herd().size()) {
                    CompoundTag giant = herd().getCompound(i);
                    lines.add(Component.literal(giant.getString("Name")));
                    lines.add(stage(GiantMath.stage(giant.getInt("Growth"))).copy().withStyle(ChatFormatting.GREEN));
                } else if (i < GiantMath.herdRoom(eldest())) {
                    lines.add(Component.translatable("gui.waldriese.room"));
                } else {
                    lines.add(Component.translatable("gui.waldriese.locked", stage(GiantMath.stageForRoom(i))));
                }
            }
        }
        if (hoveredSlot != null && !hoveredSlot.hasItem() && menu.getCarried().isEmpty()) {
            int slot = menu.slots.indexOf(hoveredSlot);
            if (slot < SeedHandler.SLOTS) {
                ItemStack known = menu.remembered(slot);
                if (known.isEmpty()) {
                    lines.add(Component.translatable("gui.waldriese.seed.tip"));
                } else {
                    lines.add(known.getHoverName());
                    lines.add(Component.translatable("gui.waldriese.seed.forget").withStyle(ChatFormatting.GRAY));
                }
            } else if (slot < SeedHandler.SLOTS + Upgrade.values().length) {
                ItemStack upgrade = WaldContent.UPGRADES.get(Upgrade.values()[slot - SeedHandler.SLOTS]).toStack();
                lines.add(upgrade.getHoverName());
                lines.add(Component.translatable(upgrade.getDescriptionId() + ".hint").withStyle(ChatFormatting.GRAY));
            } else if (inside(x, y, NestMenu.OUTPUT_X, NestMenu.INVENTORY_Y, 72, 72)) {
                lines.add(Component.translatable("gui.waldriese.output.tip"));
            }
        }
        if (inside(x, y, INFO_X, 82, BAR_WIDTH, 10)) {
            lines.add(Component.translatable("gui.waldriese.soil.tip"));
            if (menu.state().getBoolean("More")) {
                lines.add(Component.translatable("gui.waldriese.soil.more").withStyle(ChatFormatting.GOLD));
            }
        }
        if (giant() != null && inside(x, y, INFO_X, 42, BAR_WIDTH, 16)) {
            lines.add(Component.translatable("gui.waldriese.growth.tip"));
        }
        return lines;
    }

    private void send(Op op, int value) {
        PacketDistributor.sendToServer(new NestAction(menu.containerId, op, value));
        if (minecraft != null) {
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        double x = mouseX - leftPos;
        double y = mouseY - topPos;
        for (int i = 0; i < SWITCHES.length; i++) {
            if (inside(x, y, SWITCH_X, SWITCH_Y + i * (SWITCH_HEIGHT + 1), SWITCH_WIDTH, SWITCH_HEIGHT)) {
                send(SWITCHES[i], 0);
                return true;
            }
        }
        for (int i = 0; i < herd().size(); i++) {
            if (inside(x, y, PORTRAIT_X + i * TAB_STEP, TAB_Y, TAB_WIDTH, TAB_HEIGHT)) {
                selected = i;
                return true;
            }
        }
        if (hoveredSlot != null && !hoveredSlot.hasItem() && menu.getCarried().isEmpty()) {
            int slot = menu.slots.indexOf(hoveredSlot);
            if (slot < SeedHandler.SLOTS && !menu.remembered(slot).isEmpty()) {
                send(Op.FORGET, slot);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}
