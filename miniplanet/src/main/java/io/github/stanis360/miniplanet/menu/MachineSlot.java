package io.github.stanis360.miniplanet.menu;

import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.SlotItemHandler;

/** Meldet auch dann eine Änderung, wenn Umschalt-Klick einen vorhandenen Stapel direkt vergrößert. */
final class MachineSlot extends SlotItemHandler {
    private final Runnable onChange;

    MachineSlot(IItemHandler items, int index, int x, int y, Runnable onChange) {
        super(items, index, x, y);
        this.onChange = onChange;
    }

    @Override
    public void setChanged() {
        super.setChanged();
        onChange.run();
    }
}
