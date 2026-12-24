package io.github.stanis360.himmelsherz.block;

import io.github.stanis360.himmelsherz.HeartConfig;
import io.github.stanis360.himmelsherz.ModContent;
import io.github.stanis360.himmelsherz.data.Goal;
import io.github.stanis360.himmelsherz.logic.HeartMath;
import io.github.stanis360.himmelsherz.menu.PedestalMenu;
import io.github.stanis360.himmelsherz.world.Flight;
import io.github.stanis360.himmelsherz.world.Milestones;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;

/** Der Sockel sammelt alles für das Himmelsherz, zündet es im Ritual und lässt es danach für immer brennen. */
public final class PedestalBlockEntity extends BlockEntity implements MenuProvider {
    private static final int SYNC_INTERVAL = 10;
    private static final int PILLAR_INTERVAL = 20;
    private static final int PILLAR_HEIGHT = 5;

    public enum Phase {
        /** Es fehlt noch etwas. */
        COLLECT,
        /** Alles da, das Ritual kann beginnen. */
        READY,
        RITUAL,
        /** Das Herz brennt über der Insel. */
        ALIGHT,
        /** Fertig, aber jemand hat das Herz mitgenommen. */
        DARK
    }

    private final Map<String, Long> given = new HashMap<>();
    private final ItemStackHandler heart = new ItemStackHandler(1) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return stack.is(ModContent.HEART) && !ritualRunning();
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
            sync();
        }
    };
    private final ItemStack[] endless = new ItemStack[HeartMath.ENDLESS_SLOTS];
    private final int[] flicker = new int[HeartMath.PILLARS];
    private final IItemHandler automation = new Automation();
    private final IEnergyStorage energy = new EnergyPort();
    private List<BlockPos> pillars = List.of();
    @Nullable
    private List<Goal.Active> goals;
    private long charge;
    private long buffer;
    /** Fortschritt des Rituals von 0 bis 1, unter 0 läuft keins. */
    private double ritual = -1;
    private boolean powered;
    private int calm;
    private int beat;
    private boolean finished;
    private long ignitedAt = Long.MIN_VALUE;
    private long lastTick = -1;
    private int lastHash;
    private boolean dirty;

    public PedestalBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.PEDESTAL_ENTITY.get(), pos, state);
        Arrays.fill(endless, ItemStack.EMPTY);
    }

    // ---------------------------------------------------------------- Aufgaben

    public List<Goal.Active> goals() {
        if (goals == null) {
            if (level == null) {
                return List.of();
            }
            goals = Goal.active(level.registryAccess());
        }
        return goals;
    }

    private static String key(Goal.Active goal, Goal.Need need) {
        return goal.id() + "|" + need.item();
    }

    public long given(Goal.Active goal, Goal.Need need) {
        return given.getOrDefault(key(goal, need), 0L);
    }

    public boolean done(Goal.Active goal) {
        return goal.needs().stream().allMatch(n -> given(goal, n) >= HeartConfig.needed(n));
    }

    /** 0 bis 1, jeder Gegenstand der Aufgabe zählt gleich viel. */
    public double progress(Goal.Active goal) {
        return goal.needs().stream().mapToDouble(n -> Math.min(1, given(goal, n) / (double) HeartConfig.needed(n))).average().orElse(1);
    }

    /** Alle Aufgaben und der Strom zusammen, 0 bis 1. */
    public double totalProgress() {
        double sum = Math.min(1, charge / (double) HeartConfig.energy());
        for (Goal.Active goal : goals()) {
            sum += progress(goal);
        }
        return sum / (goals().size() + 1);
    }

    public boolean allDone() {
        return charge >= HeartConfig.energy() && goals().stream().allMatch(this::done);
    }

    private boolean kindDone(Goal.Kind kind) {
        return goals().stream().filter(g -> g.goal().kind() == kind).allMatch(this::done);
    }

    /**
     * Nimmt, was noch fehlt, und gibt den Rest zurück.
     *
     * @param only nur für diese Aufgabe, {@code null} heißt für alle
     */
    public ItemStack insert(ItemStack stack, boolean simulate, @Nullable Goal.Active only) {
        // Verzauberte, benannte oder gefüllte Gegenstände sollen nicht versehentlich verschwinden.
        if (stack.isEmpty() || phase() != Phase.COLLECT || !stack.getComponentsPatch().isEmpty()) {
            return stack;
        }
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        int left = stack.getCount();
        for (Goal.Active goal : only == null ? goals() : List.of(only)) {
            for (Goal.Need need : goal.needs()) {
                if (left <= 0 || !need.item().equals(id)) {
                    continue;
                }
                long had = given(goal, need);
                int taken = (int) Math.min(left, Math.max(0, HeartConfig.needed(need) - had));
                left -= taken;
                if (!simulate && taken > 0) {
                    given.put(key(goal, need), had + taken);
                    dirty = true;
                    if (done(goal)) {
                        goalReached(goal);
                    }
                }
            }
        }
        return left == stack.getCount() ? stack : stack.copyWithCount(left);
    }

    /** Alles Passende aus dem Inventar des Spielers in diese eine Aufgabe. */
    public void depositFrom(Player player, Goal.Active goal) {
        Inventory inventory = player.getInventory();
        boolean moved = false;
        for (int slot = 0; slot < Inventory.INVENTORY_SIZE; slot++) {
            ItemStack stack = inventory.getItem(slot);
            ItemStack rest = insert(stack, false, goal);
            if (rest != stack) {
                inventory.setItem(slot, rest);
                moved = true;
            }
        }
        if (moved) {
            sound(SoundEvents.AMETHYST_BLOCK_CHIME, 1, 1.1f);
        }
    }

    private void goalReached(Goal.Active goal) {
        if (!(level instanceof ServerLevel server)) {
            return;
        }
        sound(SoundEvents.BEACON_ACTIVATE, 1.5f, 1.3f);
        Component message = Component.translatable("message.himmelsherz.goal", goal.title().copy().withColor(goal.goal().color()));
        nearby(server).forEach(p -> p.sendSystemMessage(message));
        Milestones.reach(server, worldPosition, "first");
        for (Goal.Kind kind : Goal.Kind.values()) {
            if (goal.goal().kind() == kind && kindDone(kind)) {
                Milestones.reach(server, worldPosition, kind.getSerializedName());
            }
        }
    }

    private List<ServerPlayer> nearby(ServerLevel server) {
        return server.players().stream().filter(p -> p.blockPosition().closerThan(worldPosition, Milestones.RANGE)).toList();
    }

    // ---------------------------------------------------------------- Ablauf

    public Phase phase() {
        if (!heart.getStackInSlot(0).isEmpty()) {
            return Phase.ALIGHT;
        }
        if (finished) {
            return Phase.DARK;
        }
        return ritualRunning() ? Phase.RITUAL : allDone() ? Phase.READY : Phase.COLLECT;
    }

    private boolean ritualRunning() {
        return ritual >= 0;
    }

    void serverTick() {
        if (!(level instanceof ServerLevel server)) {
            return;
        }
        long time = server.getGameTime();
        // Zeitbeschleuniger sollen das Ritual nicht verkürzen.
        if (time == lastTick) {
            return;
        }
        lastTick = time;
        Phase phase = phase();
        if (phase == Phase.ALIGHT) {
            pushEnergy(server);
        } else if (phase != Phase.DARK && time % PILLAR_INTERVAL == 0) {
            findPillars(server);
        }
        if (phase == Phase.RITUAL) {
            ritualTick(server);
        }
        if (dirty) {
            dirty = false;
            setChanged();
        }
        if (time % SYNC_INTERVAL == 0) {
            int hash = Objects.hash(given, charge, buffer, ritual, pillars, phase, powered);
            if (hash != lastHash) {
                lastHash = hash;
                sync();
            }
        }
    }

    private void sync() {
        if (level instanceof ServerLevel server) {
            server.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    private void findPillars(ServerLevel server) {
        int range = HeartMath.PILLAR_RANGE;
        List<BlockPos> found = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(worldPosition.offset(-range, -PILLAR_HEIGHT, -range), worldPosition.offset(range, PILLAR_HEIGHT, range))) {
            if (server.isLoaded(pos) && server.getBlockState(pos).is(ModContent.PILLAR)) {
                found.add(pos.immutable());
            }
        }
        found.sort(Comparator.<BlockPos>comparingDouble(p -> p.distSqr(worldPosition)).thenComparing(Comparator.naturalOrder()));
        List<BlockPos> nearest = new ArrayList<>(found.subList(0, Math.min(HeartMath.PILLARS, found.size())));
        // Reihum, damit die Farben der Strahlen im Kreis liegen.
        nearest.sort(Comparator.<BlockPos>comparingDouble(p -> Math.atan2(p.getZ() - worldPosition.getZ(), p.getX() - worldPosition.getX()))
                .thenComparing(Comparator.naturalOrder()));
        if (!nearest.equals(pillars)) {
            pillars = List.copyOf(nearest);
            Arrays.fill(flicker, 0);
        }
    }

    /** Warum das Ritual noch nicht beginnen kann, oder {@code null}. */
    @Nullable
    public String obstacle() {
        if (phase() != Phase.READY) {
            return "collect";
        }
        if (pillars.size() < HeartMath.PILLARS) {
            return "pillars";
        }
        return buffer < bufferSize() ? "buffer" : null;
    }

    public boolean startRitual() {
        if (obstacle() != null || level == null) {
            return false;
        }
        ritual = 0;
        powered = true;
        beat = 0;
        Arrays.fill(flicker, 0);
        calm = HeartMath.calmTicks(0, level.random.nextDouble());
        sound(SoundEvents.CONDUIT_ACTIVATE, 4, 0.7f);
        setChanged();
        sync();
        return true;
    }

    private void ritualTick(ServerLevel server) {
        long cost = HeartConfig.ritualPower();
        powered = buffer >= cost && pillars.size() == HeartMath.PILLARS;
        if (powered) {
            buffer -= cost;
        }
        ritual = HeartMath.advance(ritual, powered, HeartConfig.ritualTicks());
        dirty = true;
        if (--beat <= 0) {
            beat = HeartMath.beatTicks(ritual);
            sound(SoundEvents.WARDEN_HEARTBEAT, 4, powered ? 0.8f + 0.5f * (float) ritual : 0.5f);
        }
        if (ritual >= 1) {
            ignite(server);
            return;
        }
        if (HeartConfig.FLICKER.get()) {
            flickerTick(server);
        }
    }

    private void flickerTick(ServerLevel server) {
        boolean missed = false;
        boolean any = false;
        for (int i = 0; i < flicker.length; i++) {
            if (flicker[i] > 0) {
                any = true;
                if (--flicker[i] == 0) {
                    missed = true;
                    ritual = HeartMath.stumble(ritual);
                }
            }
        }
        if (missed) {
            sound(SoundEvents.CONDUIT_DEACTIVATE, 4, 0.6f);
            nearby(server).forEach(p -> p.displayClientMessage(Component.translatable("message.himmelsherz.stumble"), true));
            sync();
        }
        if (any || !powered || --calm > 0) {
            return;
        }
        calm = HeartMath.calmTicks(ritual, server.random.nextDouble());
        List<Integer> free = new ArrayList<>(List.of(0, 1, 2, 3, 4, 5));
        for (int i = 0; i < HeartMath.flickers(ritual); i++) {
            int pillar = free.remove(server.random.nextInt(free.size()));
            flicker[pillar] = HeartMath.FLICKER_TICKS;
            server.playSound(null, pillars.get(pillar), SoundEvents.BELL_RESONATE, SoundSource.BLOCKS, 4, 1.4f);
        }
        nearby(server).forEach(p -> p.displayClientMessage(Component.translatable("message.himmelsherz.flicker"), true));
        sync();
    }

    /** @return ob die Säule gerade geflackert hat */
    public boolean touch(BlockPos pillar) {
        int index = pillars.indexOf(pillar);
        if (index < 0 || flicker[index] <= 0) {
            return false;
        }
        flicker[index] = 0;
        level.playSound(null, pillar, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 3, 1.2f);
        level.playSound(null, pillar, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.BLOCKS, 2, 1.5f);
        sync();
        return true;
    }

    /** Der Sockel, der diese Säule benutzt, sonst der nächste. */
    @Nullable
    static PedestalBlockEntity findFor(Level level, BlockPos pillar) {
        PedestalBlockEntity nearest = null;
        int range = HeartMath.PILLAR_RANGE;
        for (int x = pillar.getX() - range >> 4; x <= pillar.getX() + range >> 4; x++) {
            for (int z = pillar.getZ() - range >> 4; z <= pillar.getZ() + range >> 4; z++) {
                if (!level.hasChunk(x, z)) {
                    continue;
                }
                for (BlockEntity other : level.getChunk(x, z).getBlockEntities().values()) {
                    if (other instanceof PedestalBlockEntity pedestal && (pedestal.pillars.contains(pillar) && nearest == null
                            || pedestal.pillars.contains(pillar) && pedestal.ritualRunning())) {
                        nearest = pedestal;
                    }
                }
            }
        }
        return nearest;
    }

    private void ignite(ServerLevel server) {
        ritual = -1;
        finished = true;
        ignitedAt = server.getGameTime();
        Arrays.fill(flicker, 0);
        heart.setStackInSlot(0, ModContent.HEART.toStack());
        sound(SoundEvents.END_PORTAL_SPAWN, 10, 0.8f);
        sound(SoundEvents.TOTEM_USE, 6, 0.7f);
        Milestones.reach(server, worldPosition, "ignited");
        for (ServerPlayer player : nearby(server)) {
            Flight.grant(player);
            player.connection.send(new ClientboundSetTitlesAnimationPacket(20, 120, 40));
            player.connection.send(new ClientboundSetSubtitleTextPacket(Component.translatable("message.himmelsherz.ignited.sub")));
            player.connection.send(new ClientboundSetTitleTextPacket(Component.translatable("message.himmelsherz.ignited").withColor(0xFFE3A0)));
        }
    }

    /** Für {@code /himmelsherz fertig}: erledigt, was gerade ansteht. */
    public void finishStep() {
        switch (phase()) {
            case COLLECT -> {
                goals().forEach(goal -> goal.needs().forEach(need -> given.put(key(goal, need), HeartConfig.needed(need))));
                charge = HeartConfig.energy();
                buffer = bufferSize();
            }
            case READY -> {
                buffer = bufferSize();
                startRitual();
            }
            case RITUAL -> {
                buffer = bufferSize();
                ritual = 1;
            }
            default -> { }
        }
        setChanged();
        sync();
    }

    private void sound(SoundEvent sound, float volume, float pitch) {
        level.playSound(null, worldPosition, sound, SoundSource.BLOCKS, volume, pitch);
    }

    // ---------------------------------------------------------------- Strom

    private static long bufferSize() {
        return HeartMath.buffer(HeartConfig.ritualPower());
    }

    private void pushEnergy(ServerLevel server) {
        for (Direction side : Direction.values()) {
            BlockPos target = worldPosition.relative(side);
            if (!server.isLoaded(target) || server.getBlockEntity(target) instanceof PedestalBlockEntity) {
                continue;
            }
            IEnergyStorage storage = server.getCapability(Capabilities.EnergyStorage.BLOCK, target, side.getOpposite());
            if (storage != null && storage.canReceive()) {
                storage.receiveEnergy(Integer.MAX_VALUE, false);
            }
        }
    }

    private final class EnergyPort implements IEnergyStorage {
        @Override
        public int receiveEnergy(int amount, boolean simulate) {
            if (!canReceive() || amount <= 0) {
                return 0;
            }
            long forHeart = Math.min(amount, Math.max(0, HeartConfig.energy() - charge));
            long forBuffer = Math.min(amount - forHeart, Math.max(0, bufferSize() - buffer));
            if (!simulate && forHeart + forBuffer > 0) {
                boolean charging = charge < HeartConfig.energy();
                charge += forHeart;
                buffer += forBuffer;
                dirty = true;
                if (charging && charge >= HeartConfig.energy() && level instanceof ServerLevel server) {
                    sound(SoundEvents.BEACON_ACTIVATE, 1.5f, 1.6f);
                    Milestones.reach(server, worldPosition, "charged");
                }
            }
            return (int) (forHeart + forBuffer);
        }

        @Override
        public int extractEnergy(int amount, boolean simulate) {
            return canExtract() ? Math.max(0, amount) : 0;
        }

        @Override
        public int getEnergyStored() {
            return canExtract() ? Integer.MAX_VALUE : (int) Math.min(Integer.MAX_VALUE, buffer);
        }

        @Override
        public int getMaxEnergyStored() {
            return Integer.MAX_VALUE;
        }

        @Override
        public boolean canExtract() {
            return phase() == Phase.ALIGHT;
        }

        @Override
        public boolean canReceive() {
            Phase phase = phase();
            return phase != Phase.ALIGHT && phase != Phase.DARK;
        }
    }

    // ---------------------------------------------------------------- Endlose Rohstoffe

    public ItemStack endless(int slot) {
        return endless[slot];
    }

    public static boolean canBeEndless(ItemStack stack) {
        return stack.is(ModContent.ENDLESS);
    }

    public void setEndless(int slot, ItemStack stack) {
        if (slot < 0 || slot >= endless.length || !stack.isEmpty() && !canBeEndless(stack)) {
            return;
        }
        // Bewusst ohne Zusatzdaten, sonst ließe sich Verzaubertes oder Gefülltes vervielfältigen.
        endless[slot] = stack.isEmpty() ? ItemStack.EMPTY : new ItemStack(stack.getItem());
        setChanged();
        sync();
    }

    /** Platz 0 nimmt an, was dem Herz fehlt. Die übrigen Plätze sind die endlosen Rohstoffe. */
    private final class Automation implements IItemHandler {
        @Override
        public int getSlots() {
            return 1 + endless.length;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            if (slot < 1 || slot > endless.length || phase() != Phase.ALIGHT || endless[slot - 1].isEmpty()) {
                return ItemStack.EMPTY;
            }
            return endless[slot - 1].copyWithCount(Integer.MAX_VALUE);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return slot == 0 ? insert(stack, simulate, null) : stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            ItemStack stack = getStackInSlot(slot);
            return stack.isEmpty() || amount <= 0 ? ItemStack.EMPTY : stack.copyWithCount(Math.min(amount, stack.getMaxStackSize()));
        }

        @Override
        public int getSlotLimit(int slot) {
            return Integer.MAX_VALUE;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == 0 && insert(stack, true, null) != stack;
        }
    }

    // ---------------------------------------------------------------- Für Menü und Anzeige

    public ItemStackHandler heart() {
        return heart;
    }

    public IItemHandler automationItems() {
        return automation;
    }

    public IEnergyStorage energyPort() {
        return energy;
    }

    public long charge() {
        return charge;
    }

    public double bufferShare() {
        return Math.min(1, buffer / (double) bufferSize());
    }

    public double ritual() {
        return ritual;
    }

    public boolean powered() {
        return powered;
    }

    public List<BlockPos> pillars() {
        return pillars;
    }

    /** Restliche Ticks, in denen diese Säule berührt werden kann. */
    public int flicker(int pillar) {
        return flicker[pillar];
    }

    public long ignitedAt() {
        return ignitedAt;
    }

    public void dropHeart() {
        Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY() + 1, worldPosition.getZ(), heart.getStackInSlot(0));
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new PedestalMenu(id, inventory, this);
    }

    // ---------------------------------------------------------------- Speichern

    /** Was der Sockel auch als Gegenstand behält. */
    private CompoundTag writeKept() {
        CompoundTag tag = new CompoundTag();
        CompoundTag amounts = new CompoundTag();
        given.forEach(amounts::putLong);
        tag.put("given", amounts);
        tag.putLong("charge", charge);
        tag.putLong("buffer", buffer);
        tag.putBoolean("finished", finished);
        ListTag list = new ListTag();
        for (ItemStack stack : endless) {
            list.add(StringTag.valueOf(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString()));
        }
        tag.put("endless", list);
        return tag;
    }

    private void readKept(CompoundTag tag) {
        given.clear();
        CompoundTag amounts = tag.getCompound("given");
        amounts.getAllKeys().forEach(k -> given.put(k, amounts.getLong(k)));
        charge = tag.getLong("charge");
        buffer = tag.getLong("buffer");
        finished = tag.getBoolean("finished");
        ListTag list = tag.getList("endless", Tag.TAG_STRING);
        for (int i = 0; i < endless.length; i++) {
            ResourceLocation id = ResourceLocation.tryParse(list.getString(i));
            endless[i] = id == null || !BuiltInRegistries.ITEM.containsKey(id) || BuiltInRegistries.ITEM.get(id) == Items.AIR
                    ? ItemStack.EMPTY : new ItemStack(BuiltInRegistries.ITEM.get(id));
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.merge(writeKept());
        tag.put("heart", heart.serializeNBT(registries));
        tag.putDouble("ritual", ritual);
        tag.putLong("ignited_at", ignitedAt);
        tag.putInt("calm", calm);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        readKept(tag);
        CompoundTag stored = tag.getCompound("heart").copy();
        stored.putInt("Size", 1);
        heart.deserializeNBT(registries, stored);
        ritual = tag.contains("ritual") ? tag.getDouble("ritual") : -1;
        ignitedAt = tag.contains("ignited_at") ? tag.getLong("ignited_at") : Long.MIN_VALUE;
        calm = tag.getInt("calm");
        // Nur in den Daten für den Client
        if (tag.contains("pillars")) {
            powered = tag.getBoolean("powered");
            pillars = Arrays.stream(tag.getLongArray("pillars")).mapToObj(BlockPos::of).toList();
            int[] left = tag.getIntArray("flicker");
            System.arraycopy(left, 0, flicker, 0, Math.min(left.length, flicker.length));
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        saveAdditional(tag, registries);
        tag.putBoolean("powered", powered);
        tag.putLongArray("pillars", pillars.stream().mapToLong(BlockPos::asLong).toArray());
        tag.putIntArray("flicker", flicker);
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (!given.isEmpty() || charge > 0 || finished) {
            components.set(ModContent.PROGRESS, CustomData.of(writeKept()));
        }
    }

    @Override
    protected void applyImplicitComponents(DataComponentInput components) {
        super.applyImplicitComponents(components);
        CustomData kept = components.get(ModContent.PROGRESS);
        if (kept != null) {
            readKept(kept.copyTag());
        }
    }
}
