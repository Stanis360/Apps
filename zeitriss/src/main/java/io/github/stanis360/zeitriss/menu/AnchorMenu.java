package io.github.stanis360.zeitriss.menu;

import io.github.stanis360.zeitriss.ModContent;
import io.github.stanis360.zeitriss.block.AnchorBlockEntity;
import io.github.stanis360.zeitriss.block.RiftStore;
import io.github.stanis360.zeitriss.logic.RiftMath;
import io.github.stanis360.zeitriss.net.EpochsPayload;
import io.github.stanis360.zeitriss.net.StoreClickPayload;
import io.github.stanis360.zeitriss.net.StorePayload;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.SlotItemHandler;

public final class AnchorMenu extends AbstractContainerMenu {
    public static final int WIDTH = 318;
    public static final int HEIGHT = 238;
    public static final int INVENTORY_X = 79;
    public static final int INVENTORY_Y = 156;
    public static final int UPGRADE_X = 9;
    public static final int LOOP_X = 252;

    /** 0 bis 100 stellt die Öffnung ein, die übrigen Knöpfe folgen darüber. */
    public static final int BUTTON_TOGGLE = 200;
    public static final int BUTTON_AUTO = 201;
    public static final int BUTTON_BEST = 202;
    public static final int BUTTON_THRESHOLD = 300;
    public static final int BUTTON_EPOCH = 500;

    public final AnchorBlockEntity anchor;
    /** Zuletzt an diesen Spieler geschickter Stand. */
    public int sentStoreVersion = -1;
    public int sentHaulVersion = -1;
    public int sentEpochs;
    private List<StorePayload.Row> store = List.of();
    private List<StorePayload.Row> haul = List.of();
    private List<EpochsPayload.View> epochs = List.of();

    public AnchorMenu(int id, Inventory inventory, RegistryFriendlyByteBuf data) {
        this(id, inventory, (AnchorBlockEntity) inventory.player.level().getBlockEntity(data.readBlockPos()));
    }

    public AnchorMenu(int id, Inventory inventory, AnchorBlockEntity anchor) {
        super(ModContent.ANCHOR_MENU.get(), id);
        this.anchor = anchor;
        for (int i = 0; i < AnchorBlockEntity.FIRST_LOOP_SLOT; i++) {
            addSlot(new MachineSlot(i, UPGRADE_X + i % 3 * 20, INVENTORY_Y + i / 3 * 20));
        }
        for (int i = 0; i < RiftMath.MAX_LOOPS; i++) {
            addSlot(new MachineSlot(AnchorBlockEntity.FIRST_LOOP_SLOT + i, LOOP_X + i % 3 * 20, INVENTORY_Y + i / 3 * 20));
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

    private final class MachineSlot extends SlotItemHandler {
        MachineSlot(int index, int x, int y) {
            super(anchor.items(), index, x, y);
        }

        @Override
        public void setChanged() {
            super.setChanged();
            anchor.upgradesChanged();
        }
    }

    public List<StorePayload.Row> rows(boolean unsafe) {
        return unsafe ? haul : store;
    }

    public void setRows(boolean unsafe, List<StorePayload.Row> rows) {
        if (unsafe) {
            haul = rows;
        } else {
            store = rows;
        }
    }

    public List<EpochsPayload.View> epochs() {
        return epochs;
    }

    public void setEpochs(List<EpochsPayload.View> views) {
        epochs = views;
    }

    public void clickStore(Player player, ItemStack item, int action) {
        RiftStore store = anchor.store();
        RiftStore.Entry entry = store.find(item);
        if (entry == null) {
            return;
        }
        switch (action) {
            case StoreClickPayload.TAKE -> {
                if (getCarried().isEmpty()) {
                    setCarried(store.take(entry, Long.MAX_VALUE, false));
                }
            }
            case StoreClickPayload.TAKE_TO_INVENTORY -> {
                ItemStack offered = store.take(entry, Long.MAX_VALUE, true);
                int before = offered.getCount();
                moveItemStackTo(offered, AnchorBlockEntity.SLOTS, slots.size(), true);
                store.take(entry, before - offered.getCount(), false);
            }
            case StoreClickPayload.TOGGLE_DROPPED -> store.toggleDropped(entry);
            default -> { }
        }
    }

    /** Regler und Knöpfe schicken ihren Wert als Knopfnummer, das erspart eigene Netzwerkpakete. */
    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id >= 0 && id <= RiftMath.MAX_OPENING) {
            anchor.setOpening(id);
        } else if (id == BUTTON_TOGGLE) {
            anchor.toggle();
        } else if (id == BUTTON_AUTO) {
            anchor.toggleAuto();
        } else if (id == BUTTON_BEST) {
            anchor.toggleKeepBest();
        } else if (id >= BUTTON_THRESHOLD && id <= BUTTON_THRESHOLD + 100) {
            anchor.setThreshold(id - BUTTON_THRESHOLD);
        } else if (id >= BUTTON_EPOCH) {
            anchor.selectEpoch(id - BUTTON_EPOCH);
        } else {
            return false;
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
        boolean moved = index < AnchorBlockEntity.SLOTS
                ? moveItemStackTo(stack, AnchorBlockEntity.SLOTS, slots.size(), true)
                : moveItemStackTo(stack, 0, AnchorBlockEntity.SLOTS, false);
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
        return anchor.getLevel() != null && !anchor.isRemoved()
                && stillValid(ContainerLevelAccess.create(anchor.getLevel(), anchor.getBlockPos()), player, ModContent.ANCHOR.get());
    }
}
