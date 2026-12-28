package io.github.stanis360.wurmloch.menu;

import io.github.stanis360.wurmloch.Kind;
import io.github.stanis360.wurmloch.ModContent;
import io.github.stanis360.wurmloch.block.ControlRoom;
import io.github.stanis360.wurmloch.block.Machine;
import io.github.stanis360.wurmloch.block.Status;
import io.github.stanis360.wurmloch.net.OverviewPayload;
import java.util.function.LongSupplier;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.SlotItemHandler;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/** Ein Menü für alle Maschinen. Die Zahl der Fächer und Knöpfe bestimmt seine Höhe. */
public final class MachineMenu extends AbstractContainerMenu {
    public static final int WIDTH = 214;
    public static final int SLOTS_Y = 52;
    public static final int INPUT_X = 24;
    public static final int PER_ROW = 11;
    public static final int BUTTON_UPGRADE = 100;

    public final Machine machine;
    private final Player viewer;
    /** Nur in der Leitzentrale, kommt einmal pro Sekunde vom Server. */
    @Nullable
    public OverviewPayload overview;
    private int sinceOverview = 20;
    private final long[] synced = new long[7];

    public MachineMenu(int id, Inventory inventory, RegistryFriendlyByteBuf data) {
        this(id, inventory, (Machine) inventory.player.level().getBlockEntity(data.readBlockPos()));
    }

    public MachineMenu(int id, Inventory inventory, Machine machine) {
        super(ModContent.MENU.get(), id);
        this.machine = machine;
        viewer = inventory.player;
        int in = machine.kind.inputs;
        int out = machine.kind.outputs;
        int inColumns = in == 8 ? 4 : columns(in);
        for (int i = 0; i < in; i++) {
            addSlot(new SlotItemHandler(machine.items(), i, INPUT_X + i % inColumns * 18, SLOTS_Y + i / inColumns * 18));
        }
        int outColumns = columns(out);
        for (int i = 0; i < out; i++) {
            addSlot(new SlotItemHandler(machine.items(), in + i, WIDTH - 8 - (outColumns - i % outColumns) * 18, SLOTS_Y + i / outColumns * 18));
        }
        int y = inventoryY(machine);
        // Die Leitzentrale zeigt nur an und braucht den Platz selbst.
        boolean inventoryShown = machine.kind != Kind.CONTROL_ROOM;
        for (int row = 0; row < 3 && inventoryShown; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, 9 + row * 9 + col, 26 + col * 18, y + row * 18));
            }
        }
        for (int col = 0; col < 9 && inventoryShown; col++) {
            addSlot(new Slot(inventory, col, 26 + col * 18, y + 58));
        }
        sync(0, () -> machine.energy().getEnergyStored());
        sync(1, machine::progress);
        sync(2, machine::duration);
        sync(3, machine::flow);
        sync(4, machine::extra);
        sync(5, () -> machine.status().ordinal());
        sync(6, () -> machine.tier() * 100L + machine.choice());
    }

    @Override
    public void broadcastChanges() {
        super.broadcastChanges();
        if (machine instanceof ControlRoom room && viewer instanceof ServerPlayer player && ++sinceOverview >= 20) {
            sinceOverview = 0;
            PacketDistributor.sendToPlayer(player, room.overview(containerId, player));
        }
    }

    private static int columns(int slots) {
        return Math.max(1, (slots + 2) / 3);
    }

    public static int optionsY(Machine machine) {
        return SLOTS_Y + (machine.kind.inputs + machine.kind.outputs == 0 ? 0 : 60);
    }

    public static int upgradeY(Machine machine) {
        int rows = (machine.options().size() + PER_ROW - 1) / PER_ROW;
        return optionsY(machine) + (rows == 0 ? 0 : rows * 18 + 6);
    }

    public static int inventoryY(Machine machine) {
        return upgradeY(machine) + (machine.kind.maxTier > 1 ? 24 : 2);
    }

    public static int height(Machine machine) {
        return inventoryY(machine) + 82;
    }

    /** Vanilla überträgt nur 16 Bit je Wert, deshalb geht jede Zahl in vier Teilen hinüber. */
    private void sync(int index, LongSupplier source) {
        for (int part = 0; part < 4; part++) {
            int shift = part * 16;
            addDataSlot(new DataSlot() {
                @Override
                public int get() {
                    return (int) (source.getAsLong() >>> shift & 0xFFFF);
                }

                @Override
                public void set(int value) {
                    synced[index] = synced[index] & ~(0xFFFFL << shift) | (value & 0xFFFFL) << shift;
                    if (index == 4) {
                        machine.setExtra(synced[index]);
                    }
                }
            });
        }
    }

    public int energy() {
        return (int) synced[0];
    }

    public float progress() {
        return synced[2] == 0 ? 0 : (float) synced[1] / synced[2];
    }

    public int flow() {
        return (int) synced[3];
    }

    public Status status() {
        return Status.values()[(int) synced[5]];
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (player.isSpectator()) {
            return false;
        }
        if (id == BUTTON_UPGRADE) {
            // Der Ring darf am Mauszeiger hängen oder irgendwo im Inventar liegen.
            if (machine.isNextRing(getCarried())) {
                getCarried().shrink(1);
                machine.upgrade();
                return true;
            }
            for (ItemStack stack : player.getInventory().items) {
                if (machine.isNextRing(stack)) {
                    stack.shrink(1);
                    machine.upgrade();
                    return true;
                }
            }
            return false;
        }
        machine.choose(id, player);
        sinceOverview = 20;
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        int machineSlots = machine.kind.inputs + machine.kind.outputs;
        if (index < machineSlots) {
            // Aus der Maschine darf auch mehr als ein Stapel Platz brauchen, deshalb zählt nur, was wirklich ankam.
            if (!moveItemStackTo(stack, machineSlots, slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (machine.isNextRing(stack)) {
            if (!player.level().isClientSide) {
                stack.shrink(1);
                machine.upgrade();
            }
            return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, 0, machine.kind.inputs, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return original;
    }

    @Override
    public boolean stillValid(Player player) {
        if (machine.kind.isFactory()) {
            // Eine Fabrik lässt sich auch vom Rahmen aus bedienen, der bis zu sechs Blöcke entfernt steht.
            return machine.getLevel() == player.level() && !machine.isRemoved() && player.canInteractWithBlock(machine.getBlockPos(), 11);
        }
        return machine.getLevel() != null && !machine.isRemoved()
                && stillValid(ContainerLevelAccess.create(machine.getLevel(), machine.getBlockPos()), player, ModContent.MACHINES.get(machine.kind).get());
    }
}
