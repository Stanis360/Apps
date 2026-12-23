package io.github.stanis360.albtraumfaenger.menu;

import io.github.stanis360.albtraumfaenger.ModContent;
import io.github.stanis360.albtraumfaenger.block.CatcherBlockEntity;
import io.github.stanis360.albtraumfaenger.logic.Fear;
import io.github.stanis360.albtraumfaenger.player.Gifts;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.SlotItemHandler;

public final class CatcherMenu extends AbstractContainerMenu {
    public static final int WIDTH = 274;
    public static final int HEIGHT = 246;
    public static final int MACHINE_Y = 143;
    public static final int INVENTORY_X = 57;
    public static final int INVENTORY_Y = 167;

    /** Knöpfe bis 199 stellen die Tiefe ein, danach kommen Wecken und die Gaben. */
    public static final int WAKE = 200;
    public static final int FIRST_GIFT = 210;

    public final CatcherBlockEntity catcher;

    public CatcherMenu(int id, Inventory inventory, RegistryFriendlyByteBuf data) {
        this(id, inventory, (CatcherBlockEntity) inventory.player.level().getBlockEntity(data.readBlockPos()));
    }

    public CatcherMenu(int id, Inventory inventory, CatcherBlockEntity catcher) {
        super(ModContent.CATCHER_MENU.get(), id);
        this.catcher = catcher;
        for (int i = 0; i < CatcherBlockEntity.SLOTS; i++) {
            addSlot(new SlotItemHandler(catcher.items(), i, slotX(i), MACHINE_Y));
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
        if (slot < CatcherBlockEntity.NET_SLOT) {
            return 10 + slot * 18;
        }
        if (slot < CatcherBlockEntity.FIRST_OUTPUT_SLOT) {
            return 78 + (slot - CatcherBlockEntity.NET_SLOT) * 22;
        }
        return 193 + (slot - CatcherBlockEntity.FIRST_OUTPUT_SLOT) * 18;
    }

    /** Regler und Knöpfe schicken nur eine Nummer, das erspart ein eigenes Netzwerkpaket. */
    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id > 0 && id < WAKE) {
            catcher.setDepth(id);
            return true;
        }
        if (id == WAKE) {
            if (player instanceof ServerPlayer server) {
                server.closeContainer();
                catcher.wake(server);
            }
            return true;
        }
        if (id >= FIRST_GIFT && id < FIRST_GIFT + Fear.values().length) {
            Gifts.toggle(player, Fear.values()[id - FIRST_GIFT]);
            return true;
        }
        return false;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        boolean moved = index < CatcherBlockEntity.SLOTS
                ? moveItemStackTo(stack, CatcherBlockEntity.SLOTS, slots.size(), true)
                : moveItemStackTo(stack, 0, CatcherBlockEntity.FIRST_OUTPUT_SLOT, false);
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
        return catcher.getLevel() != null && !catcher.isRemoved()
                && stillValid(ContainerLevelAccess.create(catcher.getLevel(), catcher.getBlockPos()), player, ModContent.CATCHER.get());
    }
}
