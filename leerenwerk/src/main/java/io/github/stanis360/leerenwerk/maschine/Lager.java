package io.github.stanis360.leerenwerk.maschine;

import java.util.function.BiPredicate;
import java.util.function.IntSupplier;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.ItemStackHandler;

/** Fächer, in die je nach Ausbaustufe viel mehr als ein Stapel passt. */
public final class Lager extends ItemStackHandler {
    private final IntSupplier grenze;
    private final BiPredicate<Integer, ItemStack> erlaubt;
    private final Runnable geaendert;

    public Lager(int faecher, IntSupplier grenze, BiPredicate<Integer, ItemStack> erlaubt, Runnable geaendert) {
        super(faecher);
        this.grenze = grenze;
        this.erlaubt = erlaubt;
        this.geaendert = geaendert;
    }

    @Override
    public int getSlotLimit(int slot) {
        return grenze.getAsInt();
    }

    @Override
    protected int getStackLimit(int slot, ItemStack stack) {
        return stack.getMaxStackSize() == 1 && grenze.getAsInt() <= 64 ? 1 : grenze.getAsInt();
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return erlaubt.test(slot, stack);
    }

    @Override
    protected void onContentsChanged(int slot) {
        geaendert.run();
    }

    /** Legt überall hinein, wo die Sorte schon liegt, sonst ins erste freie Fach. Jede Sorte belegt nur ein Fach. */
    public ItemStack dazu(ItemStack stapel, boolean probeweise) {
        if (stapel.isEmpty()) {
            return stapel;
        }
        int frei = -1;
        for (int i = 0; i < getSlots(); i++) {
            ItemStack da = stacks.get(i);
            if (da.isEmpty()) {
                frei = frei < 0 ? i : frei;
            } else if (ItemStack.isSameItemSameComponents(da, stapel)) {
                return insertItem(i, stapel, probeweise);
            }
        }
        return frei < 0 ? stapel : insertItem(frei, stapel, probeweise);
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        // Der Vorgänger begrenzt auf einen Stapel, das passt auch hier: Nach außen gehen nur gewöhnliche Stapel.
        return super.extractItem(slot, amount, simulate);
    }

    public void nimm(int slot, int anzahl) {
        stacks.get(slot).shrink(anzahl);
        if (stacks.get(slot).isEmpty()) {
            stacks.set(slot, ItemStack.EMPTY);
        }
        onContentsChanged(slot);
    }

    public NonNullList<ItemStack> alles() {
        return stacks;
    }

    @Override
    public CompoundTag serializeNBT(HolderLookup.Provider provider) {
        ListTag liste = new ListTag();
        for (int i = 0; i < stacks.size(); i++) {
            if (!stacks.get(i).isEmpty()) {
                CompoundTag t = new CompoundTag();
                t.putInt("fach", i);
                // Der Leser von Minecraft verträgt höchstens 99 Stück, die Menge steht darum daneben.
                t.put("ding", stacks.get(i).copyWithCount(1).save(provider));
                t.putInt("menge", stacks.get(i).getCount());
                liste.add(t);
            }
        }
        CompoundTag nbt = new CompoundTag();
        nbt.put("faecher", liste);
        return nbt;
    }

    @Override
    public void deserializeNBT(HolderLookup.Provider provider, CompoundTag nbt) {
        java.util.Collections.fill(stacks, ItemStack.EMPTY);
        for (Tag tag : nbt.getList("faecher", Tag.TAG_COMPOUND)) {
            CompoundTag t = (CompoundTag) tag;
            if (t.getInt("fach") < stacks.size()) {
                stacks.set(t.getInt("fach"), ItemStack.parseOptional(provider, t.getCompound("ding")).copyWithCount(t.getInt("menge")));
            }
        }
    }
}
