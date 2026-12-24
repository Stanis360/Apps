package io.github.stanis360.beutegolem.block;

import io.github.stanis360.beutegolem.logic.GolemMath;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** Beutelager mit großen Zahlen pro Sorte. Merkt sich auch, welche Sorten der Golem liegen lassen soll. */
public final class LootStore {
    public static final int SLOTS = 256;
    private static final long LIMIT = 1_000_000_000;

    public static final class Entry {
        /** Ein einzelnes Stück als Muster, nie verändern. */
        public final ItemStack item;
        private long count;
        private boolean ignored;

        Entry(ItemStack item) {
            this.item = item.copyWithCount(1);
        }

        public long count() {
            return count;
        }

        public boolean ignored() {
            return ignored;
        }
    }

    private final List<Entry> entries = new ArrayList<>();
    private final Runnable changed;
    /** Zählt bei jeder Änderung hoch, damit offene Menüs nur dann neue Daten bekommen. */
    private int version;

    LootStore(Runnable changed) {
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

    /** Lagert ein, so viel passt. Was hier nicht unterkommt, ist weg. */
    void add(ItemStack stack, long amount) {
        Entry entry = find(stack);
        if (entry == null) {
            entry = newEntry(stack);
        }
        if (entry != null && !entry.ignored && amount > 0) {
            entry.count = Math.min(LIMIT, entry.count + amount);
            touch();
        }
    }

    boolean ignores(ItemStack stack) {
        Entry entry = find(stack);
        return entry != null && entry.ignored;
    }

    /** Leert dieses Lager in ein anderes. */
    void moveTo(LootStore target) {
        entries.forEach(e -> target.add(e.item, e.count));
        entries.clear();
        touch();
    }

    /** Behält von jeder Sorte nur einen Teil. */
    void keep(double share, RandomSource random) {
        entries.forEach(e -> e.count = GolemMath.roundRandomly(e.count * share, random.nextDouble()));
        entries.removeIf(e -> e.count == 0);
        touch();
    }

    @Nullable
    private Entry newEntry(ItemStack stack) {
        if (entries.size() >= SLOTS && !entries.removeIf(e -> e.count == 0 && !e.ignored)) {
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

    public void toggleIgnored(Entry entry) {
        entry.ignored = !entry.ignored;
        touch();
    }

    boolean isEmpty() {
        return entries.stream().noneMatch(e -> e.count > 0 || e.ignored);
    }

    ListTag save(HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (Entry entry : entries) {
            CompoundTag tag = new CompoundTag();
            tag.put("item", entry.item.save(registries));
            tag.putLong("count", entry.count);
            tag.putBoolean("ignored", entry.ignored);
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
                entry.ignored = tag.getBoolean("ignored");
                entries.add(entry);
            });
        }
        version++;
    }
}
