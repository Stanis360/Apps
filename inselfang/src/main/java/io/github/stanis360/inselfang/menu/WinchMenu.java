package io.github.stanis360.inselfang.menu;

import io.github.stanis360.inselfang.ModContent;
import io.github.stanis360.inselfang.block.Store;
import io.github.stanis360.inselfang.block.WinchBlockEntity;
import io.github.stanis360.inselfang.net.StoreClickPayload;
import io.github.stanis360.inselfang.net.StorePayload;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.SlotItemHandler;

public final class WinchMenu extends AbstractContainerMenu {
    public static final int WIDTH = 320;
    public static final int HEIGHT = 234;
    public static final int INVENTORY_X = 78;
    public static final int INVENTORY_Y = 152;
    public static final int UPGRADE_X = 9;

    public static final int BUTTON_AUTO_OUTPUT = 0;
    public static final int BUTTON_AUTOPILOT = 1;
    public static final int BUTTON_RELEASE = 2;
    public static final int BUTTON_RIDE = 3;
    public static final int BUTTON_BERTH = 4;
    /** Ab hier verschieben Knöpfe den Liegeplatz: drei Achsen mal vier Schritte. */
    public static final int BUTTON_MOVE = 10;
    public static final int[] STEPS = {-8, -1, 1, 8};
    /** Zurück auf die Standardwerte. */
    public static final int BUTTON_RESET = 30;

    public final WinchBlockEntity winch;
    /** Zuletzt an diesen Spieler geschickter Stand des Lagers. */
    public int sentStoreVersion = -1;
    private List<StorePayload.Row> rows = List.of();

    public WinchMenu(int id, Inventory inventory, RegistryFriendlyByteBuf data) {
        this(id, inventory, (WinchBlockEntity) inventory.player.level().getBlockEntity(data.readBlockPos()));
    }

    public WinchMenu(int id, Inventory inventory, WinchBlockEntity winch) {
        super(ModContent.WINCH_MENU.get(), id);
        this.winch = winch;
        for (int i = 0; i < WinchBlockEntity.SLOTS; i++) {
            boolean lure = i == WinchBlockEntity.LURE_SLOT;
            addSlot(new SlotItemHandler(winch.items(), i, lure ? UPGRADE_X : UPGRADE_X + i % 3 * 20, INVENTORY_Y + (lure ? 58 : i / 3 * 20)));
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, 9 + row * 9 + col, INVENTORY_X + col * 18, INVENTORY_Y + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, INVENTORY_X + col * 18, INVENTORY_Y + 58));
        }
    }

    public List<StorePayload.Row> rows() {
        return rows;
    }

    public void setRows(List<StorePayload.Row> newRows) {
        rows = newRows;
    }

    public void clickStore(ItemStack item, int action) {
        Store store = winch.store();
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
                moveItemStackTo(offered, WinchBlockEntity.SLOTS, slots.size(), true);
                store.take(entry, before - offered.getCount(), false);
            }
            case StoreClickPayload.TOGGLE_DISCARDED -> store.toggleDiscarded(entry);
            default -> { }
        }
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        switch (id) {
            case BUTTON_AUTO_OUTPUT -> winch.toggleAutoOutput();
            case BUTTON_AUTOPILOT -> winch.nextAuto();
            case BUTTON_RELEASE -> winch.release();
            case BUTTON_BERTH -> winch.toggleBerth();
            case BUTTON_RESET -> winch.moveBerth(WinchBlockEntity.DEFAULT_DISTANCE, 0, 0);
            case BUTTON_RIDE -> {
                if (!player.level().isClientSide && winch.rideOut(player)) {
                    player.closeContainer();
                }
            }
            default -> {
                int move = id - BUTTON_MOVE;
                if (move < 0 || move >= 3 * STEPS.length) {
                    return false;
                }
                int step = STEPS[move % STEPS.length];
                int axis = move / STEPS.length;
                winch.moveBerth(winch.distance() + (axis == 0 ? step : 0), winch.side() + (axis == 1 ? step : 0), winch.height() + (axis == 2 ? step : 0));
            }
        }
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
        boolean moved = index < WinchBlockEntity.SLOTS ? moveItemStackTo(stack, WinchBlockEntity.SLOTS, slots.size(), true)
                : moveItemStackTo(stack, 0, WinchBlockEntity.SLOTS, false);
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
        return winch.getLevel() != null && !winch.isRemoved()
                && stillValid(ContainerLevelAccess.create(winch.getLevel(), winch.getBlockPos()), player, ModContent.WINCH.get());
    }
}
