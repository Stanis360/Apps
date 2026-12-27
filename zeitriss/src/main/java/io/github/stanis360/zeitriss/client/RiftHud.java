package io.github.stanis360.zeitriss.client;

import io.github.stanis360.zeitriss.RiftConfig;
import io.github.stanis360.zeitriss.block.AnchorBlockEntity;
import io.github.stanis360.zeitriss.logic.RiftMath;
import java.lang.ref.WeakReference;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

/** Kleine Anzeige oben, solange du vor einem offenen Riss stehst. */
final class RiftHud {
    private static final double RANGE = 26;
    private static final int WIDTH = 168;
    private static WeakReference<AnchorBlockEntity> nearest = new WeakReference<>(null);

    private RiftHud() {}

    /** Jeder Anker meldet sich, der nächste offene gewinnt. */
    static void offer(AnchorBlockEntity anchor) {
        Player player = Minecraft.getInstance().player;
        AnchorBlockEntity current = nearest.get();
        if (player == null || anchor == current) {
            return;
        }
        if (!usable(current, player) || distance(anchor, player) < distance(current, player)) {
            nearest = new WeakReference<>(anchor);
        }
    }

    private static double distance(AnchorBlockEntity anchor, Player player) {
        return anchor.getBlockPos().getCenter().distanceToSqr(player.position());
    }

    private static boolean usable(AnchorBlockEntity anchor, Player player) {
        return anchor != null && !anchor.isRemoved() && anchor.getLevel() == player.level() && anchor.isOpen() && distance(anchor, player) < RANGE * RANGE;
    }

    static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        AnchorBlockEntity anchor = nearest.get();
        if (mc.player == null || mc.options.hideGui || mc.screen != null || !RiftConfig.SHOW_HUD.get() || !usable(anchor, mc.player)) {
            return;
        }
        float partial = delta.getGameTimeDeltaPartialTick(true);
        float depth = anchor.view.depth(partial);
        float unrest = anchor.view.instability(partial);
        Font font = mc.font;
        int x = (g.guiWidth() - WIDTH) / 2;
        int y = 8;
        int tint = 0xFF000000 | anchor.epochColor();
        boolean alarm = unrest > 85 && mc.player.tickCount % 10 < 5;
        g.fill(x, y, x + WIDTH, y + 46, 0xC8100C18);
        g.renderOutline(x, y, WIDTH, 46, alarm ? 0xFFFF4A2A : tint);
        g.drawString(font, Component.translatable(anchor.epochId().toLanguageKey("epoch")), x + 6, y + 5, tint, true);
        Component haul = Component.translatable("gui.zeitriss.hud.haul", AnchorScreen.number(anchor.haulTotal()));
        g.drawString(font, haul, x + WIDTH - 6 - font.width(haul), y + 5, 0xFFFFD66B, true);
        gauge(g, font, x + 6, y + 16, Component.translatable("gui.zeitriss.hud.depth", (int) depth), depth / RiftMath.RELIC_DEPTH, depth >= RiftMath.RELIC_DEPTH ? 0xFFFFD66B : tint);
        gauge(g, font, x + 6, y + 25, Component.translatable("gui.zeitriss.hud.instability", (int) unrest), unrest / 100, danger(unrest));
        Component hint = Component.translatable(anchor.automatic() && !anchor.armed() ? "gui.zeitriss.hud.auto" : anchor.armed() ? "gui.zeitriss.hud.armed" : "gui.zeitriss.hud.hint",
                anchor.threshold());
        g.pose().pushPose();
        g.pose().translate(x + WIDTH / 2f, y + 36.5f, 0);
        g.pose().scale(0.75f, 0.75f, 1);
        g.drawCenteredString(font, hint, 0, 0, 0xFFD8D2E6);
        g.pose().popPose();
    }

    private static void gauge(GuiGraphics g, Font font, int x, int y, Component label, double fraction, int color) {
        int text = 74;
        int width = WIDTH - 12 - text;
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(0.85f, 0.85f, 1);
        g.drawString(font, label, 0, 0, 0xFFFFFFFF, true);
        g.pose().popPose();
        g.fill(x + text, y + 1, x + text + width, y + 6, 0xFF2B2436);
        g.fill(x + text, y + 1, x + text + (int) (width * Mth.clamp(fraction, 0, 1)), y + 6, color);
    }

    static int danger(double instability) {
        return instability < 50 ? 0xFF6BE08A : instability < 75 ? 0xFFFFC53D : instability < 88 ? 0xFFFF8A3A : 0xFFFF4A2A;
    }
}
