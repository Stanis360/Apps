package io.github.stanis360.vulkanzucht.menu;

import io.github.stanis360.vulkanzucht.ModContent;
import io.github.stanis360.vulkanzucht.block.CoreBlockEntity;
import io.github.stanis360.vulkanzucht.logic.VolcanoMath;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.SlotItemHandler;

public final class CoreMenu extends AbstractContainerMenu {
    public static final int WIDTH = 274;
    public static final int HEIGHT = 240;
    public static final int MACHINE_Y = 139;
    public static final int INVENTORY_X = 57;
    public static final int INVENTORY_Y = 161;

    /** Knopfnummern bis 100 sind die Stellung des Ventils. */
    public static final int IGNITE = VolcanoMath.MAX_VALVE + 1;
    public static final int COLLAPSE = IGNITE + 1;
    public static final int RESTACK = IGNITE + 2;
    public static final int SITE = IGNITE + 3;
    public static final int UP = IGNITE + 4;
    public static final int DOWN = IGNITE + 5;
    public static final int NEARER = IGNITE + 6;
    public static final int FARTHER = IGNITE + 7;
    private static final int STEP = 2;

    public final CoreBlockEntity core;

    public CoreMenu(int id, Inventory inventory, RegistryFriendlyByteBuf data) {
        this(id, inventory, (CoreBlockEntity) inventory.player.level().getBlockEntity(data.readBlockPos()));
    }

    public CoreMenu(int id, Inventory inventory, CoreBlockEntity core) {
        super(ModContent.CORE_MENU.get(), id);
        this.core = core;
        for (int i = 0; i < CoreBlockEntity.SLOTS; i++) {
            addSlot(new SlotItemHandler(core.items(), i, slotX(i), MACHINE_Y) {
                @Override
                public void setChanged() {
                    core.setChanged();
                }
            });
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, 9 + row * 9 + col, INVENTORY_X + col * 18, INVENTORY_Y + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, INVENTORY_X + col * 18, INVENTORY_Y + 57));
        }
    }

    private static int slotX(int slot) {
        if (slot < CoreBlockEntity.LAYER_SLOT) {
            return 9 + slot * 18;
        }
        if (slot == CoreBlockEntity.LAYER_SLOT) {
            return 52;
        }
        return slot < CoreBlockEntity.FIRST_UPGRADE_SLOT ? 91 + (slot - CoreBlockEntity.FIRST_OUTPUT_SLOT) * 18
                : 176 + (slot - CoreBlockEntity.FIRST_UPGRADE_SLOT) * 18;
    }

    /** Regler und Knöpfe schicken nur eine Nummer, das erspart ein eigenes Netzwerkpaket. */
    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id >= 0 && id <= VolcanoMath.MAX_VALVE) {
            core.setValve(id);
            return true;
        }
        switch (id) {
            case IGNITE -> core.ignite();
            case COLLAPSE -> core.collapse();
            case RESTACK -> core.toggleRestack();
            case SITE -> core.setSite(core.site().next());
            case UP -> core.shift(STEP, 0);
            case DOWN -> core.shift(-STEP, 0);
            case NEARER -> core.shift(0, -STEP);
            case FARTHER -> core.shift(0, STEP);
            default -> {
                return false;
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
        boolean moved = index < CoreBlockEntity.SLOTS
                ? moveItemStackTo(stack, CoreBlockEntity.SLOTS, slots.size(), true)
                // Was eine Schicht werden kann, gehört zuerst in die Prägung.
                : moveItemStackTo(stack, CoreBlockEntity.LAYER_SLOT, CoreBlockEntity.FIRST_OUTPUT_SLOT, false)
                        || moveItemStackTo(stack, 0, CoreBlockEntity.FOOD_SLOTS, false)
                        || moveItemStackTo(stack, CoreBlockEntity.FIRST_UPGRADE_SLOT, CoreBlockEntity.SLOTS, false);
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
        return core.getLevel() != null && !core.isRemoved()
                && stillValid(ContainerLevelAccess.create(core.getLevel(), core.getBlockPos()), player, ModContent.CORE.get());
    }
}
