package io.github.stanis360.himmelszentrale.screen;

import io.github.stanis360.himmelszentrale.ModContent;
import io.github.stanis360.himmelszentrale.hub.Hub;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Eine Tafel. Die oben links zeichnet das Bild für alle anderen und kennt darum die Größe. */
public final class ScreenBlockEntity extends BlockEntity {
    /** Beides 0 bei Tafeln, die nur zu einem größeren Bildschirm gehören. */
    private int width = 1;
    private int height = 1;
    private boolean alarm;

    public ScreenBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.SCREEN_ENTITY.get(), pos, state);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        Hub.screen(this, true);
    }

    @Override
    public void clearRemoved() {
        super.clearRemoved();
        Hub.screen(this, true);
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        Hub.screen(this, false);
    }

    @Override
    public void onChunkUnloaded() {
        super.onChunkUnloaded();
        Hub.screen(this, false);
    }

    public boolean isController() {
        return width > 0;
    }

    public int width() {
        return width;
    }

    public int height() {
        return height;
    }

    void setSize(int newWidth, int newHeight) {
        if (newWidth != width || newHeight != height) {
            width = newWidth;
            height = newHeight;
            setChanged();
            if (level instanceof ServerLevel server) {
                server.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
            }
        }
        updateSignal();
    }

    /** Ob gerade ein Redstone-Signal anliegt, weil etwas stillsteht. */
    public boolean isAlarm() {
        return alarm;
    }

    public void updateSignal() {
        Hub hub = Hub.get();
        boolean now = hub != null && hub.isAlarm();
        if (now != alarm && level instanceof ServerLevel server && server.isLoaded(worldPosition)) {
            alarm = now;
            server.updateNeighborsAt(worldPosition, getBlockState().getBlock());
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("width", width);
        tag.putInt("height", height);
        tag.putBoolean("alarm", alarm);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        width = Math.clamp(tag.getInt("width"), 0, 64);
        height = Math.clamp(tag.getInt("height"), 0, 64);
        alarm = tag.getBoolean("alarm");
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
