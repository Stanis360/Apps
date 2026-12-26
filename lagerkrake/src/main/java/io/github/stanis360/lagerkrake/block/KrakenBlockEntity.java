package io.github.stanis360.lagerkrake.block;

import io.github.stanis360.lagerkrake.KrakenConfig;
import io.github.stanis360.lagerkrake.KrakenContent;
import io.github.stanis360.lagerkrake.Lagerkrake;
import io.github.stanis360.lagerkrake.craft.Blueprint;
import io.github.stanis360.lagerkrake.craft.Choice;
import io.github.stanis360.lagerkrake.craft.Known;
import io.github.stanis360.lagerkrake.craft.Order;
import io.github.stanis360.lagerkrake.craft.Planner;
import io.github.stanis360.lagerkrake.logic.KrakenMath;
import io.github.stanis360.lagerkrake.menu.KrakenMenu;
import io.github.stanis360.lagerkrake.net.AnswerPacket;
import io.github.stanis360.lagerkrake.net.ArmPacket;
import io.github.stanis360.lagerkrake.store.Chests;
import io.github.stanis360.lagerkrake.store.ItemKey;
import io.github.stanis360.lagerkrake.store.Stock;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/** Die Krake: hält die Kisten, kennt die Rezepte und bastelt. */
public final class KrakenBlockEntity extends BlockEntity {
    public static final int DEFAULT_COLOR = 0xE0623F;
    public static final int MAX_AMOUNT = 9999;
    private static final int MAX_CRAFTS = 1000;
    private static final int MAX_ORDERS = 32;
    private static final int MAX_RECIPES = 500;
    private static final int AUTO_BATCH = 64;
    private static final int COUNT_EVERY = 10;

    /** Ein Gegenstand, der gerade über einen Arm wandert. Nur auf dem Client. */
    public record Load(int arm, ItemStack stack, boolean toChest, long start) {}

    private double food;
    private int color = DEFAULT_COLOR;
    private final List<BlockPos> arms = new ArrayList<>();
    private final Map<BlockPos, Integer> lost = new HashMap<>();
    private final Map<Integer, Known> recipes = new LinkedHashMap<>();
    private final List<Order> orders = new ArrayList<>();
    private int nextRecipe = 1;
    @Nullable
    private BlockPos table;

    private final List<ItemStack> held = new ArrayList<>();
    private final List<ItemStack> output = new ArrayList<>();
    private List<ItemStack> products = List.of();
    @Nullable
    private Order current;
    private int currentRecipe;
    private int craftLeft;
    private int pause;
    private long lastCraft = Long.MIN_VALUE / 2;
    private ItemStack[] shownPattern = emptyGrid();
    private ItemStack shownResult = ItemStack.EMPTY;

    @Nullable
    private Chests chests;
    @Nullable
    private Stock stock;
    private long stockTime = -1;
    private long lastTick = -1;
    private long lastSound;
    private final Map<Integer, Long> lastMove = new HashMap<>();
    @Nullable
    private CompoundTag lastSync;

    /** Nur auf dem Client. */
    public final List<Load> loads = new ArrayList<>();
    @Nullable
    public Object view;

    public KrakenBlockEntity(BlockPos pos, BlockState state) {
        super(KrakenContent.KRAKEN_ENTITY.get(), pos, state);
    }

    private static ItemStack[] emptyGrid() {
        ItemStack[] grid = new ItemStack[9];
        Arrays.fill(grid, ItemStack.EMPTY);
        return grid;
    }

    // ---------------------------------------------------------------- Auskunft

    public int stage() {
        return KrakenMath.stage(food);
    }

    public double food() {
        return food;
    }

    public int color() {
        return color;
    }

    public List<BlockPos> arms() {
        return arms;
    }

    @Nullable
    public BlockPos table() {
        return table;
    }

    public ItemStack[] shownPattern() {
        return shownPattern;
    }

    public ItemStack shownResult() {
        return shownResult;
    }

    public Iterable<Known> recipes() {
        return recipes.values();
    }

    @Nullable
    public Known recipe(int id) {
        return recipes.get(id);
    }

    public List<Order> orders() {
        return orders;
    }

    public boolean reaches(BlockPos pos) {
        return worldPosition.distManhattan(pos) > 0 && worldPosition.closerThan(pos, KrakenMath.reach(stage()) + 0.5);
    }

    public boolean isUntouched() {
        return food == 0 && color == DEFAULT_COLOR && arms.isEmpty() && recipes.isEmpty() && held.isEmpty() && output.isEmpty();
    }

    // ---------------------------------------------------------------- Lager

    public Chests chests() {
        if (chests == null) {
            chests = new Chests(level, this::moved);
            chests.scan(arms, KrakenMath.boxes(stage()));
        }
        return chests;
    }

    /** Der Bestand. Eigene Griffe zählen sofort mit, alles andere spätestens nach einer halben Sekunde. */
    public Stock stock() {
        long now = level.getGameTime();
        if (stock == null || now - stockTime >= COUNT_EVERY || now < stockTime) {
            stock = chests().count();
            stockTime = now;
        }
        return stock;
    }

    public void recount() {
        stock = null;
    }

    public int take(ItemStack like, int amount) {
        int taken = chests().take(like, amount);
        if (stock != null) {
            stock.add(like, -taken);
        }
        if (taken > 0) {
            squish(0.9f);
        }
        return taken;
    }

    public ItemStack put(ItemStack stack) {
        if (stack.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack rest = chests().put(stack, false);
        if (stock != null) {
            stock.add(stack, stack.getCount() - rest.getCount());
        }
        return rest;
    }

    /** Trichter und Rohre dürfen der Krake etwas geben. Heraus holt nur sie selbst. */
    public IItemHandler intake() {
        return new IItemHandler() {
            @Override
            public int getSlots() {
                return 1;
            }

            @Override
            public ItemStack getStackInSlot(int slot) {
                return ItemStack.EMPTY;
            }

            @Override
            public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
                if (level == null || level.isClientSide || stack.isEmpty()) {
                    return stack;
                }
                return simulate ? chests().put(stack, true) : put(stack);
            }

            @Override
            public ItemStack extractItem(int slot, int amount, boolean simulate) {
                return ItemStack.EMPTY;
            }

            @Override
            public int getSlotLimit(int slot) {
                return 64;
            }

            @Override
            public boolean isItemValid(int slot, ItemStack stack) {
                return true;
            }
        };
    }

    private void moved(int arm, ItemStack stack, boolean toChest) {
        long now = level.getGameTime();
        if (level instanceof ServerLevel world && now - lastMove.getOrDefault(arm, -10L) >= 3) {
            lastMove.put(arm, now);
            PacketDistributor.sendToPlayersTrackingChunk(world, new ChunkPos(worldPosition),
                    new ArmPacket(worldPosition, arm, stack.copyWithCount(1), toChest));
        }
    }

    /** Client: zeigt die Bewegung an. */
    public void carry(int arm, ItemStack stack, boolean toChest) {
        if (loads.size() < 40) {
            loads.add(new Load(arm, stack, toChest, level.getGameTime()));
        }
    }

    // ---------------------------------------------------------------- Arme

    /** Der Haufen, zu dem diese Kiste schon gehört, oder -1. */
    public int armAt(BlockPos pos) {
        BlockPos first = Chests.first(level, pos);
        for (Chests.Box box : chests().boxes()) {
            if (box.pos().equals(pos) || box.pos().equals(first)) {
                return box.arm();
            }
        }
        return arms.indexOf(pos);
    }

    /** Zeigt der Krake eine Kiste. Kennt sie die schon, zieht sie den Arm zurück. */
    public Component point(BlockPos pos) {
        rescan();
        int known = armAt(pos);
        if (known >= 0) {
            arms.remove(known);
            rescan();
            squish(0.7f);
            changed();
            return Component.translatable("message.lagerkrake.released");
        }
        if (!reaches(pos)) {
            return Component.translatable("message.lagerkrake.too_far", KrakenMath.reach(stage()));
        }
        if (Chests.open(level, pos) == null) {
            return Component.translatable("message.lagerkrake.no_chest");
        }
        if (arms.size() >= KrakenMath.arms(stage())) {
            return Component.translatable(stage() < KrakenMath.MAX_STAGE ? "message.lagerkrake.arms_full" : "message.lagerkrake.arms_full_max", arms.size());
        }
        int before = chests().boxes().size();
        arms.add(pos.immutable());
        rescan();
        int added = chests().boxes().size() - before;
        if (added <= 0) {
            arms.removeLast();
            rescan();
            return Component.translatable("message.lagerkrake.boxes_full", KrakenMath.boxes(stage()));
        }
        squish(1.1f);
        award("first_arm");
        changed();
        return added == 1 ? Component.translatable("message.lagerkrake.linked", arms.size(), KrakenMath.arms(stage()))
                : Component.translatable("message.lagerkrake.linked_many", added, arms.size(), KrakenMath.arms(stage()));
    }

    private void rescan() {
        boolean removed = arms.removeIf(pos -> {
            if (!reaches(pos)) {
                return true;
            }
            if (!level.isLoaded(pos) || Chests.open(level, pos) != null) {
                lost.remove(pos);
                return false;
            }
            // Beim Aufwerten ist eine Kiste kurz weg, darum erst nach ein paar Sekunden loslassen.
            return lost.merge(pos, 1, Integer::sum) > 5;
        });
        if (removed) {
            lost.keySet().retainAll(arms);
            changed();
        }
        chests().scan(arms, KrakenMath.boxes(stage()));
        stock = null;
    }

    private void findTable() {
        BlockPos best = null;
        for (BlockPos pos : BlockPos.betweenClosed(worldPosition.offset(-2, -1, -2), worldPosition.offset(2, 1, 2))) {
            if (level.getBlockState(pos).is(KrakenContent.WORKBENCHES) && (best == null || pos.distSqr(worldPosition) < best.distSqr(worldPosition))) {
                best = pos.immutable();
            }
        }
        table = best;
    }

    // ---------------------------------------------------------------- Futter und Farbe

    public boolean hungry() {
        return stage() < KrakenMath.MAX_STAGE;
    }

    public void feed(ItemStack stack, int count) {
        int before = stage();
        food += KrakenContent.food(stack) * count * KrakenConfig.GROWTH.get();
        if (level instanceof ServerLevel world) {
            Vec3Top top = new Vec3Top(worldPosition);
            world.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, stack.copyWithCount(1)), top.x, top.y, top.z, 12, 0.15, 0.1, 0.15, 0.06);
            world.playSound(null, worldPosition, SoundEvents.GENERIC_EAT, SoundSource.BLOCKS, 0.6f, 1.3f - stage() * 0.1f);
            if (stage() > before) {
                world.sendParticles(ParticleTypes.HAPPY_VILLAGER, top.x, top.y + 0.3, top.z, 24, 0.5, 0.4, 0.5, 0);
                world.playSound(null, worldPosition, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 0.6f, 0.8f);
                award("grown");
                if (stage() == KrakenMath.MAX_STAGE) {
                    award("captain");
                }
                rescan();
            }
        }
        changed();
    }

    private record Vec3Top(double x, double y, double z) {
        Vec3Top(BlockPos pos) {
            this(pos.getX() + 0.5, pos.getY() + 1.3, pos.getZ() + 0.5);
        }
    }

    public boolean dye(int rgb) {
        if (color == rgb) {
            return false;
        }
        color = rgb;
        changed();
        return true;
    }

    private void squish(float pitch) {
        if (level instanceof ServerLevel world && world.getGameTime() - lastSound > 4) {
            lastSound = world.getGameTime();
            world.playSound(null, worldPosition, SoundEvents.SLIME_SQUISH_SMALL, SoundSource.BLOCKS, 0.25f, pitch + world.random.nextFloat() * 0.2f);
        }
    }

    // ---------------------------------------------------------------- Rezepte

    public Component learn(ItemStack[] pattern) {
        Blueprint blueprint = Blueprint.of(level, pattern);
        if (blueprint == null) {
            return Component.translatable("message.lagerkrake.no_recipe");
        }
        ItemStack[] grid = new ItemStack[9];
        for (int i = 0; i < 9; i++) {
            grid[i] = pattern[i].isEmpty() ? ItemStack.EMPTY : pattern[i].copyWithCount(1);
        }
        ItemStack result = blueprint.assemble(level, grid);
        if (result.isEmpty()) {
            return Component.translatable("message.lagerkrake.no_recipe");
        }
        for (Known known : recipes.values()) {
            if (ItemStack.matches(known.result, result) && sameGrid(known.pattern, grid)) {
                return Component.translatable("message.lagerkrake.known_already", result.getHoverName());
            }
        }
        if (recipes.size() >= MAX_RECIPES) {
            return Component.translatable("message.lagerkrake.recipes_full", MAX_RECIPES);
        }
        recipes.put(nextRecipe, new Known(nextRecipe, grid, result, 0));
        nextRecipe++;
        award("learned");
        setChanged();
        return Component.translatable("message.lagerkrake.learned", result.getHoverName());
    }

    private static boolean sameGrid(ItemStack[] a, ItemStack[] b) {
        for (int i = 0; i < 9; i++) {
            if (!ItemStack.matches(a[i], b[i])) {
                return false;
            }
        }
        return true;
    }

    public void forget(int id) {
        if (recipes.remove(id) != null) {
            orders.removeIf(order -> order.recipe == id || order.steps.containsKey(id));
            setChanged();
        }
    }

    public void keep(int id, int amount) {
        Known known = recipes.get(id);
        if (known != null) {
            known.keep = Math.clamp(amount, 0, MAX_AMOUNT);
            orders.removeIf(order -> order.automatic && order.recipe == id);
            pause = 0;
            setChanged();
        }
    }

    /** Legt einen Auftrag an oder sagt, warum es nicht geht. */
    public AnswerPacket order(int id, int amount) {
        Known known = recipes.get(id);
        if (known == null || amount <= 0) {
            return new AnswerPacket(Component.translatable("message.lagerkrake.no_recipe"), false);
        }
        findTable();
        if (table == null) {
            return new AnswerPacket(Component.translatable("message.lagerkrake.no_table"), false);
        }
        if (orders.stream().filter(o -> !o.automatic).count() >= MAX_ORDERS) {
            return new AnswerPacket(Component.translatable("message.lagerkrake.orders_full"), false);
        }
        int times = Math.min(MAX_CRAFTS, Mth.positiveCeilDiv(Math.min(amount, MAX_AMOUNT), known.result.getCount()));
        Planner.Plan plan = Planner.plan(level, recipes.values(), stock().copy(), known, times);
        if (!plan.possible()) {
            return new AnswerPacket(missingText(plan.missing()), false);
        }
        int at = 0;
        while (at < orders.size() && !orders.get(at).automatic) {
            at++;
        }
        orders.add(at, new Order(id, false, plan.steps(), plan.steps().values().stream().mapToInt(Integer::intValue).sum()));
        pause = 0;
        setChanged();
        return new AnswerPacket(Component.translatable("message.lagerkrake.ordered", times * known.result.getCount(), known.result.getHoverName()), true);
    }

    private static Component missingText(Map<ItemKey, Long> missing) {
        MutableComponent list = Component.empty();
        int shown = 0;
        for (Map.Entry<ItemKey, Long> entry : missing.entrySet()) {
            if (shown == 3) {
                list.append(" …");
                break;
            }
            list.append(shown++ == 0 ? "" : ", ").append(entry.getValue() + " ").append(entry.getKey().stack.getHoverName());
        }
        return Component.translatable("message.lagerkrake.missing", list);
    }

    /** Bricht alle Aufträge für dieses Rezept ab. Ein fester Vorrat läuft danach weiter. */
    public void cancel(int id) {
        orders.removeIf(order -> order.recipe == id);
        setChanged();
    }

    // ---------------------------------------------------------------- Arbeit

    void serverTick() {
        long now = level.getGameTime();
        if (now == lastTick) {
            return;
        }
        lastTick = now;
        long phase = now + worldPosition.asLong();
        if (Math.floorMod(phase, 20) == 0) {
            rescan();
            findTable();
        }
        if (Math.floorMod(phase, 40) == 10) {
            restock();
        }
        craft(now);
        if (Math.floorMod(phase, 10) == 0) {
            sync(now);
        }
    }

    private void craft(long now) {
        if (!output.isEmpty()) {
            if (pause > 0) {
                pause--;
                return;
            }
            output.replaceAll(this::put);
            output.removeIf(ItemStack::isEmpty);
            setChanged();
            if (!output.isEmpty()) {
                pause = 20;
                return;
            }
        }
        if (!held.isEmpty()) {
            if (--craftLeft > 0) {
                return;
            }
            held.clear();
            output.addAll(products);
            products = List.of();
            if (current != null) {
                current.done(currentRecipe);
                if (current.steps.isEmpty()) {
                    orders.remove(current);
                }
                current = null;
            }
            award("crafted");
            lastCraft = now;
            output.replaceAll(this::put);
            output.removeIf(ItemStack::isEmpty);
            setChanged();
        }
        if (pause > 0) {
            pause--;
            return;
        }
        if (orders.isEmpty() || !output.isEmpty() || table == null) {
            return;
        }
        for (Iterator<Order> it = orders.iterator(); it.hasNext();) {
            Order order = it.next();
            for (int id : order.steps.keySet()) {
                Known known = recipes.get(id);
                if (known != null && begin(known)) {
                    current = order;
                    currentRecipe = id;
                    craftLeft = KrakenMath.craftTicks(stage(), KrakenConfig.SPEED.get());
                    lastCraft = now;
                    shownPattern = known.pattern;
                    shownResult = known.result;
                    setChanged();
                    return;
                }
            }
            order.stuck += 20;
            // Ein Vorrat plant später neu. Ein eigener Auftrag wartet, bis die Zutaten wieder da sind.
            if (order.automatic && order.stuck > 100) {
                it.remove();
            }
        }
        pause = 20;
    }

    /** Holt die Zutaten aus den Kisten. */
    private boolean begin(Known known) {
        Blueprint blueprint = known.blueprint(level);
        if (blueprint == null) {
            return false;
        }
        ItemStack[] grid = choose(known, blueprint, false);
        if (grid == null) {
            return false;
        }
        ItemStack made = blueprint.assemble(level, grid);
        if (!ItemStack.isSameItemSameComponents(made, known.result)) {
            // Mit anderem Holz käme etwas anderes heraus, dann nur genau wie gezeigt.
            grid = choose(known, blueprint, true);
            if (grid == null) {
                return false;
            }
            made = blueprint.assemble(level, grid);
            if (made.isEmpty()) {
                return false;
            }
        }
        Stock needed = new Stock();
        for (ItemStack stack : grid) {
            if (!stack.isEmpty()) {
                needed.add(stack, 1);
            }
        }
        List<ItemStack> got = new ArrayList<>();
        boolean complete = true;
        for (Map.Entry<ItemKey, Long> entry : needed.counts.entrySet()) {
            int amount = entry.getValue().intValue();
            int taken = take(entry.getKey().stack, amount);
            if (taken > 0) {
                got.add(entry.getKey().stack.copyWithCount(taken));
            }
            if (taken < amount) {
                complete = false;
                break;
            }
        }
        if (!complete) {
            // Jemand war schneller. Alles zurücklegen, was schon in den Armen lag.
            output.addAll(got);
            return false;
        }
        held.addAll(got);
        List<ItemStack> made2 = new ArrayList<>();
        made2.add(made);
        for (ItemStack rest : blueprint.remains(grid)) {
            if (!rest.isEmpty()) {
                made2.add(rest.copy());
            }
        }
        products = made2;
        return true;
    }

    @Nullable
    private ItemStack[] choose(Known known, Blueprint blueprint, boolean exact) {
        ItemStack[] grid = emptyGrid();
        Stock left = stock();
        boolean complete = true;
        for (int i = 0; i < 9 && complete; i++) {
            if (!known.pattern[i].isEmpty()) {
                ItemStack found = Choice.pick(left, known.pattern[i], exact ? Ingredient.EMPTY : blueprint.fields().get(i));
                if (found.isEmpty()) {
                    complete = false;
                } else {
                    grid[i] = found.copyWithCount(1);
                    left.add(found, -1);
                }
            }
        }
        for (ItemStack stack : grid) {
            if (!stack.isEmpty()) {
                left.add(stack, 1);
            }
        }
        return complete ? grid : null;
    }

    /** Legt Aufträge an, wo ein fester Vorrat unterschritten ist. */
    private void restock() {
        if (table == null || !output.isEmpty()) {
            return;
        }
        for (Known known : recipes.values()) {
            if (known.keep == 0 || orders.stream().anyMatch(order -> order.recipe == known.id)) {
                continue;
            }
            long have = stock().get(known.result);
            if (have >= known.keep) {
                continue;
            }
            int times = (int) Math.min(AUTO_BATCH, Math.ceilDiv(known.keep - have, known.result.getCount()));
            while (times > 0) {
                Stock free = stock().copy();
                // Andere Vorräte bleiben unangetastet, sonst bastelt sie Barren und Blöcke ewig hin und her.
                for (Known other : recipes.values()) {
                    if (other.keep > 0 && other != known) {
                        free.add(other.result, -Math.min(other.keep, free.get(other.result)));
                    }
                }
                Planner.Plan plan = Planner.plan(level, recipes.values(), free, known, times);
                if (plan.possible()) {
                    orders.add(new Order(known.id, true, plan.steps(), plan.steps().values().stream().mapToInt(Integer::intValue).sum()));
                    pause = 0;
                    award("keeping");
                    setChanged();
                    break;
                }
                times /= 2;
            }
        }
    }

    // ---------------------------------------------------------------- Fenster

    public void open(Player player) {
        if (level.isClientSide) {
            return;
        }
        rescan();
        findTable();
        player.openMenu(new SimpleMenuProvider((id, inventory, p) -> new KrakenMenu(id, inventory, this), Component.translatable("block.lagerkrake.kraken_barrel")),
                buffer -> buffer.writeBlockPos(worldPosition));
    }

    /** Alles, was das Fenster außer dem Bestand zeigt. */
    public CompoundTag state(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("food", (int) food);
        tag.putInt("arms", arms.size());
        tag.putInt("boxes", chests().boxes().size());
        tag.putBoolean("table", table != null);
        tag.putBoolean("full", !output.isEmpty());
        ListTag known = new ListTag();
        recipes.values().forEach(recipe -> known.add(recipe.save(registries)));
        tag.put("recipes", known);
        ListTag work = new ListTag();
        for (Order order : orders) {
            CompoundTag entry = new CompoundTag();
            entry.putInt("recipe", order.recipe);
            entry.putInt("left", order.left());
            entry.putInt("total", order.total);
            entry.putBoolean("stuck", order.stuck > 40);
            work.add(entry);
        }
        tag.put("orders", work);
        return tag;
    }

    void award(String name) {
        if (!(level instanceof ServerLevel world)) {
            return;
        }
        AdvancementHolder advancement = world.getServer().getAdvancements().get(Lagerkrake.id(name));
        if (advancement == null) {
            return;
        }
        for (ServerPlayer player : world.players()) {
            if (player.blockPosition().closerThan(worldPosition, 48) && !player.getAdvancements().getOrStartProgress(advancement).isDone()) {
                player.getAdvancements().award(advancement, "done");
            }
        }
    }

    // ---------------------------------------------------------------- Speichern

    @Override
    public void onLoad() {
        super.onLoad();
        Krakens.add(level, worldPosition);
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (level != null) {
            Krakens.remove(level, worldPosition);
        }
    }

    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide) {
            sync(level.getGameTime());
        }
    }

    private void sync(long now) {
        if (now - lastCraft > 25 && !shownResult.isEmpty()) {
            shownResult = ItemStack.EMPTY;
            shownPattern = emptyGrid();
        }
        CompoundTag tag = getUpdateTag(level.registryAccess());
        if (!tag.equals(lastSync)) {
            lastSync = tag;
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    private void saveBasics(CompoundTag tag) {
        tag.putDouble("food", food);
        tag.putInt("color", color);
        tag.putLongArray("arms", arms.stream().mapToLong(BlockPos::asLong).toArray());
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        saveBasics(tag);
        ListTag known = new ListTag();
        recipes.values().forEach(recipe -> known.add(recipe.save(registries)));
        tag.put("recipes", known);
        ListTag work = new ListTag();
        orders.forEach(order -> work.add(order.save()));
        tag.put("orders", work);
        // Was gerade auf der Werkbank liegt, kommt nach dem Laden als Zutat zurück und wird neu gebastelt.
        ListTag loose = new ListTag();
        for (List<ItemStack> list : List.of(held, output)) {
            for (ItemStack stack : list) {
                if (!stack.isEmpty()) {
                    loose.add(stack.save(registries));
                }
            }
        }
        tag.put("loose", loose);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        food = tag.getDouble("food");
        color = tag.contains("color") ? tag.getInt("color") : DEFAULT_COLOR;
        arms.clear();
        for (long pos : tag.getLongArray("arms")) {
            arms.add(BlockPos.of(pos));
        }
        if (tag.contains("shown")) {
            shownResult = ItemStack.parseOptional(registries, tag.getCompound("shown"));
            shownPattern = Known.loadGrid(tag.getCompound("pattern"), registries);
            table = tag.contains("table") ? BlockPos.of(tag.getLong("table")) : null;
            return;
        }
        recipes.clear();
        nextRecipe = 1;
        for (Tag entry : tag.getList("recipes", Tag.TAG_COMPOUND)) {
            Known known = Known.load((CompoundTag) entry, registries);
            // Fehlt die Mod zu einem Rezept, bleibt davon nur ein leeres Feld.
            if (!known.result.isEmpty()) {
                recipes.put(known.id, known);
                nextRecipe = Math.max(nextRecipe, known.id + 1);
            }
        }
        orders.clear();
        for (Tag entry : tag.getList("orders", Tag.TAG_COMPOUND)) {
            Order order = Order.load((CompoundTag) entry);
            if (!order.steps.isEmpty() && recipes.keySet().containsAll(order.steps.keySet())) {
                orders.add(order);
            }
        }
        held.clear();
        products = List.of();
        current = null;
        output.clear();
        for (Tag entry : tag.getList("loose", Tag.TAG_COMPOUND)) {
            ItemStack.parse(registries, entry).ifPresent(output::add);
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        saveBasics(tag);
        tag.put("shown", shownResult.saveOptional(registries));
        tag.put("pattern", Known.saveGrid(shownPattern, registries));
        if (table != null) {
            tag.putLong("table", table.asLong());
        }
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
