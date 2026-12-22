package io.github.stanis360.inselfang.logic;

public enum Rarity {
    COMMON(1, 0xE8EEF4), RARE(1.5, 0x5CC8FF), EPIC(2.5, 0xC88BFF), LEGENDARY(4, 0xFFC247);

    public final double yield;
    public final int color;

    Rarity(double yield, int color) {
        this.yield = yield;
        this.color = color;
    }

    public static Rarity byId(int id) {
        return values()[Math.clamp(id, 0, values().length - 1)];
    }
}
