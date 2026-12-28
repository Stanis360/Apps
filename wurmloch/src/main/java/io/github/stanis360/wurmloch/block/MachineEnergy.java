package io.github.stanis360.wurmloch.block;

import io.github.stanis360.wurmloch.Kind;
import net.neoforged.neoforge.energy.IEnergyStorage;

/** Stromspeicher, dessen Größe mit der Stufe wächst. */
public final class MachineEnergy implements IEnergyStorage {
    private final Machine machine;
    int stored;

    MachineEnergy(Machine machine) {
        this.machine = machine;
    }

    @Override
    public int receiveEnergy(int amount, boolean simulate) {
        return machine.kind.power == Kind.Power.USES ? add(amount, simulate) : 0;
    }

    int add(long amount, boolean simulate) {
        int taken = (int) Math.max(0, Math.min(amount, getMaxEnergyStored() - stored));
        if (!simulate && taken > 0) {
            stored += taken;
            machine.setChanged();
        }
        return taken;
    }

    @Override
    public int extractEnergy(int amount, boolean simulate) {
        return machine.kind.power == Kind.Power.MAKES ? take(amount, simulate) : 0;
    }

    int take(int amount, boolean simulate) {
        int given = Math.max(0, Math.min(amount, stored));
        if (!simulate && given > 0) {
            stored -= given;
            machine.setChanged();
        }
        return given;
    }

    @Override
    public int getEnergyStored() {
        return stored;
    }

    @Override
    public int getMaxEnergyStored() {
        return machine.energyCapacity();
    }

    @Override
    public boolean canExtract() {
        return machine.kind.power == Kind.Power.MAKES;
    }

    @Override
    public boolean canReceive() {
        return machine.kind.power == Kind.Power.USES;
    }
}
