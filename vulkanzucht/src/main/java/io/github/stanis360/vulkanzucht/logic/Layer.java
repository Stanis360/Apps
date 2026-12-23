package io.github.stanis360.vulkanzucht.logic;

import java.util.Locale;
import org.jetbrains.annotations.Nullable;

/**
 * Woraus eine Schicht des Vulkans besteht und was sie dauerhaft bringt, in Prozent.
 * Die Reihenfolge geht nach Wert: Beim Umschichten weicht die Schicht, die am weitesten vorn steht.
 */
public enum Layer {
    SLAG(4, 0, 0, 0, 0x6B5F5C),
    BASALT(10, 0, 0, 0, 0x5A5D6B),
    COPPER(2, 10, 0, 0, 0xD9784E),
    IRON(2, 0, 10, 0, 0xD8C7B8),
    REDSTONE(0, 20, 0, 0, 0xE0301E),
    QUARTZ(0, 0, 20, 0, 0xF2E9E0),
    GOLD(8, 0, 0, 3, 0xF7CF45),
    OBSIDIAN(18, 0, 0, 0, 0x4B3A73),
    DIAMOND(30, 0, 0, 0, 0x5FE3DC),
    STAR(30, 12, 12, 0, 0xFFF3C4);

    public final int heat;
    public final int steam;
    public final int force;
    public final int saving;
    /** Farbe im Menü. */
    public final int color;

    Layer(int heat, int steam, int force, int saving, int color) {
        this.heat = heat;
        this.steam = steam;
        this.force = force;
        this.saving = saving;
        this.color = color;
    }

    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }

    @Nullable
    public static Layer byKey(String key) {
        for (Layer layer : values()) {
            if (layer.key().equals(key)) {
                return layer;
            }
        }
        return null;
    }
}
