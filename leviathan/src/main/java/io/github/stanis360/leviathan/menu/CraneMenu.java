package io.github.stanis360.leviathan.menu;

import io.github.stanis360.leviathan.ModContent;
import io.github.stanis360.leviathan.block.CraneEntity;
import io.github.stanis360.leviathan.body.Species;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;

public final class CraneMenu extends MachineMenu<CraneEntity> {
    public static final int BUTTON_ACT = 1;
    public static final int BUTTON_HOLD = 2;
    public static final int BUTTON_PILOT = 3;
    /** Ab hier steht jede Nummer für eine Art. */
    public static final int BUTTON_SPECIES = 100;

    public CraneMenu(int id, Inventory inventory, RegistryFriendlyByteBuf data) {
        this(id, inventory, MachineMenu.<CraneEntity>find(inventory, data));
    }

    public CraneMenu(int id, Inventory inventory, CraneEntity crane) {
        super(ModContent.CRANE_MENU.get(), id, crane);
        for (int i = 0; i < CraneEntity.UPGRADES.length; i++) {
            slot(i, 9 + i % 3 * 20, INVENTORY_Y + i / 3 * 19);
        }
        for (int i = CraneEntity.BAIT_SLOT; i < CraneEntity.SLOTS; i++) {
            slot(i, 9 + (i - CraneEntity.BAIT_SLOT) * 20, INVENTORY_Y + 58);
        }
        inventory(inventory);
    }

    @Override
    protected boolean press(Player player, int id) {
        switch (id) {
            case BUTTON_ACT -> machine.act();
            case BUTTON_HOLD -> machine.toggleHold();
            case BUTTON_PILOT -> machine.togglePilot();
            default -> {
                int species = id - BUTTON_SPECIES;
                if (species < 0 || species >= Species.values().length) {
                    return false;
                }
                machine.select(Species.byId(species));
            }
        }
        return true;
    }
}
