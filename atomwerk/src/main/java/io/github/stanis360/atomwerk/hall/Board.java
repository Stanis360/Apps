package io.github.stanis360.atomwerk.hall;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;

/** Ein Menü ohne Fächer: Periodensystem, Leitstand und Urknall-Kern. */
public interface Board extends MenuProvider {
    /** Was nur sehen muss, wer das Menü offen hat. */
    CompoundTag look(HolderLookup.Provider registries);

    void press(ServerPlayer player, int button);

    @Override
    default AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new BoardMenu(id, inventory, this);
    }
}
