package io.github.stanis360.atomwerk.ring;

import io.github.stanis360.atomwerk.Content;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;

public final class TubeEntity extends RingNode {
    private int shut;

    public TubeEntity(BlockPos pos, BlockState state) {
        super(Content.TUBE_ENTITY.get(), pos, state);
    }

    public boolean shut(Direction side) {
        return (shut >> side.ordinal() & 1) != 0;
    }

    public void shut(Direction side, boolean value) {
        shut = value ? shut | 1 << side.ordinal() : shut & ~(1 << side.ordinal());
        setChanged();
        sync();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putByte("shut", (byte) shut);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        shut = tag.getByte("shut");
    }

    @Override
    protected void view(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putByte("shut", (byte) shut);
    }
}
