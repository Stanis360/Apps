package io.github.stanis360.weltenbaum.client;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** Weiche helle und dunkle Flecken über mehrere Blöcke. Ohne sie sieht man in großen Kronen die Kachel der Textur. */
final class TreeTint {
    private TreeTint() {}

    static int leaves(BlockState state, @Nullable BlockAndTintGetter level, @Nullable BlockPos pos, int index) {
        if (pos == null) {
            return -1;
        }
        float broad = noise(pos, 5.5f, 1);
        float fine = noise(pos, 2.1f, 2);
        float light = 0.8f + 0.2f * Mth.clamp(broad * 0.7f + fine * 0.45f, 0, 1);
        // Schattige Stellen kippen leicht ins Kühle, helle ins Warme.
        return color(light * 1.0f, light, light + (1 - light) * 0.35f);
    }

    static int bark(BlockState state, @Nullable BlockAndTintGetter level, @Nullable BlockPos pos, int index) {
        if (pos == null) {
            return -1;
        }
        float light = 0.78f + 0.22f * Mth.clamp(noise(pos, 4.2f, 3) * 0.8f + noise(pos, 1.7f, 4) * 0.3f, 0, 1);
        return color(light, light, light);
    }

    private static int color(float r, float g, float b) {
        return 0xFF000000 | channel(r) << 16 | channel(g) << 8 | channel(b);
    }

    private static int channel(float v) {
        return Mth.clamp((int) (v * 255), 0, 255);
    }

    /** Weiches Rauschen zwischen 0 und 1. */
    private static float noise(BlockPos pos, float scale, int salt) {
        float x = pos.getX() / scale;
        float y = pos.getY() / scale;
        float z = pos.getZ() / scale;
        int x0 = Mth.floor(x);
        int y0 = Mth.floor(y);
        int z0 = Mth.floor(z);
        float fx = smooth(x - x0);
        float fy = smooth(y - y0);
        float fz = smooth(z - z0);
        float sum = 0;
        for (int i = 0; i < 8; i++) {
            int dx = i & 1;
            int dy = i >> 1 & 1;
            int dz = i >> 2;
            float weight = (dx == 0 ? 1 - fx : fx) * (dy == 0 ? 1 - fy : fy) * (dz == 0 ? 1 - fz : fz);
            sum += weight * ((Mth.getSeed(x0 + dx + salt * 131, y0 + dy, z0 + dz) >>> 16 & 255) / 255f);
        }
        return sum;
    }

    private static float smooth(float t) {
        return t * t * (3 - 2 * t);
    }
}
