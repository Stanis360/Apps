package io.github.stanis360.traumaquarium.menu;

import io.github.stanis360.traumaquarium.ModContent;
import io.github.stanis360.traumaquarium.block.HeartBlockEntity;
import io.github.stanis360.traumaquarium.block.TankBuilder;
import io.github.stanis360.traumaquarium.item.CoralItem;
import io.github.stanis360.traumaquarium.item.FishItem;
import io.github.stanis360.traumaquarium.logic.Coral;
import io.github.stanis360.traumaquarium.logic.ReefMath;
import io.github.stanis360.traumaquarium.logic.Species;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.SlotItemHandler;

public final class HeartMenu extends AbstractContainerMenu {
    public static final int WIDTH = 330;
    public static final int HEIGHT = 240;
    public static final int INVENTORY_X = 10;
    public static final int INVENTORY_Y = 158;

    public static final int TAB_REEF = 0;
    public static final int TAB_BREEDING = 1;
    public static final int TAB_BOOK = 2;

    public static final int BUTTON_TAB = 0;
    public static final int BUTTON_FILL = 3;
    public static final int BUTTON_REFINE = 4;
    public static final int BUTTON_BUILD = 10;
    public static final int BUTTON_MUTE = 100;

    public final HeartBlockEntity heart;
    private int tab = TAB_REEF;

    /** Ist nur zu sehen, wenn sein Reiter offen ist. */
    private final class TabSlot extends SlotItemHandler {
        private final int onTab;

        TabSlot(int index, int x, int y, int onTab) {
            super(heart.items(), index, x, y);
            this.onTab = onTab;
        }

        @Override
        public boolean isActive() {
            return tab == onTab;
        }

        @Override
        public void setChanged() {
            super.setChanged();
            if (index == HeartBlockEntity.RELEASE) {
                heart.releaseSlot();
            }
        }
    }

    public HeartMenu(int id, Inventory inventory, RegistryFriendlyByteBuf data) {
        this(id, inventory, (HeartBlockEntity) inventory.player.level().getBlockEntity(data.readBlockPos()));
    }

    public HeartMenu(int id, Inventory inventory, HeartBlockEntity heart) {
        super(ModContent.HEART_MENU.get(), id);
        this.heart = heart;
        for (int i = 0; i < HeartBlockEntity.FISH_SLOTS; i++) {
            addSlot(new TabSlot(HeartBlockEntity.FISH + i, 10 + i % 9 * 18, 96 + i / 9 * 18, TAB_REEF));
        }
        for (Coral coral : Coral.values()) {
            addSlot(new TabSlot(HeartBlockEntity.CORAL + coral.ordinal(), 10 + coral.ordinal() * 18, 136, TAB_REEF));
        }
        addSlot(new TabSlot(HeartBlockEntity.NEST, 26, 44, TAB_BREEDING));
        addSlot(new TabSlot(HeartBlockEntity.NEST + 1, 80, 44, TAB_BREEDING));
        addSlot(new TabSlot(HeartBlockEntity.FOOD, 53, 72, TAB_BREEDING));
        for (int i = 0; i < HeartBlockEntity.FRY_SLOTS; i++) {
            addSlot(new TabSlot(HeartBlockEntity.FRY + i, 142 + i % 3 * 18, 44 + i / 3 * 18, TAB_BREEDING));
        }
        addSlot(new TabSlot(HeartBlockEntity.PEARL, 214, 44, TAB_BREEDING));
        addSlot(new TabSlot(HeartBlockEntity.RELEASE, 214, 80, TAB_BREEDING));
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, 9 + row * 9 + col, INVENTORY_X + col * 18, INVENTORY_Y + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, INVENTORY_X + col * 18, INVENTORY_Y + 58));
        }
        heart.watch(1);
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        heart.watch(-1);
    }

    public int tab() {
        return tab;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id >= BUTTON_TAB && id <= TAB_BOOK) {
            tab = id;
            return true;
        }
        if (id >= BUTTON_MUTE && id < BUTTON_MUTE + Species.values().length) {
            heart.toggleMuted(Species.values()[id - BUTTON_MUTE]);
            return true;
        }
        if (!(player.level() instanceof ServerLevel server)) {
            return true;
        }
        if (id == BUTTON_FILL) {
            player.displayClientMessage(heart.startFilling(), false);
        } else if (id == BUTTON_REFINE) {
            heart.toggleRefine();
        } else if (id > BUTTON_BUILD && id <= BUTTON_BUILD + ReefMath.MAX_TIER) {
            player.displayClientMessage(TankBuilder.build(server, heart, player, id - BUTTON_BUILD), false);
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
        boolean moved;
        if (index < HeartBlockEntity.SLOTS) {
            moved = moveItemStackTo(stack, HeartBlockEntity.SLOTS, slots.size(), true);
        } else if (stack.is(ModContent.FOOD)) {
            moved = moveItemStackTo(stack, HeartBlockEntity.FOOD, HeartBlockEntity.FOOD + 1, false);
        } else if (stack.getItem() instanceof CoralItem) {
            moved = moveItemStackTo(stack, HeartBlockEntity.CORAL, HeartBlockEntity.NEST, false);
        } else if (stack.getItem() instanceof FishItem && tab == TAB_BREEDING) {
            moved = moveItemStackTo(stack, HeartBlockEntity.NEST, HeartBlockEntity.FOOD, false);
        } else {
            moved = stack.getItem() instanceof FishItem && moveItemStackTo(stack, HeartBlockEntity.FISH, HeartBlockEntity.CORAL, false);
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
        return heart.getLevel() != null && !heart.isRemoved()
                && player.canInteractWithBlock(heart.getBlockPos(), 8) && heart.getLevel().getBlockState(heart.getBlockPos()).is(ModContent.HEART.get());
    }
}
