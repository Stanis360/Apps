package io.github.stanis360.schleimlabor.block;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

/** Ein Fach mit einer Sorte, das weit mehr als einen Stapel fasst. */
public final class Pile {
    private ItemStack kind = ItemStack.EMPTY;
    private int count;

    public boolean isEmpty() {
        return count <= 0;
    }

    public int count() {
        return count;
    }

    /** Ein Stück davon. Nicht verändern. */
    public ItemStack kind() {
        return isEmpty() ? ItemStack.EMPTY : kind;
    }

    /** Alles auf einmal, auch wenn es mehr als ein Stapel ist. */
    public ItemStack shown() {
        return isEmpty() ? ItemStack.EMPTY : kind.copyWithCount(count);
    }

    public boolean fits(ItemStack stack) {
        return isEmpty() || ItemStack.isSameItemSameComponents(kind, stack);
    }

    public void add(ItemStack stack, int amount) {
        if (amount <= 0) {
            return;
        }
        if (isEmpty()) {
            kind = stack.copyWithCount(1);
            count = 0;
        }
        count += amount;
    }

    /** Nimmt höchstens {@code amount} heraus. */
    public ItemStack take(int amount) {
        int taken = Math.min(amount, count);
        if (taken <= 0) {
            return ItemStack.EMPTY;
        }
        ItemStack result = kind.copyWithCount(taken);
        count -= taken;
        if (count == 0) {
            kind = ItemStack.EMPTY;
        }
        return result;
    }

    CompoundTag save(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        if (!isEmpty()) {
            tag.put("item", kind.save(registries));
            tag.putInt("count", count);
        }
        return tag;
    }

    void load(CompoundTag tag, HolderLookup.Provider registries) {
        kind = ItemStack.parseOptional(registries, tag.getCompound("item"));
        count = kind.isEmpty() ? 0 : tag.getInt("count");
    }
}
