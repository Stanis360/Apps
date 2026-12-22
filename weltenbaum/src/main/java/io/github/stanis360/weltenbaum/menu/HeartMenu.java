package io.github.stanis360.weltenbaum.menu;

import io.github.stanis360.weltenbaum.ModContent;
import io.github.stanis360.weltenbaum.block.HeartBlockEntity;
import io.github.stanis360.weltenbaum.data.Power;
import io.github.stanis360.weltenbaum.logic.TreeMath;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.SlotItemHandler;

public final class HeartMenu extends AbstractContainerMenu {
    public static final int WIDTH = 248;
    public static final int HEIGHT = 240;
    public static final int MACHINE_Y = 135;
    public static final int INVENTORY_X = 43;
    public static final int INVENTORY_Y = 158;
    private static final int GRAFT_ALL = TreeMath.MAX_SITES;
    private static final int POWER = 100;
    public static final int HEAL = 200;

    public final HeartBlockEntity heart;

    public HeartMenu(int id, Inventory inventory, RegistryFriendlyByteBuf data) {
        this(id, inventory, (HeartBlockEntity) inventory.player.level().getBlockEntity(data.readBlockPos()));
    }

    public HeartMenu(int id, Inventory inventory, HeartBlockEntity heart) {
        super(ModContent.HEART_MENU.get(), id);
        this.heart = heart;
        for (int i = 0; i < HeartBlockEntity.SLOTS; i++) {
            addSlot(new SlotItemHandler(heart.items(), i, slotX(i), MACHINE_Y));
        }
        MenuSlots.addInventory(inventory, INVENTORY_X, INVENTORY_Y, this::addSlot);
    }

    private static int slotX(int slot) {
        if (slot < HeartBlockEntity.FEED_SLOTS) {
            return 9 + slot * 18;
        }
        return slot == HeartBlockEntity.WATER_SLOT ? 70 : 169 + (slot - HeartBlockEntity.FIRST_UPGRADE_SLOT) * 18;
    }

    public static int graftButton(int site, boolean all) {
        return all ? GRAFT_ALL + site : site;
    }

    public static int powerButton(Power power) {
        return POWER + power.ordinal();
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id == HEAL) {
            heart.healCuts();
        } else if (id >= POWER && id < POWER + Power.values().length) {
            heart.setPower(Power.byIndex(id - POWER));
        } else if (id >= 0 && id < 2 * GRAFT_ALL) {
            heart.graft(player, getCarried(), id % GRAFT_ALL, id >= GRAFT_ALL ? getCarried().getCount() : 1);
        } else {
            return false;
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
        boolean moved = index < HeartBlockEntity.SLOTS
                ? moveItemStackTo(stack, HeartBlockEntity.SLOTS, slots.size(), true)
                : moveItemStackTo(stack, 0, HeartBlockEntity.SLOTS, false);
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
        return heart.isUsableFrom(player);
    }
}
