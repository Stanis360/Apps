package io.github.stanis360.leerenwerk.maschine;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.items.IItemHandler;

/** Weitergabe zwischen Maschinen und an Rohre. */
public final class Transport {
    private Transport() {}

    public static void auswerfen(Lager von, IItemHandler nach) {
        for (int i = 0; i < von.getSlots(); i++) {
            ItemStack s = von.getStackInSlot(i);
            if (s.isEmpty()) {
                continue;
            }
            int vorher = s.getCount();
            ItemStack rest = s.copy();
            for (int j = 0; j < nach.getSlots() && !rest.isEmpty(); j++) {
                rest = nach.insertItem(j, rest, false);
            }
            if (rest.getCount() < vorher) {
                von.nimm(i, vorher - rest.getCount());
            }
        }
    }

    public static void ziehen(IItemHandler von, Lager nach, int faecher, int stapel) {
        for (int i = 0; i < von.getSlots() && stapel > 0; i++) {
            // Je Fach so lange, bis nichts mehr geht: Ein Fach mit 4096 Stück gibt immer nur 64 auf einmal her.
            while (stapel > 0) {
                ItemStack da = von.extractItem(i, 64, true);
                if (da.isEmpty()) {
                    break;
                }
                int passt = da.getCount() - hinein(nach, faecher, da, true).getCount();
                if (passt <= 0) {
                    break;
                }
                hinein(nach, faecher, von.extractItem(i, passt, false), false);
                stapel--;
            }
        }
    }

    /** Eine Sorte belegt nur ein Fach, damit für die anderen Zutaten Platz bleibt. */
    public static ItemStack hinein(Lager nach, int faecher, ItemStack s, boolean probe) {
        int frei = -1;
        for (int i = 0; i < faecher; i++) {
            ItemStack da = nach.getStackInSlot(i);
            if (da.isEmpty()) {
                frei = frei < 0 ? i : frei;
            } else if (ItemStack.isSameItemSameComponents(da, s)) {
                return nach.insertItem(i, s, probe);
            }
        }
        return frei < 0 ? s : nach.insertItem(frei, s, probe);
    }

    public static void fluessig(IFluidHandler von, IFluidHandler nach) {
        for (int i = 0; i < von.getTanks(); i++) {
            FluidStack f = von.getFluidInTank(i);
            if (f.isEmpty()) {
                continue;
            }
            FluidStack da = von.drain(f.copy(), FluidAction.SIMULATE);
            int n = da.isEmpty() ? 0 : nach.fill(da, FluidAction.SIMULATE);
            if (n > 0) {
                nach.fill(von.drain(da.copyWithAmount(n), FluidAction.EXECUTE), FluidAction.EXECUTE);
            }
        }
    }

    /** Was Rohre von der Maschine sehen: vorne die Eingänge, dahinter die Ausgänge. */
    public record Aussen(Lager rein, int eingaenge, Lager raus) implements IItemHandler {
        @Override
        public int getSlots() {
            return eingaenge + raus.getSlots();
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return slot < eingaenge ? rein.getStackInSlot(slot) : raus.getStackInSlot(slot - eingaenge);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack s, boolean simulate) {
            if (slot >= eingaenge || s.isEmpty()) {
                return s;
            }
            for (int i = 0; i < eingaenge; i++) {
                if (i != slot && ItemStack.isSameItemSameComponents(rein.getStackInSlot(i), s)) {
                    return s;
                }
            }
            return rein.insertItem(slot, s, simulate);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return slot < eingaenge ? ItemStack.EMPTY : raus.extractItem(slot - eingaenge, amount, simulate);
        }

        @Override
        public int getSlotLimit(int slot) {
            return rein.getSlotLimit(0);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack s) {
            return slot < eingaenge && rein.isItemValid(slot, s);
        }
    }

    public record FluidAussen(Tanks rein, Tanks raus) implements IFluidHandler {
        @Override
        public int getTanks() {
            return rein.getTanks() + raus.getTanks();
        }

        @Override
        public FluidStack getFluidInTank(int t) {
            return t < rein.getTanks() ? rein.getFluidInTank(t) : raus.getFluidInTank(t - rein.getTanks());
        }

        @Override
        public int getTankCapacity(int t) {
            return rein.getTankCapacity(0);
        }

        @Override
        public boolean isFluidValid(int t, FluidStack s) {
            return t < rein.getTanks() && rein.isFluidValid(t, s);
        }

        @Override
        public int fill(FluidStack s, FluidAction a) {
            return rein.fill(s, a);
        }

        @Override
        public FluidStack drain(FluidStack s, FluidAction a) {
            return raus.drain(s, a);
        }

        @Override
        public FluidStack drain(int n, FluidAction a) {
            return raus.drain(n, a);
        }
    }
}
