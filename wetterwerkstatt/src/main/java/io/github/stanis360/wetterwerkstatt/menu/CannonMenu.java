package io.github.stanis360.wetterwerkstatt.menu;

import io.github.stanis360.wetterwerkstatt.ModContent;
import io.github.stanis360.wetterwerkstatt.block.CannonBlockEntity;
import io.github.stanis360.wetterwerkstatt.world.WeatherCell;
import io.github.stanis360.wetterwerkstatt.world.WeatherMap;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.DataSlot;
import net.neoforged.neoforge.items.SlotItemHandler;

public final class CannonMenu extends MachineMenu<CannonBlockEntity> {
    public static final int WIDTH = 230;
    public static final int HEIGHT = 222;
    public static final int STEP_X = 8;
    public static final int STEP_Y = 88;
    public static final int UPGRADE_X = 178;
    public static final int UPGRADE_Y = 140;

    public static final int SHOOT = 0;
    public static final int AUTO = 1;
    public static final int NARROWER = 2;
    public static final int WIDER = 3;
    public static final int FORGET = 4;
    public static final int STOP = 5;

    private final DataSlot driven = new DataSlot() {
        private int shown;

        @Override
        public int get() {
            WeatherCell cell = machine.current();
            return cell != null && machine.getLevel() instanceof ServerLevel server ? WeatherMap.of(server).machines(cell) : shown;
        }

        @Override
        public void set(int value) {
            shown = value;
        }
    };

    public CannonMenu(int id, Inventory inventory, RegistryFriendlyByteBuf data) {
        this(id, inventory, (CannonBlockEntity) inventory.player.level().getBlockEntity(data.readBlockPos()));
    }

    public CannonMenu(int id, Inventory inventory, CannonBlockEntity cannon) {
        super(ModContent.CANNON_MENU.get(), id, cannon, CannonBlockEntity.SLOTS);
        for (int i = 0; i < CannonBlockEntity.STEPS; i++) {
            addSlot(new SlotItemHandler(cannon.items(), i, STEP_X + i * 18, STEP_Y));
        }
        for (int i = CannonBlockEntity.STEPS; i < CannonBlockEntity.SLOTS; i++) {
            addSlot(new SlotItemHandler(cannon.items(), i, UPGRADE_X, UPGRADE_Y + (i - CannonBlockEntity.STEPS) * 20));
        }
        addInventory(inventory, 8, 140);
        addDataSlot(driven);
    }

    /** Wie viele Anlagen das Wetter über der Kanone gerade schneller macht. */
    public int driven() {
        return driven.get();
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        switch (id) {
            case SHOOT -> machine.shoot();
            case AUTO -> machine.toggleAutomatic();
            case NARROWER -> machine.changeRadius(-1);
            case WIDER -> machine.changeRadius(1);
            case FORGET -> machine.forgetPlan();
            case STOP -> machine.stopWeather();
            default -> {
                return false;
            }
        }
        return true;
    }
}
