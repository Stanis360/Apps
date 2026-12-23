package io.github.stanis360.spiegelinsel.menu;

import io.github.stanis360.spiegelinsel.ModContent;
import io.github.stanis360.spiegelinsel.block.MirrorBlockEntity;
import io.github.stanis360.spiegelinsel.block.MirrorStore;
import io.github.stanis360.spiegelinsel.item.UpgradeItem;
import io.github.stanis360.spiegelinsel.logic.MirrorMath;
import io.github.stanis360.spiegelinsel.net.StoreClickPayload;
import io.github.stanis360.spiegelinsel.net.StoreListPayload;
import io.github.stanis360.spiegelinsel.reverse.Kind;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.SlotItemHandler;

public final class MirrorMenu extends AbstractContainerMenu {
    public static final int WIDTH = 312;
    public static final int HEIGHT = 240;
    public static final int RIGHT_X = 142;
    public static final int INVENTORY_Y = 158;
    public static final int UPGRADE_X = 9;
    public static final int UPGRADE_Y = 163;
    public static final int UPGRADE_STEP = 18;
    public static final int FEED_X = UPGRADE_X + 6 * UPGRADE_STEP + 1;
    public static final int HAND_X = RIGHT_X + 1;
    public static final int HAND_Y = 53;
    public static final int FEED_SLOT = MirrorBlockEntity.SLOTS;
    private static final int MACHINE_SLOTS = FEED_SLOT + 1;

    public static final int BUTTON_TOGGLE = 100;
    public static final int BUTTON_ACT = 200;
    public static final int BUTTON_AUTO = 300;
    public static final int BUTTON_SHARDS = 301;
    public static final int BUTTON_LOWER = 302;
    public static final int BUTTON_HIGHER = 303;

    public final MirrorBlockEntity mirror;
    /** Zuletzt an diesen Spieler geschickter Stand des Ausgabelagers. */
    public int sentStoreVersion = -1;
    private List<StoreListPayload.Row> stored = List.of();

    public MirrorMenu(int id, Inventory inventory, RegistryFriendlyByteBuf data) {
        this(id, inventory, (MirrorBlockEntity) inventory.player.level().getBlockEntity(data.readBlockPos()));
    }

    public MirrorMenu(int id, Inventory inventory, MirrorBlockEntity mirror) {
        super(ModContent.MIRROR_MENU.get(), id);
        this.mirror = mirror;
        for (int i = 0; i < MirrorBlockEntity.HAND_SLOT; i++) {
            addSlot(new SlotItemHandler(mirror.items(), i, UPGRADE_X + i * UPGRADE_STEP, UPGRADE_Y));
        }
        addSlot(new SlotItemHandler(mirror.items(), MirrorBlockEntity.HAND_SLOT, HAND_X, HAND_Y));
        addSlot(new FeedSlot(FEED_X, UPGRADE_Y));
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, 9 + row * 9 + col, RIGHT_X + 1 + col * 18, INVENTORY_Y + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, RIGHT_X + 1 + col * 18, INVENTORY_Y + 58));
        }
    }

    /** Was hier landet, geht denselben Weg wie aus einem Rohr. */
    private final class FeedSlot extends Slot {
        FeedSlot(int x, int y) {
            super(new SimpleContainer(1), 0, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return mirror.route(stack) != null;
        }

        @Override
        public void setChanged() {
            super.setChanged();
            if (mirror.getLevel() != null && !mirror.getLevel().isClientSide && hasItem()) {
                container.setItem(0, mirror.insertToReverse(getItem()));
            }
        }
    }

    public List<StoreListPayload.Row> stored() {
        return stored;
    }

    public void setStored(List<StoreListPayload.Row> rows) {
        stored = rows;
    }

    public void clickStore(Player player, ItemStack item, int action) {
        MirrorStore.Entry entry = mirror.store().find(item);
        if (entry == null) {
            return;
        }
        switch (action) {
            case StoreClickPayload.TAKE -> {
                if (getCarried().isEmpty()) {
                    setCarried(mirror.store().take(entry, Long.MAX_VALUE, false));
                }
            }
            case StoreClickPayload.TAKE_TO_INVENTORY -> {
                ItemStack offered = mirror.store().take(entry, Long.MAX_VALUE, true);
                int before = offered.getCount();
                moveItemStackTo(offered, MACHINE_SLOTS, slots.size(), true);
                mirror.store().take(entry, before - offered.getCount(), false);
            }
            case StoreClickPayload.TOGGLE_DISCARDED -> mirror.store().toggleDiscarded(entry);
            default -> { }
        }
    }

    /** Regler und Knöpfe schicken ihren Wert als Knopfnummer, das erspart eigene Netzwerkpakete. */
    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id >= 0 && id <= MirrorMath.MAX_RETURN_SETTING) {
            mirror.setReturnSetting(id);
        } else if (id >= BUTTON_TOGGLE && id < BUTTON_TOGGLE + Kind.COUNT) {
            mirror.toggle(Kind.values()[id - BUTTON_TOGGLE]);
        } else if (id >= BUTTON_ACT && id < BUTTON_ACT + Kind.COUNT) {
            mirror.act(Kind.values()[id - BUTTON_ACT]);
        } else {
            switch (id) {
                case BUTTON_AUTO -> mirror.toggleAutoOutput();
                case BUTTON_SHARDS -> mirror.takeShards(player);
                case BUTTON_LOWER -> mirror.shiftPlane(-1);
                case BUTTON_HIGHER -> mirror.shiftPlane(1);
                default -> {
                    return false;
                }
            }
        }
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        boolean moved = index < MACHINE_SLOTS ? moveItemStackTo(stack, MACHINE_SLOTS, slots.size(), true)
                : stack.getItem() instanceof UpgradeItem ? moveItemStackTo(stack, 0, MirrorBlockEntity.HAND_SLOT, false)
                : moveItemStackTo(stack, MirrorBlockEntity.HAND_SLOT, FEED_SLOT, false);
        if (!moved) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return original;
    }

    @Override
    public boolean stillValid(Player player) {
        return mirror.getLevel() != null && !mirror.isRemoved()
                && stillValid(ContainerLevelAccess.create(mirror.getLevel(), mirror.getBlockPos()), player, ModContent.MIRROR.get());
    }

    /** Was nicht mehr in den Eingang gepasst hat, bekommt der Spieler zurück. */
    @Override
    public void removed(Player player) {
        super.removed(player);
        if (!player.level().isClientSide) {
            clearContainer(player, slots.get(FEED_SLOT).container);
        }
    }
}
