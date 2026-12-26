package io.github.stanis360.waldriese.block;

import java.util.Arrays;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.ItemStackHandler;

/** Saatfächer. Ein leer gewordenes Fach merkt sich, was hineingehört, und füllt sich aus der Ernte wieder auf. */
public final class SeedHandler extends ItemStackHandler {
    public static final int SLOTS = 6;

    private final ItemStack[] remembered = new ItemStack[SLOTS];
    private final Runnable changed;

    SeedHandler(Runnable changed) {
        super(SLOTS);
        this.changed = changed;
        Arrays.fill(remembered, ItemStack.EMPTY);
    }

    public ItemStack remembered(int slot) {
        return remembered[slot];
    }

    public void forget(int slot) {
        if (getStackInSlot(slot).isEmpty()) {
            remembered[slot] = ItemStack.EMPTY;
            changed.run();
        }
    }

    /** Für Rohre und Riesen: Hinein kommt nur, was das Fach schon kennt. */
    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return ItemStack.isSameItem(remembered[slot], stack);
    }

    @Override
    protected void onContentsChanged(int slot) {
        ItemStack stack = getStackInSlot(slot);
        if (!stack.isEmpty()) {
            remembered[slot] = stack.copyWithCount(1);
        }
        changed.run();
    }

    @Override
    public CompoundTag serializeNBT(HolderLookup.Provider registries) {
        CompoundTag tag = super.serializeNBT(registries);
        ListTag list = new ListTag();
        for (ItemStack stack : remembered) {
            list.add(stack.saveOptional(registries));
        }
        tag.put("Remembered", list);
        return tag;
    }

    @Override
    public void deserializeNBT(HolderLookup.Provider registries, CompoundTag tag) {
        super.deserializeNBT(registries, tag);
        ListTag list = tag.getList("Remembered", Tag.TAG_COMPOUND);
        for (int i = 0; i < SLOTS; i++) {
            remembered[i] = ItemStack.parseOptional(registries, list.getCompound(i));
        }
    }
}
