package io.github.stanis360.himmelsherz.menu;

import io.github.stanis360.himmelsherz.ModContent;
import io.github.stanis360.himmelsherz.block.PedestalBlockEntity;
import io.github.stanis360.himmelsherz.data.Goal;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.SlotItemHandler;

public final class PedestalMenu extends AbstractContainerMenu {
    public static final int WIDTH = 316;
    public static final int HEIGHT = 238;
    public static final int INVENTORY_X = 78;
    public static final int INVENTORY_Y = 157;
    public static final int HEART_X = 33;
    public static final int HEART_Y = 172;
    public static final int IGNITE = 0;
    /** Danach kommen die Knöpfe zum Abgeben, einer je Aufgabe. */
    public static final int FIRST_GOAL = 10;

    public final PedestalBlockEntity pedestal;

    public PedestalMenu(int id, Inventory inventory, RegistryFriendlyByteBuf data) {
        this(id, inventory, (PedestalBlockEntity) inventory.player.level().getBlockEntity(data.readBlockPos()));
    }

    public PedestalMenu(int id, Inventory inventory, PedestalBlockEntity pedestal) {
        super(ModContent.PEDESTAL_MENU.get(), id);
        this.pedestal = pedestal;
        addSlot(new SlotItemHandler(pedestal.heart(), 0, HEART_X, HEART_Y) {
            @Override
            public boolean isActive() {
                PedestalBlockEntity.Phase phase = pedestal.phase();
                return phase == PedestalBlockEntity.Phase.ALIGHT || phase == PedestalBlockEntity.Phase.DARK;
            }
        });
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
    public boolean clickMenuButton(Player player, int id) {
        if (id == IGNITE) {
            return pedestal.startRitual();
        }
        List<Goal.Active> goals = pedestal.goals();
        int goal = id - FIRST_GOAL;
        if (goal < 0 || goal >= goals.size()) {
            return false;
        }
        pedestal.depositFrom(player, goals.get(goal));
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
        if (index == 0) {
            if (!moveItemStackTo(stack, 1, slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (stack.is(ModContent.HEART)) {
            if (!moveItemStackTo(stack, 0, 1, false)) {
                return ItemStack.EMPTY;
            }
        } else if (player.level().isClientSide) {
            // Was der Sockel nimmt, entscheidet der Server.
            return ItemStack.EMPTY;
        } else {
            ItemStack rest = pedestal.insert(stack, false, null);
            if (rest.getCount() == original.getCount()) {
                return ItemStack.EMPTY;
            }
            slot.setByPlayer(rest);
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
        return pedestal.getLevel() != null && !pedestal.isRemoved()
                && stillValid(ContainerLevelAccess.create(pedestal.getLevel(), pedestal.getBlockPos()), player, ModContent.PEDESTAL.get());
    }
}
