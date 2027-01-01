package io.github.stanis360.bunkerwerk.leitung;

import io.github.stanis360.bunkerwerk.anlage.AnlagenRegister;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

/** Merkt sich nur, wie die sechs Enden eingestellt sind. Tickt nicht. Was fremde Blöcke hineinschieben, verteilt das Netz sofort weiter. */
public final class LeitungBE extends BlockEntity {
    private final Modus[] modus = new Modus[6];

    public LeitungBE(BlockPos pos, BlockState state) {
        super(AnlagenRegister.LEITUNG_BE.get(), pos, state);
        java.util.Arrays.fill(modus, Modus.AUTO);
    }

    public Modus modus(Direction d) {
        return modus[d.get3DDataValue()];
    }

    public void modus(Direction d, Modus m) {
        modus[d.get3DDataValue()] = m;
        setChanged();
        if (level != null && !level.isClientSide) {
            LeitungBlock.anpassen(level, this);
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
            Leitungen.geaendert(this);
        }
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (!level.isClientSide) {
            Leitungen.dazu(this);
        }
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (level != null && !level.isClientSide) {
            Leitungen.weg(this);
        }
    }

    @Override
    public void onChunkUnloaded() {
        super.onChunkUnloaded();
        if (level != null && !level.isClientSide) {
            Leitungen.weg(this);
        }
    }

    // ------------------------------------------------------------ Was andere hineinschieben

    @Nullable
    private LeitungsNetz offen(@Nullable Direction von) {
        return level == null || level.isClientSide || von != null && (modus(von) == Modus.ZU || modus(von) == Modus.HINEIN) ? null : Leitungen.netz(this);
    }

    private BlockPos nachbar(@Nullable Direction von) {
        return von == null ? worldPosition : worldPosition.relative(von);
    }

    public IItemHandler items(@Nullable Direction von) {
        return new IItemHandler() {
            @Override
            public int getSlots() {
                return 1;
            }

            @Override
            public ItemStack getStackInSlot(int i) {
                return ItemStack.EMPTY;
            }

            @Override
            public ItemStack insertItem(int i, ItemStack s, boolean nurProbe) {
                LeitungsNetz n = offen(von);
                return n == null || s.isEmpty() ? s : n.verteilen(s, nachbar(von), nurProbe);
            }

            @Override
            public ItemStack extractItem(int i, int n, boolean nurProbe) {
                return ItemStack.EMPTY;
            }

            @Override
            public int getSlotLimit(int i) {
                return 64;
            }

            @Override
            public boolean isItemValid(int i, ItemStack s) {
                return true;
            }
        };
    }

    public IFluidHandler fluide(@Nullable Direction von) {
        return new IFluidHandler() {
            @Override
            public int getTanks() {
                return 1;
            }

            @Override
            public FluidStack getFluidInTank(int i) {
                return FluidStack.EMPTY;
            }

            @Override
            public int getTankCapacity(int i) {
                return LeitungsNetz.SCHLUCK;
            }

            @Override
            public boolean isFluidValid(int i, FluidStack f) {
                return true;
            }

            @Override
            public int fill(FluidStack f, FluidAction a) {
                LeitungsNetz n = offen(von);
                return n == null || f.isEmpty() ? 0 : n.verteilen(f, nachbar(von), a);
            }

            @Override
            public FluidStack drain(FluidStack f, FluidAction a) {
                return FluidStack.EMPTY;
            }

            @Override
            public FluidStack drain(int n, FluidAction a) {
                return FluidStack.EMPTY;
            }
        };
    }

    public IEnergyStorage strom(@Nullable Direction von) {
        return new IEnergyStorage() {
            @Override
            public int receiveEnergy(int fe, boolean nurProbe) {
                LeitungsNetz n = offen(von);
                return n == null ? 0 : n.verteilen(fe, nachbar(von), nurProbe);
            }

            @Override
            public int extractEnergy(int n, boolean nurProbe) {
                return 0;
            }

            @Override
            public int getEnergyStored() {
                return 0;
            }

            @Override
            public int getMaxEnergyStored() {
                return Integer.MAX_VALUE;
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
    }

    // ------------------------------------------------------------ Speichern

    private void schreiben(CompoundTag t) {
        byte[] b = new byte[6];
        for (int i = 0; i < 6; i++) {
            b[i] = (byte) modus[i].ordinal();
        }
        t.putByteArray("modus", b);
    }

    @Override
    protected void saveAdditional(CompoundTag t, HolderLookup.Provider p) {
        super.saveAdditional(t, p);
        schreiben(t);
    }

    @Override
    protected void loadAdditional(CompoundTag t, HolderLookup.Provider p) {
        super.loadAdditional(t, p);
        byte[] b = t.getByteArray("modus");
        for (int i = 0; i < 6; i++) {
            modus[i] = i < b.length ? Modus.values()[Math.clamp(b[i], 0, 3)] : Modus.AUTO;
        }
        if (level != null && level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_IMMEDIATE);
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider p) {
        CompoundTag t = super.getUpdateTag(p);
        schreiben(t);
        return t;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
