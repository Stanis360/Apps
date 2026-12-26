package io.github.stanis360.sternengiesserei.block;

import io.github.stanis360.sternengiesserei.Content;
import io.github.stanis360.sternengiesserei.logic.FoundryMath;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.energy.IEnergyStorage;

/** Sammelt Strom und gibt ihn auf einen Schlag an den Guss daneben ab. */
public final class LightningCoilBlockEntity extends BlockEntity {
    private long energy;
    private long lastFlash;

    /** Nur für die Anzeige: wann und wohin zuletzt ein Blitz übersprang. */
    public long flashTime = Long.MIN_VALUE / 2;
    public Direction flashSide = Direction.UP;

    public LightningCoilBlockEntity(BlockPos pos, BlockState state) {
        super(Content.COIL_ENTITY.get(), pos, state);
    }

    public long energy() {
        return energy;
    }

    void serverTick() {
        boolean charged = energy >= FoundryMath.surge(FoundryMath.INGOT);
        if (level.getGameTime() % 10 == 0 && charged != getBlockState().getValue(LightningCoilBlock.LIT)) {
            level.setBlock(worldPosition, getBlockState().setValue(LightningCoilBlock.LIT, charged), 3);
        }
    }

    /** Gibt bis zu {@code wanted} FE ab. {@code towards} zeigt zum Guss. */
    public long discharge(long wanted, Direction towards) {
        long given = Math.min(wanted, energy);
        if (given > 0) {
            energy -= given;
            setChanged();
            long time = level.getGameTime();
            if (time - lastFlash >= 5) {
                lastFlash = time;
                level.blockEvent(worldPosition, getBlockState().getBlock(), 1, towards.ordinal());
                level.playSound(null, worldPosition, SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.BLOCKS, 0.12f, 1.8f);
            }
        }
        return given;
    }

    @Override
    public boolean triggerEvent(int id, int side) {
        if (id != 1) {
            return super.triggerEvent(id, side);
        }
        flashTime = level.getGameTime();
        flashSide = Direction.from3DDataValue(side);
        return true;
    }

    public final IEnergyStorage input = new IEnergyStorage() {
        @Override
        public int receiveEnergy(int amount, boolean simulate) {
            int taken = (int) Math.clamp(FoundryMath.COIL_CAPACITY - energy, 0, Math.max(0, amount));
            if (!simulate && taken > 0) {
                energy += taken;
                setChanged();
            }
            return taken;
        }

        @Override
        public int extractEnergy(int amount, boolean simulate) {
            return 0;
        }

        @Override
        public int getEnergyStored() {
            return (int) energy;
        }

        @Override
        public int getMaxEnergyStored() {
            return FoundryMath.COIL_CAPACITY;
        }

        @Override
        public boolean canExtract() {
            return false;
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
        energy = Math.clamp(tag.getLong("energy"), 0, FoundryMath.COIL_CAPACITY);
    }
}
