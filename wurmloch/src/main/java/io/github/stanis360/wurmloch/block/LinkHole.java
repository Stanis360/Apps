package io.github.stanis360.wurmloch.block;

import io.github.stanis360.wurmloch.Kind;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.BlockCapability;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/**
 * Zwei gleichfarbige Löcher desselben Besitzers sind verbunden, auch zwischen Welten.
 * Der Eingang nimmt aus seinen Nachbarblöcken Gegenstände, Flüssigkeit und Strom, der Ausgang gibt sie an seine ab.
 */
public final class LinkHole extends Machine {
    private static final Set<LinkHole> LOADED = new LinkedHashSet<>();
    private static final int EVERY = 10;
    private static final int[] ITEMS = {8, 32, 128, 512, 2_304, 9_216, 36_864};
    private static final int[] FLUID = {1_000, 8_000, 64_000, 256_000, 1_000_000, 4_000_000, 16_000_000};
    private static final int[] ENERGY = {20_000, 200_000, 2_000_000, 20_000_000, 200_000_000, 2_000_000_000, 2_000_000_000};
    private UUID owner = new UUID(0, 0);
    private boolean exit;

    LinkHole(BlockPos pos, BlockState state) {
        super(Kind.LINK_HOLE, pos, state);
    }

    public static void clear() {
        LOADED.clear();
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (!level.isClientSide) {
            LOADED.add(this);
        }
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        LOADED.remove(this);
    }

    @Override
    public void clearRemoved() {
        super.clearRemoved();
        if (level != null && !level.isClientSide) {
            LOADED.add(this);
        }
    }

    @Override
    public void placedBy(Player player) {
        owner = player.getUUID();
        setChanged();
    }

    private List<LinkHole> partners() {
        return LOADED.stream().filter(o -> o != this && o.exit != exit && o.choice == choice && o.owner.equals(owner) && !o.isRemoved()
                && o.level.isLoaded(o.worldPosition)).toList();
    }

    @Override
    protected Status work() {
        if (level.getGameTime() % EVERY != 0) {
            return status == Status.RUNNING ? Status.RUNNING : Status.NEED;
        }
        List<LinkHole> partners = partners();
        if (partners.isEmpty()) {
            return Status.NEED;
        }
        if (!exit) {
            for (LinkHole partner : partners) {
                // Ein gesperrter Ausgang nimmt nichts an.
                if (!partner.level.hasNeighborSignal(partner.worldPosition)) {
                    int t = Math.min(tier, partner.tier) - 1;
                    moveItems(partner, ITEMS[t]);
                    moveFluid(partner, FLUID[t]);
                    moveEnergy(partner, ENERGY[t]);
                }
            }
        }
        return Status.RUNNING;
    }

    /** Alle Nachbarn mit dieser Fähigkeit, andere Verbindungslöcher ausgenommen. */
    private <T> List<T> around(BlockCapability<T, Direction> capability) {
        return Stream.of(Direction.values()).filter(side -> !(level.getBlockEntity(worldPosition.relative(side)) instanceof LinkHole))
                .map(side -> level.getCapability(capability, worldPosition.relative(side), side.getOpposite())).filter(java.util.Objects::nonNull).toList();
    }

    private void moveItems(LinkHole partner, int limit) {
        List<IItemHandler> targets = partner.around(Capabilities.ItemHandler.BLOCK);
        if (targets.isEmpty()) {
            return;
        }
        for (IItemHandler source : around(Capabilities.ItemHandler.BLOCK)) {
            for (int slot = 0; slot < source.getSlots() && limit > 0; slot++) {
                ItemStack offered = source.extractItem(slot, limit, true);
                if (offered.isEmpty()) {
                    continue;
                }
                for (IItemHandler target : targets) {
                    if (offered.isEmpty()) {
                        break;
                    }
                    int fits = offered.getCount() - ItemHandlerHelper.insertItemStacked(target, offered.copy(), true).getCount();
                    if (fits > 0) {
                        ItemStack taken = source.extractItem(slot, fits, false);
                        ItemStack rest = ItemHandlerHelper.insertItemStacked(target, taken, false);
                        limit -= taken.getCount();
                        offered = offered.copyWithCount(offered.getCount() - taken.getCount());
                        if (!rest.isEmpty()) {
                            ItemHandlerHelper.insertItemStacked(source, rest, false);
                            break;
                        }
                    }
                }
            }
        }
    }

    private void moveFluid(LinkHole partner, int limit) {
        List<IFluidHandler> targets = partner.around(Capabilities.FluidHandler.BLOCK);
        for (IFluidHandler source : targets.isEmpty() ? List.<IFluidHandler>of() : around(Capabilities.FluidHandler.BLOCK)) {
            for (IFluidHandler target : targets) {
                FluidStack offered = source.drain(limit, IFluidHandler.FluidAction.SIMULATE);
                int fits = offered.isEmpty() ? 0 : target.fill(offered, IFluidHandler.FluidAction.SIMULATE);
                if (fits > 0) {
                    limit -= target.fill(source.drain(offered.copyWithAmount(fits), IFluidHandler.FluidAction.EXECUTE), IFluidHandler.FluidAction.EXECUTE);
                }
            }
        }
    }

    private void moveEnergy(LinkHole partner, int limit) {
        List<IEnergyStorage> targets = partner.around(Capabilities.EnergyStorage.BLOCK);
        for (IEnergyStorage source : targets.isEmpty() ? List.<IEnergyStorage>of() : around(Capabilities.EnergyStorage.BLOCK)) {
            for (IEnergyStorage target : targets) {
                int fits = target.receiveEnergy(source.extractEnergy(limit, true), true);
                if (fits > 0) {
                    limit -= target.receiveEnergy(source.extractEnergy(fits, false), false);
                }
            }
        }
    }

    /** Die letzte Schaltfläche nach den 16 Farben dreht die Richtung um. */
    @Override
    public void choose(int index) {
        if (index == 16) {
            exit = !exit;
            changed();
        } else {
            super.choose(index);
        }
    }

    public boolean isExit() {
        return exit;
    }

    @Override
    public List<Option> options() {
        List<Option> list = new java.util.ArrayList<>();
        for (DyeColor color : DyeColor.values()) {
            list.add(new Option(new ItemStack(DyeItem.byColor(color)), Component.translatable("color.minecraft." + color.getName()),
                    Component.translatable("option.wurmloch.link"), 1));
        }
        list.add(new Option(new ItemStack(exit ? net.minecraft.world.item.Items.DROPPER : net.minecraft.world.item.Items.HOPPER),
                Component.translatable(exit ? "option.wurmloch.exit" : "option.wurmloch.entry"), Component.translatable("option.wurmloch.flip"), 1));
        return list;
    }

    @Override
    public Component detail() {
        return Component.translatable(exit ? "detail.wurmloch.exit" : "detail.wurmloch.entry");
    }

    @Override
    protected void saveShared(CompoundTag tag) {
        super.saveShared(tag);
        tag.putBoolean("exit", exit);
        tag.putUUID("owner", owner);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        exit = tag.getBoolean("exit");
        if (tag.hasUUID("owner")) {
            owner = tag.getUUID("owner");
        }
    }
}
