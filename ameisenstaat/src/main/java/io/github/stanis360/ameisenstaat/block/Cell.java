package io.github.stanis360.ameisenstaat.block;

import io.github.stanis360.ameisenstaat.logic.AntMath;
import io.github.stanis360.ameisenstaat.logic.Chamber;
import java.util.Arrays;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

/** Eine Zelle der Wand, in der gegraben wird oder schon etwas ist. Zellen ohne Eintrag sind Erde. */
public final class Cell {
    public static final int LIST = 9;

    public enum State { WORKING, NOTHING_TO_DO, FULL, NO_RECIPE, NO_ANTS, PAUSED }

    public enum SmeltMode { ORES, ALL }

    public final int x;
    public final int y;
    public final Chamber chamber;
    int level = 1;
    /** Wie weit gegraben ist, 1 ist fertig. */
    double dug;
    /** 0 macht Pause, 1 normal, 3 bevorzugt. */
    int priority = 1;
    SmeltMode mode = SmeltMode.ORES;
    /** Was auf Vorrat sein soll, 0 heißt unbegrenzt. */
    int keep = 64;
    final ItemStack[] list = new ItemStack[LIST];
    ItemStack result = ItemStack.EMPTY;
    /** Woran zuletzt gearbeitet wurde, das tragen die Ameisen im Bild. */
    ItemStack last = ItemStack.EMPTY;
    int ants;
    State state = State.NOTHING_TO_DO;

    /** Angesparte Arbeit, reicht oft nicht für ein ganzes Stück pro Schritt. */
    double work;
    /** Wo die Suche über die Felder gerade steht. */
    int cursor;

    Cell(int x, int y, Chamber chamber) {
        this.x = x;
        this.y = y;
        this.chamber = chamber;
        Arrays.fill(list, ItemStack.EMPTY);
    }

    /** Schlüssel für die Lage relativ zum Nest. */
    public static int key(int x, int y) {
        return (x + 512) << 10 | y + 512;
    }

    public static int keyX(int key) {
        return (key >> 10) - 512;
    }

    public static int keyY(int key) {
        return (key & 1023) - 512;
    }

    public int key() {
        return key(x, y);
    }

    public int level() {
        return level;
    }

    public double dug() {
        return dug;
    }

    public boolean open() {
        return dug >= 1;
    }

    public int priority() {
        return priority;
    }

    public SmeltMode mode() {
        return mode;
    }

    public int keep() {
        return keep;
    }

    public ItemStack listed(int slot) {
        return list[slot];
    }

    public ItemStack result() {
        return result;
    }

    public ItemStack last() {
        return last;
    }

    public int ants() {
        return ants;
    }

    public State state() {
        return state;
    }

    boolean lists(ItemStack stack) {
        for (ItemStack entry : list) {
            if (!entry.isEmpty() && entry.is(stack.getItem())) {
                return true;
            }
        }
        return false;
    }

    boolean listEmpty() {
        for (ItemStack entry : list) {
            if (!entry.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    CompoundTag save(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("x", x);
        tag.putInt("y", y);
        tag.putString("chamber", chamber.id());
        tag.putInt("level", level);
        tag.putDouble("dug", dug);
        tag.putInt("priority", priority);
        tag.putInt("mode", mode.ordinal());
        tag.putInt("keep", keep);
        tag.putInt("ants", ants);
        tag.putInt("state", state.ordinal());
        CompoundTag items = new CompoundTag();
        for (int i = 0; i < LIST; i++) {
            if (!list[i].isEmpty()) {
                items.put(String.valueOf(i), list[i].save(registries));
            }
        }
        if (!items.isEmpty()) {
            tag.put("list", items);
        }
        if (!result.isEmpty()) {
            tag.put("result", result.save(registries));
        }
        if (!last.isEmpty()) {
            tag.put("last", last.save(registries));
        }
        return tag;
    }

    static Cell load(CompoundTag tag, HolderLookup.Provider registries) {
        Chamber chamber = Chamber.TUNNEL;
        for (Chamber candidate : Chamber.values()) {
            if (candidate.id().equals(tag.getString("chamber"))) {
                chamber = candidate;
            }
        }
        Cell cell = new Cell(tag.getInt("x"), tag.getInt("y"), chamber);
        cell.level = Math.clamp(tag.getInt("level"), 1, AntMath.MAX_LEVEL);
        cell.dug = tag.getDouble("dug");
        cell.priority = Math.clamp(tag.getInt("priority"), 0, 3);
        cell.mode = SmeltMode.values()[Math.clamp(tag.getInt("mode"), 0, 1)];
        cell.keep = Math.max(0, tag.getInt("keep"));
        cell.ants = tag.getInt("ants");
        cell.state = State.values()[Math.clamp(tag.getInt("state"), 0, State.values().length - 1)];
        CompoundTag items = tag.getCompound("list");
        for (int i = 0; i < LIST; i++) {
            cell.list[i] = ItemStack.parseOptional(registries, items.getCompound(String.valueOf(i)));
        }
        cell.result = ItemStack.parseOptional(registries, tag.getCompound("result"));
        cell.last = ItemStack.parseOptional(registries, tag.getCompound("last"));
        return cell;
    }
}
