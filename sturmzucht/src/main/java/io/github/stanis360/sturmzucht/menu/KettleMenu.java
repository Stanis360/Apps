package io.github.stanis360.sturmzucht.menu;

import io.github.stanis360.sturmzucht.ModContent;
import io.github.stanis360.sturmzucht.block.KettleBlockEntity;
import io.github.stanis360.sturmzucht.logic.StormMath;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.SlotItemHandler;

public final class KettleMenu extends AbstractContainerMenu {
    public static final int WIDTH = 212;
    public static final int HEIGHT = 240;
    public static final int MACHINE_Y = 137;
    public static final int INVENTORY_X = 26;
    public static final int INVENTORY_Y = 160;
    private static final int HEAT_OFFSET = StormMath.MAX_SETTING + 1;

    public final KettleBlockEntity kettle;

    public KettleMenu(int id, Inventory inventory, RegistryFriendlyByteBuf data) {
        this(id, inventory, (KettleBlockEntity) inventory.player.level().getBlockEntity(data.readBlockPos()));
    }

    public KettleMenu(int id, Inventory inventory, KettleBlockEntity kettle) {
        super(ModContent.KETTLE_MENU.get(), id);
        this.kettle = kettle;
        for (int i = 0; i < KettleBlockEntity.SLOTS; i++) {
            addSlot(new SlotItemHandler(kettle.items(), i, slotX(i), MACHINE_Y) {
                @Override
                public void setChanged() {
                    kettle.itemsChanged();
                }
            });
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

    private static int slotX(int slot) {
        return slot < KettleBlockEntity.FIRST_UPGRADE_SLOT ? 10 + slot * 20 : 114 + (slot - KettleBlockEntity.FIRST_UPGRADE_SLOT) * 18;
    }

    public static int waterButton(int value) {
        return value;
    }

    public static int heatButton(int value) {
        return HEAT_OFFSET + value;
    }

    /** Die Regler schicken ihren Wert als Knopfnummer, das erspart ein eigenes Netzwerkpaket. */
    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id < 0 || id >= 2 * HEAT_OFFSET) {
            return false;
        }
        if (id < HEAT_OFFSET) {
            kettle.setSettings(id, kettle.heatSetting());
        } else {
            kettle.setSettings(kettle.waterSetting(), id - HEAT_OFFSET);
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
        boolean moved = index < KettleBlockEntity.SLOTS
                ? moveItemStackTo(stack, KettleBlockEntity.SLOTS, slots.size(), true)
                : moveItemStackTo(stack, 0, KettleBlockEntity.SLOTS, false);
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
        return kettle.getLevel() != null && !kettle.isRemoved()
                && stillValid(ContainerLevelAccess.create(kettle.getLevel(), kettle.getBlockPos()), player, ModContent.KETTLE.get());
    }
}
