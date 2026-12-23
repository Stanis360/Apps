package io.github.stanis360.inselfang.island;

import net.minecraft.util.RandomSource;

/** Ein Fundort. Große brauchen mehr Platz und stehen erst auf größeren Inseln. */
public record Landmark(String id, boolean big, Builder builder) {
    /** Baut um x, z. {@code y} ist der oberste Bodenblock. Vorne ist Norden. */
    public interface Builder {
        void build(Canvas c, int x, int y, int z, RandomSource random);
    }

    static Landmark small(String id, Builder builder) {
        return new Landmark(id, false, builder);
    }

    static Landmark big(String id, Builder builder) {
        return new Landmark(id, true, builder);
    }
}
