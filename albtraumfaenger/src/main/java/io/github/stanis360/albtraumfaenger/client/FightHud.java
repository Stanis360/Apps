package io.github.stanis360.albtraumfaenger.client;

import io.github.stanis360.albtraumfaenger.Albtraumfaenger;
import io.github.stanis360.albtraumfaenger.entity.NightmareEntity;
import io.github.stanis360.albtraumfaenger.entity.OmenEntity;
import io.github.stanis360.albtraumfaenger.logic.Fear;
import java.util.Locale;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

/** Oben der Albtraum mit seinen Rissen, in der Mitte die Warnung, unten der eigene Mut. */
final class FightHud {
    private static final ResourceLocation COURAGE = Albtraumfaenger.id("courage");
    private static final ResourceLocation COURAGE_EMPTY = Albtraumfaenger.id("courage_empty");
    private static final int ICON = 11;
    private static final int BAR_WIDTH = 182;
    private static final int TITLE_Y = 12;

    private FightHud() {}

    static void draw(GuiGraphics g, DeltaTracker delta) {
        NightmareEntity nightmare = DreamFight.nightmare();
        Minecraft minecraft = Minecraft.getInstance();
        float partialTick = delta.getGameTimeDeltaPartialTick(false);
        float scare = DreamFight.scare(partialTick);
        if (scare > 0) {
            frame(g, 0xB0123A, scare * 0.75f);
        }
        if (nightmare == null || minecraft.options.hideGui) {
            return;
        }
        Font font = minecraft.font;
        int middle = g.guiWidth() / 2;
        float time = nightmare.tickCount + partialTick;
        if (nightmare.state() == NightmareEntity.State.BEATEN) {
            plate(g, font, Component.translatable("hud.albtraumfaenger.beaten", nightmare.title()), middle, TITLE_Y, 0xFFE9A8);
            plate(g, font, Component.translatable("hud.albtraumfaenger.dissolve"), middle, TITLE_Y + 15, 0xFFFFFF);
            plate(g, font, Component.translatable("hud.albtraumfaenger.tame"), middle, TITLE_Y + 30, 0xFFB3D9);
            return;
        }
        frame(g, Pen.mix(nightmare.fears().getFirst().color, 0x120A24, 0.5f), 0.28f);
        health(g, font, nightmare, middle);
        courage(g, nightmare, middle, time, scare);
        warning(g, font, nightmare, middle, time);
    }

    /** Weicher farbiger Rand um das ganze Bild. */
    private static void frame(GuiGraphics g, int rgb, float alpha) {
        int width = g.guiWidth();
        int height = g.guiHeight();
        int solid = Pen.argb(alpha, rgb);
        int clear = rgb & 0xFFFFFF;
        int depth = height / 4;
        g.fillGradient(0, 0, width, depth, solid, clear);
        g.fillGradient(0, height - depth, width, height, clear, solid);
        // Verläufe gibt es nur senkrecht, die Seiten entstehen aus Streifen.
        int steps = 24;
        for (int i = 0; i < steps; i++) {
            float t = 1 - i / (float) steps;
            int color = Pen.argb(alpha * t * t, rgb);
            int step = Math.max(1, depth / steps);
            g.fill(i * step, 0, (i + 1) * step, height, color);
            g.fill(width - (i + 1) * step, 0, width - i * step, height, color);
        }
    }

    private static void health(GuiGraphics g, Font font, NightmareEntity nightmare, int middle) {
        Component title = Component.translatable("hud.albtraumfaenger.title", nightmare.title(), nightmare.depth());
        g.drawCenteredString(font, title, middle, TITLE_Y, 0xFFFFFFFF);
        int max = nightmare.maxHealth();
        int left = middle - BAR_WIDTH / 2;
        int top = TITLE_Y + 12;
        g.fill(left - 2, top - 2, left + BAR_WIDTH + 2, top + 8, 0xC0100820);
        for (int i = 0; i < max; i++) {
            int x0 = left + BAR_WIDTH * i / max;
            int x1 = left + BAR_WIDTH * (i + 1) / max - 1;
            boolean full = i < nightmare.health();
            Fear fear = nightmare.fears().get(i % nightmare.fears().size());
            g.fill(x0, top, x1, top + 6, full ? 0xFF000000 | fear.color : 0xFF241A3A);
            if (full) {
                g.fill(x0, top, x1, top + 2, 0xFF000000 | Pen.mix(fear.color, fear.glow, 0.6f));
            }
            if (i == nightmare.health() && nightmare.hitTime < 10) {
                g.fill(x0, top, x1, top + 6, Pen.argb(1 - nightmare.hitTime / 10f, 0xFFFFFF));
            }
        }
    }

    private static void courage(GuiGraphics g, NightmareEntity nightmare, int middle, float time, float scare) {
        int max = nightmare.maxCourage();
        int left = middle - max * (ICON + 1) / 2;
        int y = g.guiHeight() - 68;
        for (int i = 0; i < max; i++) {
            boolean full = i < nightmare.courage();
            boolean last = nightmare.courage() == 1 && full;
            int hop = scare > 0.3f ? (int) (Mth.sin(time * 2 + i * 2) * 2) : last ? (int) Math.round(Mth.sin(time * 0.5f)) : 0;
            g.blitSprite(full ? COURAGE : COURAGE_EMPTY, left + i * (ICON + 1), y + hop, ICON, ICON);
        }
    }

    private static void warning(GuiGraphics g, Font font, NightmareEntity nightmare, int middle, float time) {
        String key = warningKey(nightmare);
        if (key == null) {
            return;
        }
        boolean urgent = nightmare.cue() == NightmareEntity.Cue.LISTEN;
        Component text = Component.translatable("hud.albtraumfaenger." + key);
        float scale = urgent ? 2.2f + 0.08f * Mth.sin(time * 0.8f) : 1.6f;
        g.pose().pushPose();
        g.pose().translate(middle, g.guiHeight() * 0.28f, 0);
        g.pose().scale(scale, scale, 1);
        int width = font.width(text);
        g.fill(-width / 2 - 5, -4, width / 2 + 5, 12, 0xA0100820);
        g.fill(-width / 2 - 5, 11, width / 2 + 5, 12, urgent ? 0xFFFF5C5C : 0xFFB9A4FF);
        g.drawCenteredString(font, text, 0, 0, urgent ? 0xFFFFD0D0 : 0xFFFFFFFF);
        g.pose().popPose();
    }

    @Nullable
    private static String warningKey(NightmareEntity nightmare) {
        switch (nightmare.cue()) {
            case HUSH -> {
                return "hush";
            }
            case LISTEN -> {
                return "listen";
            }
            default -> { }
        }
        OmenEntity omen = DreamFight.omen();
        if (omen != null) {
            return omen.kind().name().toLowerCase(Locale.ROOT);
        }
        // Am Anfang einmal sagen, worum es überhaupt geht.
        return nightmare.health() == nightmare.maxHealth() ? "strike" : null;
    }

    private static void plate(GuiGraphics g, Font font, Component text, int middle, int y, int color) {
        int width = font.width(text);
        g.fill(middle - width / 2 - 5, y - 3, middle + width / 2 + 5, y + 11, 0xB0100820);
        g.drawCenteredString(font, text, middle, y, 0xFF000000 | color);
    }
}
