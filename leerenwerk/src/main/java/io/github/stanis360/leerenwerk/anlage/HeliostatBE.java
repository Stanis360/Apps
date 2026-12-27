package io.github.stanis360.leerenwerk.anlage;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** Ein Spiegel. Er merkt sich nur, welcher Spiegelturm ihn benutzt. */
public final class HeliostatBE extends BlockEntity {
    @Nullable
    private BlockPos turm;

    public HeliostatBE(BlockPos pos, BlockState state) {
        super(Anlagen.BE.get("heliostat").get(), pos, state);
    }

    /** Der Turm, wenn es ihn noch gibt. */
    @Nullable
    public BlockPos turm() {
        return turm != null && level != null && level.isLoaded(turm) && !(level.getBlockEntity(turm) instanceof SpiegelturmBE) ? null : turm;
    }

    public void turm(@Nullable BlockPos neu) {
        if (!java.util.Objects.equals(turm, neu)) {
            turm = neu;
            setChanged();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
        }
    }

    public boolean himmel() {
        return level.canSeeSky(worldPosition.above());
    }

    @Override
    protected void saveAdditional(CompoundTag t, HolderLookup.Provider p) {
        super.saveAdditional(t, p);
        if (turm != null) {
            t.put("turm", NbtUtils.writeBlockPos(turm));
        }
    }

    @Override
    protected void loadAdditional(CompoundTag t, HolderLookup.Provider p) {
        super.loadAdditional(t, p);
        turm = NbtUtils.readBlockPos(t, "turm").orElse(null);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider p) {
        return saveCustomOnly(p);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void onDataPacket(net.minecraft.network.Connection c, ClientboundBlockEntityDataPacket paket, HolderLookup.Provider p) {
        loadCustomOnly(paket.getTag(), p);
    }
}
