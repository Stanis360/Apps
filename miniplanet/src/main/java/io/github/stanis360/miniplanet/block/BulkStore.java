package io.github.stanis360.miniplanet.block;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/**
 * Lager für sehr große Mengen: ein Platz pro Gegenstand, jeder mit einem {@code long}-Zähler. Von außen nur zum
 * Entnehmen. Leere Plätze verschwinden erst in {@link #tick}, damit Rohre beim Durchzählen nicht verrutschen.
 */
public final class BulkStore implements IItemHandler {
    private static final int PUSHES_PER_TICK = 64;

    private static final class Entry {
        final ItemStack item;
        long count;

        Entry(ItemStack item, long count) {
            this.item = item.copyWithCount(1);
            this.count = count;
        }
    }

    private final List<Entry> entries = new ArrayList<>();
    private final long capacity;
    private final Runnable onChange;
    private long total;
    /** Wandert weiter, damit eine volle Kiste nicht alle übrigen Gegenstände aufhält. */
    private int nextEntry;

    public BulkStore(long capacity, Runnable onChange) {
        this.capacity = capacity;
        this.onChange = onChange;
    }

    public long total() {
        return total;
    }

    public boolean isFull() {
        return total >= capacity;
    }

    /** Was über die Kapazität hinausgeht, verfällt. */
    public void add(ItemStack stack, long multiplier) {
        long amount = Math.min(capacity - total, stack.getCount() * multiplier);
        if (stack.isEmpty() || amount <= 0) {
            return;
        }
        total += amount;
        onChange.run();
        for (Entry entry : entries) {
            if (ItemStack.isSameItemSameComponents(entry.item, stack)) {
                entry.count += amount;
                return;
            }
        }
        entries.add(new Entry(stack, amount));
    }

    /** Räumt leere Plätze weg und verteilt den Inhalt auf angrenzende Behälter. */
    public void tick(ServerLevel level, BlockPos pos) {
        entries.removeIf(e -> e.count <= 0);
        if (entries.isEmpty()) {
            return;
        }
        for (Direction side : Direction.values()) {
            int budget = PUSHES_PER_TICK;
            BlockPos target = pos.relative(side);
            if (!level.isLoaded(target) || level.getBlockEntity(target) instanceof StoreOwner) {
                continue;
            }
            IItemHandler handler = level.getCapability(Capabilities.ItemHandler.BLOCK, target, side.getOpposite());
            if (handler == null) {
                continue;
            }
            for (int i = 0; i < entries.size() && budget > 0; i++) {
                Entry entry = entries.get((nextEntry + i) % entries.size());
                while (entry.count > 0 && budget > 0) {
                    budget--;
                    int offered = (int) Math.min(entry.item.getMaxStackSize(), entry.count);
                    int moved = offered - ItemHandlerHelper.insertItemStacked(handler, entry.item.copyWithCount(offered), false).getCount();
                    remove(entry, moved);
                    if (moved < offered) {
                        break;
                    }
                }
            }
        }
        nextEntry = (nextEntry + PUSHES_PER_TICK / 2 + 1) % entries.size();
    }

    private void remove(Entry entry, long amount) {
        if (amount > 0) {
            entry.count -= amount;
            total -= amount;
            onChange.run();
        }
    }

    @Override
    public int getSlots() {
        return entries.size();
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        if (slot < 0 || slot >= entries.size() || entries.get(slot).count <= 0) {
            return ItemStack.EMPTY;
        }
        Entry entry = entries.get(slot);
        return entry.item.copyWithCount((int) Math.min(Integer.MAX_VALUE, entry.count));
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        return stack;
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        if (slot < 0 || slot >= entries.size() || amount <= 0) {
            return ItemStack.EMPTY;
        }
        Entry entry = entries.get(slot);
        int taken = (int) Math.min(Math.min(amount, entry.item.getMaxStackSize()), entry.count);
        if (taken <= 0) {
            return ItemStack.EMPTY;
        }
        if (!simulate) {
            remove(entry, taken);
        }
        return entry.item.copyWithCount(taken);
    }

    @Override
    public int getSlotLimit(int slot) {
        return Integer.MAX_VALUE;
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return false;
    }

    public ListTag save(HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (Entry entry : entries) {
            if (entry.count > 0) {
                CompoundTag tag = new CompoundTag();
                tag.put("item", entry.item.save(registries));
                tag.putLong("count", entry.count);
                list.add(tag);
            }
        }
        return list;
    }

    public void load(CompoundTag parent, String key, HolderLookup.Provider registries) {
        entries.clear();
        total = 0;
        for (Tag raw : parent.getList(key, Tag.TAG_COMPOUND)) {
            CompoundTag tag = (CompoundTag) raw;
            // Gegenstände aus entfernten Mods lassen sich nicht mehr laden und fallen still heraus.
            ItemStack.parse(registries, tag.getCompound("item")).ifPresent(item -> {
                long count = tag.getLong("count");
                entries.add(new Entry(item, count));
                total += count;
            });
        }
    }
}
