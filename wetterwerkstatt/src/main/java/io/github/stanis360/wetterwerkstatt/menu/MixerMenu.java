package io.github.stanis360.wetterwerkstatt.menu;

import io.github.stanis360.wetterwerkstatt.ModContent;
import io.github.stanis360.wetterwerkstatt.block.MixerBlockEntity;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.items.SlotItemHandler;

public final class MixerMenu extends MachineMenu<MixerBlockEntity> {
    public static final int WIDTH = 176;
    public static final int HEIGHT = 196;
    /** Ecken der fünf Plätze in der Reihenfolge des Kessels. */
    public static final int[][] SLOT = {{26, 34}, {26, 66}, {80, 81}, {134, 42}, {134, 72}};

    public MixerMenu(int id, Inventory inventory, RegistryFriendlyByteBuf data) {
        this(id, inventory, (MixerBlockEntity) inventory.player.level().getBlockEntity(data.readBlockPos()));
    }

    public MixerMenu(int id, Inventory inventory, MixerBlockEntity mixer) {
        super(ModContent.MIXER_MENU.get(), id, mixer, MixerBlockEntity.SLOTS);
        for (int i = 0; i < MixerBlockEntity.SLOTS; i++) {
            addSlot(new SlotItemHandler(mixer.items(), i, SLOT[i][0], SLOT[i][1]));
        }
        addInventory(inventory, 8, 114);
    }
}
