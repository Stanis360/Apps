package io.github.stanis360.spiegelinsel.block;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** Ausgabelager mit großen Zahlen pro Sorte. Merkt sich auch, welche Sorten gleich zu Schimmer werden sollen. */
public final class MirrorStore {
    public static final int MAX_TYPES = 127;
    /** Ein Platz mehr, damit Tiefenglas immer unterkommt. */
    public static final int SLOTS = MAX_TYPES + 1;

    public static final class Entry {
        /** Ein einzelnes Stück als Muster, nie verändern. */
        public final ItemStack item;
        private long count;
        private boolean discarded;

        Entry(ItemStack item) {
            this.item = item.copyWithCount(1);
        }

        public long count() {
            return count;
        }

        public boolean discarded() {
            return discarded;
        }
    }

    private final List<Entry> entries = new ArrayList<>();
    private final Runnable changed;
    /** Zählt bei jeder Änderung hoch, damit offene Menüs nur dann neue Daten bekommen. */
    private int version;

    MirrorStore(Runnable changed) {
        this.changed = changed;
    }

    private void touch() {
        version++;
        changed.run();
    }

    int version() {
        return version;
    }

    public List<Entry> entries() {
        return entries;
    }

    @Nullable
    public Entry find(ItemStack stack) {
        for (Entry entry : entries) {
            if (ItemStack.isSameItemSameComponents(entry.item, stack)) {
                return entry;
            }
        }
        return null;
    }

    /** Lagert ein, so viel passt, und gibt den Rest zurück. */
    long add(ItemStack stack, long amount, long limit) {
        return add(stack, amount, limit, MAX_TYPES);
    }

    /** Darf auch den Platz benutzen, der für gewöhnliche Dinge gesperrt ist. */
    void addReserved(ItemStack stack, long amount, long limit) {
        add(stack, amount, limit, SLOTS);
    }

    private long add(ItemStack stack, long amount, long limit, int types) {
        Entry entry = find(stack);
        if (entry == null) {
            entry = newEntry(stack, types);
        }
        if (entry == null || entry.discarded) {
            return amount;
        }
        long added = Math.clamp(limit - entry.count, 0, amount);
        if (added > 0) {
            entry.count += added;
            touch();
        }
        return amount - added;
    }

    @Nullable
    private Entry newEntry(ItemStack stack, int types) {
        if (entries.size() >= types && !entries.removeIf(e -> e.count == 0 && !e.discarded)) {
            return null;
        }
        Entry entry = new Entry(stack);
        entries.add(entry);
        touch();
        return entry;
    }

    public ItemStack take(Entry entry, long amount, boolean simulate) {
        int taken = (int) Math.min(Math.min(amount, entry.item.getMaxStackSize()), entry.count);
        if (taken <= 0) {
            return ItemStack.EMPTY;
        }
        if (!simulate) {
            entry.count -= taken;
            touch();
        }
        return entry.item.copyWithCount(taken);
    }

    public void toggleDiscarded(Entry entry) {
        entry.discarded = !entry.discarded;
        touch();
    }

    /** Ist für jede dieser Sorten noch Platz? Verworfenes passt immer. */
    boolean hasRoom(List<ItemStack> stacks, long limit) {
        long free = MAX_TYPES - entries.stream().filter(e -> e.count > 0 || e.discarded).count();
        for (ItemStack stack : stacks) {
            Entry entry = find(stack);
            if (entry == null || entry.count == 0 && !entry.discarded) {
                free--;
            } else if (!entry.discarded && entry.count >= limit) {
                return false;
            }
        }
        return free >= 0;
    }

    boolean isEmpty() {
        return entries.stream().noneMatch(e -> e.count > 0 || e.discarded);
    }

    ListTag save(HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (Entry entry : entries) {
            CompoundTag tag = new CompoundTag();
            tag.put("item", entry.item.save(registries));
            tag.putLong("count", entry.count);
            tag.putBoolean("discarded", entry.discarded);
            list.add(tag);
        }
        return list;
    }

    void load(ListTag list, HolderLookup.Provider registries) {
        entries.clear();
        for (Tag element : list) {
            CompoundTag tag = (CompoundTag) element;
            ItemStack.parse(registries, tag.getCompound("item")).ifPresent(stack -> {
                Entry entry = new Entry(stack);
                entry.count = tag.getLong("count");
                entry.discarded = tag.getBoolean("discarded");
                entries.add(entry);
            });
        }
        version++;
    }
}
