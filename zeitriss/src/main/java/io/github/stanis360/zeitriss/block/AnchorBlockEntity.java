package io.github.stanis360.zeitriss.block;

import io.github.stanis360.zeitriss.ModContent;
import io.github.stanis360.zeitriss.RiftConfig;
import io.github.stanis360.zeitriss.Zeitriss;
import io.github.stanis360.zeitriss.data.Epoch;
import io.github.stanis360.zeitriss.data.Epochs;
import io.github.stanis360.zeitriss.data.Timeline;
import io.github.stanis360.zeitriss.entity.Echoes;
import io.github.stanis360.zeitriss.entity.KnotEntity;
import io.github.stanis360.zeitriss.item.LoopData;
import io.github.stanis360.zeitriss.item.UpgradeItem;
import io.github.stanis360.zeitriss.item.UpgradeType;
import io.github.stanis360.zeitriss.logic.RiftMath;
import io.github.stanis360.zeitriss.menu.AnchorMenu;
import io.github.stanis360.zeitriss.net.EpochsPayload;
import io.github.stanis360.zeitriss.net.StorePayload;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.BlockCapabilityCache;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/** Herz der Mod: öffnet den Riss, sammelt die ungesicherte Ernte, sichert sie oder verliert sie. */
public final class AnchorBlockEntity extends BlockEntity implements MenuProvider {
    public static final int FUEL_SLOT = UpgradeType.values().length;
    public static final int IGNITER_SLOT = FUEL_SLOT + 1;
    public static final int FIRST_LOOP_SLOT = IGNITER_SLOT + 1;
    public static final int SLOTS = FIRST_LOOP_SLOT + RiftMath.MAX_LOOPS;
    public static final int FE_PER_BURN_TICK = 10;
    public static final int STABILIZER_RANGE = 12;

    public static final int EVENT_OPEN = 1;
    public static final int EVENT_SECURE = 2;
    public static final int EVENT_COLLAPSE = 3;
    public static final int EVENT_TURNING = 4;
    public static final int EVENT_CALM = 5;
    public static final int EVENT_QUAKE = 6;

    private static final int SYNC_INTERVAL = 5;
    private static final int PUSH_INTERVAL = 5;
    private static final int PUSH_STACKS = 64;
    private static final int SAMPLES = 32;
    private static final int RECENT = 8;
    private static final int BREATHER_TICKS = 80;
    private static final int PLAYER_RANGE = 24;
    private static final int QUAKE_ZONE = 85;

    /** Eine Säule, die gerade hilft. */
    public record Pylon(BlockPos pos, int mark) {}

    private boolean open;
    private int epochIndex;
    private int opening = 25;
    private int threshold = 70;
    private boolean auto;
    private boolean keepBest = true;
    private double depth;
    private double instability;
    private int runTicks;
    private int rest;
    private int knotTimer;
    private double pendingBlocks;
    private long energy;
    private int turns;
    private boolean redstone;
    private boolean starved;
    private boolean pylonsPowered;

    private List<Pylon> pylons = List.of();
    private final int[] recent = new int[RECENT];
    private int nextRecent;
    private double blockRate;
    private double loopRate;
    private double energyRate;
    private final RiftStore haul = new RiftStore(this::setChanged);
    private final RiftStore store = new RiftStore(this::setChanged);
    private final Map<Item, Double> loopPending = new HashMap<>();
    private final Echoes echoes = new Echoes();
    @SuppressWarnings("unchecked")
    private final BlockCapabilityCache<IItemHandler, Direction>[] neighbours = new BlockCapabilityCache[Direction.values().length];

    private long lastTick = -1;
    private int lastSyncHash;
    private int comparator;

    /** Nur auf der Spielerseite: was der Zeichner braucht. */
    public final RiftView view = new RiftView();
    private long haulTotal;
    private boolean epochOpen = true;
    private ResourceLocation epochId = Zeitriss.id("green");
    private int epochColor = 0x7CCB5A;

    private final ItemStackHandler items = new ItemStackHandler(SLOTS) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            if (slot < FUEL_SLOT) {
                return stack.getItem() instanceof UpgradeItem upgrade && upgrade.type.ordinal() == slot;
            }
            if (slot == FUEL_SLOT) {
                return stack.getBurnTime(null) > 0;
            }
            if (slot == IGNITER_SLOT) {
                return stack.is(ModContent.IGNITER);
            }
            return slot - FIRST_LOOP_SLOT < RiftMath.loopSlots(tier()) && stack.is(ModContent.SPOOL);
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot < FUEL_SLOT ? UpgradeType.values()[slot].max : slot == FUEL_SLOT ? 64 : 1;
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };

    /** Platz 0 nimmt nur Brennstoff an, alle anderen geben nur aus dem Lager heraus. */
    private final IItemHandler automation = new IItemHandler() {
        @Nullable
        private RiftStore.Entry entry(int slot) {
            return slot >= 1 && slot <= store.entries().size() ? store.entries().get(slot - 1) : null;
        }

        @Override
        public int getSlots() {
            return RiftStore.SLOTS + 1;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            if (slot == 0) {
                return items.getStackInSlot(FUEL_SLOT);
            }
            RiftStore.Entry entry = entry(slot);
            return entry == null || entry.count() == 0 ? ItemStack.EMPTY : entry.item.copyWithCount((int) Math.min(Integer.MAX_VALUE, entry.count()));
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return slot == 0 ? items.insertItem(FUEL_SLOT, stack, simulate) : stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            RiftStore.Entry entry = entry(slot);
            return entry == null ? ItemStack.EMPTY : store.take(entry, amount, simulate);
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot == 0 ? 64 : (int) Math.min(Integer.MAX_VALUE, RiftMath.storagePerType(tier()));
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == 0 && items.isItemValid(FUEL_SLOT, stack);
        }
    };

    private final IEnergyStorage energyInput = new IEnergyStorage() {
        @Override
        public int receiveEnergy(int amount, boolean simulate) {
            int taken = (int) Math.clamp(energyCapacity() - energy, 0, Math.max(0, amount));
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
            return (int) Math.min(energy, Integer.MAX_VALUE);
        }

        @Override
        public int getMaxEnergyStored() {
            return (int) Math.min(Integer.MAX_VALUE, energyCapacity());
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

    public AnchorBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.ANCHOR_ENTITY.get(), pos, state);
        Arrays.fill(recent, -1);
    }

    // ---------------------------------------------------------------- Ablauf

    public void serverTick() {
        if (!(level instanceof ServerLevel server) || server.getGameTime() == lastTick) {
            // Zeitbeschleuniger rufen mehrmals pro Tick auf, das zählt hier nur einmal.
            return;
        }
        lastTick = server.getGameTime();
        long time = lastTick + (worldPosition.asLong() & 63);
        burnFuel();
        if (time % 20 == 0) {
            findPylons(server);
            echoes.tick(server, open);
            loops(server);
        }
        Epochs.Resolved epoch = epoch(server);
        if (rest > 0) {
            rest--;
        }
        if (epoch != null && open) {
            run(server, epoch);
        } else if (epoch != null && rest == 0 && automatic() && !armed()) {
            open();
        }
        if (!open) {
            blockRate *= 0.9;
            energyRate *= 0.95;
        }
        if (time % PUSH_INTERVAL == 0) {
            push(server);
        }
        if (time % SYNC_INTERVAL == 0) {
            syncIfNeeded(server);
        }
    }

    /** Passt die gewählte Epoche an, falls ein Rahmen herausgenommen wurde oder das Datenpaket sich geändert hat. */
    @Nullable
    private Epochs.Resolved epoch(ServerLevel server) {
        Epochs.Resolved epoch = Epochs.INSTANCE.get(epochIndex);
        if (epoch == null || epoch.epoch().minTier() > tier()) {
            if (open) {
                secure();
            }
            epochIndex = 0;
            epoch = Epochs.INSTANCE.get(0);
        }
        epochOpen = Timeline.of(server.getServer()).open(epochIndex);
        if (epoch != null) {
            epochId = epoch.id();
            epochColor = epoch.epoch().color();
        }
        return epoch;
    }

    private void run(ServerLevel server, Epochs.Resolved resolved) {
        Epoch epoch = resolved.epoch();
        double danger = epoch.danger() * RiftConfig.DANGER.get();
        double pull = usePower(epoch);
        double stability = stability(epoch);
        runTicks++;
        depth += RiftMath.depthPerSecond(pull, upgrades(UpgradeType.DEPTH)) / 20;
        instability += RiftMath.instabilityPerSecond(danger, pull, depth, stability) / 20;
        double blocks = RiftMath.blocksPerSecond(tier(), pull, depth, instability, upgrades(UpgradeType.PULL), turns) / 20 * RiftConfig.YIELD.get();
        pendingBlocks += blocks;
        blockRate += (blocks * 20 - blockRate) * 0.05;
        if (runTicks % 20 == 0) {
            produce(server, resolved);
            if (instability > QUAKE_ZONE && danger > 0 && server.random.nextInt(8) == 0) {
                quake(danger, stability, 0.6);
            }
            if (instability >= RiftMath.ECHO_INSTABILITY && !automatic() && RiftConfig.ECHOES.get() && server.random.nextInt(8) == 0 && playerNear(server)) {
                Vec3 front = Vec3.atLowerCornerOf(facing().getNormal());
                Vec3 side = Vec3.atLowerCornerOf(facing().getClockWise().getNormal());
                echoes.spawn(server, epoch.echoes(), Vec3.atBottomCenterOf(worldPosition).add(front.scale(2 + server.random.nextInt(2)))
                        .add(side.scale(server.random.nextInt(5) - 2)));
            }
        }
        if (--knotTimer <= 0) {
            knotTimer = 140 + server.random.nextInt(100);
            knot(server, danger, stability);
        }
        if (instability >= 100) {
            collapse(server, resolved);
        } else if (automatic() && !armed() && instability >= threshold) {
            secure();
        }
        setChanged();
    }

    /** Zieht den Strom für diesen Tick ab und gibt zurück, wie weit der Riss damit wirklich offen steht. */
    private double usePower(Epoch epoch) {
        double cost = RiftMath.blocksPerSecond(tier(), opening, depth, instability, upgrades(UpgradeType.PULL), turns) / 20
                * RiftMath.energyPerBlock(epoch.danger(), opening, tier()) * RiftConfig.ENERGY.get();
        starved = cost > energy;
        double pull = starved ? Math.min(opening, RiftMath.FREE_OPENING) : opening;
        long spent = starved ? 0 : (long) Math.ceil(cost);
        long pylonCost = 0;
        for (Pylon pylon : pylons) {
            pylonCost += (long) (RiftMath.stabilizerEnergyPerTick(pylon.mark) * RiftConfig.ENERGY.get());
        }
        pylonsPowered = !pylons.isEmpty() && energy - spent >= pylonCost;
        spent += pylonsPowered ? pylonCost : 0;
        energy -= spent;
        energyRate += (spent - energyRate) * 0.05;
        return pull;
    }

    private double stability(Epoch epoch) {
        double sum = 0;
        for (Pylon pylon : pylons) {
            sum += RiftMath.stabilizer(pylon.mark, pylonsPowered);
        }
        return RiftMath.stability(sum, tier(), epoch.minTier());
    }

    private void produce(ServerLevel server, Epochs.Resolved epoch) {
        long blocks = (long) pendingBlocks;
        pendingBlocks -= blocks;
        if (blocks <= 0) {
            return;
        }
        ItemStack tool = new ItemStack(Items.NETHERITE_PICKAXE);
        int fortune = upgrades(UpgradeType.FORTUNE);
        if (fortune > 0) {
            tool.enchant(server.registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(Enchantments.FORTUNE), fortune);
        }
        int samples = (int) Math.min(SAMPLES, blocks);
        for (int i = 0; i < samples; i++) {
            long amount = blocks / samples + (i < blocks % samples ? 1 : 0);
            Epochs.Source found = epoch.roll(tier(), turns, depth, server.random);
            if (found == null) {
                return;
            }
            if (found.block() != null) {
                BlockState state = found.block().defaultBlockState();
                List<ItemStack> drops = Block.getDrops(state, server, worldPosition, null, null, tool);
                // Packeis und Ähnliches gibt es sonst nur mit Behutsamkeit. Aus dem Riss kommt dann der Block selbst.
                if (drops.isEmpty()) {
                    drops = List.of(new ItemStack(found.block()));
                }
                drops.forEach(drop -> haul.add(drop, drop.getCount() * amount, Long.MAX_VALUE));
                remember(found.block());
            } else {
                haul.add(new ItemStack(found.item()), amount * found.entry().count(), Long.MAX_VALUE);
                if (found.item() instanceof net.minecraft.world.item.BlockItem item) {
                    remember(item.getBlock());
                }
            }
        }
    }

    /** Diese Blöcke fliegen gerade sichtbar aus dem Riss. */
    private void remember(Block block) {
        recent[nextRecent] = BuiltInRegistries.BLOCK.getId(block);
        nextRecent = (nextRecent + 1) % RECENT;
    }

    private boolean playerNear(ServerLevel server) {
        return server.getNearestPlayer(worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5, PLAYER_RANGE,
                p -> p.isAlive() && !p.isSpectator()) != null;
    }

    private void knot(ServerLevel server, double danger, double stability) {
        if (server.random.nextInt(3) < upgrades(UpgradeType.CATCHER)) {
            knotUntied(null);
        } else if (playerNear(server)) {
            Vec3 front = Vec3.atLowerCornerOf(facing().getNormal());
            Vec3 side = Vec3.atLowerCornerOf(facing().getClockWise().getNormal());
            double wide = server.random.nextDouble() * 5 - 2.5;
            Vec3 to = Vec3.atBottomCenterOf(worldPosition).add(front.scale(1.6 + server.random.nextDouble() * 1.6)).add(side.scale(wide))
                    .add(0, 0.9 + server.random.nextDouble() * 1.4, 0);
            server.addFreshEntity(KnotEntity.create(server, worldPosition, epochColor, riftCenter(), to));
        } else {
            quake(danger, stability, 1);
        }
    }

    private void quake(double danger, double stability, double strength) {
        instability += RiftMath.quake(danger, stability, level == null ? 0.5 : level.random.nextDouble()) * strength;
        event(EVENT_QUAKE);
    }

    /** Ein Zeitknoten ist geplatzt. */
    public void knotBurst() {
        Epochs.Resolved epoch = Epochs.INSTANCE.get(epochIndex);
        if (open && epoch != null) {
            quake(epoch.epoch().danger() * RiftConfig.DANGER.get(), stability(epoch.epoch()), 1);
        }
    }

    /** Ein Zeitknoten wurde gelöst, von Hand mit {@code at} oder vom Knotenfänger. */
    public void knotUntied(@Nullable Vec3 at) {
        if (!open) {
            return;
        }
        instability = Math.max(0, instability - RiftMath.knotRelief(tier()));
        ItemStack shards = ModContent.SHARD.toStack(1 + tier() / 2);
        if (at == null || level == null) {
            store.add(shards, shards.getCount(), limit());
        } else {
            Block.popResource(level, BlockPos.containing(at), shards);
        }
        event(EVENT_CALM);
        setChanged();
    }

    // ---------------------------------------------------------------- Öffnen, Sichern, Zusammenbruch

    public void toggle() {
        if (open) {
            secure();
        } else {
            open();
        }
    }

    /** Eine steigende Flanke öffnet, eine fallende sichert. */
    void redstone(boolean powered) {
        if (powered != redstone) {
            redstone = powered;
            if (powered != open) {
                toggle();
            }
            setChanged();
        }
    }

    public boolean open() {
        if (open || rest > 0 || !(level instanceof ServerLevel server) || epoch(server) == null || !epochOpen) {
            return false;
        }
        open = true;
        depth = 0;
        instability = 0;
        runTicks = 0;
        pendingBlocks = 0;
        knotTimer = 160;
        haul.clear();
        Arrays.fill(recent, -1);
        setOpenState(true);
        event(EVENT_OPEN);
        award(server, "root");
        sync();
        return true;
    }

    public void secure() {
        Epochs.Resolved epoch = Epochs.INSTANCE.get(epochIndex);
        if (!open || !(level instanceof ServerLevel server)) {
            return;
        }
        if (epoch != null && runTicks >= 20) {
            record(server, epoch);
        }
        bank(1);
        reward(RiftMath.shards(depth, tier()));
        if (depth >= 25) {
            award(server, "first_harvest");
        }
        if (epoch != null && depth >= RiftMath.RELIC_DEPTH) {
            epoch.epoch().relic().flatMap(BuiltInRegistries.ITEM::getOptional).ifPresent(relic -> store.add(new ItemStack(relic), 1, limit()));
            if (Timeline.of(server.getServer()).cross(epoch.id())) {
                award(server, "relic");
                if (Epochs.INSTANCE.all().stream().allMatch(e -> Timeline.of(server.getServer()).crossed(e.id()))) {
                    award(server, "all_epochs");
                }
            }
        }
        close(BREATHER_TICKS, EVENT_SECURE);
    }

    private void collapse(ServerLevel server, Epochs.Resolved epoch) {
        boolean last = epochIndex == Epochs.INSTANCE.all().size() - 1;
        if (armed() && last && tier() >= RiftMath.MAX_TIER && depth >= RiftMath.TURNING_DEPTH) {
            turn(server);
            return;
        }
        bank(Math.min(1, RiftMath.keptOnCollapse(upgrades(UpgradeType.NET)) + RiftConfig.COLLAPSE_KEEP.get()));
        reward(RiftMath.shards(depth, tier()) / 2);
        award(server, "collapse");
        close(RiftConfig.REST_SECONDS.get() * 20 + 1, EVENT_COLLAPSE);
    }

    /** Der eine Zusammenbruch, den man will: Die Zeit beginnt von vorn und lässt etwas zurück. */
    private void turn(ServerLevel server) {
        items.extractItem(IGNITER_SLOT, 1, false);
        bank(RiftMath.TURNING_LOOT);
        store.add(ModContent.MOMENT.toStack(), 4 + Math.min(turns, 4), limit());
        reward(64);
        turns = Math.min(RiftMath.MAX_TURNS, turns + 1);
        award(server, "turning");
        close(RiftConfig.REST_SECONDS.get() * 20 + 1, EVENT_TURNING);
    }

    /** Beim Abbauen gilt eine laufende Fahrt als zusammengebrochen. */
    void abandonRun() {
        if (open) {
            bank(RiftMath.keptOnCollapse(upgrades(UpgradeType.NET)));
            open = false;
            haul.clear();
        }
    }

    private void close(int restTicks, int event) {
        open = false;
        rest = restTicks;
        depth = 0;
        instability = 0;
        haul.clear();
        setOpenState(false);
        event(event);
        sync();
    }

    private void bank(double share) {
        for (RiftStore.Entry entry : haul.entries()) {
            double exact = entry.count() * share;
            long amount = (long) exact;
            if (level != null && level.random.nextDouble() < exact - amount) {
                amount++;
            }
            if (amount > 0) {
                store.add(entry.item, amount, limit());
            }
        }
    }

    private void reward(int shards) {
        if (shards > 0) {
            store.add(ModContent.SHARD.toStack(), shards, limit());
        }
    }

    private long limit() {
        return RiftMath.storagePerType(tier());
    }

    private void setOpenState(boolean value) {
        if (level != null && getBlockState().getValue(AnchorBlock.OPEN) != value) {
            level.setBlock(worldPosition, getBlockState().setValue(AnchorBlock.OPEN, value), Block.UPDATE_ALL);
        }
    }

    private void award(ServerLevel server, String name) {
        AdvancementHolder advancement = server.getServer().getAdvancements().get(Zeitriss.id(name));
        if (advancement == null) {
            return;
        }
        for (ServerPlayer player : server.players()) {
            if (player.blockPosition().closerThan(worldPosition, 64)) {
                advancement.value().criteria().keySet().forEach(key -> player.getAdvancements().award(advancement, key));
            }
        }
    }

    // ---------------------------------------------------------------- Zeitschleifen

    /** Die erste leere Spule nimmt jede Ernte auf. Sonst ersetzt eine bessere Ernte eine Lage der schwächsten Spule. */
    private void record(ServerLevel server, Epochs.Resolved epoch) {
        Map<Item, Double> rates = new HashMap<>();
        for (RiftStore.Entry entry : haul.entries()) {
            if (entry.item.getComponentsPatch().isEmpty()) {
                rates.merge(entry.item.getItem(), entry.count() * 20.0 / runTicks, Double::sum);
            }
        }
        if (rates.isEmpty()) {
            return;
        }
        LoopData fresh = new LoopData(epoch.id(), epoch.epoch().color(), 1, depth, LoopData.sorted(rates));
        int weakest = -1;
        double weakestRate = fresh.rate();
        for (int slot = FIRST_LOOP_SLOT; slot < FIRST_LOOP_SLOT + RiftMath.loopSlots(tier()); slot++) {
            ItemStack spool = items.getStackInSlot(slot);
            LoopData old = spool.get(ModContent.LOOP.get());
            if (spool.isEmpty()) {
                continue;
            }
            if (old == null) {
                write(slot, fresh);
                award(server, "loop");
                return;
            }
            if (keepBest && old.epoch().equals(fresh.epoch()) && old.ratePerLayer() < weakestRate) {
                weakest = slot;
                weakestRate = old.ratePerLayer();
            }
        }
        if (weakest >= 0) {
            write(weakest, Objects.requireNonNull(items.getStackInSlot(weakest).get(ModContent.LOOP.get())).replaceLayer(fresh));
        }
    }

    private void write(int slot, LoopData loop) {
        ItemStack spool = ModContent.SPOOL.toStack();
        spool.set(ModContent.LOOP.get(), loop);
        items.setStackInSlot(slot, spool);
    }

    /** Läuft jede Sekunde, auch bei geschlossenem Riss. */
    private void loops(ServerLevel server) {
        double wanted = 0;
        for (int i = 0; i < RiftMath.loopSlots(tier()); i++) {
            LoopData loop = items.getStackInSlot(FIRST_LOOP_SLOT + i).get(ModContent.LOOP.get());
            wanted += loop == null ? 0 : loop.rate();
        }
        double speed = RiftMath.LOOP_SPEED * RiftConfig.LOOP_YIELD.get();
        wanted *= speed;
        if (wanted <= 0) {
            loopRate = 0;
            return;
        }
        double price = RiftMath.loopEnergyPerBlock(tier()) * RiftConfig.ENERGY.get();
        double share = price <= 0 ? 1 : Math.min(1, energy / (wanted * price));
        energy -= (long) Math.min(energy, Math.ceil(wanted * share * price));
        loopRate = wanted * share;
        for (int i = 0; i < RiftMath.loopSlots(tier()); i++) {
            LoopData loop = items.getStackInSlot(FIRST_LOOP_SLOT + i).get(ModContent.LOOP.get());
            if (loop != null) {
                loop.entries().forEach(e -> loopPending.merge(e.item(), e.perSecond() * speed * share, Double::sum));
            }
        }
        loopPending.replaceAll((item, amount) -> {
            long whole = amount.longValue();
            if (whole > 0) {
                store.add(new ItemStack(item), whole, limit());
            }
            return amount - whole;
        });
        setChanged();
    }

    // ---------------------------------------------------------------- Umgebung

    private void burnFuel() {
        ItemStack fuel = items.getStackInSlot(FUEL_SLOT);
        long gain = fuel.isEmpty() ? 0 : (long) fuel.getBurnTime(null) * FE_PER_BURN_TICK;
        if (gain <= 0 || energy + gain > energyCapacity()) {
            return;
        }
        energy += gain;
        ItemStack remainder = fuel.getCraftingRemainingItem();
        if (fuel.getCount() == 1) {
            items.setStackInSlot(FUEL_SLOT, remainder);
        } else {
            items.setStackInSlot(FUEL_SLOT, fuel.copyWithCount(fuel.getCount() - 1));
            if (!remainder.isEmpty() && level != null) {
                Block.popResource(level, worldPosition.above(), remainder);
            }
        }
    }

    /** Die stärksten vier Säulen, für die kein anderer Anker näher ist. */
    private void findPylons(ServerLevel server) {
        List<Pylon> found = new ArrayList<>();
        List<BlockPos> rivals = new ArrayList<>();
        int range = STABILIZER_RANGE * 2;
        for (int x = SectionPos.blockToSectionCoord(worldPosition.getX() - range); x <= SectionPos.blockToSectionCoord(worldPosition.getX() + range); x++) {
            for (int z = SectionPos.blockToSectionCoord(worldPosition.getZ() - range); z <= SectionPos.blockToSectionCoord(worldPosition.getZ() + range); z++) {
                if (!server.hasChunk(x, z)) {
                    continue;
                }
                for (BlockEntity near : server.getChunk(x, z).getBlockEntities().values()) {
                    if (near instanceof StabilizerBlockEntity pylon && inRange(near.getBlockPos())) {
                        found.add(new Pylon(near.getBlockPos(), pylon.mark()));
                    } else if (near instanceof AnchorBlockEntity && near != this) {
                        rivals.add(near.getBlockPos());
                    }
                }
            }
        }
        found.removeIf(p -> rivals.stream().anyMatch(r -> closer(r, p.pos)));
        found.sort(Comparator.comparingInt((Pylon p) -> -p.mark).thenComparingDouble(p -> p.pos.distSqr(worldPosition)).thenComparing(Pylon::pos));
        pylons = List.copyOf(found.subList(0, Math.min(RiftMath.MAX_STABILIZERS, found.size())));
    }

    private boolean inRange(BlockPos pos) {
        return Math.abs(pos.getX() - worldPosition.getX()) <= STABILIZER_RANGE && Math.abs(pos.getZ() - worldPosition.getZ()) <= STABILIZER_RANGE
                && Math.abs(pos.getY() - worldPosition.getY()) <= STABILIZER_RANGE;
    }

    private boolean closer(BlockPos rival, BlockPos pylon) {
        double theirs = rival.distSqr(pylon);
        double ours = worldPosition.distSqr(pylon);
        return theirs < ours || theirs == ours && rival.compareTo(worldPosition) < 0;
    }

    private void push(ServerLevel server) {
        for (Direction side : Direction.values()) {
            int index = side.ordinal();
            if (neighbours[index] == null) {
                neighbours[index] = BlockCapabilityCache.create(Capabilities.ItemHandler.BLOCK, server, worldPosition.relative(side), side.getOpposite());
            }
            IItemHandler target = neighbours[index].getCapability();
            if (target == null || server.getBlockEntity(worldPosition.relative(side)) instanceof AnchorBlockEntity) {
                continue;
            }
            int budget = PUSH_STACKS;
            for (RiftStore.Entry entry : List.copyOf(store.entries())) {
                while (budget > 0 && entry.count() > 0) {
                    ItemStack offered = store.take(entry, Long.MAX_VALUE, true);
                    int moved = offered.getCount() - ItemHandlerHelper.insertItemStacked(target, offered, false).getCount();
                    if (moved <= 0) {
                        break;
                    }
                    store.take(entry, moved, false);
                    budget--;
                }
            }
        }
    }

    // ---------------------------------------------------------------- Bedienung von Hand

    private boolean isBetterFrame(ItemStack stack) {
        return stack.getItem() instanceof UpgradeItem upgrade && upgrade.type == UpgradeType.FRAME && upgrade.tier > tier();
    }

    /** Passt der Gegenstand per Rechtsklick direkt hinein? Sonst öffnet sich das Menü. */
    public boolean accepts(ItemStack stack) {
        boolean known = stack.getItem() instanceof UpgradeItem || stack.is(ModContent.SPOOL) || stack.is(ModContent.IGNITER)
                || stack.is(net.minecraft.tags.ItemTags.COALS);
        return isBetterFrame(stack) || known && ItemHandlerHelper.insertItem(items, stack, true).getCount() < stack.getCount();
    }

    public ItemStack insertByHand(ItemStack stack) {
        ItemStack rest;
        if (isBetterFrame(stack)) {
            ItemStack old = items.getStackInSlot(UpgradeType.FRAME.ordinal());
            items.setStackInSlot(UpgradeType.FRAME.ordinal(), stack.copyWithCount(1));
            if (!old.isEmpty() && level != null) {
                Block.popResource(level, worldPosition.above(), old);
            }
            rest = stack.copyWithCount(stack.getCount() - 1);
        } else {
            rest = ItemHandlerHelper.insertItem(items, stack, false);
        }
        upgradesChanged();
        return rest;
    }

    /** Vergibt die Fortschritte für Rahmen und Uhrwerk, das Menü ruft es nach jeder Änderung auf. */
    public void upgradesChanged() {
        if (level instanceof ServerLevel server) {
            if (tier() > 1) {
                award(server, "frame");
            }
            if (upgrades(UpgradeType.CLOCKWORK) > 0) {
                award(server, "clockwork");
            }
        }
    }

    // ---------------------------------------------------------------- Werte

    public int tier() {
        return items.getStackInSlot(UpgradeType.FRAME.ordinal()).getItem() instanceof UpgradeItem frame ? frame.tier : 1;
    }

    public int upgrades(UpgradeType type) {
        return Math.min(type.max, items.getStackInSlot(type.ordinal()).getCount());
    }

    public Direction facing() {
        return getBlockState().hasProperty(AnchorBlock.FACING) ? getBlockState().getValue(AnchorBlock.FACING) : Direction.NORTH;
    }

    public Vec3 riftCenter() {
        return Vec3.atBottomCenterOf(worldPosition).add(0, RiftMath.height(tier()), 0);
    }

    public boolean isOpen() {
        return open;
    }

    /** Sichert das Uhrwerk von selbst? */
    public boolean automatic() {
        return auto && upgrades(UpgradeType.CLOCKWORK) > 0;
    }

    /** Mit eingelegtem Zünder wartet der Riss auf die Zeitenwende. */
    public boolean armed() {
        return !items.getStackInSlot(IGNITER_SLOT).isEmpty();
    }

    public boolean auto() {
        return auto;
    }

    public void toggleAuto() {
        auto = !auto;
        setChanged();
    }

    public boolean keepBest() {
        return keepBest;
    }

    public void toggleKeepBest() {
        keepBest = !keepBest;
        setChanged();
    }

    public int opening() {
        return opening;
    }

    public void setOpening(int value) {
        opening = Math.clamp(value, RiftMath.MIN_OPENING, RiftMath.MAX_OPENING);
        setChanged();
    }

    public int threshold() {
        return threshold;
    }

    public void setThreshold(int value) {
        threshold = Math.clamp(value, RiftMath.MIN_THRESHOLD, RiftMath.MAX_THRESHOLD);
        setChanged();
    }

    public int epochIndex() {
        return epochIndex;
    }

    public ResourceLocation epochId() {
        return epochId;
    }

    public int epochColor() {
        return epochColor;
    }

    /** Ist die gewählte Epoche schon freigespielt? */
    public boolean epochOpen() {
        return epochOpen;
    }

    /** Auch gesperrte Epochen lassen sich ansehen, solange der Rahmen reicht. */
    public void selectEpoch(int index) {
        Epochs.Resolved epoch = Epochs.INSTANCE.get(index);
        if (!open && epoch != null && epoch.epoch().minTier() <= tier() && level instanceof ServerLevel server) {
            epochIndex = index;
            epoch(server);
            setChanged();
            sync();
        }
    }

    public double depth() {
        return depth;
    }

    public double instability() {
        return instability;
    }

    public int rest() {
        return rest;
    }

    public int turns() {
        return turns;
    }

    public boolean starved() {
        return starved;
    }

    public List<Pylon> pylons() {
        return pylons;
    }

    public boolean pylonsPowered() {
        return pylonsPowered;
    }

    public int[] recent() {
        return recent;
    }

    public double blockRate() {
        return blockRate;
    }

    public double loopRate() {
        return loopRate;
    }

    public double energyRate() {
        return energyRate;
    }

    public long energy() {
        return energy;
    }

    public long energyCapacity() {
        return RiftMath.energyCapacity(tier());
    }

    /** Wie viel gerade ungesichert ist. */
    public long haulTotal() {
        return level != null && level.isClientSide ? haulTotal : haul.total();
    }

    int signal() {
        return open ? 1 + (int) Math.min(14, instability * 14 / 100) : 0;
    }

    public RiftStore haul() {
        return haul;
    }

    public RiftStore store() {
        return store;
    }

    public ItemStackHandler items() {
        return items;
    }

    public IItemHandler automationItems() {
        return automation;
    }

    public IEnergyStorage energyInput() {
        return energyInput;
    }

    /** Stellt eine laufende Fahrt direkt ein, gedacht für Tests und Bilder. */
    public void setRunForTest(double newDepth, double newInstability) {
        depth = newDepth;
        instability = newInstability;
        setChanged();
    }

    public void setTurnsForTest(int value) {
        turns = value;
    }

    public void setEnergyForTest(long value) {
        energy = Math.clamp(value, 0, energyCapacity());
    }

    boolean isEmpty() {
        for (int i = 0; i < SLOTS; i++) {
            if (!items.getStackInSlot(i).isEmpty()) {
                return false;
            }
        }
        return energy == 0 && turns == 0 && store.isEmpty();
    }

    // ---------------------------------------------------------------- Spielerseite

    private void event(int id) {
        if (level != null) {
            level.blockEvent(worldPosition, getBlockState().getBlock(), id, 0);
        }
    }

    @Override
    public boolean triggerEvent(int id, int param) {
        if (id < EVENT_OPEN || id > EVENT_QUAKE) {
            return super.triggerEvent(id, param);
        }
        if (level != null && level.isClientSide) {
            view.event(this, id);
        }
        return true;
    }

    public void clientTick() {
        view.tick(this);
    }

    // ---------------------------------------------------------------- Menü, Speichern, Abgleich

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        if (level instanceof ServerLevel server) {
            epoch(server);
        }
        sync();
        return new AnchorMenu(id, inventory, this);
    }

    /** Das Menü auf der Spielerseite muss wissen, zu welchem Anker es gehört. */
    @Override
    public void writeClientSideData(AbstractContainerMenu menu, RegistryFriendlyByteBuf buffer) {
        buffer.writeBlockPos(worldPosition);
    }

    private void syncIfNeeded(ServerLevel server) {
        boolean watched = false;
        for (ServerPlayer player : server.players()) {
            if (player.containerMenu instanceof AnchorMenu menu && menu.anchor == this) {
                watched = true;
                if (menu.sentStoreVersion != store.version()) {
                    menu.sentStoreVersion = store.version();
                    PacketDistributor.sendToPlayer(player, StorePayload.of(menu.containerId, false, store));
                }
                if (menu.sentHaulVersion != haul.version()) {
                    menu.sentHaulVersion = haul.version();
                    PacketDistributor.sendToPlayer(player, StorePayload.of(menu.containerId, true, haul));
                }
                int epochs = Objects.hash(tier(), turns, open, Timeline.of(server.getServer()).open(epochIndex + 1));
                if (menu.sentEpochs != epochs) {
                    menu.sentEpochs = epochs;
                    PacketDistributor.sendToPlayer(player, EpochsPayload.of(menu.containerId, server));
                }
            }
        }
        int look = Objects.hash(open, epochIndex, epochOpen, opening, tier(), (int) depth, (int) (instability * 2), rest > 0, turns, pylons, pylonsPowered,
                Arrays.hashCode(recent), armed());
        int hash = watched ? Objects.hash(look, energy, rest / 20, threshold, auto, keepBest, haul.version(), starved, (int) blockRate, (int) (loopRate * 10),
                (int) energyRate) : look;
        if (hash != lastSyncHash) {
            lastSyncHash = hash;
            sync();
        }
        int signal = signal();
        if (signal != comparator) {
            comparator = signal;
            server.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        }
    }

    private void sync() {
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    private void saveBasics(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putBoolean("open", open);
        tag.putInt("epoch", epochIndex);
        tag.putInt("opening", opening);
        tag.putInt("threshold", threshold);
        tag.putBoolean("auto", auto);
        tag.putBoolean("keep_best", keepBest);
        tag.putDouble("depth", depth);
        tag.putDouble("instability", instability);
        tag.putInt("rest", rest);
        tag.putLong("energy", energy);
        tag.putInt("turns", turns);
        tag.put("items", items.serializeNBT(registries));
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        saveBasics(tag, registries);
        tag.putInt("run_ticks", runTicks);
        tag.putInt("knot_timer", knotTimer);
        tag.putBoolean("redstone", redstone);
        tag.put("haul", haul.save(registries));
        tag.put("store", store.save(registries));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        open = tag.getBoolean("open");
        epochIndex = tag.getInt("epoch");
        opening = Math.clamp(tag.contains("opening") ? tag.getInt("opening") : 25, RiftMath.MIN_OPENING, RiftMath.MAX_OPENING);
        threshold = Math.clamp(tag.contains("threshold") ? tag.getInt("threshold") : 70, RiftMath.MIN_THRESHOLD, RiftMath.MAX_THRESHOLD);
        auto = tag.getBoolean("auto");
        keepBest = !tag.contains("keep_best") || tag.getBoolean("keep_best");
        depth = tag.getDouble("depth");
        instability = tag.getDouble("instability");
        rest = tag.getInt("rest");
        energy = tag.getLong("energy");
        turns = tag.getInt("turns");
        items.deserializeNBT(registries, tag.getCompound("items"));
        if (tag.contains("store")) {
            runTicks = tag.getInt("run_ticks");
            knotTimer = tag.getInt("knot_timer");
            redstone = tag.getBoolean("redstone");
            haul.load(tag.getList("haul", Tag.TAG_COMPOUND), registries);
            store.load(tag.getList("store", Tag.TAG_COMPOUND), registries);
        }
        if (tag.contains("epoch_id")) {
            epochId = ResourceLocation.parse(tag.getString("epoch_id"));
            epochColor = tag.getInt("epoch_color");
            epochOpen = tag.getBoolean("epoch_open");
            starved = tag.getBoolean("starved");
            pylonsPowered = tag.getBoolean("pylons_powered");
            blockRate = tag.getDouble("block_rate");
            loopRate = tag.getDouble("loop_rate");
            energyRate = tag.getDouble("energy_rate");
            haulTotal = tag.getLong("haul_total");
            int[] blocks = tag.getIntArray("recent");
            System.arraycopy(blocks, 0, recent, 0, Math.min(blocks.length, RECENT));
            long[] where = tag.getLongArray("pylons");
            int[] marks = tag.getIntArray("pylon_marks");
            List<Pylon> list = new ArrayList<>();
            for (int i = 0; i < Math.min(where.length, marks.length); i++) {
                list.add(new Pylon(BlockPos.of(where[i]), marks[i]));
            }
            pylons = List.copyOf(list);
        }
    }

    /** Lager und Ernte bleiben hier weg, sie gehen nur an offene Menüs. */
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        saveBasics(tag, registries);
        tag.putString("epoch_id", epochId.toString());
        tag.putInt("epoch_color", epochColor);
        tag.putBoolean("epoch_open", epochOpen);
        tag.putBoolean("starved", starved);
        tag.putBoolean("pylons_powered", pylonsPowered);
        tag.putDouble("block_rate", blockRate);
        tag.putDouble("loop_rate", loopRate);
        tag.putDouble("energy_rate", energyRate);
        tag.putLong("haul_total", haul.total());
        tag.putIntArray("recent", recent);
        tag.putLongArray("pylons", pylons.stream().mapToLong(p -> p.pos.asLong()).toArray());
        tag.putIntArray("pylon_marks", pylons.stream().mapToInt(Pylon::mark).toArray());
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
