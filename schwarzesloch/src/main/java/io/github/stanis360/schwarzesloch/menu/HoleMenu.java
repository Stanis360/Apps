package io.github.stanis360.schwarzesloch.menu;

import io.github.stanis360.schwarzesloch.ModContent;
import io.github.stanis360.schwarzesloch.block.HoleBlockEntity;
import io.github.stanis360.schwarzesloch.block.LootStore;
import io.github.stanis360.schwarzesloch.fusion.FusionRecipe;
import io.github.stanis360.schwarzesloch.logic.HoleMath;
import io.github.stanis360.schwarzesloch.net.LootClickPayload;
import io.github.stanis360.schwarzesloch.net.LootListPayload;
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

public final class HoleMenu extends AbstractContainerMenu {
    public static final int WIDTH = 304;
    public static final int HEIGHT = 238;
    /** Mitte des gezeichneten Lochs, um die die Schatten im Kreis liegen. */
    public static final int HOLE_X = 71;
    public static final int HOLE_Y = 80;
    public static final int ORBIT_RADIUS = 48;
    public static final int INVENTORY_X = 72;
    public static final int INVENTORY_Y = 156;
    public static final int UPGRADE_X = 9;
    public static final int FEED_SLOT = HoleBlockEntity.SLOTS;
    private static final int MACHINE_SLOTS = FEED_SLOT + 1;

    public static final int BUTTON_AUTO = 200;
    public static final int BUTTON_EXPERIENCE = 201;
    public static final int BUTTON_FUSION = 1000;

    public final HoleBlockEntity hole;
    /** Zuletzt an diesen Spieler geschickter Stand des Beutelagers. */
    public int sentLootVersion = -1;
    private List<LootListPayload.Row> loot = List.of();

    public HoleMenu(int id, Inventory inventory, RegistryFriendlyByteBuf data) {
        this(id, inventory, (HoleBlockEntity) inventory.player.level().getBlockEntity(data.readBlockPos()));
    }

    public HoleMenu(int id, Inventory inventory, HoleBlockEntity hole) {
        super(ModContent.HOLE_MENU.get(), id);
        this.hole = hole;
        for (int i = 0; i < HoleMath.MAX_ORBITS; i++) {
            double angle = Math.PI * 2 * i / HoleMath.MAX_ORBITS - Math.PI / 2;
            addSlot(new SlotItemHandler(hole.items(), i, HOLE_X - 8 + (int) Math.round(Math.cos(angle) * ORBIT_RADIUS),
                    HOLE_Y - 8 + (int) Math.round(Math.sin(angle) * ORBIT_RADIUS)));
        }
        for (int i = HoleBlockEntity.FIRST_UPGRADE_SLOT; i < HoleBlockEntity.SLOTS; i++) {
            int index = i - HoleBlockEntity.FIRST_UPGRADE_SLOT;
            addSlot(new SlotItemHandler(hole.items(), i, UPGRADE_X + index % 3 * 19, INVENTORY_Y + index / 3 * 19));
        }
        addSlot(new FeedSlot(UPGRADE_X + 2 * 19, INVENTORY_Y + 2 * 19));
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, 9 + row * 9 + col, INVENTORY_X + col * 18, INVENTORY_Y + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, INVENTORY_X + col * 18, INVENTORY_Y + 58));
        }
    }

    /** Alles, was hier landet, ist sofort im Loch. */
    private final class FeedSlot extends Slot {
        FeedSlot(int x, int y) {
            super(new SimpleContainer(1), 0, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return hole.feed(stack, true).getCount() < stack.getCount();
        }

        @Override
        public void setChanged() {
            super.setChanged();
            if (hole.getLevel() != null && !hole.getLevel().isClientSide && hasItem()) {
                container.setItem(0, hole.feed(getItem(), false));
            }
        }
    }

    public List<LootListPayload.Row> loot() {
        return loot;
    }

    public void setLoot(List<LootListPayload.Row> rows) {
        loot = rows;
    }

    public void clickLoot(Player player, ItemStack item, int action) {
        LootStore.Entry entry = hole.loot().find(item);
        if (entry == null) {
            return;
        }
        switch (action) {
            case LootClickPayload.TAKE -> {
                if (getCarried().isEmpty()) {
                    setCarried(hole.loot().take(entry, Long.MAX_VALUE, false));
                }
            }
            case LootClickPayload.TAKE_TO_INVENTORY -> {
                ItemStack offered = hole.loot().take(entry, Long.MAX_VALUE, true);
                int before = offered.getCount();
                moveItemStackTo(offered, MACHINE_SLOTS, slots.size(), true);
                hole.loot().take(entry, before - offered.getCount(), false);
            }
            case LootClickPayload.TOGGLE_EATEN -> hole.loot().toggleEaten(entry);
            default -> { }
        }
    }

    /** Regler und Knöpfe schicken ihren Wert als Knopfnummer, das erspart eigene Netzwerkpakete. */
    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id >= 0 && id <= HoleMath.MAX_NEARNESS) {
            hole.setNearness(id);
            return true;
        }
        if (id == BUTTON_AUTO) {
            hole.toggleAutoOutput();
            return true;
        }
        if (id == BUTTON_EXPERIENCE) {
            hole.giveExperience(player);
            return true;
        }
        List<FusionRecipe> fusions = hole.fusions();
        int fusion = id - BUTTON_FUSION;
        return fusion >= 0 && fusion < fusions.size() && hole.fuse(player, fusions.get(fusion));
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        boolean moved;
        if (index < MACHINE_SLOTS) {
            moved = moveItemStackTo(stack, MACHINE_SLOTS, slots.size(), true);
        } else if (stack.is(ModContent.FOOD)) {
            ItemStack rest = player.level().isClientSide ? stack : hole.feed(stack, false);
            moved = rest.getCount() < stack.getCount();
            stack.setCount(rest.getCount());
        } else {
            moved = moveItemStackTo(stack, 0, FEED_SLOT, false);
        }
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
        return hole.getLevel() != null && !hole.isRemoved()
                && stillValid(ContainerLevelAccess.create(hole.getLevel(), hole.getBlockPos()), player, ModContent.HOLE.get());
    }

    /** Falls im Futterplatz doch etwas liegen bleibt, bekommt es der Spieler zurück. */
    @Override
    public void removed(Player player) {
        super.removed(player);
        if (!player.level().isClientSide) {
            clearContainer(player, slots.get(FEED_SLOT).container);
        }
    }
}
