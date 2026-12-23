package io.github.stanis360.klangkraftwerk.block;

import io.github.stanis360.klangkraftwerk.KlangConfig;
import io.github.stanis360.klangkraftwerk.ModContent;
import io.github.stanis360.klangkraftwerk.item.UpgradeItem;
import io.github.stanis360.klangkraftwerk.item.UpgradeType;
import io.github.stanis360.klangkraftwerk.logic.Chord;
import io.github.stanis360.klangkraftwerk.logic.Conductor;
import io.github.stanis360.klangkraftwerk.logic.Harmony;
import io.github.stanis360.klangkraftwerk.logic.KlangMath;
import io.github.stanis360.klangkraftwerk.menu.HeartMenu;
import io.github.stanis360.klangkraftwerk.world.Milestones;
import io.github.stanis360.klangkraftwerk.world.SongBook;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

/** Kernstück der Mod: hält das Lied, sammelt die Kristalle der Umgebung ein und macht aus beidem Strom. */
public final class HeartBlockEntity extends BlockEntity implements MenuProvider {
    public static final int SHARD_SLOT = UpgradeType.values().length;
    public static final int SLOTS = SHARD_SLOT + 1;
    /** Kristalle zählen in diesem Umkreis, waagerecht und senkrecht. */
    public static final int RANGE = 8;
    /** Länge eines Takts in Ticks. */
    public static final int BAR_TICKS = 48;
    public static final int MALLET_COOLDOWN = 40;

    private static final int WORK_INTERVAL = 20;
    /** Nach dem Laden sind die Chunks der Kristalle oft noch nicht da, darum wird am Anfang öfter gesucht. */
    private static final int EAGER_SEARCH_TICKS = 100;
    private static final int EAGER_INTERVAL = 5;
    private static final int SYNC_INTERVAL = 10;
    private static final double EDIT_COST = 0.03;
    private static final double MALLET_GAIN = 0.05;
    private static final double DISCOVERY_GAIN = 0.25;
    private static final double SILENCE_LOSS = 0.005;
    private static final double DISCOVERY_RANGE = 32;
    private static final int EDIT_GRACE_TICKS = 20;
    private static final int STEP_RESET = 8;
    private static final int MEGAWATT = 1_000_000;

    /** Ein neues Herz soll sofort klingen, sobald Kristalle da sind. */
    private static final List<Integer> FIRST_SONG =
            IntStream.range(0, KlangMath.MAX_BARS).mapToObj(bar -> bar == 0 ? Chord.FIFTH.mask : 0).toList();

    public enum Status { NO_SONG, NO_CRYSTALS, FEW_CRYSTALS, FULL, RISING, STABLE }

    private final int[] bars = new int[KlangMath.MAX_BARS];
    private double resonance;
    private int energy;
    private double shardProgress;
    private Status status = Status.NO_CRYSTALS;
    private int known;
    /** Strom pro Tick bei voller Resonanz, vor dem Multiplikator der Einstellungen. Über 0 heißt: Das Lied spielt. */
    private double fullPower;
    private double crystalPower;
    private List<BlockPos> crystals = List.of();
    private int surplusCrystals;
    private long lastTick = -1;
    private int age;
    private int lastSyncHash;
    /** Nur auf der Spielerseite: So lange darf ein älterer Stand vom Server die eigenen Klicks nicht überschreiben. */
    private long keepBarsUntil;
    /** Nur auf der Spielerseite: der zuletzt gespielte Schritt des Lieds. */
    private long lastStep;

    private final EnergyPusher pusher = new EnergyPusher();

    private final ItemStackHandler items = new ItemStackHandler(SLOTS) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return stack.getItem() instanceof UpgradeItem upgrade && upgrade.type.ordinal() == slot;
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot == SHARD_SLOT ? 64 : UpgradeType.values()[slot].max;
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };

    /** Rohre dürfen nur Klangsplitter abholen. */
    private final IItemHandler automation = new IItemHandler() {
        @Override
        public int getSlots() {
            return 1;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return items.getStackInSlot(SHARD_SLOT);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return items.extractItem(SHARD_SLOT, amount, simulate);
        }

        @Override
        public int getSlotLimit(int slot) {
            return items.getSlotLimit(SHARD_SLOT);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return false;
        }
    };

    private final IEnergyStorage energyOutput = new IEnergyStorage() {
        @Override
        public int receiveEnergy(int amount, boolean simulate) {
            return 0;
        }

        @Override
        public int extractEnergy(int amount, boolean simulate) {
            int taken = Math.max(0, Math.min(amount, energy));
            if (!simulate) {
                takeEnergy(taken);
            }
            return taken;
        }

        @Override
        public int getEnergyStored() {
            return energy;
        }

        @Override
        public int getMaxEnergyStored() {
            return Math.max(energyCapacity(), energy);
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

    public HeartBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.HEART_ENTITY.get(), pos, state);
        Arrays.setAll(bars, FIRST_SONG::get);
    }

    // ---------------------------------------------------------------- Ablauf

    void serverTick() {
        if (!(level instanceof ServerLevel server)) {
            return;
        }
        long time = server.getGameTime();
        // Zeitbeschleuniger rufen das Herz mehrmals pro Tick auf und würden den Strom vervielfachen.
        if (time == lastTick) {
            return;
        }
        lastTick = time;
        age = Math.min(age + 1, EAGER_SEARCH_TICKS);
        if (time % WORK_INTERVAL == 0) {
            work(server);
        } else if (age < EAGER_SEARCH_TICKS && time % EAGER_INTERVAL == 0) {
            refresh(server);
        }
        if (fullPower > 0) {
            resonance = Math.min(1, resonance + KlangMath.resonancePerTick(tier()) * KlangConfig.RESONANCE_SPEED.get());
            // Nach einem Rückbau kann mehr gespeichert sein, als hineinpasst. Das bleibt erhalten.
            energy = (int) Math.max(energy, Math.min(energyCapacity(), energy + (long) output()));
            setChanged();
        } else if (age >= EAGER_SEARCH_TICKS) {
            resonance = Math.max(0, resonance - SILENCE_LOSS);
        }
        pusher.push(server, worldPosition, this);
        if (time % SYNC_INTERVAL == 0) {
            updateStatus();
            syncIfNeeded(server);
        }
    }

    private void work(ServerLevel server) {
        refresh(server);
        if (fullPower <= 0) {
            return;
        }
        double speed = KlangConfig.GROWTH_SPEED.get() * WORK_INTERVAL;
        int growthUpgrades = upgrades(UpgradeType.GROWTH);
        int ripe = 0;
        for (BlockPos pos : crystals) {
            if (server.getBlockEntity(pos) instanceof CrystalBlockEntity crystal) {
                crystal.grow(KlangMath.growthPerTick(crystal.tier(), growthUpgrades) * speed);
                ripe += crystal.growth() >= 1 ? 1 : 0;
            }
        }
        shardProgress = Math.min(64, shardProgress + KlangMath.shardsPerTick(growthUpgrades) * speed * ripe);
        ItemStack shards = items.getStackInSlot(SHARD_SLOT);
        int added = Math.min((int) shardProgress, 64 - shards.getCount());
        if (added > 0) {
            shardProgress -= added;
            items.setStackInSlot(SHARD_SLOT, ModContent.SHARD.toStack(shards.getCount() + added));
        }
        Milestones.reach(server, worldPosition, "first_song");
        if (resonance >= 1) {
            Milestones.reach(server, worldPosition, "resonance");
        }
        // Das Klangbuch gilt für alle, also auch für Spieler, die bei der Entdeckung nicht dabei waren.
        if (Integer.bitCount(known) >= Chord.values().length / 2) {
            Milestones.reach(server, worldPosition, "book_half");
        }
        if (Integer.bitCount(known) == Chord.values().length) {
            Milestones.reach(server, worldPosition, "book_full");
        }
        if (stage() == KlangMath.MAX_TIER) {
            Milestones.reach(server, worldPosition, "sphere");
        }
        if (output() >= MEGAWATT) {
            Milestones.reach(server, worldPosition, "megawatt");
        }
    }

    /** Sucht Kristalle, prüft auf neue Klänge und rechnet den Strom neu aus. */
    private void refresh(ServerLevel server) {
        findCrystals(server);
        discover(server);
        List<Integer> song = song();
        fullPower = crystalPower * Harmony.meanChordPower(song, crystals.size()) * Harmony.songPower(song)
                * KlangMath.bookPower(known) * KlangMath.upgradePower(upgrades(UpgradeType.POWER), upgrades(UpgradeType.ECHO));
    }

    private void findCrystals(ServerLevel server) {
        List<CrystalBlockEntity> found = new ArrayList<>();
        for (int x = (worldPosition.getX() - RANGE) >> 4; x <= (worldPosition.getX() + RANGE) >> 4; x++) {
            for (int z = (worldPosition.getZ() - RANGE) >> 4; z <= (worldPosition.getZ() + RANGE) >> 4; z++) {
                LevelChunk chunk = server.getChunkSource().getChunkNow(x, z);
                if (chunk == null) {
                    continue;
                }
                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    if (be instanceof CrystalBlockEntity crystal && inRange(worldPosition, crystal.getBlockPos()) && crystal.claim(this)) {
                        found.add(crystal);
                    }
                }
            }
        }
        // Ist zu wenig Platz, spielen die stärksten und nächsten Kristalle.
        found.sort(Comparator.comparingInt(CrystalBlockEntity::tier).reversed()
                .thenComparingDouble(crystal -> crystal.getBlockPos().distSqr(worldPosition))
                .thenComparing(BlockEntity::getBlockPos));
        List<CrystalBlockEntity> playing = found.subList(0, Math.min(found.size(), maxCrystals()));
        surplusCrystals = found.size() - playing.size();
        crystalPower = playing.stream().mapToDouble(CrystalBlockEntity::power).sum();
        // Im Kreis sortiert ergeben die Saiten zwischen gleichen Tönen saubere Sterne.
        crystals = playing.stream().map(BlockEntity::getBlockPos)
                .sorted(Comparator.comparingDouble(this::angle).thenComparing(Comparator.naturalOrder())).toList();
    }

    private double angle(BlockPos pos) {
        return Math.atan2(pos.getZ() - worldPosition.getZ(), pos.getX() - worldPosition.getX());
    }

    private void discover(ServerLevel server) {
        SongBook book = SongBook.of(server);
        for (int mask : song()) {
            Harmony.Match match = Harmony.recognize(mask);
            if (match == null || match.chord().size() > crystals.size() || !book.discover(match.chord())) {
                continue;
            }
            resonance = Math.min(1, resonance + DISCOVERY_GAIN);
            Component message = Component.translatable("message.klangkraftwerk.discovered",
                    Component.translatable("chord.klangkraftwerk." + match.chord().key()), Integer.bitCount(book.known()), Chord.values().length);
            server.players().stream().filter(p -> p.blockPosition().closerThan(worldPosition, DISCOVERY_RANGE))
                    .forEach(p -> p.displayClientMessage(message, true));
        }
        known = book.known();
    }

    static boolean inRange(BlockPos heart, BlockPos crystal) {
        return Math.abs(crystal.getX() - heart.getX()) <= RANGE && Math.abs(crystal.getZ() - heart.getZ()) <= RANGE
                && Math.abs(crystal.getY() - heart.getY()) <= RANGE;
    }

    private void updateStatus() {
        List<Integer> song = song();
        if (song.isEmpty()) {
            status = Status.NO_SONG;
        } else if (crystals.isEmpty()) {
            status = Status.NO_CRYSTALS;
        } else if (song.stream().anyMatch(mask -> Integer.bitCount(mask) > crystals.size())) {
            status = Status.FEW_CRYSTALS;
        } else if (energy >= energyCapacity()) {
            status = Status.FULL;
        } else {
            status = resonance < 1 ? Status.RISING : Status.STABLE;
        }
    }

    // ---------------------------------------------------------------- Bedienung

    /** Auch das Menü ruft das auf, damit der Spieler seine Änderung sofort sieht. */
    public void setBar(int bar, int tones) {
        if (bar < 0 || bar >= maxBars() || (tones & Harmony.ALL) != tones || bars[bar] == tones || !allows(bar, tones)) {
            return;
        }
        bars[bar] = tones;
        if (level != null && level.isClientSide) {
            keepBarsUntil = level.getGameTime() + EDIT_GRACE_TICKS;
        }
        if (level instanceof ServerLevel server) {
            resonance = Math.max(0, resonance - EDIT_COST);
            songChanged(server);
        }
    }

    /** Töne wegnehmen geht immer, auch wenn der Takt nach einem Rückbau zu voll ist. */
    public boolean allows(int bar, int tones) {
        return Integer.bitCount(tones) <= maxTones() || (tones & ~bars[bar]) == 0;
    }

    /** Auf der Spielerseite: Der nächste Stand vom Server gilt sofort, zum Beispiel wenn der Dirigent geschrieben hat. */
    public void acceptBars() {
        keepBarsUntil = 0;
    }

    public void conduct() {
        if (upgrades(UpgradeType.CONDUCTOR) == 0 || !(level instanceof ServerLevel server)) {
            return;
        }
        refresh(server);
        List<Integer> song = Conductor.compose(known, maxBars(), maxTones(), crystals.size());
        if (song.isEmpty() || song.equals(song())) {
            return;
        }
        Arrays.fill(bars, 0);
        for (int i = 0; i < song.size(); i++) {
            bars[i] = song.get(i);
        }
        resonance = Math.max(0, resonance - EDIT_COST);
        songChanged(server);
    }

    private void songChanged(ServerLevel server) {
        refresh(server);
        updateStatus();
        setChanged();
        sync();
    }

    /** Ein Schlag mit dem Klöppel stößt die Kristalle an. */
    void strike() {
        if (fullPower > 0) {
            resonance = Math.min(1, resonance + MALLET_GAIN);
            setChanged();
        }
    }

    /** Auf der Spielerseite: Die Uhr springt bei Rucklern vor und zurück, trotzdem soll jeder Schritt nur einmal klingen. */
    public boolean startStep(long step) {
        if (step <= lastStep && step > lastStep - STEP_RESET) {
            return false;
        }
        lastStep = step;
        return true;
    }

    void takeEnergy(int amount) {
        if (amount > 0) {
            energy = Math.max(0, energy - amount);
            setChanged();
        }
    }

    // ---------------------------------------------------------------- Werte

    /** Alle Takte mit Tönen, die auf der jetzigen Stufe spielbar sind. */
    public List<Integer> song() {
        return Arrays.stream(bars, 0, maxBars()).filter(mask -> mask != 0 && Integer.bitCount(mask) <= maxTones()).boxed().toList();
    }

    public int bar(int index) {
        return bars[index];
    }

    public int tier() {
        return items.getStackInSlot(UpgradeType.HEART.ordinal()).getItem() instanceof UpgradeItem heart ? heart.tier : 1;
    }

    public int upgrades(UpgradeType type) {
        return Math.min(type.max, items.getStackInSlot(type.ordinal()).getCount());
    }

    public int maxBars() {
        return KlangMath.maxBars(tier());
    }

    public int maxTones() {
        return KlangMath.maxTones(tier());
    }

    public int maxCrystals() {
        return KlangMath.maxCrystals(tier());
    }

    public int energyCapacity() {
        return KlangMath.energyCapacity(tier());
    }

    public int stage() {
        return fullPower <= 0 ? 0 : KlangMath.stage(tier(), resonance);
    }

    /** Strom pro Tick, gerade jetzt. */
    public int output() {
        return (int) Math.min(Integer.MAX_VALUE, fullPower * KlangMath.resonancePower(resonance) * KlangConfig.ENERGY.get());
    }

    public double resonance() {
        return resonance;
    }

    public void setResonance(double value) {
        resonance = Mth.clamp(value, 0, 1);
        setChanged();
    }

    public int energy() {
        return energy;
    }

    public int known() {
        return known;
    }

    public Status status() {
        return status;
    }

    /** Alle Kristalle, die mitspielen, im Kreis um das Herz sortiert. */
    public List<BlockPos> crystals() {
        return crystals;
    }

    public int surplusCrystals() {
        return surplusCrystals;
    }

    boolean plays(BlockPos crystal) {
        return crystals.contains(crystal);
    }

    public ItemStackHandler items() {
        return items;
    }

    public IItemHandler automationItems() {
        return automation;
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
        return new HeartMenu(id, inventory, this);
    }

    void dropContents() {
        for (int i = 0; i < SLOTS && level != null; i++) {
            Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), items.getStackInSlot(i));
        }
    }

    /** Ohne offenes Menü reicht, was man von außen sieht. */
    private void syncIfNeeded(ServerLevel server) {
        boolean watched = server.players().stream().anyMatch(p -> p.containerMenu instanceof HeartMenu menu && menu.heart == this);
        int hash = Objects.hash(Arrays.hashCode(bars), crystals, tier(), stage(), known);
        if (watched) {
            hash = Objects.hash(hash, energy, resonance, status, output(), surplusCrystals);
        }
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
        tag.putIntArray("bars", bars);
        tag.putDouble("resonance", resonance);
        tag.putInt("energy", energy);
        tag.putDouble("shards", shardProgress);
        tag.put("items", items.serializeNBT(registries));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        boolean editing = level != null && level.isClientSide && level.getGameTime() < keepBarsUntil;
        if (tag.contains("bars") && !editing) {
            int[] saved = tag.getIntArray("bars");
            Arrays.setAll(bars, i -> i < saved.length ? saved[i] & Harmony.ALL : 0);
        }
        resonance = Mth.clamp(tag.getDouble("resonance"), 0, 1);
        energy = Math.max(0, tag.getInt("energy"));
        shardProgress = tag.getDouble("shards");
        items.deserializeNBT(registries, tag.getCompound("items"));
        if (tag.contains("status")) {
            status = Status.values()[Mth.clamp(tag.getInt("status"), 0, Status.values().length - 1)];
            known = tag.getInt("known");
            fullPower = tag.getDouble("full_power");
            surplusCrystals = tag.getInt("surplus");
            crystals = Arrays.stream(tag.getLongArray("crystals")).mapToObj(BlockPos::of).toList();
        }
    }

    /** Nur ein eigenes Lied kommt an den Gegenstand, damit sich frische Herzen weiter stapeln lassen. */
    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        List<Integer> song = Arrays.stream(bars).boxed().toList();
        if (!song.equals(FIRST_SONG)) {
            components.set(ModContent.SONG.get(), song);
        }
    }

    @Override
    protected void applyImplicitComponents(DataComponentInput components) {
        super.applyImplicitComponents(components);
        List<Integer> song = components.getOrDefault(ModContent.SONG.get(), FIRST_SONG);
        Arrays.setAll(bars, i -> i < song.size() ? song.get(i) & Harmony.ALL : 0);
    }

    @Override
    public void removeComponentsFromTag(CompoundTag tag) {
        tag.remove("bars");
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = saveWithoutMetadata(registries);
        tag.putInt("status", status.ordinal());
        tag.putInt("known", known);
        tag.putDouble("full_power", fullPower);
        tag.putInt("surplus", surplusCrystals);
        tag.putLongArray("crystals", crystals.stream().mapToLong(BlockPos::asLong).toArray());
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
