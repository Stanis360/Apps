package io.github.stanis360.ameisenstaat.craft;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

/** Eine Arbeit, zu der ein ME-Netz das Material schon mitgebracht hat. Das Ergebnis geht dorthin zurück. */
public final class Job {
    public final List<ItemStack> outputs;
    public final boolean smelting;
    public final BlockPos from;
    public final Direction side;
    /** Offene Arbeit in Rezepten. */
    public double left;

    public Job(List<ItemStack> outputs, boolean smelting, double work, BlockPos from, Direction side) {
        this.outputs = new ArrayList<>(outputs);
        this.smelting = smelting;
        this.left = work;
        this.from = from.immutable();
        this.side = side;
    }

    public CompoundTag save(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        ListTag items = new ListTag();
        for (ItemStack stack : outputs) {
            // Mengen über 99 mag das normale Format nicht.
            CompoundTag entry = new CompoundTag();
            entry.put("item", stack.copyWithCount(1).save(registries));
            entry.putInt("count", stack.getCount());
            items.add(entry);
        }
        tag.put("outputs", items);
        tag.putBoolean("smelting", smelting);
        tag.putDouble("left", left);
        tag.putLong("from", from.asLong());
        tag.putByte("side", (byte) side.get3DDataValue());
        return tag;
    }

    public static Job load(CompoundTag tag, HolderLookup.Provider registries) {
        List<ItemStack> outputs = new ArrayList<>();
        for (Tag entry : tag.getList("outputs", Tag.TAG_COMPOUND)) {
            ItemStack stack = ItemStack.parseOptional(registries, ((CompoundTag) entry).getCompound("item"));
            if (!stack.isEmpty()) {
                outputs.add(stack.copyWithCount(((CompoundTag) entry).getInt("count")));
            }
        }
        return new Job(outputs, tag.getBoolean("smelting"), tag.getDouble("left"), BlockPos.of(tag.getLong("from")), Direction.from3DDataValue(tag.getByte("side")));
    }
}
