package io.github.stanis360.atomwerk.machine;

import net.minecraft.world.MenuProvider;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.items.ItemStackHandler;

/** Eine Maschine mit Menü. Den ganzen Stand liefert ihr Update-Paket. */
public interface Panel extends MenuProvider {
    ItemStackHandler slots();

    Status status();

    /** Knopf im Menü, auf dem Server. */
    void press(int button);

    @Override
    default AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new PanelMenu(id, inventory, this);
    }
}
