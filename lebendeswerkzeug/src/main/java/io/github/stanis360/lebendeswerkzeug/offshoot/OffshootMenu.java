package io.github.stanis360.lebendeswerkzeug.offshoot;

import io.github.stanis360.lebendeswerkzeug.Content;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.SlotItemHandler;
import org.jetbrains.annotations.Nullable;

public final class OffshootMenu extends AbstractContainerMenu {
    public enum Button {
        FASTER, SLOWER, MODE, AREA, SIDE, TURN
    }

    static final int DATA = 6;
    public static final int WIDTH = 176;
    public static final int HEIGHT = 180;
    public static final int SLOTS_X = 108;
    public static final int SLOTS_Y = 22;
    public static final int INVENTORY_Y = 98;

    @Nullable
    private final OffshootBlockEntity offshoot;
    private final ContainerData data;
    public final Kind kind;

    public OffshootMenu(int id, Inventory inventory, RegistryFriendlyByteBuf buffer) {
        this(id, inventory, null, new ItemStackHandler(OffshootBlockEntity.SLOTS), new SimpleContainerData(DATA),
                inventory.player.level().getBlockState(buffer.readBlockPos()).getBlock() instanceof OffshootBlock block ? block.kind : Kind.NIBBLER);
    }

    OffshootMenu(int id, Inventory inventory, OffshootBlockEntity offshoot) {
        this(id, inventory, offshoot, offshoot.items, offshoot.data, offshoot.kind());
    }

    private OffshootMenu(int id, Inventory inventory, @Nullable OffshootBlockEntity offshoot, IItemHandler items, ContainerData data, Kind kind) {
        super(Content.OFFSHOOT_MENU.get(), id);
        this.offshoot = offshoot;
        this.data = data;
        this.kind = kind;
        for (int i = 0; i < OffshootBlockEntity.SLOTS; i++) {
            boolean input = i < kind.inputs();
            addSlot(new SlotItemHandler(items, i, SLOTS_X + i % 3 * 18, SLOTS_Y + i / 3 * 18) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return input;
                }
            });
        }
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, 9 + row * 9 + column, 8 + column * 18, INVENTORY_Y + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(inventory, column, 8 + column * 18, INVENTORY_Y + 58));
        }
        addDataSlots(data);
    }

    public int stage() {
        return Math.max(1, data.get(0));
    }

    public int pace() {
        return data.get(1);
    }

    public int mode() {
        return data.get(2);
    }

    public int area() {
        return data.get(3);
    }

    public boolean left() {
        return data.get(4) != 0;
    }

    public Gene gene() {
        return new Gene(stage(), data.get(5));
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (offshoot == null || id < 0 || id >= Button.values().length) {
            return false;
        }
        offshoot.press(Button.values()[id]);
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        int own = OffshootBlockEntity.SLOTS;
        if (index < own ? !moveItemStackTo(stack, own, slots.size(), true) : kind.inputs() == 0 || !moveItemStackTo(stack, 0, kind.inputs(), false)) {
            return ItemStack.EMPTY;
        }
        slot.setByPlayer(stack.isEmpty() ? ItemStack.EMPTY : stack);
        return before;
    }

    @Override
    public boolean stillValid(Player player) {
        return offshoot == null || !offshoot.isRemoved() && player.canInteractWithBlock(offshoot.getBlockPos(), 4);
    }
}
