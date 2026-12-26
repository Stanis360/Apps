package io.github.stanis360.miniplanet.block;

import io.github.stanis360.miniplanet.ModContent;
import io.github.stanis360.miniplanet.PlanetConfig;
import io.github.stanis360.miniplanet.logic.OrbitMath;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;

/** Klappbare Platten um den Planeten machen aus seiner Hitze Strom. Je weiter zu, desto weniger kommen die Laser durch. */
public final class ShellBlockEntity extends MachineBlockEntity {
    public static final int PLATE_SLOTS = 4;
    public static final int COOLER_SLOT = PLATE_SLOTS;
    public static final int MAX_COOLERS = 4;
    public static final int CAPACITY = 200_000_000;

    public enum Status { NO_PLANET, OCCUPIED, TOO_SMALL, NO_PLATES, NO_MASS, RUNNING, OVERHEATED }

    private int closed = 50;
    private double temperature;
    private int energy;
    private int perTick;
    private Status status = Status.NO_PLANET;

    private final IEnergyStorage output = new IEnergyStorage() {
        @Override
        public int receiveEnergy(int amount, boolean simulate) {
            return 0;
        }

        @Override
        public int extractEnergy(int amount, boolean simulate) {
            int taken = Math.max(0, Math.min(amount, energy));
            if (!simulate && taken > 0) {
                energy -= taken;
                setChanged();
            }
            return taken;
        }

        @Override
        public int getEnergyStored() {
            return energy;
        }

        @Override
        public int getMaxEnergyStored() {
            return CAPACITY;
        }

        @Override
        public boolean canExtract() {
            return true;
        }

        @Override
        public boolean canReceive() {
            return false;
        }
    };

    public ShellBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.SHELL_ENTITY.get(), pos, state, PLATE_SLOTS + 1, 0);
    }

    @Override
    protected boolean accepts(int slot, ItemStack stack) {
        return stack.is(slot == COOLER_SLOT ? ModContent.COOLER : ModContent.PLATES.get(slot));
    }

    @Override
    protected int limit(int slot) {
        return slot == COOLER_SLOT ? MAX_COOLERS : OrbitMath.SHELL_PLATES;
    }

    @Override
    public void setSlider(int value) {
        closed = Math.clamp(value, 0, 100);
        setChanged();
    }

    @Override
    protected void work(ServerLevel server, long time) {
        AnchorBlockEntity anchor = anchor(server);
        if (time % 20 == 0) {
            perTick = anchor == null ? 0 : update(anchor, time);
            if (anchor == null) {
                status = Status.NO_PLANET;
            }
        }
        if (perTick > 0) {
            energy = (int) Math.min(CAPACITY, (long) energy + perTick);
            setChanged();
        }
        if (energy > 0) {
            pushEnergy(server, anchor);
        }
    }

    /** Berechnet Temperatur, Verbrauch und Leistung für die nächste Sekunde. */
    private int update(AnchorBlockEntity anchor, long time) {
        if (!anchor.isShellFree(worldPosition, time)) {
            status = Status.OCCUPIED;
            return 0;
        }
        double cover = OrbitMath.shellCover(plates(), closed);
        anchor.setShellCover(worldPosition, cover, time + 30);
        temperature += (OrbitMath.shellTargetHeat(cover, anchor.grownHeat(), items.getStackInSlot(COOLER_SLOT).getCount()) - temperature) * 0.08;
        setChanged();
        if (plates() == 0) {
            status = Status.NO_PLATES;
            return 0;
        }
        if (anchor.isNova() || anchor.grownCells() < anchor.cellCount() / 2) {
            status = Status.TOO_SMALL;
            return 0;
        }
        if (!anchor.takeMass(OrbitMath.shellMassPerSecond(cover, anchor.coreTier()))) {
            status = Status.NO_MASS;
            return 0;
        }
        // Erst deutlich unter der Grenze wieder normal, sonst springt der Zustand jede Sekunde hin und her.
        boolean overheated = temperature >= OrbitMath.OVERHEAT - (status == Status.OVERHEATED ? 7 : 0);
        status = overheated ? Status.OVERHEATED : Status.RUNNING;
        double power = OrbitMath.shellPower(plateCounts(), closed, anchor.grownHeat(), anchor.coreTier(), anchor.nova(), overheated);
        return (int) Math.min(CAPACITY, power * PlanetConfig.SHELL_POWER.get());
    }

    private void pushEnergy(ServerLevel server, AnchorBlockEntity anchor) {
        if (anchor != null) {
            energy -= anchor.energyInput().receiveEnergy(energy, false);
        }
        for (Direction side : Direction.values()) {
            BlockPos pos = worldPosition.relative(side);
            if (energy <= 0 || !server.isLoaded(pos)) {
                continue;
            }
            IEnergyStorage target = server.getCapability(Capabilities.EnergyStorage.BLOCK, pos, side.getOpposite());
            if (target != null && target.canReceive()) {
                energy -= target.receiveEnergy(energy, false);
            }
        }
    }

    public int[] plateCounts() {
        int[] counts = new int[PLATE_SLOTS];
        for (int i = 0; i < PLATE_SLOTS; i++) {
            counts[i] = items.getStackInSlot(i).getCount();
        }
        return counts;
    }

    public int plates() {
        int sum = 0;
        for (int count : plateCounts()) {
            sum += count;
        }
        return Math.min(OrbitMath.SHELL_PLATES, sum);
    }

    public int closed() {
        return closed;
    }

    public double temperature() {
        return temperature;
    }

    public int energy() {
        return energy;
    }

    public int perTick() {
        return perTick;
    }

    public Status status() {
        return status;
    }

    public IEnergyStorage energyOutput() {
        return output;
    }

    @Override
    protected void writeKept(CompoundTag tag) {
        if (energy > 0) {
            tag.putInt("energy", energy);
        }
    }

    @Override
    protected void readKept(CompoundTag tag) {
        energy = tag.getInt("energy");
    }

    @Override
    protected int clientHash() {
        return java.util.Objects.hash(closed, (int) temperature, energy, perTick, status, anchorPos(),
                java.util.Arrays.hashCode(plateCounts()));
    }

    @Override
    protected void writeState(CompoundTag tag) {
        tag.putInt("closed", closed);
        tag.putDouble("temperature", temperature);
        tag.putInt("energy", energy);
        tag.putInt("per_tick", perTick);
        tag.putInt("status", status.ordinal());
    }

    @Override
    protected void readState(CompoundTag tag) {
        closed = tag.contains("closed") ? tag.getInt("closed") : 50;
        temperature = tag.getDouble("temperature");
        energy = tag.getInt("energy");
        perTick = tag.getInt("per_tick");
        status = Status.values()[Math.clamp(tag.getInt("status"), 0, Status.values().length - 1)];
    }
}
