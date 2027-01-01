package io.github.stanis360.atomwerk.hall;

import io.github.stanis360.atomwerk.machine.Status;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Eine Maschine, die der Leitstand sieht und schaltet. */
public interface Remote {
    Status status();

    boolean off();

    void off(boolean off);

    /** Strom je Tick, wenn sie läuft. */
    int use();

    /** Was sie gerade macht, leer ohne Auswahl. */
    default ItemStack making() {
        return ItemStack.EMPTY;
    }

    /** Was in der Liste hinter dem Namen steht. */
    default Component detail() {
        return making().isEmpty() ? Component.empty() : making().getHoverName();
    }
}
