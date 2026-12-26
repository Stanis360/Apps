package io.github.stanis360.sternengiesserei.block;

import io.github.stanis360.sternengiesserei.Content;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.jetbrains.annotations.Nullable;

/** Merkt sich nur, was gerade durchläuft, damit man es sieht. */
public final class ChannelBlockEntity extends BlockEntity {
    /** So lange glüht eine Rinne nach, wenn nichts mehr kommt. */
    private static final int AFTERGLOW = 10;

    private Fluid fluid = Fluids.EMPTY;
    @Nullable
    private Direction direction;
    private int drop;
    private long lastFlow;

    public ChannelBlockEntity(BlockPos pos, BlockState state) {
        super(Content.CHANNEL_ENTITY.get(), pos, state);
    }

    public Fluid fluid() {
        return fluid;
    }

    /** Wohin es fließt, null am Anfang der Rinne. */
    @Nullable
    public Direction direction() {
        return direction;
    }

    /** Wie viele Blöcke tief es hier nach unten fällt, 0 wenn gar nicht. */
    public int drop() {
        return drop;
    }

    boolean accepts(Fluid other) {
        return fluid == Fluids.EMPTY || fluid == other;
    }

    void flow(Fluid next, @Nullable Direction in, int down) {
        lastFlow = level.getGameTime();
        // Ein Abzweig nach unten bleibt sichtbar, auch wenn daneben noch etwas weiterfließt.
        int deepest = fluid == next ? Math.max(drop, down) : down;
        if (fluid != next || direction != in || drop != deepest) {
            fluid = next;
            direction = in;
            drop = deepest;
            sync();
        }
    }

    void serverTick() {
        if (fluid != Fluids.EMPTY && level.getGameTime() - lastFlow > AFTERGLOW) {
            fluid = Fluids.EMPTY;
            drop = 0;
            sync();
        }
    }

    private void sync() {
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
    }

    /** Rohre dürfen auch in eine Rinne gießen. */
    public IFluidHandler fluids(@Nullable Direction side) {
        return new IFluidHandler() {
            @Override
            public int getTanks() {
                return 1;
            }

            @Override
            public FluidStack getFluidInTank(int tank) {
                return FluidStack.EMPTY;
            }

            @Override
            public int getTankCapacity(int tank) {
                return 1000;
            }

            @Override
            public boolean isFluidValid(int tank, FluidStack stack) {
                return Content.metal(stack.getFluid()) != null;
            }

            @Override
            public int fill(FluidStack resource, FluidAction action) {
                return isFluidValid(0, resource) ? Flow.pour(level, worldPosition, resource, action.simulate()) : 0;
            }

            @Override
            public FluidStack drain(FluidStack resource, FluidAction action) {
                return FluidStack.EMPTY;
            }

            @Override
            public FluidStack drain(int maxDrain, FluidAction action) {
                return FluidStack.EMPTY;
            }
        };
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("fluid")) {
            fluid = BuiltInRegistries.FLUID.get(ResourceLocation.parse(tag.getString("fluid")));
            int side = tag.getInt("direction");
            direction = side < 0 ? null : Direction.from3DDataValue(side);
            drop = tag.getInt("drop");
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putString("fluid", BuiltInRegistries.FLUID.getKey(fluid).toString());
        tag.putInt("direction", direction == null ? -1 : direction.get3DDataValue());
        tag.putInt("drop", drop);
        return tag;
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
