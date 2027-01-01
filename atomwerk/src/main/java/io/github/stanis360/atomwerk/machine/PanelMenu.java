package io.github.stanis360.atomwerk.machine;

import io.github.stanis360.atomwerk.Content;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.items.SlotItemHandler;

public final class PanelMenu extends AbstractContainerMenu {
    public final Panel panel;
    private final BlockEntity entity;
    private final Player player;
    private final int own;

    public static PanelMenu client(int id, Inventory inventory, RegistryFriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        return new PanelMenu(id, inventory, (Panel) inventory.player.level().getBlockEntity(pos));
    }

    public PanelMenu(int id, Inventory inventory, Panel panel) {
        super(Content.MENU.get(), id);
        this.panel = panel;
        this.entity = (BlockEntity) panel;
        this.player = inventory.player;
        int[][] places = panel instanceof Splitter ? new int[][] {{14, 30}, {14, 66}}
                : panel instanceof Fuser ? new int[][] {{170, 92}, {170, 24}} : new int[][] {{170, 92}};
        for (int i = 0; i < places.length; i++) {
            addSlot(new SlotItemHandler(panel.slots(), i, places[i][0], places[i][1]));
        }
        own = places.length;
        for (int y = 0; y < 3; y++) {
            for (int x = 0; x < 9; x++) {
                addSlot(new Slot(inventory, 9 + y * 9 + x, 20 + x * 18, 132 + y * 18));
            }
        }
        for (int x = 0; x < 9; x++) {
            addSlot(new Slot(inventory, x, 20 + x * 18, 190));
        }
    }

    @Override
    public void broadcastChanges() {
        super.broadcastChanges();
        if (player instanceof ServerPlayer there && there.tickCount % 4 == 0) {
            there.connection.send(ClientboundBlockEntityDataPacket.create(entity));
        }
    }

    @Override
    public boolean clickMenuButton(Player player, int button) {
        panel.press(button);
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        if (index < own ? !moveItemStackTo(stack, own, slots.size(), true) : !moveItemStackTo(stack, 0, own, false)) {
            return ItemStack.EMPTY;
        }
        slot.setByPlayer(stack.isEmpty() ? ItemStack.EMPTY : stack);
        return before;
    }

    @Override
    public boolean stillValid(Player player) {
        return !entity.isRemoved() && player.canInteractWithBlock(entity.getBlockPos(), 4);
    }
}
