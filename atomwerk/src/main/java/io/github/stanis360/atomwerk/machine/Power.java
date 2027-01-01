package io.github.stanis360.atomwerk.machine;

import java.util.function.BooleanSupplier;
import net.neoforged.neoforge.energy.EnergyStorage;

/** Nimmt Strom an, gibt keinen ab. Der Speicher bleibt klein, damit er am Anfang nicht den ganzen Strom schluckt. */
public final class Power extends EnergyStorage {
    public static final int SMALL = 4_000;
    public static final int LARGE = 40_000;
    private final BooleanSupplier off;

    public Power(int capacity, BooleanSupplier off) {
        super(capacity, capacity, 0);
        this.off = off;
    }

    /** Ausgeschaltete Maschinen lassen den Strom für die anderen übrig. */
    @Override
    public int receiveEnergy(int amount, boolean simulate) {
        return off.getAsBoolean() ? 0 : super.receiveEnergy(amount, simulate);
    }

    public void set(int value) {
        energy = Math.max(0, Math.min(capacity, value));
    }

    public boolean use(int amount) {
        if (energy < amount) {
            return false;
        }
        energy -= amount;
        return true;
    }
}
