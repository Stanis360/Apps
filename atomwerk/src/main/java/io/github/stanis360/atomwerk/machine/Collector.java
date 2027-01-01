package io.github.stanis360.atomwerk.machine;

import io.github.stanis360.atomwerk.Content;
import io.github.stanis360.atomwerk.Element;
import io.github.stanis360.atomwerk.hall.Overview;
import io.github.stanis360.atomwerk.hall.Remote;
import io.github.stanis360.atomwerk.recipe.Atoms;
import io.github.stanis360.atomwerk.ring.Ring;
import io.github.stanis360.atomwerk.ring.Rings;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Luftsammler und Solepumpe. Sie geben nur etwas ab, wenn jemand am Ring es braucht, und tauschen es gegen Überschuss. */
public final class Collector extends BlockEntity implements Ticks, Remote {
    public static final int USE = 10;
    private static final int TIME = 20;
    public static final Atoms AIR = Atoms.of(Map.of(Element.N, 240, Element.O, 90, Element.H, 70));
    public static final Atoms BRINE = Atoms.of(Map.of(Element.H, 140, Element.O, 70, Element.NA, 70, Element.CL, 90, Element.LI, 15, Element.F, 15));
    public final Power power = new Power(Power.SMALL, this::off);
    private Status status = Status.NO_RING;
    private int progress;
    private boolean off;

    public Collector(BlockPos pos, BlockState state) {
        super(Content.COLLECTOR.get(), pos, state);
    }

    @Override
    public Status status() {
        return status;
    }

    @Override
    public boolean off() {
        return off;
    }

    @Override
    public void off(boolean off) {
        this.off = off;
        setChanged();
    }

    @Override
    public int use() {
        return USE;
    }

    @Override
    public void onLoad() {
        super.onLoad();
        Overview.add(this);
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        Overview.remove(this);
    }

    public Atoms atoms() {
        return ((MachineBlock) getBlockState().getBlock()).kind == Kind.SOLEPUMPE ? BRINE : AIR;
    }

    @Override
    public void tick() {
        Status before = status;
        status = off ? Status.OFF : work((ServerLevel) level);
        if (before != status) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
        }
    }

    private Status work(ServerLevel level) {
        Ring ring = null;
        for (Direction side : Direction.values()) {
            ring = ring == null ? Rings.beside(level, worldPosition, side) : ring;
        }
        if (ring == null) {
            return Status.NO_RING;
        }
        if (atoms() == BRINE && !level.getFluidState(worldPosition.below()).is(FluidTags.WATER)) {
            return Status.NO_WATER;
        }
        boolean needed = false;
        for (Element e : Element.ALL) {
            needed |= atoms().get(e) > 0 && ring.missing(e);
        }
        if (!needed) {
            return Status.NOBODY;
        }
        if (ring.room() + ring.excess() < atoms().total) {
            return Status.WAITS;
        }
        if (!power.use(USE)) {
            return Status.NO_POWER;
        }
        if (++progress >= TIME) {
            progress = 0;
            ring.takeExcess(Math.max(0, atoms().total - ring.room()));
            ring.add(atoms(), level.getGameTime());
        }
        setChanged();
        return Status.RUNS;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("power", power.getEnergyStored());
        tag.putBoolean("off", off);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        power.set(tag.getInt("power"));
        off = tag.getBoolean("off");
        if (tag.contains("status")) {
            status = Status.ALL[tag.getByte("status")];
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = saveCustomOnly(registries);
        tag.putByte("status", (byte) status.ordinal());
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
