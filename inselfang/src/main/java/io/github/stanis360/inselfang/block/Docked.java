package io.github.stanis360.inselfang.block;

import io.github.stanis360.inselfang.island.Island;
import io.github.stanis360.inselfang.island.IslandKind;
import io.github.stanis360.inselfang.island.IslandTemplate;
import io.github.stanis360.inselfang.logic.FangMath;
import io.github.stanis360.inselfang.logic.Rarity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;

/** Eine Insel, die fest an der Kette liegt. */
public final class Docked {
    public final IslandKind kind;
    public final long seed;
    public final int heartSlot;
    public final BlockPos center;
    /** Seite der Insel, die zur Winde zeigt. */
    public final Direction front;
    public Rarity rarity;
    public long mass;
    /** Größe, die wirklich in der Welt steht. 0, solange die Insel noch entsteht. */
    public int builtSize;
    public boolean claimed;

    Docked(IslandKind kind, long seed, int heartSlot, BlockPos center, Direction front, Rarity rarity, long mass) {
        this.kind = kind;
        this.seed = seed;
        this.heartSlot = heartSlot;
        this.center = center;
        this.front = front;
        this.rarity = rarity;
        this.mass = mass;
    }

    public int level() {
        return FangMath.level(mass);
    }

    public Island island(int size) {
        return new Island(kind, size, rarity, seed);
    }

    public IslandTemplate template(int size) {
        return IslandTemplate.of(new Island(kind, size, Rarity.COMMON, seed), heartSlot, front);
    }

    CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("kind", kind.ordinal());
        tag.putLong("seed", seed);
        tag.putInt("heart_slot", heartSlot);
        tag.put("center", NbtUtils.writeBlockPos(center));
        tag.putInt("front", front.get2DDataValue());
        tag.putInt("rarity", rarity.ordinal());
        tag.putLong("mass", mass);
        tag.putInt("built", builtSize);
        tag.putBoolean("claimed", claimed);
        return tag;
    }

    static Docked load(CompoundTag tag) {
        Docked docked = new Docked(IslandKind.byId(tag.getInt("kind")), tag.getLong("seed"), tag.getInt("heart_slot"),
                NbtUtils.readBlockPos(tag, "center").orElse(BlockPos.ZERO), Direction.from2DDataValue(tag.getInt("front")),
                Rarity.byId(tag.getInt("rarity")), Math.max(1, tag.getLong("mass")));
        docked.builtSize = Math.clamp(tag.getInt("built"), 0, FangMath.MAX_SIZE);
        docked.claimed = tag.getBoolean("claimed");
        return docked;
    }
}
