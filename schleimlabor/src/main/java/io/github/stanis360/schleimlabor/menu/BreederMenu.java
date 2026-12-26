package io.github.stanis360.schleimlabor.menu;

import io.github.stanis360.schleimlabor.Content;
import io.github.stanis360.schleimlabor.block.BreederBlockEntity;
import io.github.stanis360.schleimlabor.item.SlimeItem;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.SlotItemHandler;

public final class BreederMenu extends AbstractContainerMenu {
    public static final int WIDTH = 180;
    public static final int HEIGHT = 212;
    public static final int INVENTORY_X = 10;
    public static final int INVENTORY_Y = 130;
    private static final int OWN = 4;

    public final BreederBlockEntity breeder;

    public BreederMenu(int id, Inventory inventory, RegistryFriendlyByteBuf data) {
        this(id, inventory, (BreederBlockEntity) inventory.player.level().getBlockEntity(data.readBlockPos()));
    }

    public BreederMenu(int id, Inventory inventory, BreederBlockEntity breeder) {
        super(Content.BREEDER_MENU.get(), id);
        this.breeder = breeder;
        addSlot(new SlotItemHandler(breeder.items(), BreederBlockEntity.MOTHER, 27, 66));
        addSlot(new SlotItemHandler(breeder.items(), BreederBlockEntity.FATHER, 137, 66));
        addSlot(new SlotItemHandler(breeder.items(), BreederBlockEntity.GEL, 82, 24));
        addSlot(new SlotItemHandler(breeder.items(), BreederBlockEntity.CHILD, 82, 66));
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, 9 + row * 9 + col, INVENTORY_X + col * 18, INVENTORY_Y + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, INVENTORY_X + col * 18, INVENTORY_Y + 57));
        }
    }

    @Override
    public boolean clickMenuButton(Player player, int button) {
        return !player.isSpectator() && breeder.press(button);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        boolean moved = index < OWN ? moveItemStackTo(stack, OWN, slots.size(), true)
                : stack.getItem() instanceof SlimeItem ? moveItemStackTo(stack, 0, 2, false) : moveItemStackTo(stack, 2, 3, false);
        if (!moved) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        slot.onTake(player, stack);
        return original;
    }

    @Override
    public boolean stillValid(Player player) {
        return breeder.getLevel() != null && !breeder.isRemoved() && player.distanceToSqr(breeder.getBlockPos().getCenter()) < 64;
    }
}
