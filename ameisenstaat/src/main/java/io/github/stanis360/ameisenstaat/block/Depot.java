package io.github.stanis360.ameisenstaat.block;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** Eine Kiste oder Maschine, die an die Glaswand grenzt, und was die Ameisen damit machen sollen. */
public final class Depot {
    public enum Mode {
        /** Material holen und Fertiges ablegen. */
        BOTH,
        /** Nur leeren. */
        TAKE,
        /** Nur befüllen. */
        GIVE,
        OFF;

        boolean takes() {
            return this == BOTH || this == TAKE;
        }

        boolean gives() {
            return this == BOTH || this == GIVE;
        }
    }

    public final BlockPos pos;
    Mode mode;
    final ItemStack[] filter = new ItemStack[Cell.LIST];
    /** Nur auf dem Server und nur, solange die Kiste wirklich da ist. */
    @Nullable
    Store store;
    /** Schritte, seit die Kiste zuletzt da war. */
    int missing;
    @Nullable
    private Set<Item> contents;

    Depot(BlockPos pos, Mode mode) {
        this.pos = pos.immutable();
        this.mode = mode;
        Arrays.fill(filter, ItemStack.EMPTY);
    }

    public Mode mode() {
        return mode;
    }

    public ItemStack filter(int slot) {
        return filter[slot];
    }

    boolean filtered() {
        for (ItemStack stack : filter) {
            if (!stack.isEmpty()) {
                return true;
            }
        }
        return false;
    }

    boolean wants(ItemStack stack) {
        for (ItemStack entry : filter) {
            if (!entry.isEmpty() && entry.is(stack.getItem())) {
                return true;
            }
        }
        return false;
    }

    /** Ob dieselbe Sorte schon darin liegt. Gilt für einen Arbeitsschritt. */
    boolean holds(ItemStack stack) {
        if (contents == null) {
            Set<Item> found = new HashSet<>();
            store.visit(s -> {
                found.add(s.getItem());
                return true;
            });
            contents = found;
        }
        return contents.contains(stack.getItem());
    }

    void remember(ItemStack stack) {
        if (contents != null) {
            contents.add(stack.getItem());
        }
    }

    void forgetContents() {
        contents = null;
    }

    CompoundTag save(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putLong("pos", pos.asLong());
        tag.putInt("mode", mode.ordinal());
        CompoundTag items = new CompoundTag();
        for (int i = 0; i < filter.length; i++) {
            if (!filter[i].isEmpty()) {
                items.put(String.valueOf(i), filter[i].save(registries));
            }
        }
        tag.put("filter", items);
        return tag;
    }

    static Depot load(CompoundTag tag, HolderLookup.Provider registries) {
        Depot depot = new Depot(BlockPos.of(tag.getLong("pos")), Mode.values()[Math.clamp(tag.getInt("mode"), 0, 3)]);
        CompoundTag items = tag.getCompound("filter");
        for (int i = 0; i < depot.filter.length; i++) {
            depot.filter[i] = ItemStack.parseOptional(registries, items.getCompound(String.valueOf(i)));
        }
        return depot;
    }
}
