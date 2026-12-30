package io.github.stanis360.stadtimglas.block;

import io.github.stanis360.stadtimglas.CityConfig;
import io.github.stanis360.stadtimglas.ModContent;
import io.github.stanis360.stadtimglas.StadtImGlas;
import io.github.stanis360.stadtimglas.craft.Cost;
import io.github.stanis360.stadtimglas.craft.Job;
import io.github.stanis360.stadtimglas.craft.Order;
import io.github.stanis360.stadtimglas.craft.Planner;
import io.github.stanis360.stadtimglas.craft.RecipeIndex;
import io.github.stanis360.stadtimglas.craft.Stock;
import io.github.stanis360.stadtimglas.data.WishList;
import io.github.stanis360.stadtimglas.logic.BuildingType;
import io.github.stanis360.stadtimglas.logic.CityGrid;
import io.github.stanis360.stadtimglas.logic.CityMath;
import io.github.stanis360.stadtimglas.logic.CityStats;
import io.github.stanis360.stadtimglas.menu.CityMenu;
import io.github.stanis360.stadtimglas.net.NetworkPayload;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;

/** Die Stadt: Bauplan, Einwohner, Lager und Aufträge. */
public final class CityBlockEntity extends BlockEntity implements MenuProvider {
    public static final int PANTRY = 5;
    private static final int SECOND = 20;
    private static final int SYNC_INTERVAL = 10;
    private static final int JOY_TICKS = 24000;
    private static final int VARIETY_TICKS = 24000;
    /** Auch mit genug Bauernhöfen essen die Leute etwas aus der Speisekammer, sonst käme nie Abwechslung auf. */
    private static final double PANTRY_SHARE = 0.25;
    private static final int LEFTOVER_BATCH = 16;
    private static final int SHOWN_GOODS = 4;
    /** Was länger als so viele Ticks dauert, ist ein Großprojekt. Es läuft neben den kleinen Aufträgen her. */
    private static final int PROJECT_TICKS = 100;
    /** Für so viel Arbeit holt die Stadt auf einmal Material aus dem ME-Netz. */
    private static final int SUPPLY_TICKS = 200;

    private int tier = 1;
    private boolean founded;
    private final byte[] plan = new byte[CityGrid.SIZE];
    /** Baustellen: Platz und Spielzeit, zu der das Haus fertig ist. */
    private final Map<Integer, Long> sites = new HashMap<>();
    private CityStats stats = new CityStats(1, plan);
    private double population;
    private double happiness = 0.6;
    private double foodPoints;
    private boolean hungry;
    private final Map<Item, Long> eaten = new HashMap<>();
    private int nextMeal;
    private int energy;
    private double poweredShare;
    private double craftWork;
    private double smeltWork;
    private int firstOrder;
    private double taxes;
    private final Map<Item, Double> bonusRest = new HashMap<>();
    private ItemStack wish = ItemStack.EMPTY;
    private long nextWish;
    private long joyUntil;
    private boolean dismantling;

    private final List<Order> orders = new ArrayList<>();
    private final List<Job> jobList = new ArrayList<>();
    private int jobCount;
    private final List<ItemStack> goods = new ArrayList<>();
    private List<BlockPos> partners = List.of();
    private long made;
    private int madePerMinute;
    private int lastSyncHash;

    /** Nur auf der Spielerseite: das fertig berechnete Bild der Stadt. */
    public Object clientMesh;

    private final Stock stock = new Stock(this::setChanged);

    /** Solange eine Stadt etwas aus dem ME-Netz holt, bietet keine Stadt dort etwas an. Sonst holte sie es bei sich selbst. */
    public static boolean fetching;
    /** Nur auf dem Server und nur mit AE2. */
    @Nullable
    private CityNetwork network;
    private CityNetwork.Status networkStatus = CityNetwork.Status.NONE;
    /** Was in den anderen Lagern des ME-Netzes liegt, höchstens eine Sekunde alt. */
    private Map<Item, Long> networkGoods = Map.of();
    private int age;
    private double craftSpeed;
    private double smeltSpeed;

    private final ItemStackHandler pantry = new ItemStackHandler(PANTRY) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return stack.has(DataComponents.FOOD);
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };

    private final IItemHandler automation = new IItemHandler() {
        @Override
        public int getSlots() {
            return Stock.SLOTS;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return stock.count(slot) == 0 ? ItemStack.EMPTY : stock.kind(slot).copyWithCount(stock.count(slot));
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            // Jede Ware hat genau ein Fach. Rohre dürfen sie trotzdem an jedem Fach abgeben.
            ItemStack left = stackFood(stack, simulate);
            int stored = stock.insert(left, left.getCount(), simulate);
            return stored == 0 ? left : left.copyWithCount(left.getCount() - stored);
        }

        /** Rohre holen nur bestellte Ware ab, damit sie das Baumaterial nicht gleich wieder mitnehmen. */
        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            ItemStack kind = stock.kind(slot);
            return isOrdered(kind) && !fetching ? stock.extract(slot, Math.min(amount, kind.getMaxStackSize()), simulate) : ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return stock.limit();
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return stack.canFitInsideContainerItems();
        }
    };

    private final IEnergyStorage energyInput = new IEnergyStorage() {
        @Override
        public int receiveEnergy(int amount, boolean simulate) {
            int taken = Math.clamp(energyCapacity() - energy, 0, Math.max(0, amount));
            if (!simulate && taken > 0) {
                energy += taken;
                setChanged();
            }
            return taken;
        }

        @Override
        public int extractEnergy(int amount, boolean simulate) {
            return 0;
        }

        @Override
        public int getEnergyStored() {
            return energy;
        }

        @Override
        public int getMaxEnergyStored() {
            return energyCapacity();
        }

        @Override
        public boolean canExtract() {
            return false;
        }

        @Override
        public boolean canReceive() {
            return true;
        }
    };

    public CityBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.CITY_ENTITY.get(), pos, state);
    }

    // ---------------------------------------------------------------- Aufbau und Abbau

    /** Schon hier anmelden, denn onLoad kommt nach dem Hinstellen erst einen Tick später. */
    @Override
    public void setLevel(Level newLevel) {
        super.setLevel(newLevel);
        Cities.add(this);
    }

    @Override
    public void clearRemoved() {
        super.clearRemoved();
        if (level != null) {
            Cities.add(this);
        }
    }

    @Override
    public void onLoad() {
        super.onLoad();
        invalidateParts();
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        closeNetwork();
        Cities.remove(this);
    }

    @Override
    public void onChunkUnloaded() {
        super.onChunkUnloaded();
        closeNetwork();
    }

    /** Teile in Nachbar-Chunks können schon geladen sein und sich „keine Stadt“ gemerkt haben. */
    private void invalidateParts() {
        if (level instanceof ServerLevel server) {
            for (DomeShape.Part part : DomeShape.parts(tier)) {
                server.invalidateCapabilities(worldPosition.offset(part.offset()));
            }
        }
    }

    /** Nach dem Hinstellen: Glas aufbauen und bei einer neuen Stadt die ersten Häuser setzen. */
    void settle() {
        if (!founded) {
            founded = true;
            plan[CityGrid.index(-1, 0)] = BuildingType.HOME.code();
            plan[CityGrid.index(0, -1)] = BuildingType.HOME.code();
            plan[CityGrid.index(1, 0)] = BuildingType.WORKSHOP.code();
            nextWish = level.getGameTime() + 2 * 60 * SECOND;
        }
        refreshStats();
        DomeShape.build(level, worldPosition, tier);
        invalidateParts();
        sync();
    }

    boolean isDismantling() {
        return dismantling;
    }

    void dismantle() {
        dismantling = true;
        if (level != null && !level.isClientSide) {
            DomeShape.clear(level, worldPosition, tier);
        }
    }

    /** Vergrößert die Kuppel. Gibt den Grund zurück, falls es nicht geht. */
    @Nullable
    public Component upgrade(Player player) {
        if (tier >= CityGrid.MAX_TIER || level == null) {
            return null;
        }
        if ((int) population < CityMath.populationFor(tier + 1)) {
            return Component.translatable("message.stadtimglas.too_few", CityMath.populationFor(tier + 1));
        }
        BlockPos obstacle = DomeShape.obstacle(level, worldPosition, tier + 1);
        if (obstacle != null) {
            return CityBlock.noSpace(level, obstacle, tier + 1);
        }
        if (!pay(Cost.upgrade(tier + 1), player.getInventory())) {
            return Component.translatable("message.stadtimglas.no_material");
        }
        dismantling = true;
        DomeShape.clear(level, worldPosition, tier);
        dismantling = false;
        setTier(tier + 1);
        DomeShape.build(level, worldPosition, tier);
        invalidateParts();
        touchNetwork();
        liftEntities();
        level.playSound(null, worldPosition.above(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.BLOCKS, 0.7f, 1);
        sync();
        return null;
    }

    /** Wer beim Ausbau im Weg stand, landet oben auf dem Glas statt darin. */
    private void liftEntities() {
        double r = CityGrid.radius(tier);
        double x = worldPosition.getX() + 0.5;
        double y = worldPosition.getY();
        double z = worldPosition.getZ() + 0.5;
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, new AABB(x - r, y, z - r, x + r, y + r + 1, z + r))) {
            double height = CityGrid.domeHeight(tier, entity.getX() - x, entity.getZ() - z);
            if (height >= -0.5 && entity.getY() < y + 1 + height) {
                entity.teleportTo(entity.getX(), y + 2.1 + Math.max(0, height), entity.getZ());
            }
        }
    }

    /** Setzt die Stufe direkt, auch für Tests. Die Kuppel selbst baut das nicht um. */
    public void setTier(int newTier) {
        tier = Math.clamp(newTier, 1, CityGrid.MAX_TIER);
        refreshStats();
    }

    private void refreshStats() {
        byte[] finished = plan.clone();
        sites.keySet().forEach(lot -> finished[lot] = 0);
        stats = new CityStats(tier, finished);
        stock.setLimit(CityMath.stockLimit(tier));
        // Mit neuen Gebäuden klappt vielleicht, was vorher nicht ging.
        orders.forEach(order -> {
            order.plannedVersion = -1;
            order.nextTry = 0;
        });
        setChanged();
    }

    public boolean build(int lot, BuildingType type, @Nullable Inventory inventory) {
        if (level == null || !CityGrid.isLot(tier, lot) || plan[lot] != 0 || !pay(Cost.building(type, tier), inventory)) {
            return false;
        }
        plan[lot] = type.code();
        sites.put(lot, level.getGameTime() + CityMath.BUILD_TICKS);
        refreshStats();
        sync();
        return true;
    }

    /** Beim Abriss gibt es das Material der kleinsten Stufe zurück. So lohnt sich Bauen und Abreißen nie als Trick. */
    public boolean demolish(int lot, @Nullable Player player) {
        if (level == null || !CityGrid.isLot(tier, lot) || plan[lot] == 0) {
            return false;
        }
        for (Cost cost : Cost.building(BuildingType.of(plan[lot]), 1)) {
            give(new ItemStack(cost.example(), cost.count()), player);
        }
        plan[lot] = 0;
        sites.remove(lot);
        refreshStats();
        sync();
        return true;
    }

    /** Legt etwas ins Lager. Was nicht passt, bekommt der Spieler oder es fällt neben die Kuppel. */
    private void give(ItemStack stack, @Nullable Player player) {
        int left = stack.getCount() - stock.insert(stack, stack.getCount(), false);
        while (left > 0 && level != null) {
            ItemStack part = stack.copyWithCount(Math.min(left, stack.getMaxStackSize()));
            left -= part.getCount();
            if (player != null) {
                player.getInventory().placeItemBackInInventory(part);
            } else {
                Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY() + CityGrid.radius(tier) + 1.5, worldPosition.getZ(), part);
            }
        }
    }

    // ---------------------------------------------------------------- Ablauf

    public void serverTick() {
        if (!(level instanceof ServerLevel server)) {
            return;
        }
        long time = server.getGameTime();
        long shifted = time + (worldPosition.asLong() & 15);
        tickNetwork(server, shifted);
        work(time);
        if (shifted % SECOND == 0) {
            finishSites(time);
            eat(time);
            usePower();
            updateHappiness(time);
            trade();
            wishAndTax(server, time);
        }
        if (shifted % (5 * SECOND) == 0) {
            move();
            madePerMinute = (int) Math.min(Integer.MAX_VALUE, (madePerMinute + made * 12) / 2);
            made = 0;
        }
        if (shifted % SYNC_INTERVAL == 0) {
            syncIfNeeded(server);
        }
    }

    private void finishSites(long time) {
        boolean finished = false;
        for (Iterator<Long> it = sites.values().iterator(); it.hasNext(); ) {
            if (it.next() <= time) {
                it.remove();
                finished = true;
            }
        }
        if (finished) {
            refreshStats();
            sync();
        }
    }

    private void eat(long time) {
        double need = population * SECOND / CityMath.TICKS_PER_FOOD * CityConfig.HUNGER.get();
        double farmed = need * Math.min(1, stats.fed() / Math.max(1, population));
        boolean stocked = false;
        for (int i = 0; i < PANTRY; i++) {
            stocked |= !pantry.getStackInSlot(i).isEmpty();
        }
        double open = stocked || foodPoints > 0 ? Math.max(need - farmed, need * PANTRY_SHARE) : need - farmed;
        while (foodPoints < open && serveMeal(time)) {
            // Bei großen Städten reicht eine Mahlzeit nicht für eine Sekunde.
        }
        hungry = foodPoints + 1e-9 < open && farmed + foodPoints + 1e-9 < need;
        foodPoints = Math.max(0, foodPoints - open);
        eaten.values().removeIf(at -> time - at > VARIETY_TICKS);
        setChanged();
    }

    private boolean serveMeal(long time) {
        for (int i = 0; i < PANTRY; i++) {
            int slot = (nextMeal + i) % PANTRY;
            ItemStack stack = pantry.getStackInSlot(slot);
            FoodProperties food = stack.get(DataComponents.FOOD);
            if (food == null) {
                continue;
            }
            eaten.put(stack.getItem(), time);
            foodPoints += Math.max(1, food.nutrition());
            ItemStack rest = food.usingConvertsTo().map(ItemStack::copy).orElse(stack.getCraftingRemainingItem());
            pantry.extractItem(slot, 1, false);
            if (!rest.isEmpty()) {
                give(rest, null);
            }
            nextMeal = slot + 1;
            return true;
        }
        return false;
    }

    private void usePower() {
        double wanted = Math.min(population, stats.powered());
        double cost = wanted * CityMath.energyPerCitizen(tier) * SECOND * CityConfig.ENERGY_USE.get();
        double share = cost <= 0 ? 1 : Math.min(1, energy / cost);
        energy = (int) Math.max(0, energy - Math.ceil(cost * share));
        poweredShare = population < 1 ? 0 : wanted * share / population;
    }

    private void updateHappiness(long time) {
        double target = CityMath.happiness(hungry, eaten.size(), stats.green, stats.soot, time < joyUntil);
        happiness += (target - happiness) * 0.05;
    }

    /** Zuzug und Wegzug. Die ersten zwei kommen erst, wenn etwas zu essen da ist, bleiben dann aber für immer. */
    private void move() {
        int housing = stats.housing();
        if (hungry || population > housing) {
            population = Math.max(Math.min(population, 2), population - Math.max(1, population * 0.02));
        } else if (population < 1 && !hasFood()) {
            return;
        } else {
            population = Math.min(housing, population + CityMath.growth(population, housing) * CityConfig.GROWTH_SPEED.get());
        }
        setChanged();
    }

    private boolean hasFood() {
        for (int i = 0; i < PANTRY; i++) {
            if (!pantry.getStackInSlot(i).isEmpty()) {
                return true;
            }
        }
        return foodPoints > 0 || stats.fed() > 0;
    }

    private void wishAndTax(ServerLevel server, long time) {
        if (wish.isEmpty() && time >= nextWish && population >= 1) {
            WishList.Wish next = WishList.pick(tier, server.random, null);
            if (next != null) {
                wish = next.item().copy();
            }
        }
        taxes += CityMath.taxes(stats.count(BuildingType.MARKET), happiness, tier) * Math.min(1, population / stats.housing()) / 60;
        int whole = (int) taxes;
        if (whole > 0) {
            taxes -= whole;
            stock.insert(new ItemStack(Items.EMERALD), whole, false);
        }
    }

    // ---------------------------------------------------------------- Wünsche

    public boolean fulfilWish(ServerPlayer player) {
        if (wish.isEmpty() || !(level instanceof ServerLevel server)) {
            return false;
        }
        Cost cost = wishCost();
        if (!pay(List.of(cost), player.getInventory())) {
            return false;
        }
        ResourceKey<LootTable> key = ResourceKey.create(Registries.LOOT_TABLE, StadtImGlas.id("gifts/tier_" + tier));
        LootParams params = new LootParams.Builder(server).create(LootContextParamSets.EMPTY);
        for (ItemStack gift : server.getServer().reloadableRegistries().getLootTable(key).getRandomItems(params)) {
            player.displayClientMessage(Component.translatable("message.stadtimglas.gift", gift.getCount(), gift.getHoverName()), false);
            player.getInventory().placeItemBackInInventory(gift);
        }
        joyUntil = server.getGameTime() + JOY_TICKS;
        server.playSound(null, worldPosition.above(), SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 0.6f, 1.4f);
        endWish(server);
        return true;
    }

    public void skipWish() {
        if (!wish.isEmpty() && level instanceof ServerLevel server) {
            endWish(server);
        }
    }

    private void endWish(ServerLevel server) {
        wish = ItemStack.EMPTY;
        nextWish = server.getGameTime() + CityConfig.WISH_MINUTES.get() * 60L * SECOND;
        sync();
    }

    public Cost wishCost() {
        return new Cost(null, wish.getItem(), wish.getCount());
    }

    // ---------------------------------------------------------------- Aufträge

    private void work(long time) {
        double workers = Math.min(population, jobs());
        double perJob = jobs() == 0 ? 0 : workers / jobs();
        double speed = CityConfig.WORK_SPEED.get();
        double crafting = CityMath.workPerTick(stats.jobs(BuildingType.WORKSHOP) * perJob, happiness, poweredShare) * speed;
        double smelting = CityMath.workPerTick(stats.jobs(BuildingType.SMELTER) * perJob, happiness, poweredShare) * speed;
        craftSpeed = crafting;
        smeltSpeed = smelting;
        int craftNeed = CityMath.CRAFT_WORK;
        int smeltNeed = CityMath.SMELT_WORK;
        int small = 0;
        int projects = 0;
        for (int i = 0; i < orders.size(); i++) {
            Order order = orders.get((firstOrder + i) % orders.size());
            prepare(order, time);
            if (order.plan == null) {
                continue;
            }
            if (order.plan.craftWork() <= Math.max(20 * CityMath.CRAFT_WORK, crafting * PROJECT_TICKS)) {
                order.effort = 0;
                order.progress = 0;
                craftNeed = Math.max(craftNeed, order.plan.craftWork());
                small++;
            } else {
                order.effort = order.plan.craftWork();
                projects++;
            }
            smeltNeed = Math.max(smeltNeed, order.plan.smeltWork());
        }
        // Ohne Aufträge sammelt sich nur wenig Arbeit an, damit niemand stundenlang vorarbeitet.
        craftWork = Math.min(craftWork + crafting, craftNeed + crafting * 2);
        smeltWork = Math.min(smeltWork + smelting, smeltNeed + smelting * 2);
        // Netz, Großprojekte und kleine Aufträge teilen sich, was in diesem Tick dazukommt. Wer allein ist, bekommt alles.
        boolean fromNetwork = !jobList.isEmpty();
        boolean shared = small + projects > 0;
        workJobs(shared ? Math.min(craftWork, crafting / 2) : craftWork, shared ? Math.min(smeltWork, smelting / 2) : smeltWork);
        double forProjects = small > 0 ? Math.min(craftWork, crafting / (fromNetwork ? 4 : 2)) : craftWork;
        for (Order order : orders) {
            if (order.plan != null && order.effort > 0) {
                double share = Math.clamp(order.effort - order.progress, 0, forProjects / projects);
                order.progress += share;
                craftWork -= share;
            }
        }
        for (int i = 0; i < orders.size(); i++) {
            Order order = orders.get((firstOrder + i) % orders.size());
            if (order.plan != null && execute(order)) {
                firstOrder = (firstOrder + i + 1) % orders.size();
                return;
            }
        }
    }

    /** Aufträge aus einem Netz wie AE2. Das Material dafür ist schon da, es fehlt nur die Arbeit. */
    private void workJobs(double craftBudget, double smeltBudget) {
        if (jobList.isEmpty()) {
            return;
        }
        double crafting = craftBudget;
        double smelting = smeltBudget;
        for (Iterator<Job> it = jobList.iterator(); it.hasNext(); ) {
            Job job = it.next();
            double craft = Math.min(job.craftLeft, crafting);
            double smelt = Math.min(job.smeltLeft, smelting);
            job.craftLeft -= craft;
            job.smeltLeft -= smelt;
            crafting -= craft;
            smelting -= smelt;
            craftWork -= craft;
            smeltWork -= smelt;
            if (job.craftLeft <= 1e-6 && job.smeltLeft <= 1e-6 && deliver(job)) {
                it.remove();
            }
        }
        setChanged();
    }

    /** Bringt das Fertige zurück. Ist der Auftraggeber weg, kommt es ins Lager. */
    private boolean deliver(Job job) {
        if (job.from.equals(worldPosition)) {
            return deliverToNetwork(job);
        }
        if (level == null || !level.isLoaded(job.from)) {
            return false;
        }
        IItemHandler target = level.getCapability(Capabilities.ItemHandler.BLOCK, job.from, job.side);
        for (int i = job.outputs.size() - 1; i >= 0; i--) {
            ItemStack stack = job.outputs.get(i);
            int left = target == null ? stack.getCount() - stock.insert(stack, stack.getCount(), false)
                    : ItemHandlerHelper.insertItem(target, stack.copy(), false).getCount();
            made += stack.getCount() - left;
            if (left == 0) {
                remember(stack);
                job.outputs.remove(i);
            } else {
                job.outputs.set(i, stack.copyWithCount(left));
            }
        }
        return job.outputs.isEmpty();
    }

    /** Ob noch ein Auftrag aus einem Netz Platz hat. */
    public boolean canTakeJob() {
        return population >= 1 && jobList.size() < CityMath.perBuilding(tier);
    }

    /** Nimmt eine Arbeit an, wenn es dafür einen Betrieb gibt. */
    public boolean takeJob(Job job) {
        if (!canTakeJob() || job.craftLeft > 0 && stats.count(BuildingType.WORKSHOP) == 0 || job.smeltLeft > 0 && stats.count(BuildingType.SMELTER) == 0) {
            return false;
        }
        jobList.add(job);
        setChanged();
        return true;
    }

    /** Wie viele Arbeiten aus einem Netz gerade laufen. */
    public int jobCount() {
        return level != null && level.isClientSide ? jobCount : jobList.size();
    }

    private int jobs() {
        return stats.jobs(BuildingType.WORKSHOP) + stats.jobs(BuildingType.SMELTER);
    }

    /** Sucht einen Plan, wenn etwas fehlt. Erfolglose Suchen wiederholen sich erst, wenn sich das Lager ändert. */
    private void prepare(Order order, long time) {
        if (have(order) >= order.amount) {
            order.plan = null;
            order.state = Order.State.DONE;
            order.plannedVersion = -1;
            return;
        }
        if (order.plan != null && batch(order) > 0) {
            return;
        }
        order.plan = null;
        boolean arrived = !order.missing.isEmpty() && stock.count(order.missing) > 0;
        boolean linked = !networkGoods.isEmpty();
        if (order.plannedVersion == stock.version() && !linked || time < order.nextTry - (arrived ? order.pause - SECOND : 0)) {
            return;
        }
        boolean smelter = stats.count(BuildingType.SMELTER) > 0;
        Planner planner = new Planner(level, tier, smelter, List.of(stock), kind -> reserved(order, kind));
        order.plannedVersion = stock.version();
        order.plan = planner.plan(order.target, order.recipe);
        boolean full = false;
        if (order.plan == null && linked) {
            if (time < order.nextSupply) {
                order.plannedVersion = -1;
                return;
            }
            order.nextSupply = time + SECOND / 2;
            planner = new Planner(level, tier, smelter, List.of(stock), networkGoods, kind -> reserved(order, kind));
            Planner.Plan shared = planner.plan(order.target, order.recipe);
            boolean workshop = shared == null || shared.craftWork() == 0 || stats.count(BuildingType.WORKSHOP) > 0;
            if (shared == null || !workshop || supply(order, shared)) {
                order.plan = shared;
            } else {
                full = true;
            }
        }
        if (order.plan != null) {
            order.missing = ItemStack.EMPTY;
            order.pause = SECOND;
            order.state = Order.State.WORKING;
            if (order.plan.craftWork() > 0 && stats.count(BuildingType.WORKSHOP) == 0) {
                order.state = Order.State.NO_WORKSHOP;
                order.plan = null;
                order.nextTry = time + SECOND;
                order.plannedVersion = -1;
            }
            return;
        }
        // Klappt es länger nicht, wird seltener gesucht. Das schont große Modpacks.
        order.pause = Math.min(10 * SECOND, order.pause * 2);
        order.nextTry = time + order.pause;
        if (full) {
            order.state = Order.State.FULL;
            order.missing = ItemStack.EMPTY;
        } else if (RecipeIndex.get(level).of(order.target.getItem()).isEmpty()) {
            order.state = Order.State.NO_RECIPE;
        } else if (Planner.tierFor(level, order.target.getItem(), order.recipe) > tier) {
            order.state = Order.State.LOCKED;
            order.missing = ItemStack.EMPTY;
        } else if (!smelter && (planner.usuallySmelted(order.target, order.recipe)
                || new Planner(level, tier, true, List.of(stock), networkGoods, kind -> reserved(order, kind)).plan(order.target, order.recipe) != null)) {
            order.state = Order.State.NO_SMELTER;
            order.missing = ItemStack.EMPTY;
        } else {
            order.state = Order.State.MISSING;
            order.missing = planner.missing(order.target, order.recipe);
        }
    }

    /**
     * Wenn zwei Aufträge sich ineinander umwandeln lassen, etwa Barren und Blöcke, würden sie sich sonst ewig
     * gegenseitig auflösen. Darum darf der eine nur nehmen, was der andere übrig hat.
     */
    private int reserved(Order order, ItemStack kind) {
        for (Order other : orders) {
            if (other != order && ItemStack.isSameItemSameComponents(other.target, kind)
                    && RecipeIndex.get(level).of(other.target.getItem()).stream()
                    .anyMatch(source -> source.grid().stream().anyMatch(ingredient -> ingredient.test(order.target)))) {
                return other.amount;
            }
        }
        return 0;
    }

    /** Wie oft sich der Plan mit dem jetzigen Lager und der jetzigen Bestellung noch lohnt. */
    private int batch(Order order) {
        Planner.Plan p = order.plan;
        int open = order.amount - have(order);
        int times = Math.ceilDiv(Math.max(0, open), p.output());
        for (Planner.Amount use : p.uses()) {
            times = Math.min(times, Math.max(0, stock.count(use.kind()) - reserved(order, use.kind())) / use.count());
        }
        return p.makes().size() > 1 ? Math.min(times, LEFTOVER_BATCH) : times;
    }

    private boolean execute(Order order) {
        Planner.Plan p = order.plan;
        int times = batch(order);
        boolean project = order.effort > 0;
        if (project) {
            times = order.progress + 1e-6 >= order.effort ? Math.min(times, 1) : 0;
        } else if (p.craftWork() > 0) {
            times = (int) Math.min(times, craftWork / p.craftWork());
        }
        if (p.smeltWork() > 0) {
            times = (int) Math.min(times, smeltWork / p.smeltWork());
        }
        if (times <= 0) {
            return false;
        }
        times = Math.min(times, roomFor(p));
        if (times <= 0) {
            order.state = Order.State.FULL;
            return false;
        }
        if (project) {
            order.progress = 0;
        } else {
            craftWork -= (double) times * p.craftWork();
        }
        smeltWork -= (double) times * p.smeltWork();
        for (Planner.Amount use : p.uses()) {
            stock.take(stack -> ItemStack.isSameItemSameComponents(stack, use.kind()), use.count() * times);
        }
        for (Planner.Amount make : p.makes()) {
            stock.insert(make.kind(), make.count() * times, false);
        }
        for (Planner.Amount ore : p.oreBonus()) {
            double extra = bonusRest.getOrDefault(ore.kind().getItem(), 0.0) + ore.count() * times * CityMath.oreBonus(tier);
            stock.insert(ore.kind(), (int) extra, false);
            bonusRest.put(ore.kind().getItem(), extra - (int) extra);
        }
        made += (long) p.output() * times;
        order.state = Order.State.WORKING;
        remember(order.target);
        if (p.makes().size() > 1) {
            // Reste wie übrige Bretter soll der nächste Plan gleich mitverwenden.
            order.plan = null;
            order.plannedVersion = -1;
        }
        return true;
    }

    /** Freiwerdende Fächer zählen nicht mit. Das ist vorsichtig, aber nie falsch. */
    private int roomFor(Planner.Plan p) {
        int times = Integer.MAX_VALUE;
        int fresh = 0;
        int free = 0;
        for (int i = 0; i < Stock.SLOTS; i++) {
            free += stock.count(i) == 0 ? 1 : 0;
        }
        for (Planner.Amount make : p.makes()) {
            times = Math.min(times, stock.room(make.kind()) / make.count());
            fresh += stock.count(make.kind()) == 0 ? 1 : 0;
        }
        return fresh > free ? 0 : times;
    }

    private void remember(ItemStack kind) {
        if (goods.stream().anyMatch(stack -> stack.is(kind.getItem()))) {
            return;
        }
        goods.addFirst(kind.copyWithCount(1));
        if (goods.size() > SHOWN_GOODS) {
            goods.removeLast();
        }
    }

    public void setOrder(int slot, ItemStack wanted) {
        setOrder(slot, wanted, null);
    }

    /** Mit Rezept gilt nur dieses. Gibt es schon einen Auftrag für denselben Gegenstand, bekommt er das neue Rezept. */
    public void setOrder(int slot, ItemStack wanted, @Nullable ResourceLocation recipe) {
        ItemStack target = wanted;
        List<RecipeIndex.Source> sources = level == null ? List.of() : RecipeIndex.get(level).of(wanted.getItem());
        if (!sources.isEmpty() && sources.stream().noneMatch(source -> ItemStack.isSameItemSameComponents(source.result(), wanted))) {
            // Eine angeschlagene Spitzhacke meint eine neue, sonst wäre der Auftrag nie fertig.
            target = sources.getFirst().result();
        }
        if (target.isEmpty()) {
            if (slot >= 0 && slot < orders.size()) {
                orders.remove(slot);
            }
        } else if (recipe != null) {
            if (sources.stream().noneMatch(source -> source.holder().id().equals(recipe))) {
                return;
            }
            Order order = null;
            for (Order other : orders) {
                if (ItemStack.isSameItemSameComponents(other.target, target)) {
                    order = other;
                }
            }
            if (order == null) {
                if (orders.size() >= CityMath.orderSlots(tier)) {
                    return;
                }
                order = new Order(target, 16);
                orders.add(order);
            }
            order.recipe = recipe;
            order.replan();
        } else if (slot >= 0 && slot < orders.size()) {
            orders.set(slot, new Order(target, orders.get(slot).amount));
        } else if (orders.size() < CityMath.orderSlots(tier)) {
            orders.add(new Order(target, 16));
        }
        firstOrder = 0;
        setChanged();
        sync();
    }

    public void changeAmount(int slot, boolean up) {
        if (slot >= 0 && slot < orders.size()) {
            Order order = orders.get(slot);
            order.amount = CityMath.nextAmount(order.amount, up);
            order.replan();
            setChanged();
            sync();
        }
    }

    /** Schaltet durch: automatisch, erstes Rezept, zweites Rezept und so weiter. */
    public void nextRecipe(int slot) {
        if (slot < 0 || slot >= orders.size() || level == null) {
            return;
        }
        Order order = orders.get(slot);
        List<RecipeIndex.Source> sources = RecipeIndex.get(level).of(order.target.getItem());
        int now = -1;
        for (int i = 0; i < sources.size(); i++) {
            now = sources.get(i).holder().id().equals(order.recipe) ? i : now;
        }
        order.recipe = now + 1 < sources.size() ? sources.get(now + 1).holder().id() : null;
        order.replan();
        setChanged();
        sync();
    }

    // ---------------------------------------------------------------- ME-Netz

    private void tickNetwork(ServerLevel server, long shifted) {
        if (CityNetwork.Source.create == null) {
            return;
        }
        if (network == null) {
            network = CityNetwork.Source.create.apply(this);
        }
        network.tick();
        // Nach dem Laden braucht ein Netz einen Moment. Bis dahin gelten die gespeicherten Zahlen.
        if (++age < 2 * SECOND || shifted % SECOND != 0) {
            return;
        }
        networkStatus = network.status();
        boolean linked = network.linked();
        List<ServerPlayer> watching = server.players().stream().filter(p -> p.containerMenu instanceof CityMenu menu && menu.city == this).toList();
        networkGoods = linked && (!orders.isEmpty() || !watching.isEmpty()) ? network.goods() : Map.of();
        for (Order order : orders) {
            if (networkStatus == CityNetwork.Status.NO_POWER) {
                // Bei Stromausfall ist die Ware ja noch da. Sonst baute die Stadt alles doppelt.
                break;
            }
            order.network = linked ? (int) Math.min(network.count(order.target), Integer.MAX_VALUE / 2) : 0;
        }
        for (ServerPlayer player : watching) {
            NetworkPayload.send(player, networkGoods);
        }
    }

    public void touchNetwork() {
        if (network != null) {
            network.touch();
        }
    }

    private void closeNetwork() {
        if (network != null) {
            network.close();
            network = null;
        }
    }

    @Nullable
    public CityNetwork network() {
        return network;
    }

    public CityNetwork.Status networkStatus() {
        return networkStatus;
    }

    public Map<Item, Long> networkGoods() {
        return networkGoods;
    }

    /** Nur auf der Spielerseite. */
    public void setNetworkGoods(Map<Item, Long> goods) {
        networkGoods = goods;
    }

    /** Was von der bestellten Ware da ist, im eigenen Lager und im ME-Netz. */
    public int have(Order order) {
        return stock.count(order.target) + order.network;
    }

    public boolean isOrdered(ItemStack kind) {
        return !kind.isEmpty() && orders.stream().anyMatch(order -> ItemStack.isSameItemSameComponents(order.target, kind));
    }

    /** Wie viel aus einem Fach das ME-Netz haben darf. Was laufende Aufträge brauchen, bleibt hier. */
    public int free(int slot) {
        ItemStack kind = stock.kind(slot);
        long left = stock.count(slot);
        for (Order order : orders) {
            if (order.plan == null) {
                continue;
            }
            for (Planner.Amount use : order.plan.uses()) {
                if (ItemStack.isSameItemSameComponents(use.kind(), kind)) {
                    left -= (long) use.count() * Math.ceilDiv(Math.max(0, order.amount - have(order)), order.plan.output());
                }
            }
        }
        return (int) Math.max(0, left);
    }

    /** Holt das Material für die nächsten Sekunden Arbeit aus dem ME-Netz. Falsch heißt, dass im Lager kein Platz dafür ist. */
    private boolean supply(Order order, Planner.Plan p) {
        if (network == null) {
            return false;
        }
        int times = Math.ceilDiv(Math.max(1, order.amount - have(order)), p.output());
        if (p.craftWork() > 0) {
            times = Math.min(times, Math.max(1, (int) (craftSpeed * SUPPLY_TICKS / p.craftWork())));
        }
        if (p.smeltWork() > 0) {
            times = Math.min(times, Math.max(1, (int) (smeltSpeed * SUPPLY_TICKS / p.smeltWork())));
        }
        int free = 0;
        for (int i = 0; i < Stock.SLOTS; i++) {
            free += stock.count(i) == 0 ? 1 : 0;
        }
        for (Planner.Amount use : p.uses()) {
            long here = stock.count(use.kind());
            long there = use.kind().isComponentsPatchEmpty() ? networkGoods.getOrDefault(use.kind().getItem(), 0L) : 0;
            long most = Math.min(here + there, here + stock.room(use.kind())) - reserved(order, use.kind());
            times = (int) Math.min(times, Math.max(0, most) / use.count());
            free -= here == 0 ? 1 : 0;
        }
        for (Planner.Amount make : p.makes()) {
            free -= stock.count(make.kind()) == 0 ? 1 : 0;
        }
        if (times <= 0 || free < 0) {
            return false;
        }
        for (Planner.Amount use : p.uses()) {
            int lacking = use.count() * times + reserved(order, use.kind()) - stock.count(use.kind());
            if (lacking > 0) {
                int got = network.fetch(use.kind(), lacking);
                stock.insert(use.kind(), got, false);
                networkGoods.computeIfPresent(use.kind().getItem(), (item, count) -> count > got ? count - got : null);
            }
        }
        order.plannedVersion = -1;
        return true;
    }

    /** Fertiges für einen Auftrag aus dem ME-Terminal. Ist das Kabel kurz ab, wartet es, nach einer Minute kommt es ins Lager. */
    private boolean deliverToNetwork(Job job) {
        boolean linked = network != null && network.linked();
        if (!linked && network != null && job.waited++ < 60 * SECOND) {
            return false;
        }
        for (int i = job.outputs.size() - 1; i >= 0; i--) {
            ItemStack stack = job.outputs.get(i);
            int moved = linked ? network.put(stack) : stock.insert(stack, stack.getCount(), false);
            made += moved;
            if (moved >= stack.getCount()) {
                remember(stack);
                job.outputs.remove(i);
            } else {
                job.outputs.set(i, stack.copyWithCount(stack.getCount() - moved));
            }
        }
        return job.outputs.isEmpty();
    }

    /** Was der Spieler für diese Kosten hat: im Lager, in der Tasche und im ME-Netz. */
    public int available(Cost cost, @Nullable Inventory inventory) {
        return (int) Math.min(Integer.MAX_VALUE, cost.available(stock, inventory) + cost.available(networkGoods));
    }

    public boolean affordable(List<Cost> costs, @Nullable Inventory inventory) {
        return costs.stream().allMatch(cost -> available(cost, inventory) >= cost.count());
    }

    /** Nimmt alles oder nichts. Das ME-Netz gibt nur dazu, was im Lager und in der Tasche fehlt. */
    private boolean pay(List<Cost> costs, @Nullable Inventory inventory) {
        List<ItemStack> fetched = new ArrayList<>();
        List<Cost> rest = new ArrayList<>();
        boolean enough = true;
        for (Cost cost : costs) {
            int lacking = cost.count() - cost.available(stock, inventory);
            int open = lacking;
            if (lacking > 0 && network != null && network.linked()) {
                for (Item item : cost.items()) {
                    if (open > 0 && networkGoods.containsKey(item)) {
                        int got = network.fetch(new ItemStack(item), open);
                        if (got > 0) {
                            fetched.add(new ItemStack(item, got));
                            open -= got;
                        }
                    }
                }
            }
            enough &= open <= 0;
            if (cost.count() > Math.max(0, lacking)) {
                rest.add(new Cost(cost.tag(), cost.example(), cost.count() - Math.max(0, lacking)));
            }
        }
        if (enough && Cost.pay(rest, stock, inventory)) {
            return true;
        }
        for (ItemStack stack : fetched) {
            int back = network.put(stack);
            if (back < stack.getCount()) {
                give(stack.copyWithCount(stack.getCount() - back), inventory == null ? null : inventory.player);
            }
        }
        return false;
    }

    // ---------------------------------------------------------------- Handel

    /** Fehlt etwas für einen Auftrag, holt der Markt es aus anderen Städten, wenn der Auftrag damit wirklich klappt. */
    private void trade() {
        int markets = stats.count(BuildingType.MARKET);
        List<BlockPos> found = new ArrayList<>();
        List<CityBlockEntity> cities = new ArrayList<>();
        if (markets > 0) {
            for (CityBlockEntity city : Cities.near(this, CityConfig.TRADE_RANGE.get())) {
                if (city.stats.count(BuildingType.MARKET) > 0) {
                    cities.add(city);
                    found.add(city.worldPosition);
                }
            }
        }
        partners = found;
        if (cities.isEmpty()) {
            return;
        }
        List<Stock> stocks = new ArrayList<>(List.of(stock));
        cities.forEach(city -> stocks.add(city.stock));
        for (Order order : orders) {
            if (order.state != Order.State.MISSING) {
                continue;
            }
            Planner.Plan p = new Planner(level, tier, stats.count(BuildingType.SMELTER) > 0, stocks, kind -> 0).plan(order.target, order.recipe);
            if (p == null) {
                continue;
            }
            int times = Math.clamp(Math.ceilDiv(order.amount - have(order), p.output()), 1, 4 * markets * CityMath.perBuilding(tier));
            for (Planner.Amount use : p.uses()) {
                int lacking = use.count() * Math.min(times, Integer.MAX_VALUE / use.count()) - stock.count(use.kind());
                for (CityBlockEntity city : cities) {
                    int wanted = Math.min(lacking, stock.room(use.kind()));
                    if (wanted > 0 && !city.isUsing(use.kind())) {
                        int taken = city.stock.take(stack -> ItemStack.isSameItemSameComponents(stack, use.kind()), wanted);
                        stock.insert(use.kind(), taken, false);
                        lacking -= taken;
                    }
                }
            }
            order.replan();
            return;
        }
    }

    /** Was hier gerade verarbeitet wird, darf kein anderer Markt wegholen. Sonst nähmen sich zwei Städte ewig alles weg. */
    private boolean isUsing(ItemStack kind) {
        return orders.stream().anyMatch(order -> order.plan != null
                && order.plan.uses().stream().anyMatch(use -> ItemStack.isSameItemSameComponents(use.kind(), kind)));
    }

    // ---------------------------------------------------------------- Lager von Hand

    /** Gewöhnliches Essen kommt zuerst in die Speisekammer, je Sorte ein Fach. Gibt den Rest zurück. */
    public ItemStack stackFood(ItemStack stack, boolean simulate) {
        if (!stack.has(DataComponents.FOOD) || stack.getRarity() != Rarity.COMMON) {
            return stack;
        }
        int slot = -1;
        for (int i = 0; i < PANTRY; i++) {
            ItemStack there = pantry.getStackInSlot(i);
            if (there.is(stack.getItem())) {
                slot = i;
                break;
            }
            if (slot < 0 && there.isEmpty()) {
                slot = i;
            }
        }
        return slot < 0 ? stack : pantry.insertItem(slot, stack, simulate);
    }

    /** Gibt zurück, was nicht hineinpasst. */
    public ItemStack store(ItemStack stack) {
        return automation.insertItem(0, stack, false);
    }

    // ---------------------------------------------------------------- Werte

    public int tier() {
        return tier;
    }

    public CityStats stats() {
        return stats;
    }

    /** Was auf dem Platz steht oder gerade gebaut wird. */
    @Nullable
    public BuildingType building(int lot) {
        return BuildingType.of(plan[lot]);
    }

    /** Baufortschritt von 0 bis 1, fertige Häuser haben 1. */
    public float progress(int lot, float partialTick) {
        Long finish = sites.get(lot);
        return finish == null || level == null ? 1
                : Math.clamp(1 - (finish - level.getGameTime() - partialTick) / CityMath.BUILD_TICKS, 0, 1);
    }

    public Map<Integer, Long> sites() {
        return sites;
    }

    /** Ändert sich, sobald die Stadt anders aussieht. */
    public int lookHash() {
        return 31 * (31 * tier + Arrays.hashCode(plan)) + sites.keySet().hashCode();
    }

    public double population() {
        return population;
    }

    /** Setzt die Einwohnerzahl direkt, gedacht für Tests. */
    public void setPopulation(double value) {
        population = value;
        setChanged();
    }

    public double happiness() {
        return happiness;
    }

    public boolean isHungry() {
        return hungry;
    }

    public int variety() {
        return Math.min(CityMath.VARIETY_MAX, eaten.size());
    }

    public double poweredShare() {
        return poweredShare;
    }

    public int energy() {
        return energy;
    }

    public int energyCapacity() {
        return CityMath.energyCapacity(tier);
    }

    public int madePerMinute() {
        return madePerMinute;
    }

    public int workers() {
        return (int) Math.min(population, jobs());
    }

    public int workplaces() {
        return jobs();
    }

    public ItemStack wish() {
        return wish;
    }

    public boolean joyful() {
        return level != null && level.getGameTime() < joyUntil;
    }

    public List<Order> orders() {
        return orders;
    }

    public List<ItemStack> goods() {
        return goods;
    }

    public List<BlockPos> partners() {
        return partners;
    }

    public Stock stock() {
        return stock;
    }

    public ItemStackHandler pantry() {
        return pantry;
    }

    public IItemHandler automation() {
        return automation;
    }

    public IEnergyStorage energyInput() {
        return energyInput;
    }

    // ---------------------------------------------------------------- Menü, Speichern, Abgleich

    void open(Player player) {
        if (!player.level().isClientSide) {
            player.openMenu(this, worldPosition);
        }
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("gui.stadtimglas.tier." + tier);
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        sync();
        return new CityMenu(id, inventory, this);
    }

    private void syncIfNeeded(ServerLevel server) {
        boolean watched = server.players().stream()
                .anyMatch(p -> p.containerMenu instanceof CityMenu menu && menu.city == this);
        int hash = Objects.hash(lookHash(), (int) population / Math.max(1, tier * tier), goods.size(), partners, hungry);
        if (watched) {
            hash = Objects.hash(hash, stock.version(), (int) population, (int) (happiness * 100), energy, madePerMinute, wish.getItem(),
                    orders.stream().map(order -> order.state).toList(), eaten.size(), networkStatus, orders.stream().map(order -> order.network).toList(),
                    orders.stream().map(order -> order.effort == 0 ? 0 : (int) (order.progress * 100 / order.effort)).toList(), jobList.size());
        }
        if (hash != lastSyncHash) {
            lastSyncHash = hash;
            sync();
        }
    }

    public void sync() {
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    static int readTier(CompoundTag tag) {
        return Math.clamp(tag.getInt("tier"), 1, CityGrid.MAX_TIER);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("tier", tier);
        tag.putBoolean("founded", founded);
        tag.putByteArray("plan", plan);
        CompoundTag siteTag = new CompoundTag();
        sites.forEach((lot, finish) -> siteTag.putLong(lot.toString(), finish));
        tag.put("sites", siteTag);
        tag.putDouble("population", population);
        tag.putDouble("happiness", happiness);
        tag.putDouble("food_points", foodPoints);
        CompoundTag eatenTag = new CompoundTag();
        eaten.forEach((item, at) -> eatenTag.putLong(BuiltInRegistries.ITEM.getKey(item).toString(), at));
        tag.put("eaten", eatenTag);
        tag.putInt("energy", energy);
        tag.putDouble("taxes", taxes);
        if (!wish.isEmpty()) {
            tag.put("wish", wish.save(registries));
        }
        tag.putLong("next_wish", nextWish);
        tag.putLong("joy_until", joyUntil);
        tag.put("stock", stock.save(registries));
        tag.put("pantry", pantry.serializeNBT(registries));
        ListTag orderTags = new ListTag();
        orders.forEach(order -> orderTags.add(order.save(registries)));
        tag.put("orders", orderTags);
        ListTag jobTags = new ListTag();
        jobList.forEach(job -> jobTags.add(job.save(registries)));
        tag.put("jobs", jobTags);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        tier = readTier(tag);
        founded = tag.getBoolean("founded");
        byte[] saved = tag.getByteArray("plan");
        Arrays.fill(plan, (byte) 0);
        System.arraycopy(saved, 0, plan, 0, Math.min(saved.length, plan.length));
        sites.clear();
        CompoundTag siteTag = tag.getCompound("sites");
        siteTag.getAllKeys().forEach(lot -> sites.put(Integer.parseInt(lot), siteTag.getLong(lot)));
        population = tag.getDouble("population");
        happiness = tag.contains("happiness") ? tag.getDouble("happiness") : 0.6;
        foodPoints = tag.getDouble("food_points");
        eaten.clear();
        CompoundTag eatenTag = tag.getCompound("eaten");
        eatenTag.getAllKeys().forEach(id -> BuiltInRegistries.ITEM.getOptional(ResourceLocation.tryParse(id))
                .ifPresent(item -> eaten.put(item, eatenTag.getLong(id))));
        energy = tag.getInt("energy");
        taxes = tag.getDouble("taxes");
        wish = ItemStack.parseOptional(registries, tag.getCompound("wish"));
        nextWish = tag.getLong("next_wish");
        joyUntil = tag.getLong("joy_until");
        stock.load(tag.getList("stock", Tag.TAG_COMPOUND), registries);
        if (tag.contains("pantry")) {
            pantry.deserializeNBT(registries, tag.getCompound("pantry"));
        }
        jobList.clear();
        for (Tag entry : tag.getList("jobs", Tag.TAG_COMPOUND)) {
            jobList.add(Job.load((CompoundTag) entry, registries));
        }
        orders.clear();
        for (Tag entry : tag.getList("orders", Tag.TAG_COMPOUND)) {
            Order order = Order.load((CompoundTag) entry, registries);
            if (order != null) {
                orders.add(order);
            }
        }
        refreshStats();
        if (tag.contains("live")) {
            readLive(tag.getCompound("live"), registries);
        }
    }

    private void readLive(CompoundTag live, HolderLookup.Provider registries) {
        hungry = live.getBoolean("hungry");
        poweredShare = live.getDouble("powered");
        madePerMinute = live.getInt("made");
        jobCount = live.getInt("jobs");
        networkStatus = CityNetwork.Status.values()[Math.clamp(live.getInt("network"), 0, CityNetwork.Status.values().length - 1)];
        goods.clear();
        live.getList("goods", Tag.TAG_COMPOUND).forEach(entry -> goods.add(ItemStack.parseOptional(registries, (CompoundTag) entry)));
        partners = live.getList("partners", Tag.TAG_LONG).stream().map(entry -> BlockPos.of(((LongTag) entry).getAsLong())).toList();
    }

    /** Dazu kommt, was der Spieler nur sieht und was nicht gespeichert werden muss. */
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = saveWithoutMetadata(registries);
        CompoundTag live = new CompoundTag();
        live.putBoolean("hungry", hungry);
        live.putDouble("powered", poweredShare);
        live.putInt("made", madePerMinute);
        live.putInt("jobs", jobList.size());
        live.putInt("network", networkStatus.ordinal());
        tag.remove("jobs");
        ListTag goodTags = new ListTag();
        goods.forEach(stack -> goodTags.add(stack.save(registries)));
        live.put("goods", goodTags);
        ListTag partnerTags = new ListTag();
        partners.forEach(pos -> partnerTags.add(LongTag.valueOf(pos.asLong())));
        live.put("partners", partnerTags);
        tag.put("live", live);
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
