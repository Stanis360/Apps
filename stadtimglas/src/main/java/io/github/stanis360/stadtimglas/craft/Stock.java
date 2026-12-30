package io.github.stanis360.stadtimglas.craft;

import java.util.function.Predicate;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

/** Lager mit festen Fächern, in denen viel mehr als 64 Stück liegen dürfen. */
public final class Stock {
    public static final int SLOTS = 27;

    private final NonNullList<ItemStack> kinds = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
    private final int[] counts = new int[SLOTS];
    private final Runnable changed;
    private int limit = 1024;
    private int version;

    public Stock(Runnable changed) {
        this.changed = changed;
    }

    private void touch() {
        version++;
        changed.run();
    }

    /** Zählt bei jeder Änderung hoch. */
    public int version() {
        return version;
    }

    public int limit() {
        return limit;
    }

    public void setLimit(int limit) {
        this.limit = limit;
    }

    /** Vorlage mit Anzahl 1, leer bei leerem Fach. */
    public ItemStack kind(int slot) {
        return kinds.get(slot);
    }

    public int count(int slot) {
        return counts[slot];
    }

    public int count(ItemStack kind) {
        int sum = 0;
        for (int i = 0; i < SLOTS; i++) {
            if (counts[i] > 0 && ItemStack.isSameItemSameComponents(kinds.get(i), kind)) {
                sum += counts[i];
            }
        }
        return sum;
    }

    public int count(Predicate<ItemStack> test) {
        int sum = 0;
        for (int i = 0; i < SLOTS; i++) {
            if (counts[i] > 0 && test.test(kinds.get(i))) {
                sum += counts[i];
            }
        }
        return sum;
    }

    /** Wie viel noch hineinpasst, also in ein vorhandenes oder ein leeres Fach. */
    public int room(ItemStack kind) {
        int empty = 0;
        for (int i = 0; i < SLOTS; i++) {
            if (counts[i] == 0) {
                empty = limit;
            } else if (ItemStack.isSameItemSameComponents(kinds.get(i), kind)) {
                return Math.max(0, limit - counts[i]);
            }
        }
        return empty;
    }

    /** Gibt zurück, wie viel hineingelegt wurde. Eine Stadt im Gegenstand darf nicht in eine andere Stadt. */
    public int insert(ItemStack kind, int amount, boolean simulate) {
        if (kind.isEmpty() || amount <= 0 || !kind.canFitInsideContainerItems()) {
            return 0;
        }
        int added = Math.min(amount, room(kind));
        if (added > 0 && !simulate) {
            int slot = -1;
            for (int i = 0; i < SLOTS; i++) {
                if (counts[i] > 0 && ItemStack.isSameItemSameComponents(kinds.get(i), kind)) {
                    slot = i;
                    break;
                }
                if (slot < 0 && counts[i] == 0) {
                    slot = i;
                }
            }
            if (counts[slot] == 0) {
                kinds.set(slot, kind.copyWithCount(1));
            }
            counts[slot] += added;
            touch();
        }
        return added;
    }

    public ItemStack extract(int slot, int amount, boolean simulate) {
        int taken = Math.min(amount, counts[slot]);
        if (taken <= 0) {
            return ItemStack.EMPTY;
        }
        ItemStack result = kinds.get(slot).copyWithCount(taken);
        if (!simulate) {
            remove(slot, taken);
        }
        return result;
    }

    private void remove(int slot, int amount) {
        counts[slot] -= amount;
        if (counts[slot] == 0) {
            kinds.set(slot, ItemStack.EMPTY);
        }
        touch();
    }

    /** Nimmt bis zu so viele passende Stücke heraus und gibt zurück, wie viele es waren. */
    public int take(Predicate<ItemStack> test, int amount) {
        int left = amount;
        for (int i = 0; i < SLOTS && left > 0; i++) {
            if (counts[i] > 0 && test.test(kinds.get(i))) {
                int taken = Math.min(left, counts[i]);
                remove(i, taken);
                left -= taken;
            }
        }
        return amount - left;
    }

    public ListTag save(HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (int i = 0; i < SLOTS; i++) {
            if (counts[i] > 0) {
                CompoundTag tag = new CompoundTag();
                tag.putByte("slot", (byte) i);
                tag.put("item", kinds.get(i).save(registries));
                tag.putInt("count", counts[i]);
                list.add(tag);
            }
        }
        return list;
    }

    public void load(ListTag list, HolderLookup.Provider registries) {
        for (int i = 0; i < SLOTS; i++) {
            kinds.set(i, ItemStack.EMPTY);
            counts[i] = 0;
        }
        for (Tag entry : list) {
            CompoundTag tag = (CompoundTag) entry;
            int slot = tag.getByte("slot");
            ItemStack kind = ItemStack.parseOptional(registries, tag.getCompound("item"));
            if (slot >= 0 && slot < SLOTS && !kind.isEmpty() && tag.getInt("count") > 0) {
                kinds.set(slot, kind);
                counts[slot] = tag.getInt("count");
            }
        }
        version++;
    }
}
