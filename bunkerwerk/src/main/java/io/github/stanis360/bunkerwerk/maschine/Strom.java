package io.github.stanis360.bunkerwerk.maschine;

import java.util.function.LongSupplier;
import net.neoforged.neoforge.energy.IEnergyStorage;

/** Stromspeicher in FE. Er rechnet mit long, weil der große Akku über zwei Milliarden fasst. */
public final class Strom {
    private final LongSupplier fassung;
    private final Runnable geaendert;
    private long menge;
    /** Zum Aufladen von außen. */
    public final IEnergyStorage einlass = new Seite(true, false);
    /** Zum Entnehmen von außen. */
    public final IEnergyStorage auslass = new Seite(false, true);
    public final IEnergyStorage beides = new Seite(true, true);

    public Strom(LongSupplier fassung, Runnable geaendert) {
        this.fassung = fassung;
        this.geaendert = geaendert;
    }

    public long menge() {
        return menge;
    }

    public long fassung() {
        return fassung.getAsLong();
    }

    public long platz() {
        return Math.max(0, fassung() - menge);
    }

    public void setzen(long n) {
        menge = Math.max(0, n);
    }

    public long laden(long n, boolean nurProbe) {
        n = Math.clamp(n, 0, platz());
        if (!nurProbe && n > 0) {
            menge += n;
            geaendert.run();
        }
        return n;
    }

    public long nehmen(long n, boolean nurProbe) {
        n = Math.clamp(n, 0, menge);
        if (!nurProbe && n > 0) {
            menge -= n;
            geaendert.run();
        }
        return n;
    }

    private final class Seite implements IEnergyStorage {
        private final boolean rein;
        private final boolean raus;

        Seite(boolean rein, boolean raus) {
            this.rein = rein;
            this.raus = raus;
        }

        @Override
        public int receiveEnergy(int n, boolean nurProbe) {
            return rein ? (int) laden(n, nurProbe) : 0;
        }

        @Override
        public int extractEnergy(int n, boolean nurProbe) {
            return raus ? (int) nehmen(n, nurProbe) : 0;
        }

        @Override
        public int getEnergyStored() {
            return (int) Math.min(Integer.MAX_VALUE, menge);
        }

        @Override
        public int getMaxEnergyStored() {
            return (int) Math.min(Integer.MAX_VALUE, fassung());
        }

        @Override
        public boolean canExtract() {
            return raus;
        }

        @Override
        public boolean canReceive() {
            return rein;
        }
    }
}
