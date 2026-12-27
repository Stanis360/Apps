package io.github.stanis360.leviathan.menu;

import io.github.stanis360.leviathan.ModContent;
import io.github.stanis360.leviathan.block.NestEntity;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;

public final class NestMenu extends MachineMenu<NestEntity> {
    public NestMenu(int id, Inventory inventory, RegistryFriendlyByteBuf data) {
        this(id, inventory, MachineMenu.<NestEntity>find(inventory, data));
    }

    public NestMenu(int id, Inventory inventory, NestEntity nest) {
        super(ModContent.NEST_MENU.get(), id, nest);
        slot(NestEntity.FIRST_SLOT, 9, INVENTORY_Y);
        slot(NestEntity.SECOND_SLOT, 29, INVENTORY_Y);
        slot(NestEntity.FOOD_SLOT, 9, INVENTORY_Y + 58);
        slot(NestEntity.FOOD_SLOT + 1, 29, INVENTORY_Y + 58);
        slot(NestEntity.CHILD_SLOT, 49, INVENTORY_Y);
        inventory(inventory);
    }
}
