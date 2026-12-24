package io.github.stanis360.beutegolem.menu;

import io.github.stanis360.beutegolem.ModContent;
import io.github.stanis360.beutegolem.block.GateBlockEntity;
import io.github.stanis360.beutegolem.block.LootStore;
import io.github.stanis360.beutegolem.logic.GolemMath;
import io.github.stanis360.beutegolem.net.GatePayload;
import io.github.stanis360.beutegolem.net.LootClickPayload;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.SlotItemHandler;

public final class GateMenu extends AbstractContainerMenu {
    public static final int WIDTH = 312;
    public static final int HEIGHT = 238;
    public static final int GEAR_X = 9;
    public static final int GEAR_Y = 126;
    public static final int LEFT_X = 9;
    public static final int SUPPLY_Y = 165;
    public static final int RUNE_Y = 195;
    public static final int INVENTORY_X = 74;
    public static final int INVENTORY_Y = 156;

    public static final int BUTTON_GO = 0;
    public static final int BUTTON_REPEAT = 1;
    public static final int BUTTON_OUTPUT = 2;
    public static final int BUTTON_LESS = 3;
    public static final int BUTTON_MORE = 4;
    public static final int BUTTON_AREA = 100;

    public final GateBlockEntity gate;
    /** Zuletzt an diesen Spieler geschickte Stände. */
    public int sentLoot = -1;
    public int sentBag = -1;
    public int sentOutlook = -1;
    private List<GatePayload.Row> loot = List.of();
    private List<GatePayload.Row> bag = List.of();
    private List<Integer> outlooks = List.of();

    public GateMenu(int id, Inventory inventory, RegistryFriendlyByteBuf data) {
        this(id, inventory, (GateBlockEntity) inventory.player.level().getBlockEntity(data.readBlockPos()));
    }

    public GateMenu(int id, Inventory inventory, GateBlockEntity gate) {
        super(ModContent.GATE_MENU.get(), id);
        this.gate = gate;
        for (int i = 0; i < GateBlockEntity.SLOTS; i++) {
            int x;
            int y;
            if (i <= GateBlockEntity.BODY) {
                x = GEAR_X + i * 19 + (i >= GateBlockEntity.WEAPON ? 3 : 0) + (i == GateBlockEntity.BODY ? 3 : 0);
                y = GEAR_Y;
            } else if (i < GateBlockEntity.FIRST_SUPPLY) {
                int rune = i - GateBlockEntity.FIRST_RUNE;
                x = LEFT_X + rune % 2 * 19;
                y = RUNE_Y + rune / 2 * 19;
            } else {
                x = LEFT_X + (i - GateBlockEntity.FIRST_SUPPLY) * 19;
                y = SUPPLY_Y;
            }
            addSlot(new SlotItemHandler(gate.items(), i, x, y));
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

    public void receive(GatePayload payload) {
        loot = payload.loot();
        bag = payload.bag();
        outlooks = payload.outlooks();
    }

    public List<GatePayload.Row> loot() {
        return loot;
    }

    public List<GatePayload.Row> bag() {
        return bag;
    }

    /** Aussicht für das Gebiet mit dieser Nummer, {@code null} solange noch nichts da ist. */
    public GolemMath.Outlook outlook(int area) {
        return area < outlooks.size() ? GolemMath.Outlook.values()[outlooks.get(area)] : null;
    }

    public void clickLoot(Player player, ItemStack item, int action) {
        LootStore.Entry entry = gate.loot().find(item);
        if (entry == null) {
            return;
        }
        switch (action) {
            case LootClickPayload.TAKE -> {
                if (getCarried().isEmpty()) {
                    setCarried(gate.loot().take(entry, Long.MAX_VALUE, false));
                }
            }
            case LootClickPayload.TAKE_TO_INVENTORY -> {
                ItemStack offered = gate.loot().take(entry, Long.MAX_VALUE, true);
                int before = offered.getCount();
                moveItemStackTo(offered, GateBlockEntity.SLOTS, slots.size(), true);
                gate.loot().take(entry, before - offered.getCount(), false);
            }
            case LootClickPayload.TOGGLE_IGNORED -> gate.loot().toggleIgnored(entry);
            default -> { }
        }
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        switch (id) {
            case BUTTON_GO -> {
                if (gate.phase() == GateBlockEntity.Phase.HOME) {
                    gate.start();
                } else {
                    gate.recall();
                }
            }
            case BUTTON_REPEAT -> gate.toggleRepeat();
            case BUTTON_OUTPUT -> gate.toggleAutoOutput();
            case BUTTON_LESS -> gate.changeStage(-1);
            case BUTTON_MORE -> gate.changeStage(1);
            default -> gate.choose(id - BUTTON_AREA);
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
        boolean moved = index < GateBlockEntity.SLOTS
                ? moveItemStackTo(stack, GateBlockEntity.SLOTS, slots.size(), true)
                : moveItemStackTo(stack, 0, GateBlockEntity.SLOTS, false);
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
        return gate.getLevel() != null && !gate.isRemoved()
                && player.canInteractWithBlock(gate.getBlockPos(), 8) && gate.getLevel().getBlockState(gate.getBlockPos()).is(ModContent.GATE.get());
    }
}
