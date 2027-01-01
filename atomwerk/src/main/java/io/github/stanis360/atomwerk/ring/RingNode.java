package io.github.stanis360.atomwerk.ring;

import io.github.stanis360.atomwerk.Element;
import java.util.Arrays;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** Ein Stück Ring. Solange kein Ring gebildet ist, hält es seinen Anteil am Inhalt selbst. */
public abstract class RingNode extends BlockEntity {
    int[] share = new int[Element.COUNT];
    @Nullable
    Ring ring;
    /** Für das Bild: woher und wohin die Atome laufen, die Stelle im Ring und welche Elemente darin sind. */
    private byte from = -1;
    private byte to = -1;
    private int place;
    private boolean moving;
    private byte[] mix = {};

    protected RingNode(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Nullable
    public Ring ring() {
        return ring;
    }

    public int from() {
        return from;
    }

    public int to() {
        return to;
    }

    public int place() {
        return place;
    }

    public boolean moving() {
        return moving;
    }

    public byte[] mix() {
        return mix;
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level instanceof ServerLevel server && ring == null) {
            Rings.of(server).add(this);
            Rings.touch(server, worldPosition);
        }
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (level instanceof ServerLevel server) {
            if (ring != null) {
                ring.dissolve();
            }
            Rings.of(server).remove(this);
        }
    }

    void look(int from, int to, int place, boolean moving, byte[] mix) {
        if (this.from != from || this.to != to || this.place != place || this.moving != moving || !Arrays.equals(this.mix, mix)) {
            this.from = (byte) from;
            this.to = (byte) to;
            this.place = place;
            this.moving = moving;
            this.mix = mix;
            sync();
        }
    }

    protected void sync() {
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        int[] now = ring == null ? share : ring.shareOf(this);
        if (Arrays.stream(now).anyMatch(n -> n > 0)) {
            CompoundTag atoms = new CompoundTag();
            for (Element e : Element.ALL) {
                if (now[e.ordinal()] > 0) {
                    atoms.putInt(e.getSerializedName(), now[e.ordinal()]);
                }
            }
            tag.put("atoms", atoms);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        share = new int[Element.COUNT];
        CompoundTag atoms = tag.getCompound("atoms");
        for (Element e : Element.ALL) {
            share[e.ordinal()] = Math.max(0, atoms.getInt(e.getSerializedName()));
        }
        if (tag.contains("mix")) {
            from = tag.getByte("from");
            to = tag.getByte("to");
            place = tag.getInt("place");
            moving = tag.getBoolean("moving");
            mix = tag.getByteArray("mix");
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        view(tag, registries);
        tag.putByte("from", from);
        tag.putByte("to", to);
        tag.putInt("place", place);
        tag.putBoolean("moving", moving);
        tag.putByteArray("mix", mix);
        return tag;
    }

    /** Was der Client zusätzlich sehen soll. */
    protected void view(CompoundTag tag, HolderLookup.Provider registries) {}

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
