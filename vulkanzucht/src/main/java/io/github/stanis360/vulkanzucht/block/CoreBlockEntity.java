package io.github.stanis360.vulkanzucht.block;

import io.github.stanis360.vulkanzucht.ModContent;
import io.github.stanis360.vulkanzucht.VolcanoConfig;
import io.github.stanis360.vulkanzucht.Vulkanzucht;
import io.github.stanis360.vulkanzucht.item.UpgradeItem;
import io.github.stanis360.vulkanzucht.item.UpgradeType;
import io.github.stanis360.vulkanzucht.logic.Layer;
import io.github.stanis360.vulkanzucht.logic.VolcanoMath;
import io.github.stanis360.vulkanzucht.menu.CoreMenu;
import io.github.stanis360.vulkanzucht.net.EruptionPayload;
import io.github.stanis360.vulkanzucht.net.EruptionPayload.Bomb;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/** Herz der Mod: füttert den Vulkan, baut Druck auf, treibt die Turbinen an und lässt den Berg ausbrechen. */
public final class CoreBlockEntity extends BlockEntity implements MenuProvider {
    public static final int FOOD_SLOTS = 2;
    public static final int LAYER_SLOT = 2;
    public static final int FIRST_OUTPUT_SLOT = 3;
    public static final int OUTPUT_SLOTS = 3;
    public static final int FIRST_UPGRADE_SLOT = FIRST_OUTPUT_SLOT + OUTPUT_SLOTS;
    public static final int SLOTS = FIRST_UPGRADE_SLOT + UpgradeType.values().length;
    /** Turbinen und Kelche zählen in diesem Umkreis, waagerecht und senkrecht. */
    public static final int RANGE = 16;
    public static final int MAX_SHIFT = 40;
    public static final int LAVA_CAPACITY = 16_000;

    /** Platz zwischen Krater und Insel, wenn der Berg darunter steht. */
    private static final int CLEARANCE = 12;
    private static final int SEARCH_INTERVAL = 40;
    /** Nach dem Laden sind die Chunks ringsum oft noch nicht da, darum wird am Anfang öfter gesucht. */
    private static final int EAGER_SEARCH_TICKS = 100;
    private static final int LOOK_INTERVAL = 200;
    private static final int STATS_INTERVAL = 40;
    private static final int SYNC_INTERVAL = 10;
    private static final int LAUNCH_TICKS = 120;
    private static final int BOWL_COOLDOWN = 20;
    private static final int MAX_STRAY_HITS = 4;
    private static final int COLLAPSE_BOMBS = 48;
    /** Anteil der Hitze, den die Selbstfütterung als Strom kostet. */
    private static final double SELF_FEEDING_COST = 0.05;
    private static final int SELF_FEEDING_RESERVE_TICKS = 2400;
    private static final double AWARD_RANGE = 128;

    public enum Status { HUNGRY, NO_TAPS, FULL, TURBINES_TOO_SMALL, READY, ERUPTING, WORKING }

    /** Nur auf der Spielerseite: der gerade laufende Ausbruch. */
    public record Eruption(long start, boolean collapse, List<Bomb> bombs, long seed) {}

    private record Landing(long time, BlockPos target, boolean caught, double energy) {}

    private final List<Layer> layers = new ArrayList<>();
    private double pressure;
    private double energyFraction;
    private long energy;
    private double food;
    private double lavaDebt;
    private int valve = 50;
    private int calderas;
    private int eruptions;
    private boolean restack = true;
    private Site site = Site.NORTH;
    private int edge = -1;
    private int summit;
    private int heightShift;
    private int distanceShift;

    private Status status = Status.HUNGRY;
    private double madeEnergy;
    private long shownOutput;
    private long shownEruption;
    private int turbineCount;
    private int bowlCount;
    private long eruptingUntil;
    private long lastTick = -1;
    private int age;
    private int lastSyncHash;
    private int lastSignal = -1;

    private final List<BlockPos> turbines = new ArrayList<>();
    private final List<BlockPos> bowls = new ArrayList<>();
    private final List<Landing> landings = new ArrayList<>();
    private final EnergyPusher pusher = new EnergyPusher();
    @Nullable
    private Eruption eruption;

    private final FluidTank lava = new FluidTank(LAVA_CAPACITY, stack -> stack.is(Fluids.LAVA)) {
        @Override
        protected void onContentsChanged() {
            setChanged();
        }
    };

    /** Lava kommt nur heraus, nie hinein. */
    private final IFluidHandler lavaOutput = new IFluidHandler() {
        @Override
        public int getTanks() {
            return 1;
        }

        @Override
        public FluidStack getFluidInTank(int index) {
            return lava.getFluid();
        }

        @Override
        public int getTankCapacity(int index) {
            return lava.getCapacity();
        }

        @Override
        public boolean isFluidValid(int index, FluidStack stack) {
            return false;
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            return 0;
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            return lava.drain(resource, action);
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            return lava.drain(maxDrain, action);
        }
    };

    private final ItemStackHandler items = new ItemStackHandler(SLOTS) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            if (slot < FOOD_SLOTS) {
                return ModContent.foodValue(stack) > 0;
            }
            if (slot == LAYER_SLOT) {
                return ModContent.layerOf(stack) != null;
            }
            return slot >= FIRST_UPGRADE_SLOT && stack.getItem() instanceof UpgradeItem upgrade && upgrade.type.ordinal() == slot - FIRST_UPGRADE_SLOT;
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot < FIRST_UPGRADE_SLOT ? 64 : UpgradeType.values()[slot - FIRST_UPGRADE_SLOT].max;
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };

    /** Rohre füllen Futter und Prägung nach und holen Nebenprodukte ab. Die Upgrades sehen sie nicht. */
    private final IItemHandler automation = new IItemHandler() {
        @Override
        public int getSlots() {
            return FIRST_UPGRADE_SLOT;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return items.getStackInSlot(slot);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return slot < FIRST_OUTPUT_SLOT ? items.insertItem(slot, stack, simulate) : stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return slot < FIRST_OUTPUT_SLOT ? ItemStack.EMPTY : items.extractItem(slot, amount, simulate);
        }

        @Override
        public int getSlotLimit(int slot) {
            return items.getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot < FIRST_OUTPUT_SLOT && items.isItemValid(slot, stack);
        }
    };

    private final IEnergyStorage energyOutput = new IEnergyStorage() {
        @Override
        public int receiveEnergy(int amount, boolean simulate) {
            return 0;
        }

        @Override
        public int extractEnergy(int amount, boolean simulate) {
            int taken = Math.max(0, Math.min(amount, availableEnergy()));
            if (!simulate) {
                takeEnergy(taken);
            }
            return taken;
        }

        @Override
        public int getEnergyStored() {
            return availableEnergy();
        }

        @Override
        public int getMaxEnergyStored() {
            return (int) Math.min(Integer.MAX_VALUE, Math.max(energyCapacity(), energy));
        }

        @Override
        public boolean canExtract() {
            return true;
        }

        @Override
        public boolean canReceive() {
            return false;
        }
    };

    public CoreBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.CORE_ENTITY.get(), pos, state);
        summit = pos.getY();
    }

    // ---------------------------------------------------------------- Ablauf

    public void serverTick() {
        if (!(level instanceof ServerLevel server)) {
            return;
        }
        long time = server.getGameTime();
        // Zeitbeschleuniger rufen den Kern mehrmals pro Tick auf und würden den Strom vervielfachen.
        if (time == lastTick) {
            return;
        }
        lastTick = time;
        age = Math.min(age + 1, EAGER_SEARCH_TICKS);
        long shifted = time + (worldPosition.asLong() & 31);
        if (shifted % SEARCH_INTERVAL == 0 || turbines.isEmpty() && age < EAGER_SEARCH_TICKS && time % 5 == 0) {
            findTaps(server);
        }
        if (edge < 0 || shifted % LOOK_INTERVAL == 0) {
            lookAround(server);
        }
        boolean fed = eat();
        double heat = fed ? heat() : 0;
        pressure += heat;
        double steam = runTurbines(server, heat);
        land(server, time);
        if (fed) {
            makeLava();
        }
        if (pressure >= pressureLimit()) {
            erupt(server, time, false);
        }
        updateStatus(time, fed, heat, steam);
        pusher.push(server, worldPosition, this);
        if (time % STATS_INTERVAL == 0) {
            shownOutput = Math.round(madeEnergy / STATS_INTERVAL);
            madeEnergy = 0;
        }
        int signal = (int) (pressureShare() * 15);
        if (signal != lastSignal) {
            lastSignal = signal;
            server.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        }
        if (time % SYNC_INTERVAL == 0) {
            syncIfNeeded(server);
        }
        setChanged();
    }

    /** Ohne Futter ruht der Berg. Er verliert nichts, baut aber auch keinen Druck auf. */
    private boolean eat() {
        double needed = hunger();
        for (int slot = 0; slot < FOOD_SLOTS; slot++) {
            while (food < needed + 1) {
                int value = ModContent.foodValue(items.getStackInSlot(slot));
                if (value == 0) {
                    break;
                }
                items.extractItem(slot, 1, false);
                food += value;
            }
        }
        if (food >= needed) {
            food -= needed;
            return true;
        }
        int cost = selfFeedingCost();
        if (upgrades(UpgradeType.SELF_FEEDING) > 0 && energy >= cost) {
            takeEnergy(cost);
            return true;
        }
        return false;
    }

    private int selfFeedingCost() {
        return (int) Math.ceil(heat() * SELF_FEEDING_COST * VolcanoConfig.HUNGER.get());
    }

    /** Leitet so viel Druck in die Turbinen, wie das Ventil erlaubt und sie schaffen. */
    private double runTurbines(ServerLevel server, double heat) {
        long limit = 0;
        List<TapBlockEntity> running = new ArrayList<>();
        for (BlockPos pos : turbines) {
            if (server.isLoaded(pos) && server.getBlockEntity(pos) instanceof TapBlockEntity turbine && turbine.belongsTo(this) && turbine.tier() != null) {
                running.add(turbine);
                limit += turbine.tier().maxPerTick;
            }
        }
        double perPressure = VolcanoMath.bonus(layers).steam() * VolcanoConfig.ENERGY.get();
        double wanted = heat * valve / VolcanoMath.MAX_VALVE;
        if (valve == VolcanoMath.MAX_VALVE) {
            // Ganz offen baut sich auch alter Druck wieder ab.
            wanted += pressureLimit() / 2400;
        }
        double room = Math.max(0, energyCapacity() - energy);
        double used = perPressure <= 0 ? 0 : Math.min(Math.min(wanted, pressure), Math.min(limit, room) / perPressure);
        pressure -= used;
        double made = used * perPressure;
        addEnergy(made);
        // Kleine zuerst, damit man sieht, wie viel Luft die großen noch haben.
        running.sort(Comparator.comparingInt(turbine -> turbine.tier().maxPerTick));
        double rest = made;
        for (TapBlockEntity turbine : running) {
            double share = Math.min(rest, turbine.tier().maxPerTick);
            rest -= share;
            turbine.setLoad(share <= 0 ? 0 : (int) Math.max(1, Math.round(share * 100 / turbine.tier().maxPerTick)));
        }
        return wanted <= 0 ? 1 : used / wanted;
    }

    private void addEnergy(double amount) {
        double sum = energyFraction + amount;
        long whole = (long) sum;
        energyFraction = sum - whole;
        madeEnergy += amount;
        // Ohne Glutherz kann mehr gespeichert sein, als hineinpasst. Das bleibt erhalten.
        energy = Math.max(energy, Math.min(energyCapacity(), energy + whole));
    }

    private void makeLava() {
        lavaDebt += VolcanoMath.lava(layers.size()) * VolcanoConfig.BYPRODUCTS.get();
        int whole = (int) lavaDebt;
        if (whole > 0) {
            lavaDebt -= whole;
            lava.fill(new FluidStack(Fluids.LAVA, whole), IFluidHandler.FluidAction.EXECUTE);
        }
    }

    private void updateStatus(long time, boolean fed, double heat, double steamShare) {
        if (time < eruptingUntil) {
            status = Status.ERUPTING;
        } else if (!fed) {
            status = Status.HUNGRY;
        } else if (energy >= energyCapacity()) {
            status = Status.FULL;
        } else if (turbines.isEmpty() && bowls.isEmpty()) {
            status = Status.NO_TAPS;
        } else if (pressureShare() >= VolcanoMath.IGNITE_AT) {
            status = Status.READY;
        } else if (valve > 0 && !turbines.isEmpty() && steamShare < 0.99) {
            status = Status.TURBINES_TOO_SMALL;
        } else {
            status = Status.WORKING;
        }
    }

    // ---------------------------------------------------------------- Ausbruch

    private void erupt(ServerLevel server, long time, boolean collapse) {
        double total = VolcanoMath.eruptionEnergy(pressure, layers) * VolcanoConfig.ENERGY.get();
        int count = VolcanoMath.bombs(layers.size());
        if (collapse) {
            total *= VolcanoMath.CALDERA_BONUS;
            count = COLLAPSE_BOMBS;
        }
        pressure = 0;
        shownEruption = (long) total;
        List<Bomb> bombs = aim(server, count);
        for (Bomb bomb : bombs) {
            landings.add(new Landing(time + bomb.landing(), bomb.target(), bomb.caught(), total / count));
        }
        eruptingUntil = time + LAUNCH_TICKS + 40;
        PacketDistributor.sendToPlayersTrackingChunk(server, new ChunkPos(worldPosition), new EruptionPayload(worldPosition, collapse, bombs));
        eruptions++;
        award(server, "first_eruption");
        if (collapse) {
            // Der obere Teil stürzt ein, der Sockel bleibt stehen.
            layers.subList(layers.size() / 2, layers.size()).clear();
            calderas++;
            award(server, "first_caldera");
            if (calderas == VolcanoMath.MAX_CALDERAS) {
                award(server, "all_calderas");
            }
        } else {
            addLayer(server);
        }
        sync();
    }

    /** Verteilt die Bomben auf die Kelche. Jeder braucht zwischen zwei Treffern eine Sekunde. */
    private List<Bomb> aim(ServerLevel server, int count) {
        List<BlockPos> targets = new ArrayList<>();
        for (BlockPos pos : bowls) {
            if (server.isLoaded(pos) && server.getBlockEntity(pos) instanceof TapBlockEntity bowl && bowl.belongsTo(this)) {
                targets.add(pos);
            }
        }
        Collections.shuffle(targets, new java.util.Random(server.random.nextLong()));
        int catchable = Math.min(count, targets.size() * (LAUNCH_TICKS / BOWL_COOLDOWN));
        // Reihum in Runden, damit sich die Treffer über den ganzen Ausbruch verteilen.
        int rounds = targets.isEmpty() ? 1 : Mth.positiveCeilDiv(catchable, targets.size());
        List<Bomb> bombs = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            int flight = 44 + server.random.nextInt(16);
            if (i < catchable) {
                double round = i / (double) targets.size();
                bombs.add(new Bomb(targets.get(i % targets.size()), (int) (round * LAUNCH_TICKS / rounds), flight, true));
            } else {
                bombs.add(new Bomb(strayTarget(server, i - catchable < MAX_STRAY_HITS), server.random.nextInt(LAUNCH_TICKS), flight, false));
            }
        }
        return bombs;
    }

    /** Ein paar verirrte Bomben treffen die Insel, der Rest fällt weit daneben ins Nichts. */
    private BlockPos strayTarget(ServerLevel server, boolean onIsland) {
        double angle = server.random.nextDouble() * Math.PI * 2;
        double distance = onIsland ? 3 + server.random.nextDouble() * 9 : 45 + server.random.nextDouble() * 25;
        BlockPos column = worldPosition.offset((int) (Math.cos(angle) * distance), 0, (int) (Math.sin(angle) * distance));
        if (onIsland && server.isLoaded(column)) {
            int y = server.getHeight(Heightmap.Types.MOTION_BLOCKING, column.getX(), column.getZ());
            if (y > worldPosition.getY() - 24) {
                return column.atY(Math.min(y, worldPosition.getY() + 24));
            }
        }
        return column.below(40);
    }

    private void land(ServerLevel server, long time) {
        if (landings.isEmpty()) {
            return;
        }
        landings.removeIf(landing -> {
            if (time < landing.time) {
                return false;
            }
            if (landing.caught) {
                caught(server, time, landing);
            } else if (landing.target.getY() > worldPosition.getY() - 30) {
                stray(server, landing.target);
            }
            return true;
        });
    }

    private void caught(ServerLevel server, long time, Landing landing) {
        if (!(server.isLoaded(landing.target) && server.getBlockEntity(landing.target) instanceof TapBlockEntity bowl && bowl.tier() == null)) {
            return;
        }
        bowl.caughtBomb(time);
        addEnergy(landing.energy);
        award(server, "first_bomb");
        double chance = VolcanoConfig.BYPRODUCTS.get();
        if (server.random.nextDouble() < 0.25 * chance) {
            store(ModContent.EMBER.toStack());
        }
        if (VolcanoMath.stage(layers.size()) >= 3 && server.random.nextDouble() < 0.06 * chance) {
            store(ModContent.GLASS.toStack());
        }
    }

    private void store(ItemStack stack) {
        for (int slot = FIRST_OUTPUT_SLOT; slot < FIRST_UPGRADE_SLOT; slot++) {
            ItemStack there = items.getStackInSlot(slot);
            if (there.isEmpty()) {
                items.setStackInSlot(slot, stack);
                return;
            }
            if (ItemStack.isSameItemSameComponents(there, stack) && there.getCount() < there.getMaxStackSize()) {
                items.setStackInSlot(slot, there.copyWithCount(there.getCount() + 1));
                return;
            }
        }
    }

    private static void stray(ServerLevel server, BlockPos hit) {
        server.sendParticles(ParticleTypes.EXPLOSION, hit.getX() + 0.5, hit.getY() + 0.5, hit.getZ() + 0.5, 1, 0, 0, 0, 0);
        server.sendParticles(ParticleTypes.LAVA, hit.getX() + 0.5, hit.getY() + 0.2, hit.getZ() + 0.5, 12, 0.3, 0.1, 0.3, 0);
        if (VolcanoConfig.BOMB_DAMAGE.get()) {
            for (LivingEntity entity : server.getEntitiesOfClass(LivingEntity.class, new AABB(hit).inflate(1.5))) {
                if ((entity instanceof Player || entity instanceof Enemy) && entity.hurt(server.damageSources().lava(), 4)) {
                    entity.igniteForSeconds(2);
                }
            }
        }
        // Trost für alle, die noch keinen Kelch haben: Splitter zum Aufsammeln.
        if (server.random.nextDouble() < 0.5 * VolcanoConfig.BYPRODUCTS.get()) {
            ItemEntity drop = new ItemEntity(server, hit.getX() + 0.5, hit.getY() + 0.3, hit.getZ() + 0.5, ModContent.EMBER.toStack());
            drop.setDefaultPickUpDelay();
            server.addFreshEntity(drop);
        }
    }

    private void addLayer(ServerLevel server) {
        ItemStack offered = items.getStackInSlot(LAYER_SLOT);
        Layer layer = ModContent.layerOf(offered);
        boolean paid = layer != null && offered.getCount() >= VolcanoMath.layerCost(layer, layers.size());
        int stage = VolcanoMath.stage(layers.size());
        if (layers.size() < maxLayers()) {
            if (paid) {
                items.extractItem(LAYER_SLOT, VolcanoMath.layerCost(layer, layers.size()), false);
            }
            layers.add(paid ? layer : Layer.SLAG);
        } else if (restack && paid) {
            int index = VolcanoMath.replaceIndex(layers, layer);
            if (index >= 0) {
                items.extractItem(LAYER_SLOT, VolcanoMath.layerCost(layer, layers.size()), false);
                layers.set(index, layer);
            }
        }
        if (VolcanoMath.stage(layers.size()) > stage) {
            for (int tier = 2; tier <= VolcanoMath.stage(layers.size()); tier++) {
                award(server, "tier_" + tier);
            }
        }
    }

    /** Zündet von Hand, sobald genug Druck da ist. */
    public boolean ignite() {
        if (level instanceof ServerLevel server && canIgnite()) {
            erupt(server, server.getGameTime(), false);
            return true;
        }
        return false;
    }

    /** Lässt den Berg einstürzen. Dafür wird er für immer heißer. */
    public boolean collapse() {
        if (level instanceof ServerLevel server && canIgnite() && VolcanoMath.canCollapse(tier(), layers.size(), calderas)) {
            erupt(server, server.getGameTime(), true);
            return true;
        }
        return false;
    }

    public boolean canIgnite() {
        return pressureShare() >= VolcanoMath.IGNITE_AT;
    }

    private void award(ServerLevel server, String name) {
        AdvancementHolder advancement = server.getServer().getAdvancements().get(Vulkanzucht.id(name));
        if (advancement == null) {
            return;
        }
        for (ServerPlayer player : server.players()) {
            if (player.distanceToSqr(worldPosition.getCenter()) < AWARD_RANGE * AWARD_RANGE) {
                player.getAdvancements().award(advancement, "done");
            }
        }
    }

    // ---------------------------------------------------------------- Umgebung

    private void findTaps(ServerLevel server) {
        turbines.clear();
        bowls.clear();
        for (int x = (worldPosition.getX() - RANGE) >> 4; x <= (worldPosition.getX() + RANGE) >> 4; x++) {
            for (int z = (worldPosition.getZ() - RANGE) >> 4; z <= (worldPosition.getZ() + RANGE) >> 4; z++) {
                LevelChunk chunk = server.getChunkSource().getChunkNow(x, z);
                if (chunk == null) {
                    continue;
                }
                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    if (be instanceof TapBlockEntity tap && inRange(worldPosition, tap.getBlockPos()) && tap.claim(this)) {
                        (tap.tier() == null ? bowls : turbines).add(tap.getBlockPos());
                    }
                }
            }
        }
        turbineCount = turbines.size();
        bowlCount = bowls.size();
    }

    static boolean inRange(BlockPos core, BlockPos tap) {
        return Math.abs(tap.getX() - core.getX()) <= RANGE && Math.abs(tap.getZ() - core.getZ()) <= RANGE
                && Math.abs(tap.getY() - core.getY()) <= RANGE;
    }

    private void lookAround(ServerLevel server) {
        if (site.side == null) {
            edge = 0;
            summit = Surroundings.freeBelow(server, worldPosition) - CLEARANCE;
        } else {
            edge = Surroundings.edge(server, worldPosition, site.side);
            summit = worldPosition.getY();
        }
    }

    /** Höhe des Kraterrands. Neben der Insel ragt der Berg mit jeder Schicht weiter über sie hinaus. */
    public int summit() {
        int rise = site.side == null ? 0 : 2 + layers.size() / 2;
        return summit + rise + heightShift;
    }

    /** So hoch dürfen Rauch und Lava steigen, bis sie an die Insel stoßen. Neben der Insel ist der Himmel frei. */
    public int headroom() {
        return site.side == null ? Math.max(3, CLEARANCE - 2 - heightShift) : Integer.MAX_VALUE;
    }

    /** Abstand vom Kern bis zum nächsten Fuß des Berges, waagerecht. */
    public int gap() {
        return Math.max(0, edge) + (site.side == null ? 0 : 6) + distanceShift;
    }

    public Site site() {
        return site;
    }

    public void setSite(Site next) {
        site = next;
        heightShift = 0;
        distanceShift = 0;
        edge = -1;
        setChanged();
    }

    public void shift(int height, int distance) {
        heightShift = Math.clamp(heightShift + height, -MAX_SHIFT, MAX_SHIFT);
        distanceShift = Math.clamp(distanceShift + distance, -MAX_SHIFT / 2, MAX_SHIFT);
        setChanged();
    }

    // ---------------------------------------------------------------- Spielerseite

    public void showEruption(boolean collapse, List<Bomb> bombs) {
        if (level != null) {
            eruption = new Eruption(level.getGameTime(), collapse, bombs, level.random.nextLong());
        }
    }

    @Nullable
    public Eruption eruption() {
        return eruption;
    }

    // ---------------------------------------------------------------- Werte

    /** Strom, der nach außen darf. Mit Selbstfütterung bleibt eine Reserve, sonst schläft der Berg an gierigen Leitungen ein. */
    int availableEnergy() {
        long free = energy;
        if (upgrades(UpgradeType.SELF_FEEDING) > 0) {
            free -= Math.min(energyCapacity() / 4, (long) selfFeedingCost() * SELF_FEEDING_RESERVE_TICKS);
        }
        return (int) Math.clamp(free, 0L, Integer.MAX_VALUE);
    }

    void takeEnergy(int amount) {
        if (amount > 0) {
            energy = Math.max(0, energy - amount);
            setChanged();
        }
    }

    public int tier() {
        return items.getStackInSlot(FIRST_UPGRADE_SLOT).getItem() instanceof UpgradeItem heart ? heart.tier : 1;
    }

    public int upgrades(UpgradeType type) {
        return Math.min(type.max, items.getStackInSlot(FIRST_UPGRADE_SLOT + type.ordinal()).getCount());
    }

    public List<Layer> layers() {
        return Collections.unmodifiableList(layers);
    }

    /** Höchste Zahl an Schichten mit dem eingesetzten Glutherz. */
    public int maxLayers() {
        return VolcanoMath.maxLayers(tier());
    }

    /** Setzt den Berg direkt, gedacht für Tests. */
    public void setLayers(List<Layer> list, int newCalderas) {
        List<Layer> copy = List.copyOf(list);
        layers.clear();
        layers.addAll(copy);
        calderas = newCalderas;
        setChanged();
        sync();
    }

    /** Setzt den Druck als Anteil, gedacht für Tests. */
    public void setPressure(double share) {
        pressure = share * pressureLimit();
    }

    public double heat() {
        return VolcanoMath.heat(layers, upgrades(UpgradeType.HEAT), calderas);
    }

    public double pressureLimit() {
        return heat() * VolcanoMath.cycleTicks(layers.size(), upgrades(UpgradeType.BELLOWS)) / speed();
    }

    /** Die Server-Einstellungen kennt auch der Client, weil das Spiel sie überträgt. */
    private static double speed() {
        return VolcanoConfig.SPEED.get();
    }

    public double pressureShare() {
        return Mth.clamp(pressure / pressureLimit(), 0, 1);
    }

    /** Futter pro Tick in Bruchstein. */
    public double hunger() {
        return VolcanoMath.hunger(layers, upgrades(UpgradeType.SAVING)) * VolcanoConfig.HUNGER.get();
    }

    public int valve() {
        return valve;
    }

    public void setValve(int percent) {
        valve = Math.clamp(percent, 0, VolcanoMath.MAX_VALVE);
        setChanged();
    }

    public boolean restack() {
        return restack;
    }

    public void toggleRestack() {
        restack = !restack;
        setChanged();
    }

    public int calderas() {
        return calderas;
    }

    public long energy() {
        return energy;
    }

    public long energyCapacity() {
        return (long) (VolcanoMath.energyCapacity(heat(), layers, upgrades(UpgradeType.BELLOWS)) * Math.max(1, VolcanoConfig.ENERGY.get()) / Math.min(1, speed()));
    }

    public long output() {
        return shownOutput;
    }

    public long lastEruption() {
        return shownEruption;
    }

    public int turbineCount() {
        return turbineCount;
    }

    public int bowlCount() {
        return bowlCount;
    }

    /** So viele Kelche fangen alle Bomben. */
    public int bowlsNeeded() {
        return Mth.positiveCeilDiv(VolcanoMath.bombs(layers.size()), LAUNCH_TICKS / BOWL_COOLDOWN);
    }

    public int lava() {
        return lava.getFluidAmount();
    }

    public Status status() {
        return status;
    }

    /** Noch nichts gewachsen und nichts eingelegt, der Kern ist wie neu. */
    public boolean isFresh() {
        if (!layers.isEmpty() || eruptions > 0 || calderas > 0 || energy > 0 || pressure > 0 || food > 0) {
            return false;
        }
        for (int i = 0; i < SLOTS; i++) {
            if (!items.getStackInSlot(i).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    public ItemStackHandler items() {
        return items;
    }

    public IItemHandler automationItems() {
        return automation;
    }

    public IFluidHandler lavaOutput() {
        return lavaOutput;
    }

    public IEnergyStorage energyOutput() {
        return energyOutput;
    }

    // ---------------------------------------------------------------- Menü, Speichern, Abgleich

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        sync();
        return new CoreMenu(id, inventory, this);
    }

    /** Ohne offenes Menü reicht, was man am Berg sieht. */
    private void syncIfNeeded(ServerLevel server) {
        boolean watched = server.players().stream()
                .anyMatch(p -> p.containerMenu instanceof CoreMenu menu && menu.core == this);
        int look = Objects.hash(layers, calderas, site, summit(), gap(), (int) (pressureShare() * 20), status == Status.HUNGRY);
        int hash = watched ? Objects.hash(look, (int) (pressureShare() * 400), energy, status, shownOutput, shownEruption, turbineCount, bowlCount,
                lava.getFluidAmount(), valve, restack, tier()) : look;
        if (hash != lastSyncHash) {
            lastSyncHash = hash;
            sync();
        }
    }

    private void sync() {
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ListTag list = new ListTag();
        layers.forEach(layer -> list.add(StringTag.valueOf(layer.key())));
        tag.put("layers", list);
        tag.putDouble("pressure", pressure);
        // Bomben in der Luft sind beim Laden schon gelandet.
        double flying = landings.stream().filter(Landing::caught).mapToDouble(Landing::energy).sum();
        tag.putLong("energy", Math.max(energy, Math.min(energyCapacity(), energy + (long) flying)));
        tag.putDouble("food", food);
        tag.putInt("lava", lava.getFluidAmount());
        tag.putInt("valve", valve);
        tag.putInt("calderas", calderas);
        tag.putInt("eruptions", eruptions);
        tag.putBoolean("restack", restack);
        tag.putInt("site", site.ordinal());
        tag.putInt("height_shift", heightShift);
        tag.putInt("distance_shift", distanceShift);
        tag.put("items", items.serializeNBT(registries));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        layers.clear();
        for (Tag entry : tag.getList("layers", Tag.TAG_STRING)) {
            Layer layer = Layer.byKey(entry.getAsString());
            layers.add(layer == null ? Layer.SLAG : layer);
        }
        pressure = tag.getDouble("pressure");
        energy = tag.getLong("energy");
        food = tag.getDouble("food");
        int amount = tag.getInt("lava");
        lava.setFluid(amount > 0 ? new FluidStack(Fluids.LAVA, amount) : FluidStack.EMPTY);
        valve = tag.contains("valve") ? tag.getInt("valve") : 50;
        calderas = tag.getInt("calderas");
        eruptions = tag.getInt("eruptions");
        restack = !tag.contains("restack") || tag.getBoolean("restack");
        site = Site.byIndex(tag.getInt("site"));
        heightShift = tag.getInt("height_shift");
        distanceShift = tag.getInt("distance_shift");
        items.deserializeNBT(registries, tag.getCompound("items"));
        if (tag.contains("status")) {
            status = Status.values()[Math.clamp(tag.getInt("status"), 0, Status.values().length - 1)];
            edge = tag.getInt("edge");
            summit = tag.getInt("summit");
            energy = tag.getLong("shown_energy");
            shownOutput = tag.getLong("output");
            shownEruption = tag.getLong("last_eruption");
            turbineCount = tag.getInt("turbines");
            bowlCount = tag.getInt("bowls");
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = saveWithoutMetadata(registries);
        tag.putInt("status", status.ordinal());
        tag.putInt("edge", edge);
        tag.putInt("summit", summit);
        tag.putLong("shown_energy", energy);
        tag.putLong("output", shownOutput);
        tag.putLong("last_eruption", shownEruption);
        tag.putInt("turbines", turbineCount);
        tag.putInt("bowls", bowlCount);
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
