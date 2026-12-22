package io.github.stanis360.miniplanet.menu;

import io.github.stanis360.miniplanet.ModContent;
import io.github.stanis360.miniplanet.block.MachineBlockEntity;
import io.github.stanis360.miniplanet.block.OrbitBlockEntity;
import io.github.stanis360.miniplanet.block.StarBlockEntity;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.SlotItemHandler;

/** Ein Menü für Orbitstation, Schalensteuerung und Sonnenwiege, die sich nur in Plätzen und Anzeige unterscheiden. */
public final class MachineMenu extends AbstractContainerMenu {
    public static final int WIDTH = 212;
    public static final int HEIGHT = 208;
    private static final int MACHINE_Y = 103;
    private static final int INVENTORY_X = 26;
    private static final int INVENTORY_Y = 127;

    public final MachineBlockEntity machine;
    private final int machineSlots;

    public MachineMenu(int id, Inventory inventory, RegistryFriendlyByteBuf data) {
        this(id, inventory, (MachineBlockEntity) inventory.player.level().getBlockEntity(data.readBlockPos()));
    }

    public MachineMenu(int id, Inventory inventory, MachineBlockEntity machine) {
        super(ModContent.MACHINE_MENU.get(), id);
        this.machine = machine;
        this.machineSlots = machine.items().getSlots();
        for (int i = 0; i < machineSlots; i++) {
            addSlot(new SlotItemHandler(machine.items(), i, slotX(i), MACHINE_Y));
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

    private int slotX(int slot) {
        if (machine instanceof StarBlockEntity) {
            if (slot < StarBlockEntity.FEED_SLOTS) {
                return 9 + slot * 18;
            }
            return slot == StarBlockEntity.SPEED_SLOT ? 187 : 70 + (slot - StarBlockEntity.FIRST_PLANET_SLOT) * 18;
        }
        // Orbitstation und Schale: vier gleiche Plätze und einer extra.
        return slot == OrbitBlockEntity.RING_SLOT ? 187 : 9 + slot * 22;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id < 0 || id > 100) {
            return false;
        }
        machine.setSlider(id);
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
        boolean moved = index < machineSlots
                ? moveItemStackTo(stack, machineSlots, slots.size(), true)
                : moveItemStackTo(stack, 0, machineSlots, false);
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
        return machine.getLevel() != null && !machine.isRemoved() && stillValid(
                ContainerLevelAccess.create(machine.getLevel(), machine.getBlockPos()), player, machine.getBlockState().getBlock());
    }
}
