package io.github.stanis360.lagerkrake.menu;

import io.github.stanis360.lagerkrake.KrakenContent;
import io.github.stanis360.lagerkrake.block.KrakenBlockEntity;
import io.github.stanis360.lagerkrake.craft.Blueprint;
import io.github.stanis360.lagerkrake.craft.Choice;
import io.github.stanis360.lagerkrake.craft.Known;
import io.github.stanis360.lagerkrake.net.AnswerPacket;
import io.github.stanis360.lagerkrake.net.KrakenAction;
import io.github.stanis360.lagerkrake.net.StatePacket;
import io.github.stanis360.lagerkrake.net.StockPacket;
import io.github.stanis360.lagerkrake.store.ItemKey;
import io.github.stanis360.lagerkrake.store.Stock;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/** Das Lagerfenster: Bestand aller Kisten, eine Werkbank und die gelernten Rezepte. */
public final class KrakenMenu extends AbstractContainerMenu {
    public static final int WIDTH = 306;
    public static final int HEIGHT = 236;
    public static final int LEFT_X = 9;
    public static final int GRID_Y = 21;
    public static final int COLUMNS = 9;
    public static final int ROWS = 7;
    public static final int INVENTORY_Y = 154;
    public static final int RIGHT_X = 190;
    public static final int CRAFT_Y = 21;
    public static final int RESULT_X = RIGHT_X + 82;
    public static final int RESULT_Y = CRAFT_Y + 18;
    private static final int FIRST_INVENTORY = 10;

    public final KrakenBlockEntity kraken;
    private final Player player;
    private final TransientCraftingContainer grid = new TransientCraftingContainer(this, 3, 3);
    private final ResultContainer result = new ResultContainer();
    /** Ein Rezept aus JEI, für das noch Zutaten fehlen. Es steht blass im leeren Feld. */
    private final ItemStack[] ghost = new ItemStack[9];
    private boolean laying;

    // Server: was der Spieler zuletzt gesehen hat
    private Map<ItemKey, Long> sentStock = new HashMap<>();
    @Nullable
    private CompoundTag sentState;
    private int age;

    // Client
    public final Map<ItemKey, Long> stock = new HashMap<>();
    public final List<Known> recipes = new ArrayList<>();
    public CompoundTag state = new CompoundTag();
    /** Steigt mit jeder Änderung, damit das Fenster nur dann neu sortiert. */
    public int changes;
    @Nullable
    public AnswerPacket answer;
    public int answers;

    public KrakenMenu(int id, Inventory inventory, RegistryFriendlyByteBuf data) {
        this(id, inventory, (KrakenBlockEntity) inventory.player.level().getBlockEntity(data.readBlockPos()));
    }

    public KrakenMenu(int id, Inventory inventory, KrakenBlockEntity kraken) {
        super(KrakenContent.KRAKEN_MENU.get(), id);
        this.kraken = kraken;
        this.player = inventory.player;
        Arrays.fill(ghost, ItemStack.EMPTY);
        addSlot(new RefillSlot());
        for (int i = 0; i < 9; i++) {
            addSlot(new Slot(grid, i, RIGHT_X + 1 + i % 3 * 18, CRAFT_Y + i / 3 * 18));
        }
        for (int i = 0; i < 27; i++) {
            addSlot(new Slot(inventory, 9 + i, LEFT_X + i % 9 * 18, INVENTORY_Y + i / 9 * 18));
        }
        for (int i = 0; i < 9; i++) {
            addSlot(new Slot(inventory, i, LEFT_X + i * 18, INVENTORY_Y + 57));
        }
    }

    /** Füllt nach jedem Basteln die Werkbank aus den Kisten wieder auf. */
    private final class RefillSlot extends ResultSlot {
        RefillSlot() {
            super(player, grid, result, 0, RESULT_X, RESULT_Y);
        }

        @Override
        public void onTake(Player taker, ItemStack stack) {
            ItemStack[] before = new ItemStack[9];
            for (int i = 0; i < 9; i++) {
                before[i] = grid.getItem(i).copy();
            }
            laying = true;
            super.onTake(taker, stack);
            if (!taker.level().isClientSide) {
                for (int i = 0; i < 9; i++) {
                    ItemStack now = grid.getItem(i);
                    if (!before[i].isEmpty() && (now.isEmpty() || ItemStack.isSameItemSameComponents(now, before[i]) && now.getCount() < before[i].getCount())
                            && kraken.take(before[i], 1) == 1) {
                        grid.setItem(i, before[i].copyWithCount(now.getCount() + 1));
                    }
                }
            }
            laying = false;
            slotsChanged(grid);
        }
    }

    // ---------------------------------------------------------------- Werkbank

    @Override
    public void slotsChanged(Container container) {
        if (laying || !(player instanceof ServerPlayer server)) {
            return;
        }
        for (int i = 0; i < 9; i++) {
            ItemStack stack = grid.getItem(i);
            if (!stack.isEmpty() && !ItemStack.isSameItem(stack, ghost[i]) && !blueprintAllows(i, stack)) {
                Arrays.fill(ghost, ItemStack.EMPTY);
                break;
            }
        }
        CraftingInput input = grid.asCraftInput();
        ItemStack made = ItemStack.EMPTY;
        Optional<RecipeHolder<CraftingRecipe>> found = server.level().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, server.level());
        if (found.isPresent() && result.setRecipeUsed(server.level(), server, found.get())) {
            ItemStack out = found.get().value().assemble(input, server.level().registryAccess());
            if (out.isItemEnabled(server.level().enabledFeatures())) {
                made = out;
            }
        }
        result.setItem(0, made);
        setRemoteSlot(0, made);
        server.connection.send(new ClientboundContainerSetSlotPacket(containerId, incrementStateId(), 0, made));
    }

    @Nullable
    private Blueprint ghostRecipe;

    private boolean blueprintAllows(int slot, ItemStack stack) {
        return !ghost[slot].isEmpty() && ghostRecipe != null && ghostRecipe.fields().get(slot).test(stack);
    }

    /** Legt ein Rezept auf die Werkbank, erst aus den Kisten, dann aus dem Inventar. */
    public void lay(ServerPlayer player, List<ItemStack> pattern, boolean full) {
        clearGrid(player);
        ItemStack[] wanted = new ItemStack[9];
        for (int i = 0; i < 9; i++) {
            wanted[i] = pattern.get(i).isEmpty() ? ItemStack.EMPTY : pattern.get(i).copyWithCount(1);
        }
        Blueprint blueprint = Blueprint.of(player.level(), wanted);
        System.arraycopy(wanted, 0, ghost, 0, 9);
        ghostRecipe = blueprint;
        laying = true;
        int rounds = full ? 64 : 1;
        for (int round = 0; round < rounds; round++) {
            boolean any = false;
            for (int i = 0; i < 9; i++) {
                ItemStack there = grid.getItem(i);
                if (wanted[i].isEmpty() || round > 0 && (there.isEmpty() || there.getCount() >= there.getMaxStackSize())) {
                    continue;
                }
                Ingredient field = blueprint == null ? Ingredient.of(wanted[i].getItem()) : blueprint.fields().get(i);
                ItemStack got = round > 0 ? fetch(player, there, Ingredient.EMPTY) : fetch(player, wanted[i], field);
                if (!got.isEmpty()) {
                    grid.setItem(i, got.copyWithCount(there.getCount() + 1));
                    any = true;
                }
            }
            if (!any) {
                break;
            }
        }
        laying = false;
        slotsChanged(grid);
    }

    private ItemStack fetch(ServerPlayer player, ItemStack exact, Ingredient field) {
        ItemStack choice = Choice.pick(kraken.stock(), exact, field);
        if (!choice.isEmpty() && kraken.take(choice, 1) == 1) {
            return choice.copyWithCount(1);
        }
        for (ItemStack stack : player.getInventory().items) {
            if (!stack.isEmpty() && (ItemStack.isSameItemSameComponents(stack, exact) || stack.isComponentsPatchEmpty() && field.test(stack))) {
                return stack.split(1);
            }
        }
        return ItemStack.EMPTY;
    }

    private void clearGrid(Player player) {
        Arrays.fill(ghost, ItemStack.EMPTY);
        ghostRecipe = null;
        laying = true;
        for (int i = 0; i < 9; i++) {
            giveBack(player, grid.removeItemNoUpdate(i));
        }
        laying = false;
    }

    private void giveBack(Player player, ItemStack stack) {
        ItemStack rest = kraken.isRemoved() ? stack : kraken.put(stack);
        if (!rest.isEmpty()) {
            player.getInventory().placeItemBackInInventory(rest);
        }
    }

    // ---------------------------------------------------------------- Klicks

    public void act(ServerPlayer player, KrakenAction action) {
        switch (action.op()) {
            case TAKE, TAKE_HALF -> pickUp(action.stack(), action.op() == KrakenAction.Op.TAKE_HALF);
            case TAKE_TO_INVENTORY -> toInventory(player, action.stack());
            case STORE -> setCarried(kraken.put(getCarried()));
            case STORE_ONE -> {
                ItemStack carried = getCarried();
                if (!carried.isEmpty() && kraken.put(carried.copyWithCount(1)).isEmpty()) {
                    carried.shrink(1);
                }
            }
            case DEPOSIT -> deposit(player);
            case CLEAR_GRID -> {
                clearGrid(player);
                slotsChanged(grid);
            }
            case LEARN -> {
                ItemStack[] pattern = new ItemStack[9];
                for (int i = 0; i < 9; i++) {
                    pattern[i] = grid.getItem(i).isEmpty() ? ghost[i] : grid.getItem(i);
                }
                int before = count(kraken.recipes());
                Component text = kraken.learn(pattern);
                tell(player, new AnswerPacket(text, count(kraken.recipes()) > before));
            }
            case FORGET -> kraken.forget(action.recipe());
            case KEEP -> kraken.keep(action.recipe(), action.value());
            case ORDER -> tell(player, kraken.order(action.recipe(), action.value()));
            case CANCEL -> kraken.cancel(action.recipe());
        }
        age = 0;
    }

    private static int count(Iterable<?> things) {
        int count = 0;
        for (Object ignored : things) {
            count++;
        }
        return count;
    }

    private void pickUp(ItemStack like, boolean half) {
        ItemStack carried = getCarried();
        if (like.isEmpty() || !carried.isEmpty() && !ItemStack.isSameItemSameComponents(carried, like)) {
            return;
        }
        long there = kraken.stock().get(like);
        int amount = (int) Math.min(there, like.getMaxStackSize());
        if (half) {
            amount = (amount + 1) / 2;
        }
        amount = Math.min(amount, like.getMaxStackSize() - carried.getCount());
        int taken = amount <= 0 ? 0 : kraken.take(like, amount);
        if (taken > 0) {
            setCarried(like.copyWithCount(carried.getCount() + taken));
        }
    }

    private void toInventory(ServerPlayer player, ItemStack like) {
        if (like.isEmpty()) {
            return;
        }
        int room = 0;
        for (ItemStack stack : player.getInventory().items) {
            if (stack.isEmpty()) {
                room += like.getMaxStackSize();
            } else if (ItemStack.isSameItemSameComponents(stack, like)) {
                room += Math.max(0, stack.getMaxStackSize() - stack.getCount());
            }
        }
        int amount = Math.min(room, like.getMaxStackSize());
        int taken = amount == 0 ? 0 : kraken.take(like, amount);
        if (taken > 0) {
            player.getInventory().placeItemBackInInventory(like.copyWithCount(taken));
        }
    }

    /** Räumt alles aus dem Inventar weg, wovon schon etwas im Lager liegt. Die Schnellleiste bleibt. */
    private void deposit(ServerPlayer player) {
        Stock known = kraken.stock();
        for (int i = 9; i < 36; i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (!stack.isEmpty() && known.get(stack) > 0) {
                player.getInventory().setItem(i, kraken.put(stack));
            }
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        if (index == 0) {
            craftStack(player, slot);
            return ItemStack.EMPTY;
        }
        // Was ins Lager passt, weiß nur der Server.
        if (!player.level().isClientSide) {
            ItemStack rest = kraken.put(slot.getItem());
            if (index < FIRST_INVENTORY && !rest.isEmpty()) {
                moveItemStackTo(rest, FIRST_INVENTORY, slots.size(), false);
            }
            slot.setByPlayer(rest);
        }
        return ItemStack.EMPTY;
    }

    /** Bastelt höchstens einen Stapel auf einmal, sonst leerte ein Klick das ganze Lager. */
    private void craftStack(Player player, Slot slot) {
        if (player.level().isClientSide) {
            return;
        }
        ItemStack first = slot.getItem().copy();
        int made = 0;
        while (slot.hasItem() && ItemStack.isSameItemSameComponents(slot.getItem(), first) && made + first.getCount() <= Math.max(first.getMaxStackSize(), first.getCount())) {
            ItemStack out = slot.getItem().copy();
            if (!fits(player, out)) {
                break;
            }
            slot.getItem().onCraftedBy(player.level(), player, out.getCount());
            player.getInventory().add(out.copy());
            made += out.getCount();
            slot.onTake(player, out);
        }
    }

    private static boolean fits(Player player, ItemStack stack) {
        int room = 0;
        for (ItemStack there : player.getInventory().items) {
            if (there.isEmpty()) {
                return true;
            }
            if (ItemStack.isSameItemSameComponents(there, stack)) {
                room += there.getMaxStackSize() - there.getCount();
            }
        }
        return room >= stack.getCount();
    }

    @Override
    public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
        return slot.index != 0 && super.canTakeItemForPickAll(stack, slot);
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        if (!player.level().isClientSide) {
            for (int i = 0; i < 9; i++) {
                giveBack(player, grid.removeItemNoUpdate(i));
            }
        }
    }

    @Override
    public boolean stillValid(Player player) {
        return !kraken.isRemoved() && player.canInteractWithBlock(kraken.getBlockPos(), 4);
    }

    // ---------------------------------------------------------------- Abgleich

    @Override
    public void broadcastChanges() {
        super.broadcastChanges();
        if (player instanceof ServerPlayer server && age++ % 5 == 0) {
            Map<ItemKey, Long> now = new HashMap<>(kraken.stock().counts);
            now.values().removeIf(count -> count <= 0);
            List<StockPacket.Entry> changed = new ArrayList<>();
            now.forEach((key, count) -> {
                if (!count.equals(sentStock.get(key))) {
                    changed.add(new StockPacket.Entry(key.stack, count));
                }
            });
            sentStock.keySet().forEach(key -> {
                if (!now.containsKey(key)) {
                    changed.add(new StockPacket.Entry(key.stack, 0));
                }
            });
            if (!changed.isEmpty() || sentState == null) {
                tell(server, new StockPacket(containerId, sentState == null, changed));
                sentStock = now;
            }
            CompoundTag state = kraken.state(server.registryAccess());
            state.put("ghost", Known.saveGrid(ghost, server.registryAccess()));
            if (!state.equals(sentState)) {
                sentState = state;
                tell(server, new StatePacket(containerId, state));
            }
        }
    }

    private static void tell(ServerPlayer player, CustomPacketPayload payload) {
        // Maschinen spielen manchmal einen Spieler ohne Client.
        if (!(player instanceof FakePlayer)) {
            PacketDistributor.sendToPlayer(player, payload);
        }
    }

    public void receive(StockPacket packet) {
        if (packet.fresh()) {
            stock.clear();
        }
        for (StockPacket.Entry entry : packet.entries()) {
            if (entry.count() == 0) {
                stock.remove(ItemKey.of(entry.stack()));
            } else {
                stock.put(ItemKey.of(entry.stack()), entry.count());
            }
        }
        changes++;
    }

    public void receive(CompoundTag state) {
        this.state = state;
        recipes.clear();
        for (var entry : state.getList("recipes", net.minecraft.nbt.Tag.TAG_COMPOUND)) {
            recipes.add(Known.load((CompoundTag) entry, player.registryAccess()));
        }
        System.arraycopy(Known.loadGrid(state.getCompound("ghost"), player.registryAccess()), 0, ghost, 0, 9);
        changes++;
    }

    public void receive(AnswerPacket packet) {
        answer = packet;
        answers++;
    }

    public ItemStack ghost(int slot) {
        return grid.getItem(slot).isEmpty() ? ghost[slot] : ItemStack.EMPTY;
    }

    public ItemStack made() {
        return result.getItem(0);
    }

    public boolean gridEmpty() {
        return grid.isEmpty() && Arrays.stream(ghost).allMatch(ItemStack::isEmpty);
    }
}
