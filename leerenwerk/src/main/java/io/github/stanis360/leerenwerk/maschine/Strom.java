package io.github.stanis360.leerenwerk.maschine;

import java.util.function.IntSupplier;
import net.neoforged.neoforge.energy.IEnergyStorage;

/** Stromspeicher mit veränderlicher Größe. */
public final class Strom implements IEnergyStorage {
    private final IntSupplier grenze;
    private final boolean nimmt;
    private final boolean gibt;
    private final Runnable geaendert;
    private int da;
    /** Laufende Summen für die Leitwarte: was hier entstand und was hier gearbeitet hat. Durchgereichter Strom zählt nicht. */
    private long erzeugt;
    private long verbraucht;

    public Strom(IntSupplier grenze, boolean nimmt, boolean gibt, Runnable geaendert) {
        this.grenze = grenze;
        this.nimmt = nimmt;
        this.gibt = gibt;
        this.geaendert = geaendert;
    }

    @Override
    public int receiveEnergy(int menge, boolean probe) {
        return nimmt ? hinein(menge, probe) : 0;
    }

    @Override
    public int extractEnergy(int menge, boolean probe) {
        return gibt ? heraus(menge, probe) : 0;
    }

    public int dazu(int menge, boolean probe) {
        int n = hinein(menge, probe);
        erzeugt += probe ? 0 : n;
        return n;
    }

    public int weg(int menge, boolean probe) {
        int n = heraus(menge, probe);
        verbraucht += probe ? 0 : n;
        return n;
    }

    public long erzeugt() {
        return erzeugt;
    }

    public long verbraucht() {
        return verbraucht;
    }

    private int hinein(int menge, boolean probe) {
        int n = Math.max(0, Math.min(menge, grenze.getAsInt() - da));
        if (!probe && n > 0) {
            da += n;
            geaendert.run();
        }
        return n;
    }

    private int heraus(int menge, boolean probe) {
        int n = Math.max(0, Math.min(menge, da));
        if (!probe && n > 0) {
            da -= n;
            geaendert.run();
        }
        return n;
    }

    public void setzen(int menge) {
        da = menge;
    }

    @Override
    public int getEnergyStored() {
        return da;
    }

    @Override
    public int getMaxEnergyStored() {
        return grenze.getAsInt();
    }

    @Override
    public boolean canExtract() {
        return gibt;
    }

    @Override
    public boolean canReceive() {
        return nimmt;
    }
}
