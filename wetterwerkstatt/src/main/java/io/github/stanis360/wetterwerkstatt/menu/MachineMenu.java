package io.github.stanis360.wetterwerkstatt.menu;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

/** Gemeinsames der Menüs: Inventar des Spielers, Umschaltklick und Reichweite. */
public abstract class MachineMenu<T extends BlockEntity> extends AbstractContainerMenu {
    public final T machine;
    private final int own;

    protected MachineMenu(MenuType<?> type, int id, T machine, int own) {
        super(type, id);
        this.machine = machine;
        this.own = own;
    }

    protected void addInventory(Inventory inventory, int x, int y) {
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, 9 + row * 9 + col, x + col * 18, y + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, x + col * 18, y + 58));
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem().copy();
        ItemStack original = stack.copy();
        if (!(index < own ? moveItemStackTo(stack, own, slots.size(), true) : moveItemStackTo(stack, 0, own, false))) {
            return ItemStack.EMPTY;
        }
        slot.setByPlayer(stack);
        slot.onTake(player, stack);
        return original;
    }

    @Override
    public boolean stillValid(Player player) {
        return machine.getLevel() != null && !machine.isRemoved() && player.canInteractWithBlock(machine.getBlockPos(), 8);
    }
}
