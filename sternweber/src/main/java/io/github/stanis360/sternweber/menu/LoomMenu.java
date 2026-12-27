package io.github.stanis360.sternweber.menu;

import io.github.stanis360.sternweber.ModContent;
import io.github.stanis360.sternweber.block.LoomBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.SlotItemHandler;

public final class LoomMenu extends AbstractContainerMenu {
    public static final int WIDTH = 316;
    public static final int HEIGHT = 222;
    public static final int BAIT_X = 27;
    public static final int INPUT_X = 73;
    public static final int OUTPUT_X = 155;
    public static final int MACHINE_Y = 60;
    public static final int INVENTORY_X = 77;
    public static final int INVENTORY_Y = 136;
    private static final int OUTPUT_COLUMNS = 7;

    public final LoomBlockEntity loom;
    /** Die Plätze sind nur im Reiter Vorrat zu sehen. Auf dem Server sind sie immer aktiv. */
    public boolean slotsVisible = true;
    private final boolean server;

    public LoomMenu(int id, Inventory inventory, RegistryFriendlyByteBuf data) {
        this(id, inventory, clientLoom(inventory.player.level(), data.readBlockPos()));
    }

    /** Ist der Chunk beim Spieler noch nicht da, öffnet sich ein leeres Menü statt eines Fehlers, der ihn vom Server wirft. */
    private static LoomBlockEntity clientLoom(Level level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof LoomBlockEntity loom) {
            return loom;
        }
        LoomBlockEntity empty = new LoomBlockEntity(pos, ModContent.LOOM.get().defaultBlockState());
        empty.setLevel(level);
        return empty;
    }

    public LoomMenu(int id, Inventory inventory, LoomBlockEntity loom) {
        super(ModContent.LOOM_MENU.get(), id);
        this.loom = loom;
        server = !inventory.player.level().isClientSide;
        addSlot(new MachineSlot(loom.items(), LoomBlockEntity.BAIT_SLOT, BAIT_X, MACHINE_Y));
        for (int i = 0; i < LoomBlockEntity.INPUTS; i++) {
            addSlot(new MachineSlot(loom.items(), LoomBlockEntity.FIRST_INPUT + i, INPUT_X + i * 18, MACHINE_Y));
        }
        for (int i = 0; i < LoomBlockEntity.OUTPUTS; i++) {
            addSlot(new MachineSlot(loom.items(), LoomBlockEntity.FIRST_OUTPUT + i,
                    OUTPUT_X + i % OUTPUT_COLUMNS * 18, MACHINE_Y - 9 + i / OUTPUT_COLUMNS * 18));
        }
        for (int i = 0; i < 36; i++) {
            boolean hotbar = i < 9;
            addSlot(new PlayerSlot(inventory, i, INVENTORY_X + i % 9 * 18, INVENTORY_Y + (hotbar ? 58 : (i / 9 - 1) * 18)));
        }
        if (server) {
            loom.addViewer(1);
        }
    }

    private final class MachineSlot extends SlotItemHandler {
        MachineSlot(IItemHandler handler, int index, int x, int y) {
            super(handler, index, x, y);
        }

        @Override
        public boolean isActive() {
            return slotsVisible;
        }
    }

    private final class PlayerSlot extends Slot {
        PlayerSlot(Inventory inventory, int index, int x, int y) {
            super(inventory, index, x, y);
        }

        @Override
        public boolean isActive() {
            return slotsVisible;
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        boolean moved = index < LoomBlockEntity.SLOTS
                ? moveItemStackTo(stack, LoomBlockEntity.SLOTS, slots.size(), true)
                : moveItemStackTo(stack, 0, LoomBlockEntity.FIRST_OUTPUT, false);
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
    public void removed(Player player) {
        super.removed(player);
        if (server) {
            loom.addViewer(-1);
        }
    }

    @Override
    public boolean stillValid(Player player) {
        return loom.stillValid(player);
    }
}
