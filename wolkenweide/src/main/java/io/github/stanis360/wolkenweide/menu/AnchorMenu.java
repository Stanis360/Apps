package io.github.stanis360.wolkenweide.menu;

import io.github.stanis360.wolkenweide.ModContent;
import io.github.stanis360.wolkenweide.animal.Decor;
import io.github.stanis360.wolkenweide.animal.Species;
import io.github.stanis360.wolkenweide.block.AnchorBlockEntity;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.SlotItemHandler;

public final class AnchorMenu extends AbstractContainerMenu {
    public static final int WIDTH = 338;
    public static final int HEIGHT = 236;
    public static final int INVENTORY_X = 10;
    public static final int INVENTORY_Y = 154;
    public static final int FEED_X = 154;
    public static final int FEED_Y = 126;

    /** Eine Knopfnummer ist {@code Befehl * 1000 + Wert}. */
    public static final int WANT_MINUS_10 = 1;
    public static final int WANT_MINUS = 2;
    public static final int WANT_PLUS = 3;
    public static final int WANT_PLUS_10 = 4;
    public static final int LET_DOWN = 5;
    public static final int START = 6;
    public static final int DECOR = 7;
    public static final int UPGRADE = 8;
    public static final int MOVE = 9;
    public static final int MUTE = 10;
    private static final int[][] MOVES = {{1, 0, 0}, {-1, 0, 0}, {0, 0, -1}, {0, 0, 1}, {0, -1, 0}, {0, 1, 0}};

    public final AnchorBlockEntity anchor;

    public AnchorMenu(int id, Inventory inventory, RegistryFriendlyByteBuf data) {
        this(id, inventory, (AnchorBlockEntity) inventory.player.level().getBlockEntity(data.readBlockPos()));
    }

    public AnchorMenu(int id, Inventory inventory, AnchorBlockEntity anchor) {
        super(ModContent.ANCHOR_MENU.get(), id);
        this.anchor = anchor;
        addSlot(new SlotItemHandler(anchor.feedSlot(), 0, FEED_X, FEED_Y));
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, 9 + row * 9 + col, INVENTORY_X + col * 18, INVENTORY_Y + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, INVENTORY_X + col * 18, INVENTORY_Y + 57));
        }
        anchor.watch(1);
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        anchor.watch(-1);
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (player.level().isClientSide) {
            return true;
        }
        if (id < 0) {
            return false;
        }
        int value = id % 1000;
        Species species = value < Species.values().length ? Species.values()[value] : null;
        switch (id / 1000) {
            case WANT_MINUS_10, WANT_MINUS, WANT_PLUS, WANT_PLUS_10 -> {
                if (species != null) {
                    anchor.want(species, new int[] {-10, -1, 1, 10}[id / 1000 - 1]);
                }
            }
            case LET_DOWN -> {
                if (species != null) {
                    anchor.letDown(player, species);
                }
            }
            case START -> {
                if (species != null) {
                    anchor.start(player, species);
                }
            }
            case DECOR -> {
                if (value < Decor.values().length) {
                    anchor.toggleDecor(player, Decor.values()[value]);
                }
            }
            case UPGRADE -> anchor.upgrade(player);
            case MOVE -> {
                if (value < MOVES.length) {
                    anchor.move(MOVES[value][0], MOVES[value][1], MOVES[value][2]);
                }
            }
            case MUTE -> {
                if (value / 8 < Species.values().length) {
                    anchor.mute(Species.values()[value / 8], value % 8);
                }
            }
            default -> {
                return false;
            }
        }
        anchor.sync();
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
        if (index == 0 ? !moveItemStackTo(stack, 1, slots.size(), true) : ModContent.feed(stack) == 0 || !moveItemStackTo(stack, 0, 1, false)) {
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
        return !anchor.isRemoved() && anchor.getLevel() != null && player.canInteractWithBlock(anchor.getBlockPos(), 4);
    }
}
