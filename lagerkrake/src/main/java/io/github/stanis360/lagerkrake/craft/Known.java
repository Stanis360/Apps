package io.github.stanis360.lagerkrake.craft;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** Ein Rezept, das die Krake gelernt hat. */
public final class Known {
    public final int id;
    public final ItemStack[] pattern;
    public final ItemStack result;
    /** So viel soll immer da sein, 0 heißt nur auf Wunsch. */
    public int keep;
    @Nullable
    private Blueprint blueprint;
    @Nullable
    private Object source;

    public Known(int id, ItemStack[] pattern, ItemStack result, int keep) {
        this.id = id;
        this.pattern = pattern;
        this.result = result;
        this.keep = keep;
    }

    /** Null, wenn es das Rezept nicht mehr gibt, etwa weil eine Mod fehlt. */
    @Nullable
    public Blueprint blueprint(Level level) {
        if (source != level.getRecipeManager()) {
            source = level.getRecipeManager();
            blueprint = Blueprint.of(level, pattern);
        }
        return blueprint;
    }

    public CompoundTag save(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("id", id);
        tag.putInt("keep", keep);
        tag.put("result", result.saveOptional(registries));
        tag.put("pattern", saveGrid(pattern, registries));
        return tag;
    }

    public static Known load(CompoundTag tag, HolderLookup.Provider registries) {
        return new Known(tag.getInt("id"), loadGrid(tag.getCompound("pattern"), registries), ItemStack.parseOptional(registries, tag.getCompound("result")),
                tag.getInt("keep"));
    }

    public static CompoundTag saveGrid(ItemStack[] grid, HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        for (int i = 0; i < grid.length; i++) {
            if (!grid[i].isEmpty()) {
                tag.put(String.valueOf(i), grid[i].save(registries));
            }
        }
        return tag;
    }

    public static ItemStack[] loadGrid(CompoundTag tag, HolderLookup.Provider registries) {
        ItemStack[] grid = new ItemStack[9];
        for (int i = 0; i < 9; i++) {
            grid[i] = ItemStack.parseOptional(registries, tag.getCompound(String.valueOf(i)));
        }
        return grid;
    }
}
