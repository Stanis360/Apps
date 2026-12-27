package io.github.stanis360.inselfang.island;

import io.github.stanis360.inselfang.logic.FangMath;
import io.github.stanis360.inselfang.logic.Rarity;
import net.minecraft.nbt.CompoundTag;

/** Alles, woraus sich eine Insel überall gleich nachbauen lässt. */
public record Island(IslandKind kind, int size, Rarity rarity, long seed) {
    public int radius() {
        return FangMath.radius(size);
    }

    public long mass() {
        return FangMath.mass(size);
    }

    /** In welchem Fundort das Herz liegt. */
    public int heartSlot() {
        return (int) Math.floorMod(seed ^ seed >>> 29, (long) IslandTemplate.slots(size));
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("kind", kind.ordinal());
        tag.putInt("size", size);
        tag.putInt("rarity", rarity.ordinal());
        tag.putLong("seed", seed);
        return tag;
    }

    public static Island load(CompoundTag tag) {
        return new Island(IslandKind.byId(tag.getInt("kind")), Math.clamp(tag.getInt("size"), 1, FangMath.MAX_SIZE),
                Rarity.byId(tag.getInt("rarity")), tag.getLong("seed"));
    }
}
