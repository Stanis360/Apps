package io.github.stanis360.weltenbaum.menu;

import java.util.function.Consumer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

final class MenuSlots {
    private MenuSlots() {}

    static void addInventory(Inventory inventory, int x, int y, Consumer<Slot> add) {
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                add.accept(new Slot(inventory, 9 + row * 9 + col, x + col * 18, y + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            add.accept(new Slot(inventory, col, x + col * 18, y + 58));
        }
    }
}
