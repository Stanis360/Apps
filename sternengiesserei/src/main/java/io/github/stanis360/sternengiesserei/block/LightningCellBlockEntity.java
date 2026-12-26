package io.github.stanis360.sternengiesserei.block;

import io.github.stanis360.sternengiesserei.Content;
import io.github.stanis360.sternengiesserei.logic.FoundryMath;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;

/** Ein Teil eines Blitzspeichers. Er behält seinen Strom selbst, geladen und entladen wird immer die ganze Gruppe. */
public final class LightningCellBlockEntity extends BlockEntity {
    private static final int MAX_GROUP = 1024;
    /** Zählt hoch, sobald irgendwo ein Speicher dazukommt oder verschwindet. Dann suchen alle ihre Gruppe neu. */
    private static volatile int changes;

    private long energy;
    private List<LightningCellBlockEntity> group = List.of();
    private int groupFrom = -1;

    public LightningCellBlockEntity(BlockPos pos, BlockState state) {
        super(Content.CELL_ENTITY.get(), pos, state);
    }

    public long energy() {
        return energy;
    }

    public void setEnergy(long value) {
        energy = Math.clamp(value, 0, FoundryMath.CELL_CAPACITY);
        setChanged();
    }

    @Override
    public void onLoad() {
        super.onLoad();
        changes++;
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        changes++;
    }

    @Override
    public void clearRemoved() {
        super.clearRemoved();
        changes++;
    }

    /** Alle Speicher, die sich berühren, von unten nach oben. */
    public List<LightningCellBlockEntity> group() {
        if (groupFrom != changes) {
            int now = changes;
            List<LightningCellBlockEntity> found = new ArrayList<>();
            Set<BlockPos> seen = new HashSet<>(Set.of(worldPosition));
            ArrayDeque<LightningCellBlockEntity> open = new ArrayDeque<>(List.of(this));
            while (!open.isEmpty() && found.size() < MAX_GROUP) {
                LightningCellBlockEntity cell = open.poll();
                found.add(cell);
                for (Direction side : Direction.values()) {
                    BlockPos next = cell.worldPosition.relative(side);
                    if (seen.add(next) && level.isLoaded(next) && level.getBlockEntity(next) instanceof LightningCellBlockEntity near && !near.isRemoved()) {
                        open.add(near);
                    }
                }
            }
            found.sort(Comparator.comparing(cell -> cell.worldPosition));
            for (LightningCellBlockEntity cell : found) {
                // Eine Gruppe über der Obergrenze sucht jeder für sich, sonst gilt der Fund für alle.
                if (cell == this || found.size() < MAX_GROUP) {
                    cell.group = found;
                    cell.groupFrom = now;
                }
            }
        }
        return group;
    }

    public static long stored(List<LightningCellBlockEntity> group) {
        long sum = 0;
        for (LightningCellBlockEntity cell : group) {
            sum += cell.energy;
        }
        return sum;
    }

    private static int fill(List<LightningCellBlockEntity> group, int amount, boolean simulate) {
        int left = Math.max(0, amount);
        for (int i = 0; i < group.size() && left > 0; i++) {
            LightningCellBlockEntity cell = group.get(i);
            int part = (int) Math.min(left, FoundryMath.CELL_CAPACITY - cell.energy);
            if (part > 0) {
                left -= part;
                if (!simulate) {
                    cell.energy += part;
                    cell.setChanged();
                }
            }
        }
        return Math.max(0, amount) - left;
    }

    private static int drain(List<LightningCellBlockEntity> group, int amount, boolean simulate) {
        int left = Math.max(0, amount);
        for (int i = group.size() - 1; i >= 0 && left > 0; i--) {
            LightningCellBlockEntity cell = group.get(i);
            int part = (int) Math.min(left, cell.energy);
            if (part > 0) {
                left -= part;
                if (!simulate) {
                    cell.energy -= part;
                    cell.setChanged();
                }
            }
        }
        return Math.max(0, amount) - left;
    }

    void serverTick() {
        BlockState state = getBlockState();
        for (Direction side : Direction.values()) {
            if (!state.getValue(PipeBlock.PROPERTY_BY_DIRECTION.get(side))) {
                continue;
            }
            BlockPos next = worldPosition.relative(side);
            if (!level.isLoaded(next) || level.getBlockState(next).is(Content.CELL)) {
                continue;
            }
            IEnergyStorage target = level.getCapability(Capabilities.EnergyStorage.BLOCK, next, side.getOpposite());
            if (target != null && target.canReceive()) {
                int offered = drain(group(), Integer.MAX_VALUE, true);
                if (offered > 0) {
                    drain(group(), target.receiveEnergy(offered, false), false);
                }
            }
        }
        if (level.getGameTime() % 20 == 0) {
            int charge = energy == 0 ? 0 : 1 + (int) ((LightningCellBlock.FULL - 1) * (energy / (double) FoundryMath.CELL_CAPACITY));
            if (charge != state.getValue(LightningCellBlock.CHARGE)) {
                level.setBlock(worldPosition, state.setValue(LightningCellBlock.CHARGE, charge), 3);
            }
        }
    }

    public final IEnergyStorage storage = new IEnergyStorage() {
        @Override
        public int receiveEnergy(int amount, boolean simulate) {
            return fill(group(), amount, simulate);
        }

        @Override
        public int extractEnergy(int amount, boolean simulate) {
            return drain(group(), amount, simulate);
        }

        @Override
        public int getEnergyStored() {
            // Anteilig, denn die Schnittstelle kennt keine so großen Zahlen.
            List<LightningCellBlockEntity> all = group();
            return (int) ((double) stored(all) / (all.size() * FoundryMath.CELL_CAPACITY) * Integer.MAX_VALUE);
        }

        @Override
        public int getMaxEnergyStored() {
            return Integer.MAX_VALUE;
        }

        @Override
        public boolean canExtract() {
            return true;
        }

        @Override
        public boolean canReceive() {
            return true;
        }
    };

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putLong("energy", energy);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        energy = Math.clamp(tag.getLong("energy"), 0, FoundryMath.CELL_CAPACITY);
    }
}
