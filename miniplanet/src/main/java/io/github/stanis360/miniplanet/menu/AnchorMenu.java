package io.github.stanis360.miniplanet.menu;

import io.github.stanis360.miniplanet.ModContent;
import io.github.stanis360.miniplanet.block.AnchorBlockEntity;
import io.github.stanis360.miniplanet.logic.PlanetMath;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.SlotItemHandler;

public final class AnchorMenu extends AbstractContainerMenu {
    public static final int WIDTH = 212;
    public static final int HEIGHT = 238;
    public static final int MACHINE_Y = 135;
    public static final int INVENTORY_X = 26;
    public static final int INVENTORY_Y = 158;
    private static final int PRESSURE_OFFSET = PlanetMath.MAX_SETTING + 1;

    public final AnchorBlockEntity anchor;

    public AnchorMenu(int id, Inventory inventory, RegistryFriendlyByteBuf data) {
        this(id, inventory, (AnchorBlockEntity) inventory.player.level().getBlockEntity(data.readBlockPos()));
    }

    public AnchorMenu(int id, Inventory inventory, AnchorBlockEntity anchor) {
        super(ModContent.ANCHOR_MENU.get(), id);
        this.anchor = anchor;
        for (int i = 0; i < AnchorBlockEntity.SLOTS; i++) {
            addSlot(new SlotItemHandler(anchor.items(), i, slotX(i), MACHINE_Y));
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
        if (slot < AnchorBlockEntity.FEED_SLOTS) {
            return 9 + slot * 18;
        }
        return slot == AnchorBlockEntity.FUEL_SLOT ? 80 : 133 + (slot - AnchorBlockEntity.FIRST_UPGRADE_SLOT) * 18;
    }

    public static int heatButton(int value) {
        return value;
    }

    public static int pressureButton(int value) {
        return PRESSURE_OFFSET + value;
    }

    /** Die Regler schicken ihren Wert als Knopfnummer, das erspart ein eigenes Netzwerkpaket. */
    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id < 0 || id >= 2 * PRESSURE_OFFSET) {
            return false;
        }
        if (id < PRESSURE_OFFSET) {
            anchor.setSettings(id, anchor.pressure());
        } else {
            anchor.setSettings(anchor.heat(), id - PRESSURE_OFFSET);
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
        boolean moved = index < AnchorBlockEntity.SLOTS
                ? moveItemStackTo(stack, AnchorBlockEntity.SLOTS, slots.size(), true)
                : moveItemStackTo(stack, 0, AnchorBlockEntity.SLOTS, false);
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
        return anchor.getLevel() != null && !anchor.isRemoved()
                && stillValid(ContainerLevelAccess.create(anchor.getLevel(), anchor.getBlockPos()), player, ModContent.ANCHOR.get());
    }
}
