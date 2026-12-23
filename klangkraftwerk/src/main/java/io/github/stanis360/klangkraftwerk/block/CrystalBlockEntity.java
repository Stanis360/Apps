package io.github.stanis360.klangkraftwerk.block;

import io.github.stanis360.klangkraftwerk.ModContent;
import io.github.stanis360.klangkraftwerk.logic.KlangMath;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.energy.IEnergyStorage;
import org.jetbrains.annotations.Nullable;

/** Wächst, solange das Klangherz spielt. Der Strom liegt im Herz, lässt sich aber an jedem Kristall abzapfen. */
public final class CrystalBlockEntity extends BlockEntity {
    /** In so vielen Schritten sieht man den Kristall wachsen. */
    private static final int GROWTH_STEPS = 12;

    private final EnergyPusher pusher = new EnergyPusher();
    @Nullable
    private BlockPos heartPos;
    private double growth;

    // Nur auf der Spielerseite: Farbe und Zeitpunkt des letzten Anschlags.
    private int toneColor = -1;
    private long ringingSince = -1000;

    private final IEnergyStorage energyOutput = new IEnergyStorage() {
        @Override
        public int receiveEnergy(int amount, boolean simulate) {
            return 0;
        }

        @Override
        public int extractEnergy(int amount, boolean simulate) {
            HeartBlockEntity heart = heart();
            return heart == null ? 0 : heart.energyOutput().extractEnergy(amount, simulate);
        }

        @Override
        public int getEnergyStored() {
            HeartBlockEntity heart = heart();
            return heart == null ? 0 : heart.energyOutput().getEnergyStored();
        }

        @Override
        public int getMaxEnergyStored() {
            HeartBlockEntity heart = heart();
            return heart == null ? 0 : heart.energyOutput().getMaxEnergyStored();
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

    public CrystalBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.CRYSTAL_ENTITY.get(), pos, state);
    }

    public int tier() {
        return ((CrystalBlock) getBlockState().getBlock()).tier;
    }

    void serverTick() {
        HeartBlockEntity heart = heart();
        if (heart != null) {
            pusher.push((ServerLevel) level, worldPosition, heart);
        }
    }

    @Nullable
    private HeartBlockEntity heart() {
        // Manche Mods versetzen Blöcke samt Daten, dann passt der gemerkte Ort nicht mehr.
        if (heartPos == null || level == null || !HeartBlockEntity.inRange(heartPos, worldPosition) || !level.isLoaded(heartPos)) {
            return null;
        }
        return level.getBlockEntity(heartPos) instanceof HeartBlockEntity heart ? heart : null;
    }

    /** Ein Kristall gehört immer nur zu einem Herz, und zwar zum nächsten. Bei gleichem Abstand bleibt er beim alten. */
    boolean claim(HeartBlockEntity heart) {
        HeartBlockEntity current = heart();
        if (current != null && current != heart
                && current.getBlockPos().distSqr(worldPosition) <= heart.getBlockPos().distSqr(worldPosition)) {
            return false;
        }
        if (!heart.getBlockPos().equals(heartPos)) {
            heartPos = heart.getBlockPos();
            setChanged();
        }
        return true;
    }

    boolean belongsTo(HeartBlockEntity heart) {
        return heart.getBlockPos().equals(heartPos);
    }

    void grow(double amount) {
        if (growth >= 1) {
            return;
        }
        int before = (int) (growth * GROWTH_STEPS);
        setGrowth(growth + amount);
        if (before != (int) (growth * GROWTH_STEPS) && level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /** 0 ist ein Keim, 1 ein reifer Kristall. */
    public double growth() {
        return growth;
    }

    public void setGrowth(double value) {
        growth = Mth.clamp(value, 0, 1);
        setChanged();
    }

    public double power() {
        return KlangMath.crystalPower(tier(), growth);
    }

    /** Auf der Spielerseite: Der Kristall wurde gerade angeschlagen. */
    public void ring(int color, long time) {
        toneColor = color;
        ringingSince = time;
    }

    /** Farbe des letzten Tons, -1 wenn er noch nie erklungen ist. */
    public int toneColor() {
        return toneColor;
    }

    public long ringingSince() {
        return ringingSince;
    }

    public IEnergyStorage energyOutput() {
        return energyOutput;
    }

    Component describe() {
        HeartBlockEntity heart = heart();
        if (heart == null) {
            return Component.translatable("message.klangkraftwerk.crystal.no_heart", HeartBlockEntity.RANGE);
        }
        if (!heart.plays(worldPosition)) {
            return Component.translatable("message.klangkraftwerk.crystal.surplus", heart.maxCrystals());
        }
        return Component.translatable(growth >= 1 ? "message.klangkraftwerk.crystal.ripe" : "message.klangkraftwerk.crystal",
                (int) (growth * 100), (int) Math.round(power()));
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putDouble("growth", growth);
        if (heartPos != null) {
            tag.putLong("heart", heartPos.asLong());
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        growth = Mth.clamp(tag.getDouble("growth"), 0, 1);
        heartPos = tag.contains("heart") ? BlockPos.of(tag.getLong("heart")) : null;
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
