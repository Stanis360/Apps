package io.github.stanis360.stadtimglas.menu;

import io.github.stanis360.stadtimglas.ModContent;
import io.github.stanis360.stadtimglas.block.CityBlockEntity;
import io.github.stanis360.stadtimglas.craft.Stock;
import io.github.stanis360.stadtimglas.logic.BuildingType;
import io.github.stanis360.stadtimglas.logic.CityGrid;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.SlotItemHandler;

public final class CityMenu extends AbstractContainerMenu {
    public static final int WIDTH = 256;
    public static final int HEIGHT = 240;
    public static final int PANTRY_X = 10;
    public static final int PANTRY_Y = 127;
    public static final int INVENTORY_X = 48;
    public static final int INVENTORY_Y = 159;

    /** Knöpfe schicken nur eine Zahl. Die Hunderttausender sagen, was gemeint ist, der Rest ist der Wert. */
    private static final int KIND = 100_000;
    public static final int BUILD = 0;
    public static final int UPGRADE = KIND;
    public static final int WISH = 2 * KIND;
    public static final int SKIP_WISH = 3 * KIND;
    public static final int ORDER_LESS = 4 * KIND;
    public static final int ORDER_MORE = 5 * KIND;
    public static final int ORDER_RECIPE = 6 * KIND;
    public static final int STOCK = 7 * KIND;
    public static final int STOCK_HALF = 8 * KIND;
    public static final int STOCK_MOVE = 9 * KIND;

    public final CityBlockEntity city;
    /** Nur auf der Spielerseite: Die Speisekammer ist bloß auf einem Reiter zu sehen. */
    public boolean showPantry;

    public CityMenu(int id, Inventory inventory, RegistryFriendlyByteBuf data) {
        this(id, inventory, (CityBlockEntity) inventory.player.level().getBlockEntity(data.readBlockPos()));
    }

    public CityMenu(int id, Inventory inventory, CityBlockEntity city) {
        super(ModContent.CITY_MENU.get(), id);
        this.city = city;
        for (int i = 0; i < CityBlockEntity.PANTRY; i++) {
            addSlot(new SlotItemHandler(city.pantry(), i, PANTRY_X + i * 18, PANTRY_Y) {
                @Override
                public boolean isActive() {
                    return showPantry || city.getLevel() == null || !city.getLevel().isClientSide;
                }
            });
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, 9 + row * 9 + col, INVENTORY_X + col * 18, INVENTORY_Y + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, INVENTORY_X + col * 18, INVENTORY_Y + 58));
        }
    }

    /** Code 0 reißt ab. */
    public static int buildButton(int lot, int code) {
        return BUILD + code * CityGrid.SIZE + lot;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id < 0 || !(player instanceof ServerPlayer serverPlayer)) {
            return false;
        }
        int value = id % KIND;
        switch (id - value) {
            case BUILD -> {
                BuildingType type = BuildingType.of(value / CityGrid.SIZE);
                int lot = value % CityGrid.SIZE;
                return type == null ? city.demolish(lot, player) : city.build(lot, type, player.getInventory());
            }
            case UPGRADE -> {
                Component problem = city.upgrade(player);
                if (problem != null) {
                    player.sendSystemMessage(problem);
                }
            }
            case WISH -> city.fulfilWish(serverPlayer);
            case SKIP_WISH -> city.skipWish();
            case ORDER_LESS -> city.changeAmount(value, false);
            case ORDER_MORE -> city.changeAmount(value, true);
            case ORDER_RECIPE -> city.nextRecipe(value);
            case STOCK, STOCK_HALF -> clickStock(value, id - value == STOCK_HALF);
            case STOCK_MOVE -> moveStock(player, value);
            default -> {
                return false;
            }
        }
        return true;
    }

    /** Mit etwas in der Hand legt man hinein, mit leerer Hand nimmt man einen Stapel oder die Hälfte davon. */
    private void clickStock(int slot, boolean half) {
        if (slot >= Stock.SLOTS) {
            return;
        }
        ItemStack carried = getCarried();
        if (!carried.isEmpty()) {
            int stored = city.stock().insert(carried, half ? 1 : carried.getCount(), false);
            carried.shrink(stored);
            setCarried(carried);
        } else {
            int stack = Math.min(city.stock().kind(slot).getMaxStackSize(), city.stock().count(slot));
            setCarried(city.stock().extract(slot, half ? (stack + 1) / 2 : stack, false));
        }
        city.sync();
    }

    private void moveStock(Player player, int slot) {
        if (slot >= Stock.SLOTS) {
            return;
        }
        ItemStack stack = city.stock().extract(slot, city.stock().kind(slot).getMaxStackSize(), true);
        int before = stack.getCount();
        moveItemStackTo(stack, CityBlockEntity.PANTRY, slots.size(), true);
        city.stock().extract(slot, before - stack.getCount(), false);
        city.sync();
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        if (index < CityBlockEntity.PANTRY) {
            ItemStack original = stack.copy();
            if (!moveItemStackTo(stack, CityBlockEntity.PANTRY, slots.size(), true)) {
                return ItemStack.EMPTY;
            }
            slot.setByPlayer(stack);
            return original;
        }
        // Das Lager liegt nicht in Slots, darum entscheidet hier nur der Server.
        if (!player.level().isClientSide) {
            slot.setByPlayer(city.store(stack.copy()));
            city.sync();
        }
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        double reach = 8 + CityGrid.radius(city.tier());
        return !city.isRemoved() && city.getLevel() == player.level() && player.distanceToSqr(city.getBlockPos().getCenter()) < reach * reach;
    }
}
