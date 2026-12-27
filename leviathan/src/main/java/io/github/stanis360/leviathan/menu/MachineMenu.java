package io.github.stanis360.leviathan.menu;

import io.github.stanis360.leviathan.block.MachineEntity;
import io.github.stanis360.leviathan.block.Store;
import io.github.stanis360.leviathan.net.StoreClickPayload;
import io.github.stanis360.leviathan.net.StorePayload;
import java.util.List;
import java.util.Objects;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.SlotItemHandler;

/** Gemeinsames aller Menüs: Plätze der Maschine zuerst, dann das Inventar, dazu das Lager. */
public abstract class MachineMenu<T extends MachineEntity> extends AbstractContainerMenu {
    public static final int BUTTON_AUTO_OUTPUT = 0;
    public static final int WIDTH = 320;
    public static final int HEIGHT = 240;
    public static final int INVENTORY_X = 78;
    public static final int INVENTORY_Y = 158;

    public final T machine;
    /** Zuletzt an diesen Spieler geschickter Stand des Lagers. */
    public int sentStoreVersion = -1;
    private List<StorePayload.Row> rows = List.of();

    protected MachineMenu(MenuType<?> type, int id, T machine) {
        super(type, id);
        this.machine = machine;
    }

    @SuppressWarnings("unchecked")
    protected static <T extends MachineEntity> T find(Inventory inventory, RegistryFriendlyByteBuf data) {
        return (T) Objects.requireNonNull(inventory.player.level().getBlockEntity(data.readBlockPos()));
    }

    protected void slot(int index, int x, int y) {
        addSlot(new SlotItemHandler(machine.items(), index, x, y));
    }

    protected void inventory(Inventory inventory) {
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, 9 + row * 9 + col, INVENTORY_X + col * 18, INVENTORY_Y + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, INVENTORY_X + col * 18, INVENTORY_Y + 58));
        }
    }

    private int own() {
        return machine.items().getSlots();
    }

    public List<StorePayload.Row> rows() {
        return rows;
    }

    public void setRows(List<StorePayload.Row> newRows) {
        rows = newRows;
    }

    public void clickStore(ItemStack item, int action) {
        Store store = machine.store();
        Store.Entry entry = store.find(item);
        if (entry == null) {
            return;
        }
        switch (action) {
            case StoreClickPayload.TAKE -> {
                if (getCarried().isEmpty()) {
                    setCarried(store.take(entry, Long.MAX_VALUE, false));
                }
            }
            case StoreClickPayload.TAKE_TO_INVENTORY -> {
                ItemStack offered = store.take(entry, Long.MAX_VALUE, true);
                int before = offered.getCount();
                moveItemStackTo(offered, own(), slots.size(), true);
                store.take(entry, before - offered.getCount(), false);
            }
            case StoreClickPayload.TOGGLE_DISCARDED -> store.toggleDiscarded(entry);
            default -> {}
        }
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id == BUTTON_AUTO_OUTPUT) {
            machine.toggleAutoOutput();
            return true;
        }
        return press(player, id);
    }

    protected boolean press(Player player, int id) {
        return false;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        boolean moved = index < own() ? moveItemStackTo(stack, own(), slots.size(), true) : moveItemStackTo(stack, 0, own(), false);
        if (!moved) {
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
        return !machine.isRemoved() && player.canInteractWithBlock(machine.getBlockPos(), 4);
    }
}
