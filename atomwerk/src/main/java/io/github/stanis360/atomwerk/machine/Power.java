package io.github.stanis360.atomwerk.machine;

import net.neoforged.neoforge.energy.EnergyStorage;

/** Nimmt Strom an, gibt keinen ab. */
public final class Power extends EnergyStorage {
    public static final int CAPACITY = 40_000;

    public Power() {
        super(CAPACITY, 20_000, 0);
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
