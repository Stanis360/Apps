package io.github.stanis360.lebendeswerk.menu;

import io.github.stanis360.lebendeswerk.Content;
import io.github.stanis360.lebendeswerk.block.NestBlockEntity;
import io.github.stanis360.lebendeswerk.item.OrganItem;
import io.github.stanis360.lebendeswerk.logic.WorkMath;
import io.github.stanis360.lebendeswerk.net.WorkState;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.SlotItemHandler;
import net.neoforged.neoforge.network.PacketDistributor;

public final class WorkMenu extends AbstractContainerMenu {
    public static final int WIDTH = 388;
    public static final int HEIGHT = 240;
    /** Links unten im Grundriss des Erdgeschosses. Die anderen Stockwerke liegen rechts daneben. */
    public static final int CHAMBER_X = 13;
    public static final int CHAMBER_Y = 77;
    public static final int PITCH = 20;
    private static final int[] FLOOR_X = {0, 84, 168};
    public static final int INVENTORY_X = 9;
    public static final int INVENTORY_Y = 158;

    public final NestBlockEntity nest;
    /** Der Raum, mit dem das Menü aufgeht, oder -1. */
    public final int first;
    public WorkState state = WorkState.EMPTY;
    private int age;

    public WorkMenu(int id, Inventory inventory, RegistryFriendlyByteBuf data) {
        this(id, inventory, (NestBlockEntity) inventory.player.level().getBlockEntity(data.readBlockPos()), data.readVarInt() - 1);
    }

    public WorkMenu(int id, Inventory inventory, NestBlockEntity nest, int first) {
        super(Content.WORK_MENU.get(), id);
        this.nest = nest;
        this.first = first;
        for (int i = 0; i < WorkMath.CHAMBERS; i++) {
            int chamber = i;
            addSlot(new SlotItemHandler(nest.organs, i, slotX(i), CHAMBER_Y - WorkMath.row(i) * PITCH) {
                @Override
                public boolean isActive() {
                    return WorkMath.open(nest.stage(), chamber);
                }

                @Override
                public boolean mayPlace(ItemStack stack) {
                    return isActive() && super.mayPlace(stack);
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

    private static int slotX(int chamber) {
        return CHAMBER_X + FLOOR_X[WorkMath.floor(chamber)] + WorkMath.column(chamber) * PITCH;
    }

    @Override
    public void broadcastChanges() {
        super.broadcastChanges();
        if (age++ % 4 == 0 && slots.get(WorkMath.CHAMBERS).container instanceof Inventory inventory && inventory.player instanceof ServerPlayer player) {
            PacketDistributor.sendToPlayer(player, nest.report(containerId));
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
        if (index < WorkMath.CHAMBERS) {
            if (!moveItemStackTo(stack, WorkMath.CHAMBERS, slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (stack.getItem() instanceof OrganItem) {
            if (!moveItemStackTo(stack, 0, WorkMath.CHAMBERS, false)) {
                return ItemStack.EMPTY;
            }
        } else {
            if (player.level().isClientSide) {
                return ItemStack.EMPTY;
            }
            int n = nest.metabolism.insert(stack, false);
            if (n == 0) {
                return ItemStack.EMPTY;
            }
            stack.shrink(n);
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        // Beim Vorrat reicht ein Durchgang, sonst liefe die Schleife über volle Fächer weiter.
        return index >= WorkMath.CHAMBERS && !(original.getItem() instanceof OrganItem) ? ItemStack.EMPTY : original;
    }

    @Override
    public boolean stillValid(Player player) {
        return nest.getLevel() != null && !nest.isRemoved() && nest.body().bounds().distanceToSqr(player.position()) < 10 * 10;
    }
}
