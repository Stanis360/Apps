package io.github.stanis360.sturmzucht.client;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.stanis360.sturmzucht.Sturmzucht;
import io.github.stanis360.sturmzucht.block.KettleBlockEntity;
import io.github.stanis360.sturmzucht.logic.StormMath;
import io.github.stanis360.sturmzucht.menu.KettleMenu;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Set;
import java.util.function.IntUnaryOperator;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.phys.Vec3;

/** Das Menü ist komplett gezeichnet statt aus einer Textur, darum lässt es sich leicht umbauen. */
public final class KettleScreen extends AbstractContainerScreen<KettleMenu> {
    private static final int OUTLINE = 0xFF10131C;
    private static final int COPPER_LIGHT = 0xFFE89A66;
    private static final int COPPER = 0xFFCF7549;
    private static final int COPPER_DARK = 0xFF7A3A33;
    private static final int BACKGROUND_TOP = 0xFF22304A;
    private static final int BACKGROUND_BOTTOM = 0xFF141C2C;
    private static final int PANEL = 0xFF0E1523;
    private static final int EDGE_DARK = 0xFF090D16;
    private static final int EDGE_LIGHT = 0xFF41516E;
    private static final int TEXT = 0xFFE9EFF7;
    private static final int MUTED = 0xFFA3B4C9;
    private static final int YELLOW = 0xFFFFD65C;
    private static final int GOOD = 0xFF8CD9FF;
    private static final int WARN = 0xFFFFB45C;
    private static final int PICTURE_X = 9;
    private static final int PICTURE_Y = 20;
    private static final int PICTURE_SIZE = 60;
    private static final int BAR_X = 78;
    private static final int BAR_WIDTH = 125;
    private static final int PANEL_Y = 105;
    /** Blasse Bilder in leeren Plätzen, in der Reihenfolge der Plätze. */
    private static final ResourceLocation[] GHOSTS = {vanilla("water_bucket"), vanilla("coal"), vanilla("redstone"), own("heart_tier_2"),
            own("power_upgrade"), own("speed_upgrade"), own("saving_upgrade"), own("heating_coil")};
    /** Pixel pro Block und Höhe der Wolke im kleinen Bild, je Sturmstufe. */
    private static final float[] SCENE_SCALE = {3.6f, 3.6f, 2.8f, 2.05f, 1.5f, 1.3f};
    private static final float[] SCENE_HEIGHT = {8, 8, 9, 14, 17, 14};
    private static final String[] SLOT_HINTS = {"water", "fuel", "dust", "heart", "power", "speed", "saving", "coil"};
    private static final Set<KettleBlockEntity.Status> FINE = EnumSet.of(KettleBlockEntity.Status.GROWING,
            KettleBlockEntity.Status.STABLE, KettleBlockEntity.Status.FULL);

    private final KettleBlockEntity kettle;

    public KettleScreen(KettleMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        kettle = menu.kettle;
        imageWidth = KettleMenu.WIDTH;
        imageHeight = KettleMenu.HEIGHT;
    }

    private static ResourceLocation vanilla(String item) {
        return ResourceLocation.withDefaultNamespace("textures/item/" + item + ".png");
    }

    private static ResourceLocation own(String item) {
        return Sturmzucht.id("textures/item/" + item + ".png");
    }

    @Override
    protected void init() {
        super.init();
        addRenderableWidget(new SettingSlider(leftPos + 9, topPos + 85, "water", 0xFF6DB4F5, 0xFF2F66B8, kettle.waterSetting(), KettleMenu::waterButton));
        addRenderableWidget(new SettingSlider(leftPos + 108, topPos + 85, "heat", 0xFFFFA45C, 0xFFC2452A, kettle.heatSetting(), KettleMenu::heatButton));
    }

    private final class SettingSlider extends AbstractSliderButton {
        private final String key;
        private final int light;
        private final int dark;
        private final IntUnaryOperator button;
        private int sent;

        SettingSlider(int x, int y, String key, int light, int dark, int start, IntUnaryOperator button) {
            super(x, y, 95, 16, Component.empty(), start / (double) StormMath.MAX_SETTING);
            this.key = key;
            this.light = light;
            this.dark = dark;
            this.button = button;
            this.sent = start;
            setTooltip(Tooltip.create(Component.translatable("gui.sturmzucht." + key + ".hint")));
            updateMessage();
        }

        @Override
        public void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            int x = getX();
            int y = getY();
            inset(g, x, y, width, height, PANEL);
            int handle = x + 1 + (int) (value * (width - 8));
            g.fillGradient(x + 1, y + 1, handle, y + height - 1, light, dark);
            g.fill(x + 1, y + 1, handle, y + 2, 0x50FFFFFF);
            g.fill(handle, y, handle + 6, y + height, OUTLINE);
            boolean active = isHoveredOrFocused();
            g.fillGradient(handle + 1, y + 1, handle + 5, y + height - 1, active ? 0xFFFFE0C0 : COPPER_LIGHT, active ? COPPER_LIGHT : COPPER_DARK);
            g.fill(handle + 2, y + 5, handle + 4, y + height - 5, OUTLINE);
            g.drawCenteredString(font, getMessage(), x + width / 2, y + 4, TEXT);
        }

        private int setting() {
            return (int) Math.round(value * StormMath.MAX_SETTING);
        }

        @Override
        protected void updateMessage() {
            setMessage(Component.translatable("gui.sturmzucht." + key, setting()));
        }

        @Override
        protected void applyValue() {
            if (setting() != sent && minecraft != null && minecraft.gameMode != null) {
                sent = setting();
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, button.applyAsInt(sent));
            }
        }
    }

    /** Der Container verschluckt sonst das Ziehen, bevor es beim Regler ankommt. */
    @Override
    public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        if (getFocused() instanceof SettingSlider slider && isDragging() && button == 0) {
            return slider.mouseDragged(x, y, button, dx, dy);
        }
        return super.mouseDragged(x, y, button, dx, dy);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        frame(g, leftPos, topPos, imageWidth, imageHeight);
        for (Slot slot : menu.slots) {
            int x = leftPos + slot.x;
            int y = topPos + slot.y;
            inset(g, x - 1, y - 1, 18, 18, PANEL);
            if (slot.index < GHOSTS.length) {
                g.fill(x - 1, y + 17, x + 17, y + 18, slot.index < KettleBlockEntity.FIRST_UPGRADE_SLOT ? COPPER : GOOD);
                if (!slot.hasItem()) {
                    RenderSystem.enableBlend();
                    g.setColor(1, 1, 1, 0.22f);
                    g.blit(GHOSTS[slot.index], x, y, 0, 0, 16, 16, 16, 16);
                    g.setColor(1, 1, 1, 1);
                }
            }
        }
        renderStorm(g, leftPos + PICTURE_X, topPos + PICTURE_Y, partialTick);
        bar(g, 20, Component.translatable("gui.sturmzucht.tank", number(kettle.water()), number(kettle.waterCapacity())),
                kettle.water() / (double) kettle.waterCapacity(), 0xFF7CC0FF, 0xFF2F66B8);
        bar(g, 38, Component.translatable("gui.sturmzucht.warmth", number(kettle.warmth()), number(kettle.warmthCapacity())),
                kettle.warmth() / (double) kettle.warmthCapacity(), 0xFFFFB46A, 0xFFC2452A);
        bar(g, 56, Component.translatable("gui.sturmzucht.energy", number(kettle.energy()), number(kettle.energyCapacity())),
                kettle.energy() / (double) kettle.energyCapacity(), 0xFFFFF0A8, 0xFFD6942A);
        g.drawString(font, Component.translatable("gui.sturmzucht.status." + kettle.status().name().toLowerCase(Locale.ROOT)),
                leftPos + BAR_X, topPos + 74, FINE.contains(kettle.status()) ? GOOD : WARN, false);

        int x = leftPos + 9;
        int y = topPos + PANEL_Y;
        inset(g, x, y, 194, 26, PANEL);
        g.drawString(font, Component.translatable("gui.sturmzucht.output", number(kettle.output())), x + 5, y + 4, YELLOW, false);
        g.drawString(font, Component.translatable("gui.sturmzucht.dust." + kettle.dust()), x + 5, y + 15, MUTED, false);
        right(g, Component.translatable("gui.sturmzucht.caught", kettle.caughtPercent()), x + 189, y + 4,
                kettle.caughtPercent() < 95 ? WARN : TEXT);
        right(g, Component.translatable("gui.sturmzucht.masts", kettle.mastCount()), x + 189, y + 15, kettle.mastCount() == 0 ? WARN : MUTED);
    }

    private void right(GuiGraphics g, Component text, int x, int y, int color) {
        g.drawString(font, text, x - font.width(text), y, color, false);
    }

    /** Kupferrahmen mit Fase und Nieten in den Ecken. */
    private static void frame(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + h, OUTLINE);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, COPPER_DARK);
        g.fill(x + 1, y + 1, x + w - 2, y + h - 2, COPPER_LIGHT);
        g.fill(x + 2, y + 2, x + w - 2, y + h - 2, COPPER);
        g.fill(x + 3, y + 3, x + w - 3, y + h - 3, OUTLINE);
        g.fillGradient(x + 4, y + 4, x + w - 4, y + h - 4, BACKGROUND_TOP, BACKGROUND_BOTTOM);
        for (int i = 0; i < 4; i++) {
            int cx = i % 2 == 0 ? x : x + w - 5;
            int cy = i < 2 ? y : y + h - 5;
            g.fill(cx, cy, cx + 5, cy + 5, OUTLINE);
            g.fill(cx + 1, cy + 1, cx + 4, cy + 4, COPPER);
            g.fill(cx + 1, cy + 1, cx + 3, cy + 3, COPPER_LIGHT);
        }
    }

    private static void inset(GuiGraphics g, int x, int y, int w, int h, int fill) {
        g.fill(x, y, x + w, y + h, EDGE_LIGHT);
        g.fill(x, y, x + w - 1, y + h - 1, EDGE_DARK);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, fill);
    }

    private void bar(GuiGraphics g, int y, Component label, double fraction, int light, int dark) {
        int x = leftPos + BAR_X;
        g.drawString(font, label, x, topPos + y, TEXT, false);
        int top = topPos + y + 9;
        inset(g, x, top, BAR_WIDTH, 7, PANEL);
        int filled = (int) ((BAR_WIDTH - 2) * Mth.clamp(fraction, 0, 1));
        g.fillGradient(x + 1, top + 1, x + 1 + filled, top + 6, light, dark);
        g.fill(x + 1, top + 1, x + 1 + filled, top + 2, 0x60FFFFFF);
        for (int i = 1; i < 4; i++) {
            g.fill(x + BAR_WIDTH * i / 4, top + 1, x + BAR_WIDTH * i / 4 + 1, top + 6, 0x50000000);
        }
    }

    /** Der echte Sturm im Kleinen, er wächst und dreht sich wie der am Himmel. */
    private void renderStorm(GuiGraphics g, int x, int y, float partialTick) {
        int end = PICTURE_SIZE;
        inset(g, x - 1, y - 1, end + 2, end + 2, PANEL);
        g.fillGradient(x, y, x + end, y + 38, 0xFF1A2448, 0xFF6B5A8C);
        g.fillGradient(x, y + 38, x + end, y + end, 0xFF6B5A8C, 0xFFF0A070);
        for (int i = 0; i < 9; i++) {
            g.fill(x + i * 23 % 57 + 1, y + i * 11 % 26 + 2, x + i * 23 % 57 + 2, y + i * 11 % 26 + 3, i % 3 == 0 ? 0xFFFFFFFF : 0x90C8D4FF);
        }
        int stage = kettle.stage();
        float time = (kettle.getLevel() == null ? 0 : kettle.getLevel().getGameTime() % 24000) + partialTick;
        double inStage = Math.max(0, kettle.size() / StormMath.SIZE_PER_STAGE - (stage - 1));
        float scale = (float) (stage <= 1 ? 0.35 + 0.65 * inStage : 0.75 + 0.25 * inStage);
        PoseStack pose = g.pose();
        g.enableScissor(x, y, x + end, y + end);
        pose.pushPose();
        pose.translate(x + end / 2f, y + end - 11, 150);
        pose.scale(SCENE_SCALE[stage], -SCENE_SCALE[stage], SCENE_SCALE[stage]);
        Lighting.setupForEntityInInventory();
        MultiBufferSource.BufferSource buffers = g.bufferSource();
        pose.pushPose();
        pose.mulPose(Axis.XP.rotationDegrees(14));
        pose.mulPose(Axis.YP.rotationDegrees(20));
        StormMesh.ISLAND.draw(pose.last(), buffers, LightTexture.FULL_BRIGHT);
        if (stage > 0) {
            // Die Insel sieht man leicht von oben, den Sturm leicht von unten, so wie man vor ihm steht.
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(-20));
            pose.mulPose(Axis.XP.rotationDegrees(-26));
            pose.translate(-0.5, 0, -0.5);
            StormRenderer.storm(pose, buffers, stage, scale, SCENE_HEIGHT[stage], time, LightTexture.FULL_BRIGHT);
            pose.popPose();
            float age = time % 22;
            if (age < 6 && kettle.size() >= StormMath.MIN_STRIKE_SIZE && kettle.mastCount() > 0) {
                long strike = (long) (time / 22);
                int[] mast = StormMesh.MENU_MASTS[(int) (strike % StormMesh.MENU_MASTS.length)];
                StormRenderer.menuBolt(pose, buffers, new Vec3(mast[0] * 0.4, SCENE_HEIGHT[stage], mast[1] * 0.4),
                        new Vec3(mast[0], 2.5, mast[1]), strike, 1 - age / 6);
            }
        }
        pose.popPose();
        g.flush();
        pose.popPose();
        Lighting.setupFor3DItems();
        g.disableScissor();
    }

    private static String number(int value) {
        if (value >= 1_000_000_000) {
            return String.format(Locale.GERMANY, "%.1f G", value / 1e9);
        }
        if (value >= 1_000_000) {
            return String.format(Locale.GERMANY, "%.1f M", value / 1e6);
        }
        return value >= 10_000 ? value / 1000 + " k" : Integer.toString(value);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(font, title, 9, 7, 0xFFFFC998, true);
        Component stage = Component.translatable("gui.sturmzucht.stage." + kettle.stage(), (int) kettle.size());
        g.drawString(font, stage, imageWidth - 9 - font.width(stage), 7, MUTED, false);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        renderTooltip(g, mouseX, mouseY);
        if (hoveredSlot != null && !hoveredSlot.hasItem() && hoveredSlot.index < SLOT_HINTS.length && menu.getCarried().isEmpty()) {
            g.renderTooltip(font, font.split(Component.translatable("gui.sturmzucht.slot." + SLOT_HINTS[hoveredSlot.index]), 170), mouseX, mouseY);
        }
    }
}
