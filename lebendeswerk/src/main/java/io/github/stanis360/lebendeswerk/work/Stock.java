package io.github.stanis360.lebendeswerk.work;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.stanis360.lebendeswerk.logic.WorkMath;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

/** Der Vorrat im Körper. Merkt sich bei jedem Ding, wie viel davon das Werk selbst gemacht hat, denn nur das gibt es wieder her. */
public final class Stock {
    public static final class Entry {
        static final Codec<Entry> CODEC = RecordCodecBuilder.create(i -> i.group(
                ItemStack.SINGLE_ITEM_CODEC.fieldOf("item").forGetter(e -> e.item),
                Codec.INT.fieldOf("count").forGetter(e -> e.count),
                Codec.INT.optionalFieldOf("made", 0).forGetter(e -> e.made)).apply(i, Entry::new));

        public final ItemStack item;
        public int count;
        public int made;

        Entry(ItemStack item, int count, int made) {
            this.item = item;
            this.count = count;
            this.made = Math.min(count, made);
        }
    }

    public final List<Entry> entries = new ArrayList<>();
    /** Zählt bei jeder Änderung hoch. */
    public int version;

    public Entry find(ItemStack stack) {
        for (Entry entry : entries) {
            if (ItemStack.isSameItemSameComponents(entry.item, stack)) {
                return entry;
            }
        }
        return null;
    }

    public int count(Ingredient ingredient) {
        int sum = 0;
        for (Entry entry : entries) {
            sum += ingredient.test(entry.item) ? entry.count : 0;
        }
        return sum;
    }

    public int count(Item item) {
        int sum = 0;
        for (Entry entry : entries) {
            sum += entry.item.is(item) ? entry.count : 0;
        }
        return sum;
    }

    /** Wie viel davon noch hineinpasst. */
    public int space(ItemStack stack, int cap, int kinds) {
        Entry entry = find(stack);
        return entry != null ? Math.max(0, cap - entry.count) : entries.size() < kinds ? cap : 0;
    }

    public void add(ItemStack stack, int count, boolean made) {
        if (count <= 0) {
            return;
        }
        Entry entry = find(stack);
        if (entry == null) {
            entry = new Entry(stack.copyWithCount(1), 0, 0);
            entries.add(entry);
        }
        entry.count += count;
        entry.made += made ? count : 0;
        version++;
    }

    /** Nimmt zuerst, was von außen kam. */
    public void take(Entry entry, int count) {
        entry.count -= count;
        entry.made = Math.min(entry.made, entry.count);
        version++;
        if (entry.count <= 0) {
            entries.remove(entry);
        }
    }

    /** Gibt Fertiges heraus. */
    public void give(Entry entry, int count) {
        entry.made = Math.max(0, entry.made - count);
        take(entry, count);
    }

    public void take(Ingredient ingredient, int count) {
        for (int i = entries.size() - 1; i >= 0 && count > 0; i--) {
            Entry entry = entries.get(i);
            if (ingredient.test(entry.item)) {
                int n = Math.min(count, entry.count);
                count -= n;
                take(entry, n);
            }
        }
    }

    public static final Codec<List<Entry>> CODEC = Entry.CODEC.sizeLimitedListOf(WorkMath.KINDS * 4);
}
