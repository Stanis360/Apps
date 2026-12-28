package io.github.stanis360.bunkerwerk.maschine;

import java.util.function.BiPredicate;
import java.util.function.IntSupplier;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.CompoundTag;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/** Mehrere Tanks. Von außen läuft es nur in die ersten {@code einlass} hinein und nur aus den übrigen heraus. */
public final class Tanks implements IFluidHandler {
    private final FluidStack[] tank;
    private final int einlass;
    private final IntSupplier fassung;
    private final BiPredicate<Integer, FluidStack> darf;
    private final Runnable geaendert;

    public Tanks(int einlass, int auslass, IntSupplier fassung, BiPredicate<Integer, FluidStack> darf, Runnable geaendert) {
        tank = new FluidStack[einlass + auslass];
        java.util.Arrays.fill(tank, FluidStack.EMPTY);
        this.einlass = einlass;
        this.fassung = fassung;
        this.darf = darf;
        this.geaendert = geaendert;
    }

    @Override
    public int getTanks() {
        return tank.length;
    }

    @Override
    public FluidStack getFluidInTank(int i) {
        return tank[i];
    }

    public void setzen(int i, FluidStack f) {
        tank[i] = f;
        geaendert.run();
    }

    @Override
    public int getTankCapacity(int i) {
        return fassung.getAsInt();
    }

    @Override
    public boolean isFluidValid(int i, FluidStack f) {
        return i < einlass && darf.test(i, f);
    }

    /** Füllt einen bestimmten Tank ohne Rückfrage und sagt, wie viel hineinging. */
    public int fuellen(int i, FluidStack f, boolean nurProbe) {
        if (f.isEmpty() || !tank[i].isEmpty() && !FluidStack.isSameFluidSameComponents(tank[i], f)) {
            return 0;
        }
        int n = Math.min(f.getAmount(), fassung.getAsInt() - tank[i].getAmount());
        if (n > 0 && !nurProbe) {
            setzen(i, f.copyWithAmount(tank[i].getAmount() + n));
        }
        return Math.max(0, n);
    }

    public void nehmen(int i, int n) {
        int rest = tank[i].getAmount() - n;
        setzen(i, rest <= 0 ? FluidStack.EMPTY : tank[i].copyWithAmount(rest));
    }

    @Override
    public int fill(FluidStack f, FluidAction a) {
        // Gleiches immer zu Gleichem, damit eine Flüssigkeit nicht beide Tanks belegt
        for (int i = 0; i < einlass; i++) {
            if (!tank[i].isEmpty() && FluidStack.isSameFluidSameComponents(tank[i], f)) {
                return fuellen(i, f, a.simulate());
            }
        }
        for (int i = 0; i < einlass; i++) {
            if (tank[i].isEmpty() && isFluidValid(i, f)) {
                return fuellen(i, f, a.simulate());
            }
        }
        return 0;
    }

    @Override
    public FluidStack drain(FluidStack f, FluidAction a) {
        for (int i = einlass; i < tank.length; i++) {
            if (FluidStack.isSameFluidSameComponents(tank[i], f)) {
                return ablassen(i, f.getAmount(), a);
            }
        }
        return FluidStack.EMPTY;
    }

    @Override
    public FluidStack drain(int n, FluidAction a) {
        for (int i = einlass; i < tank.length; i++) {
            if (!tank[i].isEmpty()) {
                return ablassen(i, n, a);
            }
        }
        return FluidStack.EMPTY;
    }

    private FluidStack ablassen(int i, int n, FluidAction a) {
        FluidStack f = tank[i].copyWithAmount(Math.min(n, tank[i].getAmount()));
        if (a.execute() && !f.isEmpty()) {
            nehmen(i, f.getAmount());
        }
        return f;
    }

    public ListTag speichern(HolderLookup.Provider p) {
        ListTag l = new ListTag();
        for (FluidStack f : tank) {
            l.add(f.saveOptional(p));
        }
        return l;
    }

    public void laden(ListTag l, HolderLookup.Provider p) {
        for (int i = 0; i < tank.length; i++) {
            tank[i] = i < l.size() ? FluidStack.parseOptional(p, (CompoundTag) l.get(i)) : FluidStack.EMPTY;
        }
    }
}
