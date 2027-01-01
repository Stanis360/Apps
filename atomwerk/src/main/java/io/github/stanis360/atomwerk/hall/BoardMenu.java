package io.github.stanis360.atomwerk.hall;

import io.github.stanis360.atomwerk.Content;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

public final class BoardMenu extends AbstractContainerMenu {
    public final Board board;
    private final BlockEntity entity;
    private final Player player;
    private int age;

    public static BoardMenu client(int id, Inventory inventory, RegistryFriendlyByteBuf buf) {
        return new BoardMenu(id, inventory, (Board) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public BoardMenu(int id, Inventory inventory, Board board) {
        super(Content.BOARD.get(), id);
        this.board = board;
        entity = (BlockEntity) board;
        player = inventory.player;
    }

    @Override
    public void broadcastChanges() {
        super.broadcastChanges();
        if (player instanceof ServerPlayer there && age++ % 10 == 0) {
            there.connection.send(ClientboundBlockEntityDataPacket.create(entity, (e, registries) -> board.look(registries)));
        }
    }

    @Override
    public boolean clickMenuButton(Player player, int button) {
        board.press((ServerPlayer) player, button);
        age = 0;
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        // Die Wand ist breit, deshalb darf man auch am Rand stehen.
        return !entity.isRemoved() && entity.getBlockPos().closerToCenterThan(player.position(), 20);
    }
}
