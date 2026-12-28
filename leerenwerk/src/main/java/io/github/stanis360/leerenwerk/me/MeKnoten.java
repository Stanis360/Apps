package io.github.stanis360.leerenwerk.me;

import appeng.api.config.Actionable;
import appeng.api.networking.GridHelper;
import appeng.api.networking.IGridNode;
import appeng.api.networking.IGridNodeListener;
import appeng.api.networking.IManagedGridNode;
import appeng.api.networking.crafting.ICraftingProvider;
import appeng.api.networking.security.IActionHost;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEItemKey;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.fluids.FluidStack;
import org.jetbrains.annotations.Nullable;

/** Hängt eine Anlage ohne Kanal ans ME-Netz. Sie legt dort ab, was sie herstellt, und bietet auf Wunsch Muster an. */
public final class MeKnoten implements IActionHost {
    private static final IGridNodeListener<MeKnoten> HOERER = new IGridNodeListener<>() {
        @Override
        public void onSaveChanges(MeKnoten a, IGridNode node) {
            a.be.setChanged();
        }

        @Override
        public void onStateChanged(MeKnoten a, IGridNode node, State state) {
            a.neu = true;
        }
    };

    private final BlockEntity be;
    @Nullable
    private final ICraftingProvider muster;
    private final IActionSource quelle = IActionSource.ofMachine(this);
    @Nullable
    private IManagedGridNode knoten;
    @Nullable
    private CompoundTag daten;
    @Nullable
    private Player besitzer;
    private boolean neu = true;

    public MeKnoten(BlockEntity be, @Nullable ICraftingProvider muster) {
        this.be = be;
        this.muster = muster;
    }

    public void anschliessen() {
        if (be.getLevel() == null || be.getLevel().isClientSide || knoten != null) {
            return;
        }
        GridHelper.onFirstTick(be, b -> {
            if (knoten != null || b.isRemoved()) {
                return;
            }
            knoten = GridHelper.createManagedNode(this, HOERER).setInWorldNode(true).setTagName("knoten").setIdlePowerUsage(0.5).setVisualRepresentation(b.getBlockState().getBlock());
            if (muster != null) {
                knoten.addService(ICraftingProvider.class, muster);
            }
            if (daten != null) {
                knoten.loadFromNBT(daten);
            }
            if (besitzer != null) {
                knoten.setOwningPlayer(besitzer);
            }
            knoten.create(b.getLevel(), b.getBlockPos());
            neu = true;
        });
    }

    public void besitzer(Player p) {
        besitzer = p;
    }

    public void trennen() {
        if (knoten != null) {
            knoten.destroy();
            knoten = null;
        }
    }

    @Nullable
    public IGridNode knoten() {
        return knoten == null ? null : knoten.getNode();
    }

    @Override
    public IGridNode getActionableNode() {
        return knoten();
    }

    /** Hängt an einem Netz mit Strom, und das besteht nicht nur aus der Anlage selbst. */
    public boolean verbunden() {
        return knoten != null && knoten.isActive() && knoten.getGrid() != null && knoten.getGrid().size() > 1;
    }

    public void tick() {
        if (muster != null && neu && knoten != null && knoten.isReady()) {
            neu = false;
            ICraftingProvider.requestUpdate(knoten);
        }
    }

    public void musterNeu() {
        neu = true;
    }

    /** Gibt zurück, was nicht mehr ins Netz passt. */
    public ItemStack einlagern(ItemStack s) {
        if (s.isEmpty() || !verbunden()) {
            return s;
        }
        long n = knoten.getGrid().getStorageService().getInventory().insert(AEItemKey.of(s), s.getCount(), Actionable.MODULATE, quelle);
        return n >= s.getCount() ? ItemStack.EMPTY : s.copyWithCount((int) (s.getCount() - n));
    }

    public FluidStack einlagern(FluidStack f) {
        if (f.isEmpty() || !verbunden()) {
            return f;
        }
        long n = knoten.getGrid().getStorageService().getInventory().insert(AEFluidKey.of(f), f.getAmount(), Actionable.MODULATE, quelle);
        return n >= f.getAmount() ? FluidStack.EMPTY : f.copyWithAmount((int) (f.getAmount() - n));
    }

    /** Nimmt höchstens so viel aus dem Netz und gibt zurück, was es bekommen hat. */
    public ItemStack holen(ItemStack s) {
        if (s.isEmpty() || !verbunden()) {
            return ItemStack.EMPTY;
        }
        return s.copyWithCount((int) knoten.getGrid().getStorageService().getInventory().extract(AEItemKey.of(s), s.getCount(), Actionable.MODULATE, quelle));
    }

    public FluidStack holen(FluidStack f) {
        if (f.isEmpty() || !verbunden()) {
            return FluidStack.EMPTY;
        }
        return f.copyWithAmount((int) knoten.getGrid().getStorageService().getInventory().extract(AEFluidKey.of(f), f.getAmount(), Actionable.MODULATE, quelle));
    }

    public long bestand(ItemStack s) {
        return verbunden() ? knoten.getGrid().getStorageService().getCachedInventory().get(AEItemKey.of(s)) : 0;
    }

    public void speichern(CompoundTag t) {
        if (knoten != null) {
            CompoundTag k = new CompoundTag();
            knoten.saveToNBT(k);
            t.put("knoten", k);
        } else if (daten != null) {
            t.put("knoten", daten);
        }
    }

    public void laden(CompoundTag t) {
        daten = t.contains("knoten") ? t.getCompound("knoten") : null;
    }
}
