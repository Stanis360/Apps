package io.github.stanis360.lebendeswerk.menu;

import io.github.stanis360.lebendeswerk.Content;
import io.github.stanis360.lebendeswerk.block.NestBlockEntity;
import io.github.stanis360.lebendeswerk.item.OrganItem;
import io.github.stanis360.lebendeswerk.logic.WorkMath;
import io.github.stanis360.lebendeswerk.net.WorkState;
import java.util.Set;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.SlotItemHandler;
import net.neoforged.neoforge.network.PacketDistributor;

public final class WorkMenu extends AbstractContainerMenu {
    public static final int WIDTH = 388;
    public static final int HEIGHT = 240;
    /** Der Raum links unten. Alle Stockwerke liegen übereinander, zu sehen ist immer nur eines. */
    public static final int CHAMBER_X = 12;
    public static final int CHAMBER_Y = 117;
    public static final int CHAMBER_W = 58;
    public static final int CHAMBER_H = 35;
    /** Wo in einem Raum das Fach mit dem Organ sitzt. */
    public static final int SLOT_X = 20;
    public static final int SLOT_Y = 4;
    public static final int INVENTORY_X = 13;
    public static final int INVENTORY_Y = 155;
    public static final int ALL = -1;
    public static final int NONE = -2;

    public final NestBlockEntity nest;
    /** Der Raum, mit dem das Menü aufgeht, oder -1. */
    public final int first;
    public WorkState state = WorkState.EMPTY;
    /** Nur am Bildschirm: welches Stockwerk zu sehen ist und ob das Inventar da ist. Auf dem Server ist immer alles erreichbar. */
    public int shownFloor = ALL;
    public boolean shownInventory = true;
    private int age;
    /** Welches Ziel der Spieler gerade ansieht und welche Dinge dafür zählen, damit das Menü weiß, was davon im ME-Lager liegt. */
    private String target = "";
    private Set<Item> things = Set.of();

    public WorkMenu(int id, Inventory inventory, RegistryFriendlyByteBuf data) {
        this(id, inventory, (NestBlockEntity) inventory.player.level().getBlockEntity(data.readBlockPos()), data.readVarInt() - 1);
    }

    public WorkMenu(int id, Inventory inventory, NestBlockEntity nest, int first) {
        super(Content.WORK_MENU.get(), id);
        this.nest = nest;
        this.first = first;
        for (int i = 0; i < WorkMath.CHAMBERS; i++) {
            int chamber = i;
            addSlot(new SlotItemHandler(nest.organs, i, CHAMBER_X + WorkMath.column(i) * CHAMBER_W + SLOT_X, CHAMBER_Y - WorkMath.row(i) * CHAMBER_H + SLOT_Y) {
                @Override
                public boolean isActive() {
                    return nest.hosts(chamber) && (shownFloor == ALL || shownFloor == WorkMath.floor(chamber));
                }

                @Override
                public boolean mayPlace(ItemStack stack) {
                    return nest.hosts(chamber) && super.mayPlace(stack);
                }
            });
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Pocket(inventory, 9 + row * 9 + col, INVENTORY_X + col * 18, INVENTORY_Y + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Pocket(inventory, col, INVENTORY_X + col * 18, INVENTORY_Y + 57));
        }
    }

    /** Ein Fach vom Inventar. Manche Seiten zeigen es nicht. */
    private final class Pocket extends Slot {
        Pocket(Inventory inventory, int index, int x, int y) {
            super(inventory, index, x, y);
        }

        @Override
        public boolean isActive() {
            return shownInventory;
        }
    }

    @Override
    public void broadcastChanges() {
        super.broadcastChanges();
        if (age++ % 4 == 0 && slots.get(WorkMath.CHAMBERS).container instanceof Inventory inventory && inventory.player instanceof ServerPlayer player) {
            PacketDistributor.sendToPlayer(player, nest.report(containerId, things()));
        }
    }

    public void look(String next) {
        target = next;
        things = Set.of();
    }

    private Set<Item> things() {
        if (things.isEmpty() || age % 40 == 1) {
            things = nest.things(target);
        }
        return things;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem() || !slot.mayPickup(player)) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index < WorkMath.CHAMBERS) {
            if (!moveItemStackTo(stack, WorkMath.CHAMBERS, slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (stack.getItem() instanceof OrganItem) {
            if (!moveItemStackTo(stack, 0, WorkMath.CHAMBERS, false)) {
                return ItemStack.EMPTY;
            }
        } else {
            if (player.level().isClientSide) {
                return ItemStack.EMPTY;
            }
            int n = nest.metabolism.insert(stack, false);
            if (n == 0) {
                return ItemStack.EMPTY;
            }
            stack.shrink(n);
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        // Beim Vorrat reicht ein Durchgang, sonst liefe die Schleife über volle Fächer weiter.
        return index >= WorkMath.CHAMBERS && !(original.getItem() instanceof OrganItem) ? ItemStack.EMPTY : original;
    }

    @Override
    public boolean stillValid(Player player) {
        return nest.getLevel() != null && !nest.isRemoved() && nest.body().bounds().distanceToSqr(player.position()) < 10 * 10;
    }
}
