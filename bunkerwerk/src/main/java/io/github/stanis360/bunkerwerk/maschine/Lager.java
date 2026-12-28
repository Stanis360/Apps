package io.github.stanis360.bunkerwerk.maschine;

import java.util.function.BiPredicate;
import java.util.function.IntSupplier;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandlerModifiable;

/** Fächer, die mehr als einen Stapel fassen. Minecraft speichert höchstens 99 Stück je Stapel, darum steht die Anzahl hier daneben. */
public final class Lager implements IItemHandlerModifiable {
    private final ItemStack[] fach;
    private final IntSupplier grenze;
    private final BiPredicate<Integer, ItemStack> darf;
    private final Runnable geaendert;

    /** @param grenze wie viel in ein Fach passt; bei Gegenständen, die sich nicht stapeln, entsprechend weniger */
    public Lager(int groesse, IntSupplier grenze, BiPredicate<Integer, ItemStack> darf, Runnable geaendert) {
        fach = new ItemStack[groesse];
        java.util.Arrays.fill(fach, ItemStack.EMPTY);
        this.grenze = grenze;
        this.darf = darf;
        this.geaendert = geaendert;
    }

    @Override
    public int getSlots() {
        return fach.length;
    }

    /** Das Fach selbst, nicht verändern. */
    @Override
    public ItemStack getStackInSlot(int i) {
        return fach[i];
    }

    @Override
    public void setStackInSlot(int i, ItemStack s) {
        fach[i] = s;
        geaendert.run();
    }

    public int fassung(ItemStack s) {
        return Math.max(1, (int) ((long) grenze.getAsInt() * s.getMaxStackSize() / 64));
    }

    @Override
    public int getSlotLimit(int i) {
        return grenze.getAsInt();
    }

    @Override
    public boolean isItemValid(int i, ItemStack s) {
        return darf.test(i, s);
    }

    @Override
    public ItemStack insertItem(int i, ItemStack s, boolean nurProbe) {
        return isItemValid(i, s) ? hinein(i, s, nurProbe) : s;
    }

    /** Wie insertItem, aber ohne zu fragen, ob es hier erlaubt ist. */
    public ItemStack hinein(int i, ItemStack s, boolean nurProbe) {
        if (s.isEmpty() || !fach[i].isEmpty() && !ItemStack.isSameItemSameComponents(fach[i], s)) {
            return s;
        }
        int n = Math.min(s.getCount(), fassung(s) - fach[i].getCount());
        if (n <= 0) {
            return s;
        }
        if (!nurProbe) {
            fach[i] = s.copyWithCount(fach[i].getCount() + n);
            geaendert.run();
        }
        return s.copyWithCount(s.getCount() - n);
    }

    /** Verteilt über alle Fächer, erst zu Gleichem, dann in leere. */
    public ItemStack verteilen(ItemStack s, boolean nurProbe) {
        for (int runde = 0; runde < 2; runde++) {
            for (int i = 0; i < fach.length && !s.isEmpty(); i++) {
                if (fach[i].isEmpty() == (runde == 1)) {
                    s = hinein(i, s, nurProbe);
                }
            }
        }
        return s;
    }

    @Override
    public ItemStack extractItem(int i, int n, boolean nurProbe) {
        n = Math.min(Math.min(n, fach[i].getCount()), fach[i].getMaxStackSize());
        if (n <= 0) {
            return ItemStack.EMPTY;
        }
        ItemStack s = fach[i].copyWithCount(n);
        if (!nurProbe) {
            nehmen(i, n);
        }
        return s;
    }

    public void nehmen(int i, int n) {
        int rest = fach[i].getCount() - n;
        fach[i] = rest <= 0 ? ItemStack.EMPTY : fach[i].copyWithCount(rest);
        geaendert.run();
    }

    public boolean leer() {
        for (ItemStack s : fach) {
            if (!s.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    public ListTag speichern(HolderLookup.Provider p) {
        ListTag l = new ListTag();
        for (int i = 0; i < fach.length; i++) {
            if (!fach[i].isEmpty()) {
                CompoundTag t = new CompoundTag();
                t.putInt("fach", i);
                t.putInt("anzahl", fach[i].getCount());
                t.put("item", fach[i].copyWithCount(1).save(p));
                l.add(t);
            }
        }
        return l;
    }

    public void laden(ListTag l, HolderLookup.Provider p) {
        java.util.Arrays.fill(fach, ItemStack.EMPTY);
        for (Tag e : l) {
            CompoundTag t = (CompoundTag) e;
            int i = t.getInt("fach");
            if (i >= 0 && i < fach.length) {
                fach[i] = ItemStack.parseOptional(p, t.getCompound("item")).copyWithCount(t.getInt("anzahl"));
            }
        }
    }
}
