package io.github.stanis360.waldriese.menu;

import io.github.stanis360.waldriese.Upgrade;
import io.github.stanis360.waldriese.WaldContent;
import io.github.stanis360.waldriese.block.NestBlockEntity;
import io.github.stanis360.waldriese.block.Plants;
import io.github.stanis360.waldriese.block.SeedHandler;
import io.github.stanis360.waldriese.item.UpgradeItem;
import io.github.stanis360.waldriese.logic.GiantMath;
import io.github.stanis360.waldriese.net.NestAction;
import io.github.stanis360.waldriese.net.StatePacket;
import java.util.Arrays;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.SlotItemHandler;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

public final class NestMenu extends AbstractContainerMenu {
    public static final int WIDTH = 258;
    public static final int HEIGHT = 228;
    public static final int SEED_X = 158;
    public static final int SEED_Y = 30;
    public static final int UPGRADE_X = 215;
    public static final int INVENTORY_X = 9;
    public static final int INVENTORY_Y = 146;
    public static final int OUTPUT_X = 179;
    private static final int FIRST_UPGRADE = SeedHandler.SLOTS;
    private static final int FIRST_OUTPUT = FIRST_UPGRADE + Upgrade.values().length;
    private static final int FIRST_INVENTORY = FIRST_OUTPUT + NestBlockEntity.OUTPUT;
    private static final int SEND_EVERY = 5;
    /** Man kann das Fenster auch am Riesen öffnen, und der steht manchmal weiter weg. */
    private static final int REACH = 48;

    @Nullable
    private final NestBlockEntity nest;
    private final Player player;
    private int age;
    /** Zuletzt vom Server gemeldeter Stand. */
    private CompoundTag state = new CompoundTag();
    private final ItemStack[] remembered = new ItemStack[SeedHandler.SLOTS];

    public NestMenu(int id, Inventory inventory, RegistryFriendlyByteBuf data) {
        this(id, inventory, null, new ItemStackHandler(SeedHandler.SLOTS), new ItemStackHandler(Upgrade.values().length), new ItemStackHandler(NestBlockEntity.OUTPUT));
    }

    public NestMenu(int id, Inventory inventory, NestBlockEntity nest) {
        this(id, inventory, nest, nest.seeds(), nest.upgrades(), nest.output());
    }

    private NestMenu(int id, Inventory inventory, @Nullable NestBlockEntity nest, IItemHandler seeds, IItemHandler upgrades, IItemHandler output) {
        super(WaldContent.NEST_MENU.get(), id);
        this.nest = nest;
        player = inventory.player;
        Arrays.fill(remembered, ItemStack.EMPTY);
        for (int i = 0; i < SeedHandler.SLOTS; i++) {
            addSlot(new SlotItemHandler(seeds, i, SEED_X + i % 3 * 18, SEED_Y + i / 3 * 18) {
                /** Von Hand darf jede Saat hinein, auch wenn das Fach bisher etwas anderes kannte. */
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return Plants.kind(stack) != null && !isSownElsewhere(stack, getSlotIndex());
                }
            });
        }
        for (Upgrade upgrade : Upgrade.values()) {
            int i = upgrade.ordinal();
            addSlot(new SlotItemHandler(upgrades, i, UPGRADE_X + i % 2 * 18, SEED_Y + i / 2 * 18) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return stack.getItem() instanceof UpgradeItem item && item.upgrade == upgrade;
                }

                @Override
                public int getMaxStackSize() {
                    return GiantMath.MAX_UPGRADE;
                }

                @Override
                public int getMaxStackSize(ItemStack stack) {
                    return GiantMath.MAX_UPGRADE;
                }
            });
        }
        for (int i = 0; i < NestBlockEntity.OUTPUT; i++) {
            addSlot(new SlotItemHandler(output, i, OUTPUT_X + i % 4 * 18, INVENTORY_Y + i / 4 * 18) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return false;
                }
            });
        }
        for (int i = 0; i < 27; i++) {
            addSlot(new Slot(inventory, 9 + i, INVENTORY_X + i % 9 * 18, INVENTORY_Y + i / 9 * 18));
        }
        for (int i = 0; i < 9; i++) {
            addSlot(new Slot(inventory, i, INVENTORY_X + i * 18, INVENTORY_Y + 58));
        }
    }

    private boolean isSownElsewhere(ItemStack stack, int slot) {
        for (int i = 0; i < SeedHandler.SLOTS; i++) {
            if (i != slot && ItemStack.isSameItem(slots.get(i).getItem(), stack)) {
                return true;
            }
        }
        return false;
    }

    public void act(ServerPlayer player, NestAction action) {
        if (nest == null) {
            return;
        }
        switch (action.op()) {
            case LEAVES -> nest.toggleLeaves();
            case THICK -> nest.toggleThick();
            case PAUSE -> nest.togglePaused();
            case SHOW -> {
                nest.show(player);
                player.closeContainer();
            }
            case FORGET -> {
                if (action.value() >= 0 && action.value() < SeedHandler.SLOTS) {
                    nest.seeds().forget(action.value());
                }
            }
        }
        age = 0;
    }

    @Override
    public void broadcastChanges() {
        super.broadcastChanges();
        if (nest != null && player instanceof ServerPlayer server && age++ % SEND_EVERY == 0) {
            CompoundTag now = nest.describe();
            if (!now.equals(state)) {
                state = now;
                PacketDistributor.sendToPlayer(server, new StatePacket(containerId, now));
            }
        }
    }

    public void receive(CompoundTag state) {
        this.state = state;
        ListTag list = state.getList("Seeds", Tag.TAG_COMPOUND);
        for (int i = 0; i < SeedHandler.SLOTS; i++) {
            remembered[i] = ItemStack.parseOptional(player.registryAccess(), list.getCompound(i));
        }
    }

    public CompoundTag state() {
        return state;
    }

    public ItemStack remembered(int slot) {
        return remembered[slot];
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
        if (index < FIRST_INVENTORY) {
            moved = moveItemStackTo(stack, FIRST_INVENTORY, slots.size(), true);
        } else if (stack.getItem() instanceof UpgradeItem) {
            moved = moveItemStackTo(stack, FIRST_UPGRADE, FIRST_OUTPUT, false);
        } else {
            moved = Plants.kind(stack) != null && sow(stack);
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

    /** Zuerst ins Fach, das diese Saat schon kennt, sonst in ein ganz leeres. */
    private boolean sow(ItemStack stack) {
        for (int pass = 0; pass < 2; pass++) {
            for (int i = 0; i < SeedHandler.SLOTS; i++) {
                ItemStack known = nest == null ? remembered[i] : nest.seeds().remembered(i);
                if (pass == 0 ? ItemStack.isSameItem(known, stack) : known.isEmpty() && !slots.get(i).hasItem()) {
                    return moveItemStackTo(stack, i, i + 1, false);
                }
            }
        }
        return false;
    }

    @Override
    public boolean stillValid(Player player) {
        return nest == null || nest.getLevel() != null && !nest.isRemoved() && player.level() == nest.getLevel()
                && player.distanceToSqr(nest.getBlockPos().getCenter()) < REACH * REACH;
    }
}
