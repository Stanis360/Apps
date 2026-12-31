package io.github.stanis360.stahlhimmel.menu;

import io.github.stanis360.stahlhimmel.Kind;
import io.github.stanis360.stahlhimmel.ModContent;
import io.github.stanis360.stahlhimmel.block.ControlRoom;
import io.github.stanis360.stahlhimmel.block.Machine;
import io.github.stanis360.stahlhimmel.block.Status;
import io.github.stanis360.stahlhimmel.data.Stock;
import io.github.stanis360.stahlhimmel.data.Tank;
import io.github.stanis360.stahlhimmel.data.Upgrade;
import java.util.ArrayList;
import java.util.List;
import java.util.function.LongSupplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.items.SlotItemHandler;
import net.neoforged.neoforge.network.PacketDistributor;

/** Ein Menü für alle Maschinen. Die Zahl der Fächer, Tanks und Knöpfe bestimmt seine Höhe. */
public final class MachineMenu extends AbstractContainerMenu {
    public static final int WIDTH = 214;
    public static final int SLOTS_Y = 52;
    public static final int TANK_STEP = 13;
    public static final int PER_ROW = 11;
    /** So viele Reihen Knöpfe sind auf einmal zu sehen, der Rest lässt sich rollen. */
    public static final int MAX_ROWS = 3;
    public static final int BUTTON_UPGRADE = 1000;

    private static final int ENERGY = 0;
    private static final int PROGRESS = 1;
    private static final int DURATION = 2;
    private static final int FLOW = 3;
    private static final int EXTRA = 4;
    private static final int STATUS = 5;
    private static final int CHOICE = 6;
    private static final int NEEDED = 7;
    private static final int MISSING_ITEM = 8;
    private static final int MISSING_FLUID = 9;
    private static final int PARTS = 10;
    private static final int TANKS = PARTS + Upgrade.PARTS;

    public final Machine machine;
    private final Player viewer;
    private final long[] synced = new long[TANKS + 8];
    private final long[] have = new long[Upgrade.PARTS];
    private int sinceStock = 20;
    /** Nur beim Leitstand: was der Server zuletzt über alle Maschinen gemeldet hat. */
    public Overview overview;

    public MachineMenu(int id, Inventory inventory, RegistryFriendlyByteBuf data) {
        this(id, inventory, (Machine) inventory.player.level().getBlockEntity(data.readBlockPos()));
    }

    public MachineMenu(int id, Inventory inventory, Machine machine) {
        super(ModContent.MENU.get(), id);
        this.machine = machine;
        viewer = inventory.player;
        Kind kind = machine.kind;
        int inColumns = columns(kind.inputs);
        for (int i = 0; i < kind.inputs; i++) {
            addSlot(new SlotItemHandler(machine.items(), i, inputX(kind) + i % inColumns * 18, SLOTS_Y + i / inColumns * 18));
        }
        int outColumns = columns(kind.outputs);
        for (int i = 0; i < kind.outputs; i++) {
            addSlot(new SlotItemHandler(machine.items(), kind.inputs + i, outputEnd(kind) - (outColumns - i % outColumns) * 18, SLOTS_Y + i / outColumns * 18));
        }
        int y = inventoryY(machine);
        // Der Leitstand braucht den Platz für seine Liste.
        boolean shown = kind != Kind.CONTROL_ROOM;
        for (int row = 0; shown && row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, 9 + row * 9 + col, 26 + col * 18, y + row * 18));
            }
        }
        for (int col = 0; shown && col < 9; col++) {
            addSlot(new Slot(inventory, col, 26 + col * 18, y + 58));
        }
        sync(ENERGY, () -> machine.energy().getEnergyStored());
        sync(PROGRESS, machine::progress);
        sync(DURATION, machine::duration);
        sync(FLOW, machine::flow);
        sync(EXTRA, machine::extra);
        sync(STATUS, () -> machine.status().ordinal());
        sync(CHOICE, machine::selection);
        sync(NEEDED, machine::needed);
        sync(MISSING_ITEM, () -> BuiltInRegistries.ITEM.getId(machine.missingItem()));
        sync(MISSING_FLUID, () -> BuiltInRegistries.FLUID.getId(machine.missingFluid()));
        for (int i = 0; i < Upgrade.PARTS; i++) {
            int part = i;
            sync(PARTS + i, () -> have[part]);
        }
        List<Tank> tanks = machine.tanks();
        for (int i = 0; i < tanks.size(); i++) {
            Tank tank = tanks.get(i);
            sync(TANKS + i * 2, () -> BuiltInRegistries.FLUID.getId(tank.fluid().getFluid()));
            sync(TANKS + i * 2 + 1, () -> tank.fluid().getAmount());
        }
    }

    public static int columns(int slots) {
        return slots == 8 ? 4 : slots == 4 ? 2 : Math.max(1, (slots + 2) / 3);
    }

    public static int inputX(Kind kind) {
        return 24 + kind.tanksIn * TANK_STEP;
    }

    public static int outputEnd(Kind kind) {
        return WIDTH - 8 - kind.tanksOut * TANK_STEP;
    }

    public static int optionsY(Machine machine) {
        return SLOTS_Y + (machine.kind.inputs + machine.kind.outputs + machine.kind.tanksIn + machine.kind.tanksOut == 0 ? 4 : 60);
    }

    /** Platz für Knöpfe. Die Zahl hängt nur an der Sorte, damit das Menü nicht springt, während es offen ist. */
    public static int rows(Machine machine) {
        return switch (machine.kind) {
            case WORLD_MACHINE -> MAX_ROWS;
            case DRILL, SCRAPYARD, BRINE_BASIN, FURNACE -> Math.clamp((machine.options().size() + PER_ROW - 1) / PER_ROW, 1, MAX_ROWS);
            default -> machine.kind.isPlant() ? 1 : 0;
        };
    }

    public static int upgradeY(Machine machine) {
        int rows = rows(machine);
        return optionsY(machine) + (rows == 0 ? 0 : rows * 18 + 6);
    }

    public static boolean canGrow(Machine machine) {
        return machine.kind.maxTier > machine.kind.minTier;
    }

    public static int inventoryY(Machine machine) {
        return upgradeY(machine) + (canGrow(machine) ? 24 : 2);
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
                    if (index == EXTRA) {
                        machine.setExtra(synced[index]);
                    }
                }
            });
        }
    }

    @Override
    public void broadcastChanges() {
        if (canGrow(machine) && !viewer.level().isClientSide && ++sinceStock >= 20) {
            sinceStock = 0;
            Stock stock = machine.stock(viewer);
            List<Upgrade> cost = Upgrade.to(machine.kind, machine.tier() + 1);
            for (int i = 0; i < cost.size(); i++) {
                have[i] = stock.count(cost.get(i).item());
            }
        }
        if (machine instanceof ControlRoom room && viewer instanceof ServerPlayer player && ++sinceStock >= 20) {
            sinceStock = 0;
            PacketDistributor.sendToPlayer(player, room.overview(containerId, player));
        }
        super.broadcastChanges();
    }

    public int energy() {
        return (int) synced[ENERGY];
    }

    public float progress() {
        return synced[DURATION] == 0 ? 0 : (float) synced[PROGRESS] / synced[DURATION];
    }

    public int flow() {
        return (int) synced[FLOW];
    }

    public Status status() {
        return Status.values()[(int) synced[STATUS]];
    }

    public int choice() {
        return (int) synced[CHOICE];
    }

    public boolean isChosen(int option) {
        return machine.kind.isSource() ? option < Long.SIZE && (synced[CHOICE] >>> option & 1) == 1 : option == choice();
    }

    public int needed() {
        return (int) synced[NEEDED];
    }

    public Item missingItem() {
        return BuiltInRegistries.ITEM.byId((int) synced[MISSING_ITEM]);
    }

    public Fluid missingFluid() {
        return BuiltInRegistries.FLUID.byId((int) synced[MISSING_FLUID]);
    }

    /** Wie viele von diesem Ausbauteil da sind, Lager nebenan und ME-Netz mitgezählt. */
    public long have(int part) {
        return synced[PARTS + part];
    }

    public List<FluidStack> tanks() {
        List<FluidStack> list = new ArrayList<>();
        for (int i = 0; i < machine.kind.tanksIn + machine.kind.tanksOut; i++) {
            int amount = (int) synced[TANKS + i * 2 + 1];
            list.add(amount == 0 ? FluidStack.EMPTY : new FluidStack(BuiltInRegistries.FLUID.byId((int) synced[TANKS + i * 2]), amount));
        }
        return list;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (player.isSpectator()) {
            return false;
        }
        sinceStock = 20;
        if (id == BUTTON_UPGRADE) {
            return machine.upgrade(player);
        }
        machine.choose(id, player);
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem() || machine.kind == Kind.CONTROL_ROOM) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        int machineSlots = machine.kind.inputs + machine.kind.outputs;
        if (index < machineSlots ? !moveItemStackTo(stack, machineSlots, slots.size(), true) : !moveItemStackTo(stack, 0, machine.kind.inputs, false)) {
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
        if (machine.kind.isPlant()) {
            // Eine Anlage lässt sich auch vom Rahmen aus bedienen, der bis zu fünf Blöcke entfernt steht.
            return machine.getLevel() == player.level() && !machine.isRemoved() && player.canInteractWithBlock(machine.getBlockPos(), 11);
        }
        return machine.getLevel() != null && !machine.isRemoved()
                && stillValid(ContainerLevelAccess.create(machine.getLevel(), machine.getBlockPos()), player, ModContent.MACHINES.get(machine.kind).get());
    }
}
