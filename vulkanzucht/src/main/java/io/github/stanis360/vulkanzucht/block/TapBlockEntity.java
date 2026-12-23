package io.github.stanis360.vulkanzucht.block;

import io.github.stanis360.vulkanzucht.ModContent;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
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

/** Turbine oder Lavakelch. Der Strom liegt im Kern, lässt sich aber hier abzapfen. */
public final class TapBlockEntity extends BlockEntity {
    /** So lange glüht ein Kelch nach einem Treffer. */
    private static final int GLOW_TICKS = 100;
    private static final float MAX_SPEED = 32;

    private final EnergyPusher pusher = new EnergyPusher();
    @Nullable
    private BlockPos corePos;
    private int caught;
    private long litUntil;
    /** Bei Turbinen: Auslastung in Prozent, danach dreht sich das Rad. */
    private int load;
    private float speed;
    private float angle;
    private float lastAngle;

    private final IEnergyStorage energyOutput = new IEnergyStorage() {
        @Override
        public int receiveEnergy(int amount, boolean simulate) {
            return 0;
        }

        @Override
        public int extractEnergy(int amount, boolean simulate) {
            CoreBlockEntity core = core();
            return core == null ? 0 : core.energyOutput().extractEnergy(amount, simulate);
        }

        @Override
        public int getEnergyStored() {
            CoreBlockEntity core = core();
            return core == null ? 0 : core.energyOutput().getEnergyStored();
        }

        @Override
        public int getMaxEnergyStored() {
            CoreBlockEntity core = core();
            return core == null ? 0 : core.energyOutput().getMaxEnergyStored();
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

    public TapBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.TAP_ENTITY.get(), pos, state);
    }

    /** Null bei einem Lavakelch. */
    @Nullable
    public TurbineTier tier() {
        return getBlockState().getBlock() instanceof TurbineBlock turbine ? turbine.tier : null;
    }

    void serverTick() {
        CoreBlockEntity core = core();
        if (core != null) {
            pusher.push((ServerLevel) level, worldPosition, core);
        }
        if (tier() == null) {
            boolean lit = level.getGameTime() < litUntil;
            if (getBlockState().getValue(BowlBlock.LIT) != lit) {
                level.setBlock(worldPosition, getBlockState().setValue(BowlBlock.LIT, lit), Block.UPDATE_CLIENTS);
            }
        } else if (core == null) {
            setLoad(0);
        }
    }

    void clientTick() {
        if (level == null || tier() == null) {
            return;
        }
        // Das Rad ist träge, es läuft langsam an und wieder aus.
        speed = Mth.lerp(0.05f, speed, load == 0 ? 0 : 6 + MAX_SPEED * load / 100f);
        lastAngle = angle;
        angle += speed;
        if (load > 0 && level.random.nextInt(100) < 25 + load / 2) {
            level.addParticle(ParticleTypes.CLOUD, worldPosition.getX() + 0.3 + level.random.nextDouble() * 0.4, worldPosition.getY() + 1.05,
                    worldPosition.getZ() + 0.3 + level.random.nextDouble() * 0.4, 0, 0.08 + load * 0.0012, 0);
        }
    }

    public float angle(float partialTick) {
        return Mth.lerp(partialTick, lastAngle, angle);
    }

    public int load() {
        return load;
    }

    void setLoad(int percent) {
        // Kleine Schwankungen sind nicht zu sehen und sparen Netzwerk.
        if (Math.abs(percent - load) >= 5 || percent != load && (percent == 0 || percent == 100 || load == 0)) {
            load = percent;
            if (level != null) {
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
            }
        }
    }

    void caughtBomb(long time) {
        caught++;
        litUntil = time + GLOW_TICKS;
        setChanged();
    }

    public int caught() {
        return caught;
    }

    @Nullable
    private CoreBlockEntity core() {
        // Manche Mods versetzen Blöcke samt Daten, dann passt der gemerkte Ort nicht mehr.
        if (corePos == null || level == null || !CoreBlockEntity.inRange(corePos, worldPosition) || !level.isLoaded(corePos)) {
            return null;
        }
        return level.getBlockEntity(corePos) instanceof CoreBlockEntity core ? core : null;
    }

    /** Gehört immer nur zum nächsten Kern. Bei gleichem Abstand bleibt es beim alten. */
    boolean claim(CoreBlockEntity core) {
        CoreBlockEntity current = core();
        if (current != null && current != core
                && current.getBlockPos().distSqr(worldPosition) <= core.getBlockPos().distSqr(worldPosition)) {
            return false;
        }
        if (!core.getBlockPos().equals(corePos)) {
            corePos = core.getBlockPos();
            setChanged();
        }
        return true;
    }

    boolean belongsTo(CoreBlockEntity core) {
        return core.getBlockPos().equals(corePos);
    }

    public IEnergyStorage energyOutput() {
        return energyOutput;
    }

    public Component describe() {
        if (core() == null) {
            return Component.translatable("message.vulkanzucht.no_core", CoreBlockEntity.RANGE);
        }
        TurbineTier tier = tier();
        return tier == null ? Component.translatable("message.vulkanzucht.bowl", caught)
                : Component.translatable("message.vulkanzucht.turbine", load, String.format(Locale.GERMANY, "%,d", tier.maxPerTick));
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (corePos != null) {
            tag.putLong("core", corePos.asLong());
        }
        tag.putInt("caught", caught);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        corePos = tag.contains("core") ? BlockPos.of(tag.getLong("core")) : null;
        caught = tag.getInt("caught");
        load = tag.getInt("load");
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = saveWithoutMetadata(registries);
        tag.putInt("load", load);
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
