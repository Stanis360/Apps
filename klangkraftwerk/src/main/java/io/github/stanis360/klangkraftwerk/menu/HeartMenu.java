package io.github.stanis360.klangkraftwerk.menu;

import io.github.stanis360.klangkraftwerk.ModContent;
import io.github.stanis360.klangkraftwerk.block.HeartBlockEntity;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.SlotItemHandler;

public final class HeartMenu extends AbstractContainerMenu {
    public static final int CONDUCT_BUTTON = 0;
    public static final int MACHINE_X = 14;
    public static final int MACHINE_Y = 32;
    public static final int INVENTORY_X = 45;
    public static final int INVENTORY_Y = 76;
    private static final int UPGRADE_SPACING = 27;
    private static final int SHARD_X = 218;

    public final HeartBlockEntity heart;
    /** Nur für den Bildschirm: Die Plätze gehören zur Seite „Ausbau“. */
    public boolean slotsVisible = true;

    public HeartMenu(int id, Inventory inventory, RegistryFriendlyByteBuf data) {
        this(id, inventory, (HeartBlockEntity) inventory.player.level().getBlockEntity(data.readBlockPos()));
    }

    public HeartMenu(int id, Inventory inventory, HeartBlockEntity heart) {
        super(ModContent.HEART_MENU.get(), id);
        this.heart = heart;
        for (int i = 0; i < HeartBlockEntity.SLOTS; i++) {
            int x = i == HeartBlockEntity.SHARD_SLOT ? SHARD_X : MACHINE_X + i * UPGRADE_SPACING;
            addSlot(new SlotItemHandler(heart.items(), i, x, MACHINE_Y) {
                @Override
                public void setChanged() {
                    heart.setChanged();
                }

                @Override
                public boolean isActive() {
                    return slotsVisible;
                }
            });
        }
        for (int row = 0; row < 4; row++) {
            for (int col = 0; col < 9; col++) {
                boolean hotbar = row == 3;
                addSlot(new Slot(inventory, hotbar ? col : 9 + row * 9 + col, INVENTORY_X + col * 18, INVENTORY_Y + row * 18 + (hotbar ? 3 : 0)) {
                    @Override
                    public boolean isActive() {
                        return slotsVisible;
                    }
                });
            }
        }
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id != CONDUCT_BUTTON) {
            return false;
        }
        heart.conduct();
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
        return heart.getLevel() != null && !heart.isRemoved()
                && stillValid(ContainerLevelAccess.create(heart.getLevel(), heart.getBlockPos()), player, ModContent.HEART.get());
    }
}
