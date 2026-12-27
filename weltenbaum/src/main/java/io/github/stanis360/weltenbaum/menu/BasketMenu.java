package io.github.stanis360.weltenbaum.menu;

import io.github.stanis360.weltenbaum.ModContent;
import io.github.stanis360.weltenbaum.block.BasketBlockEntity;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.SlotItemHandler;

public final class BasketMenu extends AbstractContainerMenu {
    public static final int WIDTH = 204;
    public static final int HEIGHT = 178;
    public static final int GRID_Y = 20;
    public static final int INVENTORY_Y = 96;

    public enum State { WORKING, NO_TREE, FULL }

    public final BasketBlockEntity basket;
    private final ContainerData data;

    public BasketMenu(int id, Inventory inventory, RegistryFriendlyByteBuf data) {
        this(id, inventory, (BasketBlockEntity) inventory.player.level().getBlockEntity(data.readBlockPos()), new SimpleContainerData(1));
    }

    public BasketMenu(int id, Inventory inventory, BasketBlockEntity basket) {
        this(id, inventory, basket, new ContainerData() {
            @Override
            public int get(int index) {
                return (!basket.hasTree() ? State.NO_TREE : basket.isFull() ? State.FULL : State.WORKING).ordinal();
            }

            @Override
            public void set(int index, int value) {}

            @Override
            public int getCount() {
                return 1;
            }
        });
    }

    private BasketMenu(int id, Inventory inventory, BasketBlockEntity basket, ContainerData data) {
        super(ModContent.BASKET_MENU.get(), id);
        this.basket = basket;
        this.data = data;
        for (int i = 0; i < BasketBlockEntity.OUTPUT_SLOTS; i++) {
            addSlot(new SlotItemHandler(basket.items(), i, 9 + i % 9 * 18, GRID_Y + i / 9 * 18));
        }
        for (int i = BasketBlockEntity.OUTPUT_SLOTS; i < BasketBlockEntity.SLOTS; i++) {
            addSlot(new SlotItemHandler(basket.items(), i, 179, GRID_Y + 9 + (i - BasketBlockEntity.OUTPUT_SLOTS) * 20));
        }
        MenuSlots.addInventory(inventory, 9, INVENTORY_Y, this::addSlot);
        addDataSlots(data);
    }

    public State state() {
        return State.values()[Math.clamp(data.get(0), 0, State.values().length - 1)];
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        boolean moved = index < BasketBlockEntity.SLOTS
                ? moveItemStackTo(stack, BasketBlockEntity.SLOTS, slots.size(), true)
                : moveItemStackTo(stack, BasketBlockEntity.OUTPUT_SLOTS, BasketBlockEntity.SLOTS, false);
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
        return basket.getLevel() != null && !basket.isRemoved()
                && stillValid(ContainerLevelAccess.create(basket.getLevel(), basket.getBlockPos()), player, ModContent.BASKET.get());
    }
}
