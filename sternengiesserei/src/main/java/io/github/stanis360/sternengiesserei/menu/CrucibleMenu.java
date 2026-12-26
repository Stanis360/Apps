package io.github.stanis360.sternengiesserei.menu;

import io.github.stanis360.sternengiesserei.Content;
import io.github.stanis360.sternengiesserei.block.CrucibleBlockEntity;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.SlotItemHandler;

public final class CrucibleMenu extends AbstractContainerMenu {
    public static final int WIDTH = 300;
    public static final int HEIGHT = 228;
    public static final int INPUT_X = 109;
    public static final int INPUT_Y = 30;
    public static final int FUEL_X = 127;
    public static final int FUEL_Y = 101;
    public static final int INVENTORY_X = 9;
    public static final int INVENTORY_Y = 146;

    public final CrucibleBlockEntity crucible;

    public CrucibleMenu(int id, Inventory inventory, RegistryFriendlyByteBuf data) {
        this(id, inventory, (CrucibleBlockEntity) inventory.player.level().getBlockEntity(data.readBlockPos()));
    }

    public CrucibleMenu(int id, Inventory inventory, CrucibleBlockEntity crucible) {
        super(Content.CRUCIBLE_MENU.get(), id);
        this.crucible = crucible;
        for (int i = 0; i < CrucibleBlockEntity.INPUTS; i++) {
            addSlot(new SlotItemHandler(crucible.items(), i, INPUT_X + i % 3 * 18, INPUT_Y + i / 3 * 18));
        }
        addSlot(new SlotItemHandler(crucible.items(), CrucibleBlockEntity.FUEL, FUEL_X, FUEL_Y));
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, 9 + row * 9 + col, INVENTORY_X + col * 18, INVENTORY_Y + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, INVENTORY_X + col * 18, INVENTORY_Y + 58));
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem() || !slot.mayPickup(player)) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        // Erst zum Erz, dann zum Brennstoff. Was nirgends passt, bleibt liegen.
        boolean moved = index < CrucibleBlockEntity.SLOTS ? moveItemStackTo(stack, CrucibleBlockEntity.SLOTS, slots.size(), true)
                : moveItemStackTo(stack, 0, CrucibleBlockEntity.SLOTS, false);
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
        return crucible.getLevel() != null && !crucible.isRemoved() && player.distanceToSqr(crucible.getBlockPos().getCenter()) < 20 * 20;
    }
}
