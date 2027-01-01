package io.github.stanis360.himmelsfluegel.client;

import com.mojang.math.Axis;
import io.github.stanis360.himmelsfluegel.logic.Mode;
import io.github.stanis360.himmelsfluegel.logic.Trick;
import io.github.stanis360.himmelsfluegel.logic.WingMath;
import io.github.stanis360.himmelsfluegel.wings.Flight;
import io.github.stanis360.himmelsfluegel.wings.Wings;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/** Der Windbogen neben dem Fadenkreuz, die Dashes darunter, Tempostreifen am Rand und der Ring für den Heimflug. */
final class Hud {
    private static final int DOTS = 24;
    private static float shown;
    private static float dashShown;

    private Hud() {}

    static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.options.hideGui || player.isSpectator()) {
            return;
        }
        Wings wings = Wings.of(player);
        if (!wings.worn()) {
            return;
        }
        Flight flight = Flight.of(player);
        float partial = delta.getGameTimeDeltaPartialTick(false);
        float cx = g.guiWidth() / 2f;
        float cy = g.guiHeight() / 2f;
        boolean busy = flight.mode.usesWind() || flight.mode == Mode.HOVER || flight.wind < 0.999f && wings.knows(Trick.BOOST);
        shown = Mth.clamp(shown + (busy ? 0.12f : -0.04f) * delta.getRealtimeDeltaTicks(), 0, 1);
        float kick = Mth.lerp(partial, Pilot.kickBefore, Pilot.kick);
        streaks(g, Math.max(kick * 0.7f, flight.mode.usesWind() ? (float) Mth.clamp((Mth.lerp(partial, Pilot.speedBefore, Pilot.speed) - 25) / 45, 0, 1) : 0));
        dashes(g, cx, cy, wings, flight, delta.getRealtimeDeltaTicks());
        if (shown > 0.05f) {
            int color = flight.spent ? 0xE0603C : 0x7FD4F2;
            arc(g, cx, cy, -48, 44, DOTS, flight.wind, color, shown);
            if (flight.mode == Mode.HOVER) {
                g.drawString(minecraft.font, Component.translatable("gui.himmelsfluegel.trick.hover"), (int) cx + 33, (int) cy - 4, Math.max(5, (int) (255 * shown)) << 24 | 0xBFEAFF, true);
            } else if (flight.mode.usesWind()) {
                int alpha = Math.max(5, (int) (255 * shown)) << 24;
                g.drawString(minecraft.font, Component.translatable("gui.himmelsfluegel.wind"), (int) cx + 33, (int) cy - 9, alpha | 0xBFEAFF, true);
                g.drawString(minecraft.font, Component.translatable("gui.himmelsfluegel.speed", Math.round(Mth.lerp(partial, Pilot.speedBefore, Pilot.speed))), (int) cx + 33, (int) cy + 2, alpha | 0xFFFFFF, true);
            }
        }
        if (Pilot.homeHeld > 2) {
            float part = (Pilot.homeHeld + partial) / WingMath.HOME_HOLD_TICKS;
            arc(g, cx, cy, 132, 228, DOTS, part, 0xFFC95A, 1);
            Component text = Component.translatable("gui.himmelsfluegel.homeward");
            g.drawString(minecraft.font, text, (int) cx - 33 - minecraft.font.width(text), (int) cy - 4, 0xFFFFD98A, true);
        }
    }

    /** Unter dem Fadenkreuz je Ladung ein kurzer Bogen. Sind alle voll, verschwinden sie nach und nach. */
    private static void dashes(GuiGraphics g, float cx, float cy, Wings wings, Flight flight, float ticks) {
        int max = WingMath.dashCharges(wings.stage());
        boolean loading = wings.uses(Trick.DASH) && flight.dashes < max;
        dashShown = Mth.clamp(dashShown + (loading ? 0.25f : -0.05f) * ticks, 0, 1);
        if (dashShown <= 0.05f || max == 0) {
            return;
        }
        for (int i = 0; i < max; i++) {
            float middle = 90 + ((max - 1) / 2f - i) * 26;
            float part = Mth.clamp(flight.dashes - i, 0, 1);
            arc(g, cx, cy, middle - 7, middle + 7, 5, part, part >= 1 ? 0x3FE0FF : 0x9FB4C2, dashShown);
        }
    }

    private static void arc(GuiGraphics g, float cx, float cy, float from, float to, int dots, float part, int color, float alpha) {
        for (int i = 0; i < dots; i++) {
            // Der Bogen füllt sich von unten nach oben.
            float t = i / (dots - 1f);
            float angle = Mth.lerp(t, from, to) * Mth.DEG_TO_RAD;
            boolean full = 1 - t < part || part >= 0.999f;
            g.pose().pushPose();
            g.pose().translate(cx + 0.5f + Mth.cos(angle) * 26, cy + 0.5f + Mth.sin(angle) * 26, 0);
            g.pose().scale(0.5f, 0.5f, 1);
            g.fill(-3, -3, 3, 3, (int) (150 * alpha) << 24 | 0x0C0D0F);
            g.fill(-2, -2, 2, 2, (int) (255 * alpha) << 24 | (full ? color : 0x3A4650));
            g.pose().popPose();
        }
    }

    private static void streaks(GuiGraphics g, float strength) {
        if (strength <= 0.02f) {
            return;
        }
        float cx = g.guiWidth() / 2f;
        float cy = g.guiHeight() / 2f;
        float reach = Mth.sqrt(cx * cx + cy * cy);
        RandomSource random = RandomSource.create(Pilot.ticks / 2);
        int count = (int) (26 * strength);
        for (int i = 0; i < count; i++) {
            float angle = random.nextFloat() * 360;
            float from = reach * (0.55f + 0.3f * random.nextFloat());
            float length = reach * (0.12f + 0.25f * random.nextFloat());
            g.pose().pushPose();
            g.pose().translate(cx, cy, 0);
            g.pose().mulPose(Axis.ZP.rotationDegrees(angle));
            g.pose().scale(1, 0.5f, 1);
            g.fill((int) from, 0, (int) (from + length), 1, (int) (110 * strength) << 24 | 0xFFFFFF);
            g.pose().popPose();
        }
    }
}
