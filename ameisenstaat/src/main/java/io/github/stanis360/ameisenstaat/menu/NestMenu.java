package io.github.stanis360.ameisenstaat.menu;

import io.github.stanis360.ameisenstaat.ModContent;
import io.github.stanis360.ameisenstaat.block.NestBlockEntity;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.SlotItemHandler;

public final class NestMenu extends AbstractContainerMenu {
    public static final int WIDTH = 346;
    public static final int HEIGHT = 238;
    public static final int LEFT_X = 9;
    public static final int RIGHT_X = 176;
    public static final int QUEEN_Y = 138;
    public static final int INPUT_Y = 167;
    public static final int OUTPUT_Y = 195;
    public static final int INVENTORY_Y = 155;

    public final NestBlockEntity nest;
    /** Welche Zelle angeklickt wurde, die zeigt das Menü zuerst. */
    public final int startCell;

    public NestMenu(int id, Inventory inventory, RegistryFriendlyByteBuf data) {
        this(id, inventory, (NestBlockEntity) inventory.player.level().getBlockEntity(data.readBlockPos()), data.readVarInt());
    }

    public NestMenu(int id, Inventory inventory, NestBlockEntity nest, int startCell) {
        super(ModContent.NEST_MENU.get(), id);
        this.nest = nest;
        this.startCell = startCell;
        for (int i = 0; i < NestBlockEntity.INPUTS; i++) {
            addSlot(new SlotItemHandler(nest.items(), i, LEFT_X + i * 18, INPUT_Y));
        }
        for (int i = 0; i < NestBlockEntity.OUTPUTS; i++) {
            addSlot(new SlotItemHandler(nest.items(), NestBlockEntity.INPUTS + i, LEFT_X + i % 9 * 18, OUTPUT_Y + i / 9 * 18) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return false;
                }
            });
        }
        for (int i = 0; i < 3; i++) {
            addSlot(new SlotItemHandler(nest.items(), NestBlockEntity.QUEEN + i, LEFT_X + i * 20, QUEEN_Y) {
                @Override
                public boolean mayPickup(Player player) {
                    // Während des Hochzeitsflugs sind beide Königinnen unterwegs.
                    return (index == NestBlockEntity.FOOD || nest.flightSeconds() == 0) && super.mayPickup(player);
                }

                @Override
                public int getMaxStackSize(ItemStack stack) {
                    return index == NestBlockEntity.FOOD ? stack.getMaxStackSize() : 1;
                }
            });
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, 9 + row * 9 + col, RIGHT_X + col * 18, INVENTORY_Y + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, RIGHT_X + col * 18, INVENTORY_Y + 58));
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
        boolean moved;
        if (index < NestBlockEntity.SLOTS) {
            moved = moveItemStackTo(stack, NestBlockEntity.SLOTS, slots.size(), true);
        } else if (stack.is(ModContent.QUEEN)) {
            moved = moveItemStackTo(stack, NestBlockEntity.QUEEN, NestBlockEntity.FOOD, false);
        } else if (ModContent.snack(stack) > 0) {
            moved = moveItemStackTo(stack, NestBlockEntity.FOOD, NestBlockEntity.SLOTS, false)
                    || moveItemStackTo(stack, 0, NestBlockEntity.INPUTS, false);
        } else {
            moved = moveItemStackTo(stack, 0, NestBlockEntity.INPUTS, false);
        }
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
        // Von jedem Ende der Wand aus bedienbar, darum die große Entfernung.
        return nest.getLevel() != null && !nest.isRemoved() && player.distanceToSqr(nest.getBlockPos().getCenter()) < 40 * 40;
    }
}
