package io.github.stanis360.leviathan.menu;

import io.github.stanis360.leviathan.ModContent;
import io.github.stanis360.leviathan.block.DockEntity;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;

public final class DockMenu extends MachineMenu<DockEntity> {
    public static final int BUTTON_RIDE = 1;
    public static final int BUTTON_MOLT = 2;
    public static final int BUTTON_CLOSER = 3;
    public static final int BUTTON_FARTHER = 4;
    public static final int BUTTON_LOWER = 5;
    public static final int BUTTON_HIGHER = 6;
    public static final int BUTTON_TURN = 7;

    public DockMenu(int id, Inventory inventory, RegistryFriendlyByteBuf data) {
        this(id, inventory, MachineMenu.<DockEntity>find(inventory, data));
    }

    public DockMenu(int id, Inventory inventory, DockEntity dock) {
        super(ModContent.DOCK_MENU.get(), id, dock);
        slot(DockEntity.PEARL_SLOT, 9, INVENTORY_Y);
        for (int i = 0; i < DockEntity.FOOD_SLOTS; i++) {
            slot(DockEntity.FOOD_SLOT + i, 9 + i * 20, INVENTORY_Y + 58);
        }
        slot(DockEntity.BRUSH_SLOT, 29, INVENTORY_Y);
        slot(DockEntity.FEEDER_SLOT, 49, INVENTORY_Y);
        inventory(inventory);
    }

    @Override
    protected boolean press(Player player, int id) {
        switch (id) {
            case BUTTON_RIDE -> {
                if (!player.level().isClientSide && machine.ride(player)) {
                    player.closeContainer();
                }
            }
            case BUTTON_MOLT -> machine.molt();
            case BUTTON_CLOSER -> machine.shift(-1, 0, 0);
            case BUTTON_FARTHER -> machine.shift(1, 0, 0);
            case BUTTON_LOWER -> machine.shift(0, -1, 0);
            case BUTTON_HIGHER -> machine.shift(0, 1, 0);
            case BUTTON_TURN -> machine.shift(0, 0, 1);
            default -> {
                return false;
            }
        }
        return true;
    }
}
