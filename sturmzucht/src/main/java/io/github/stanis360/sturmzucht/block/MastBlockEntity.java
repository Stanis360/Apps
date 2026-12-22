package io.github.stanis360.sturmzucht.block;

import io.github.stanis360.sturmzucht.ModContent;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.energy.IEnergyStorage;
import org.jetbrains.annotations.Nullable;

/** Fängt Blitze für den Kessel. Der Strom liegt im Kessel, lässt sich aber an jedem Mast abzapfen. */
public final class MastBlockEntity extends BlockEntity {
    private final EnergyPusher pusher = new EnergyPusher();
    @Nullable
    private BlockPos kettlePos;
    private long readyAt;
    private int caught;

    private final IEnergyStorage energyOutput = new IEnergyStorage() {
        @Override
        public int receiveEnergy(int amount, boolean simulate) {
            return 0;
        }

        @Override
        public int extractEnergy(int amount, boolean simulate) {
            KettleBlockEntity kettle = kettle();
            return kettle == null ? 0 : kettle.energyOutput().extractEnergy(amount, simulate);
        }

        @Override
        public int getEnergyStored() {
            KettleBlockEntity kettle = kettle();
            return kettle == null ? 0 : kettle.energyOutput().getEnergyStored();
        }

        @Override
        public int getMaxEnergyStored() {
            KettleBlockEntity kettle = kettle();
            return kettle == null ? 0 : kettle.energyOutput().getMaxEnergyStored();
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

    public MastBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.MAST_ENTITY.get(), pos, state);
    }

    public MastTier tier() {
        return ((MastBlock) getBlockState().getBlock()).tier;
    }

    void serverTick() {
        KettleBlockEntity kettle = kettle();
        if (kettle != null) {
            pusher.push((ServerLevel) level, worldPosition, kettle);
        }
    }

    @Nullable
    private KettleBlockEntity kettle() {
        // Manche Mods versetzen Blöcke samt Daten, dann passt der gemerkte Ort nicht mehr.
        if (kettlePos == null || level == null || !KettleBlockEntity.inRange(kettlePos, worldPosition) || !level.isLoaded(kettlePos)) {
            return null;
        }
        return level.getBlockEntity(kettlePos) instanceof KettleBlockEntity kettle ? kettle : null;
    }

    /** Ein Mast gehört immer nur zu einem Kessel, und zwar zum nächsten. Bei gleichem Abstand bleibt er beim alten. */
    boolean claim(KettleBlockEntity kettle) {
        KettleBlockEntity current = kettle();
        if (current != null && current != kettle
                && current.getBlockPos().distSqr(worldPosition) <= kettle.getBlockPos().distSqr(worldPosition)) {
            return false;
        }
        if (!kettle.getBlockPos().equals(kettlePos)) {
            kettlePos = kettle.getBlockPos();
            setChanged();
        }
        return true;
    }

    boolean belongsTo(KettleBlockEntity kettle) {
        return kettle.getBlockPos().equals(kettlePos);
    }

    boolean ready(long time) {
        return time >= readyAt;
    }

    void strike(long time) {
        readyAt = time + tier().cooldownTicks;
        caught++;
    }

    public int caught() {
        return caught;
    }

    public IEnergyStorage energyOutput() {
        return energyOutput;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (kettlePos != null) {
            tag.putLong("kettle", kettlePos.asLong());
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        kettlePos = tag.contains("kettle") ? BlockPos.of(tag.getLong("kettle")) : null;
    }

    public Component describe() {
        if (kettle() == null) {
            return Component.translatable("message.sturmzucht.mast.no_kettle", KettleBlockEntity.RANGE);
        }
        return Component.translatable("message.sturmzucht.mast", caught,
                String.format(Locale.GERMANY, "%,d", tier().maxPerStrike),
                String.format(Locale.GERMANY, "%.1f", 20.0 / tier().cooldownTicks));
    }
}
