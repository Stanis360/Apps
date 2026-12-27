package io.github.stanis360.leerenwerk.maschine;

import java.util.function.IntSupplier;
import java.util.function.Predicate;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/** Mehrere Tanks, jede Flüssigkeit belegt höchstens einen. */
public final class Tanks implements IFluidHandler {
    private final FluidStack[] inhalt;
    private final IntSupplier grenze;
    private final Predicate<Fluid> erlaubt;
    private final Runnable geaendert;

    public Tanks(int anzahl, IntSupplier grenze, Predicate<Fluid> erlaubt, Runnable geaendert) {
        inhalt = new FluidStack[anzahl];
        java.util.Arrays.fill(inhalt, FluidStack.EMPTY);
        this.grenze = grenze;
        this.erlaubt = erlaubt;
        this.geaendert = geaendert;
    }

    @Override
    public int getTanks() {
        return inhalt.length;
    }

    @Override
    public FluidStack getFluidInTank(int tank) {
        return inhalt[tank];
    }

    @Override
    public int getTankCapacity(int tank) {
        return grenze.getAsInt();
    }

    @Override
    public boolean isFluidValid(int tank, FluidStack stack) {
        return erlaubt.test(stack.getFluid());
    }

    public int menge(Fluid fluid) {
        for (FluidStack f : inhalt) {
            if (!f.isEmpty() && f.getFluid() == fluid) {
                return f.getAmount();
            }
        }
        return 0;
    }

    @Override
    public int fill(FluidStack was, FluidAction aktion) {
        return was.isEmpty() || !erlaubt.test(was.getFluid()) ? 0 : dazu(was, aktion.simulate());
    }

    public int dazu(FluidStack was, boolean probeweise) {
        int ziel = -1;
        for (int i = 0; i < inhalt.length; i++) {
            if (!inhalt[i].isEmpty() && FluidStack.isSameFluidSameComponents(inhalt[i], was)) {
                ziel = i;
                break;
            }
            if (inhalt[i].isEmpty() && ziel < 0) {
                ziel = i;
            }
        }
        if (ziel < 0) {
            return 0;
        }
        int n = Math.min(was.getAmount(), grenze.getAsInt() - inhalt[ziel].getAmount());
        if (n > 0 && !probeweise) {
            inhalt[ziel] = was.copyWithAmount(inhalt[ziel].getAmount() + n);
            geaendert.run();
        }
        return Math.max(0, n);
    }

    @Override
    public FluidStack drain(FluidStack was, FluidAction aktion) {
        for (int i = 0; i < inhalt.length; i++) {
            if (!inhalt[i].isEmpty() && FluidStack.isSameFluidSameComponents(inhalt[i], was)) {
                return heraus(i, was.getAmount(), aktion.simulate());
            }
        }
        return FluidStack.EMPTY;
    }

    @Override
    public FluidStack drain(int menge, FluidAction aktion) {
        for (int i = 0; i < inhalt.length; i++) {
            if (!inhalt[i].isEmpty()) {
                return heraus(i, menge, aktion.simulate());
            }
        }
        return FluidStack.EMPTY;
    }

    private FluidStack heraus(int i, int menge, boolean probeweise) {
        int n = Math.min(menge, inhalt[i].getAmount());
        FluidStack aus = inhalt[i].copyWithAmount(n);
        if (!probeweise && n > 0) {
            inhalt[i] = n == inhalt[i].getAmount() ? FluidStack.EMPTY : inhalt[i].copyWithAmount(inhalt[i].getAmount() - n);
            geaendert.run();
        }
        return aus;
    }

    public void leeren(int i) {
        inhalt[i] = FluidStack.EMPTY;
        geaendert.run();
    }

    public CompoundTag speichern(HolderLookup.Provider p) {
        CompoundTag t = new CompoundTag();
        for (int i = 0; i < inhalt.length; i++) {
            t.put("t" + i, inhalt[i].saveOptional(p));
        }
        return t;
    }

    public void laden(HolderLookup.Provider p, CompoundTag t) {
        for (int i = 0; i < inhalt.length; i++) {
            inhalt[i] = FluidStack.parseOptional(p, t.getCompound("t" + i));
        }
    }
}
