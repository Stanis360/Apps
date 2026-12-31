package io.github.stanis360.stahlhimmel.block;

import io.github.stanis360.stahlhimmel.Kind;
import net.neoforged.neoforge.energy.IEnergyStorage;

/** Stromspeicher, dessen Größe mit der Stufe wächst. Ein Kabel oder Generator unter der Stufe der Maschine kommt nicht an. */
public final class MachineEnergy implements IEnergyStorage {
    private final Machine machine;
    int stored;
    /** Wann zuletzt zu schwacher Strom anlag. */
    private long refused = Long.MIN_VALUE / 2;

    MachineEnergy(Machine machine) {
        this.machine = machine;
    }

    /** Ob Strom dieser Stufe für die Maschine reicht. Bei Generatoren immer. */
    public boolean carries(int tier) {
        if (machine.kind.power != Kind.Power.USES || tier >= machine.tier) {
            return true;
        }
        refused = machine.getLevel().getGameTime();
        return false;
    }

    boolean weak() {
        return machine.getLevel().getGameTime() - refused < 60;
    }

    @Override
    public int receiveEnergy(int amount, boolean simulate) {
        if (machine.kind.power != Kind.Power.USES) {
            return 0;
        }
        int taken = Math.max(0, Math.min(amount, getMaxEnergyStored() - stored));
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
