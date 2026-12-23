package io.github.stanis360.klangkraftwerk.client;

import io.github.stanis360.klangkraftwerk.logic.Harmony;
import net.minecraft.util.Mth;

/** Jeder der zwölf Töne hat im Menü und in der Welt dieselbe Farbe. */
final class ToneColors {
    private static final int[] COLORS = new int[Harmony.TONES];

    static {
        for (int tone = 0; tone < COLORS.length; tone++) {
            COLORS[tone] = Mth.hsvToRgb(tone / (float) COLORS.length, 0.62f, 1) & 0xFFFFFF;
        }
    }

    private ToneColors() {}

    static int of(int tone) {
        return COLORS[Math.floorMod(tone, COLORS.length)];
    }

    static int mix(int a, int b, float t) {
        int result = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            result |= (int) Mth.lerp(Mth.clamp(t, 0, 1), a >> shift & 255, b >> shift & 255) << shift;
        }
        return result;
    }

    static int argb(int rgb, float alpha) {
        return (int) (Mth.clamp(alpha, 0, 1) * 255) << 24 | rgb & 0xFFFFFF;
    }
}
