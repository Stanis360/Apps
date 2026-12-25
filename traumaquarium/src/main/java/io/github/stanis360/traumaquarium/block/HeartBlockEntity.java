package io.github.stanis360.traumaquarium.block;

import io.github.stanis360.traumaquarium.ModContent;
import io.github.stanis360.traumaquarium.ReefConfig;
import io.github.stanis360.traumaquarium.Reefs;
import io.github.stanis360.traumaquarium.Traumaquarium;
import io.github.stanis360.traumaquarium.item.CoralItem;
import io.github.stanis360.traumaquarium.item.FishItem;
import io.github.stanis360.traumaquarium.item.UpgradeItem;
import io.github.stanis360.traumaquarium.logic.Coral;
import io.github.stanis360.traumaquarium.logic.ReefMath;
import io.github.stanis360.traumaquarium.logic.Species;
import io.github.stanis360.traumaquarium.logic.Tank;
import io.github.stanis360.traumaquarium.menu.HeartMenu;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;

/** Herz des Riffs: misst das Becken, beherbergt Fische und Korallen, züchtet und rechnet aus, welche Boni gelten. */
public final class HeartBlockEntity extends BlockEntity implements MenuProvider {
    public static final int FISH = 0;
    public static final int FISH_SLOTS = Species.values().length;
    public static final int CORAL = FISH + FISH_SLOTS;
    public static final int NEST = CORAL + Coral.values().length;
    public static final int FOOD = NEST + 2;
    public static final int FRY = FOOD + 1;
    public static final int FRY_SLOTS = 6;
    public static final int PEARL = FRY + FRY_SLOTS;
    public static final int RELEASE = PEARL + 1;
    public static final int SLOTS = RELEASE + 1;

    private static final int SCAN_SECONDS = 5;
    private static final int FILL_PER_TICK = 12;
    private static final double PLAYER_RANGE = 48;

    /** Was die Zucht gerade macht. Der Name steht auch in den Sprachdateien. */
    public enum Nest { EMPTY, NO_MATCH, TOO_WEAK, NO_FOOD, FULL, BREEDING, NO_WATER }

    private int tier = 1;
    private int water;
    private long born;
    private boolean asleep;
    private int muted;
    private int discovered;
    private boolean refine = true;
    private double progress;
    private boolean fed;
    private double pearlDebt;
    private Nest nest = Nest.EMPTY;

    private int usedPlaces;
    /** Welche Fischplätze und Korallenplätze wirklich im Wasser sind. */
    private int swimming;
    private int rooted;
    private final double[] effects = new double[Species.values().length];

    private boolean stale = true;
    private boolean dirty;
    private int viewers;
    private final Deque<BlockPos> toFill = new ArrayDeque<>();

    private final ItemStackHandler items = new ItemStackHandler(SLOTS) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return fits(slot, stack);
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot == FOOD || slot == PEARL ? 64 : 1;
        }

        @Override
        protected void onContentsChanged(int slot) {
            stale = true;
            changed();
        }
    };

    /** Rohre bringen Futter und holen Perlen und Jungfische ab. */
    private final IItemHandler automation = new IItemHandler() {
        @Override
        public int getSlots() {
            return FRY_SLOTS + 2;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return items.getStackInSlot(FOOD + slot);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return slot == 0 ? items.insertItem(FOOD, stack, simulate) : stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return slot == 0 ? ItemStack.EMPTY : items.extractItem(FOOD + slot, amount, simulate);
        }

        @Override
        public int getSlotLimit(int slot) {
            return items.getSlotLimit(FOOD + slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == 0 && items.isItemValid(FOOD, stack);
        }
    };

    public HeartBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.HEART_ENTITY.get(), pos, state);
    }

    // ---------------------------------------------------------------- Leben

    @Override
    public void onLoad() {
        super.onLoad();
        Reefs.add(this);
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        Reefs.remove(this);
    }

    @Override
    public void clearRemoved() {
        super.clearRemoved();
        Reefs.add(this);
    }

    @Override
    public void onChunkUnloaded() {
        super.onChunkUnloaded();
        Reefs.remove(this);
    }

    public void placed() {
        if (level != null && !level.isClientSide) {
            born = level.getGameTime();
            stale = true;
            changed();
        }
    }

    public void serverTick() {
        if (!(level instanceof ServerLevel server)) {
            return;
        }
        fill(server);
        long time = server.getGameTime() + (worldPosition.asLong() & 15);
        if (time % 20 == 0) {
            if (time / 20 % SCAN_SECONDS == 0) {
                measure();
            }
            checkNeighbours(server);
            growCorals();
        }
        if (stale) {
            stale = false;
            recount();
        }
        breed(server);
        // Zwischenstände der Brut braucht nur, wer gerade zusieht.
        if (dirty && time % 4 == 0 || viewers > 0 && time % 10 == 0) {
            dirty = false;
            server.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    private void changed() {
        dirty = true;
        setChanged();
    }

    // ---------------------------------------------------------------- Becken

    public void measure() {
        int now = level == null ? 0 : Tank.water(level, worldPosition).size();
        if (now != water) {
            water = now;
            stale = true;
            changed();
        }
    }

    /** Füllt das Becken, wenn es dicht ist. Gibt die Meldung für den Spieler zurück. */
    public Component startFilling() {
        if (!(level instanceof ServerLevel server)) {
            return Component.empty();
        }
        Tank.Shape room = Tank.room(server, worldPosition);
        if (room.leak() != null || room.cells().size() < 2) {
            return Component.translatable("message.traumaquarium.leak");
        }
        toFill.clear();
        room.cells().stream().filter(pos -> !Tank.isWater(server.getBlockState(pos))).forEach(toFill::add);
        return toFill.isEmpty() ? Component.translatable("message.traumaquarium.already_full", room.cells().size())
                : Component.translatable("message.traumaquarium.filling", room.cells().size());
    }

    private void fill(ServerLevel server) {
        for (int i = 0; i < FILL_PER_TICK && !toFill.isEmpty(); i++) {
            BlockPos pos = toFill.poll();
            BlockState state = server.getBlockState(pos);
            if (pos.equals(worldPosition)) {
                server.setBlock(pos, state.setValue(HeartBlock.WATERLOGGED, true), Tank.QUIET);
            } else if (state.isAir() || state.canBeReplaced()) {
                if (!state.isAir() && state.getFluidState().isEmpty()) {
                    Block.dropResources(state, server, pos);
                }
                server.setBlock(pos, Blocks.WATER.defaultBlockState(), Tank.QUIET);
            }
            if (i == 0) {
                server.sendParticles(ParticleTypes.SPLASH, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 6, 0.6, 0.1, 0.6, 0.1);
                if (toFill.size() % 5 == 0) {
                    server.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 0.4f, 1.2f);
                }
            }
            if (toFill.isEmpty()) {
                measure();
            }
        }
    }

    public boolean filling() {
        return !toFill.isEmpty();
    }

    /** Pro Umgebung wirkt nur ein Riff, sonst wäre der begrenzte Platz keine Entscheidung. Das ältere bleibt wach. */
    private void checkNeighbours(ServerLevel server) {
        boolean now = false;
        for (HeartBlockEntity other : Reefs.in(server)) {
            if (other != this && (other.covers(worldPosition, true) || covers(other.worldPosition, true)) && other.olderThan(this)) {
                now = true;
                break;
            }
        }
        if (now != asleep) {
            asleep = now;
            stale = true;
            changed();
        }
    }

    private boolean olderThan(HeartBlockEntity other) {
        return born != other.born ? born < other.born : worldPosition.compareTo(other.worldPosition) < 0;
    }

    // ---------------------------------------------------------------- Bewohner und Boni

    private boolean fits(int slot, ItemStack stack) {
        if (slot < CORAL) {
            return stack.getItem() instanceof FishItem fish && slotOf(fish.species, slot) < 0;
        }
        if (slot < NEST) {
            return stack.getItem() instanceof CoralItem coral && coral.coral.ordinal() == slot - CORAL;
        }
        if (slot < FOOD) {
            return stack.getItem() instanceof FishItem;
        }
        return slot == FOOD ? stack.is(ModContent.FOOD) : slot == RELEASE && stack.getItem() instanceof FishItem;
    }

    /** Platz, auf dem diese Art schon schwimmt, außer {@code except}. */
    private int slotOf(Species species, int except) {
        for (int i = FISH; i < CORAL; i++) {
            if (i != except && items.getStackInSlot(i).getItem() instanceof FishItem fish && fish.species == species) {
                return i;
            }
        }
        return -1;
    }

    @Nullable
    public Species species(int slot) {
        return items.getStackInSlot(slot).getItem() instanceof FishItem fish ? fish.species : null;
    }

    /** Verteilt den Platz der Reihe nach und rechnet alle Boni neu aus. */
    private void recount() {
        int places = places();
        usedPlaces = 0;
        swimming = 0;
        rooted = 0;
        int seen = discovered;
        for (int i = 0; i < Coral.values().length; i++) {
            if (!items.getStackInSlot(CORAL + i).isEmpty() && usedPlaces < places) {
                usedPlaces++;
                rooted |= 1 << i;
            }
        }
        for (int i = FISH; i < CORAL; i++) {
            Species species = species(i);
            if (species != null) {
                seen |= species.bit();
                if (usedPlaces + species.space() <= places) {
                    usedPlaces += species.space();
                    swimming |= 1 << i;
                }
            }
        }
        for (int i = NEST; i < PEARL; i++) {
            Species species = species(i);
            seen |= species == null ? 0 : species.bit();
        }
        discovered = seen;
        double whale = rawEffect(Species.STERNENWAL, 0);
        for (Species species : Species.values()) {
            effects[species.ordinal()] = asleep ? 0 : rawEffect(species, whale);
        }
        changed();
        reward();
    }

    private double rawEffect(Species species, double whale) {
        int slot = slotOf(species, -1);
        if (slot < 0 || (swimming >> slot & 1) == 0 || isMuted(species)) {
            return 0;
        }
        return ReefMath.effect(species, FishItem.quality(items.getStackInSlot(slot)), coralLevel(species.coral), whale);
    }

    public int coralLevel(Coral coral) {
        return (rooted >> coral.ordinal() & 1) == 0 ? 0 : CoralItem.level(items.getStackInSlot(CORAL + coral.ordinal()));
    }

    /** Der Bonus dieser Art mit den Einstellungen des Servers. */
    public double effect(Species species) {
        double value = effects[species.ordinal()];
        return value <= 0 ? 0 : value * (species.forMachines() ? ReefConfig.MACHINES.get() : ReefConfig.PLAYERS.get());
    }

    public int reach() {
        return (int) (ReefMath.reach(tier, effects[Species.HIMMELSMANTA.ordinal()]) * ReefConfig.REACH.get());
    }

    public boolean covers(BlockPos pos) {
        return covers(pos, false);
    }

    /** Die Höhe zählt nicht. Beim Vergleich zweier Riffe gilt die Reichweite ohne Himmelsmanta, sonst würden sie sich gegenseitig wecken. */
    private boolean covers(BlockPos pos, boolean plain) {
        int reach = plain ? (int) (ReefMath.reach(tier, 0) * ReefConfig.REACH.get()) : reach();
        return Math.abs(pos.getX() - worldPosition.getX()) <= reach && Math.abs(pos.getZ() - worldPosition.getZ()) <= reach;
    }

    private void growCorals() {
        int levels = 0;
        for (int i = 0; i < Coral.values().length; i++) {
            if ((rooted >> i & 1) == 0) {
                continue;
            }
            ItemStack stack = items.getStackInSlot(CORAL + i);
            double growth = CoralItem.growth(stack);
            double grown = Math.min(ReefMath.MAX_CORAL, growth + ReefMath.coralGrowth(growth) * ReefConfig.CORALS.get());
            if (grown != growth) {
                stack.set(ModContent.GROWTH, grown);
                setChanged();
                if ((int) grown > (int) growth) {
                    stale = true;
                }
            }
            levels += (int) grown;
        }
        pearlDebt += ReefMath.coralPearls(levels) * ReefConfig.PEARLS.get();
        if (pearlDebt >= 1) {
            pearlDebt -= 1;
            addPearls(1);
        }
    }

    // ---------------------------------------------------------------- Zucht

    /** Was aus den beiden Fischen im Laichkraut wird, {@code null} solange einer fehlt. */
    @Nullable
    public ReefMath.Brood brood() {
        Species a = species(NEST);
        Species b = species(NEST + 1);
        return a == null || b == null ? null
                : ReefMath.breed(a, FishItem.quality(items.getStackInSlot(NEST)), b, FishItem.quality(items.getStackInSlot(NEST + 1)));
    }

    private void breed(ServerLevel server) {
        ReefMath.Brood brood = brood();
        Nest now = state(brood);
        if (now != Nest.BREEDING) {
            // Eine andere Paarung fängt von vorn an, Hunger oder Platzmangel halten die Brut nur auf.
            if (now == Nest.EMPTY || now == Nest.NO_MATCH || now == Nest.TOO_WEAK) {
                progress = 0;
                fed = false;
            }
        } else {
            if (!fed) {
                items.extractItem(FOOD, ReefMath.breedFood(brood.child()), false);
                fed = true;
            }
            progress += ReefConfig.BREEDING.get() / breedTicks(brood);
            if (progress >= 1) {
                progress = 0;
                fed = false;
                hatch(server, brood);
            }
            setChanged();
        }
        if (now != nest) {
            nest = now;
            changed();
        }
    }

    public double breedTicks(ReefMath.Brood brood) {
        return ReefMath.breedTicks(brood.child(), brood.quality(), effect(Species.WUNSCHKARPFEN));
    }

    private Nest state(@Nullable ReefMath.Brood brood) {
        if (brood == null) {
            return Nest.EMPTY;
        }
        if (brood.match() == ReefMath.Match.NONE) {
            return Nest.NO_MATCH;
        }
        if (brood.match() == ReefMath.Match.TOO_WEAK) {
            return Nest.TOO_WEAK;
        }
        if (water == 0) {
            return Nest.NO_WATER;
        }
        boolean replaces = refine && brood.match() != ReefMath.Match.CROSS;
        if (!replaces && freeFry() < 0) {
            return Nest.FULL;
        }
        return fed || items.getStackInSlot(FOOD).getCount() >= ReefMath.breedFood(brood.child()) ? Nest.BREEDING : Nest.NO_FOOD;
    }

    private int freeFry() {
        for (int i = FRY; i < PEARL; i++) {
            if (items.getStackInSlot(i).isEmpty()) {
                return i;
            }
        }
        return -1;
    }

    private void hatch(ServerLevel server, ReefMath.Brood brood) {
        ItemStack young = ModContent.fish(brood.child(), brood.quality());
        if (refine && brood.match() == ReefMath.Match.PERFECT) {
            release(young);
        } else if (refine && brood.match() == ReefMath.Match.REFINE) {
            int weaker = FishItem.quality(items.getStackInSlot(NEST)) <= FishItem.quality(items.getStackInSlot(NEST + 1)) ? NEST : NEST + 1;
            release(items.getStackInSlot(weaker));
            items.setStackInSlot(weaker, young);
        } else {
            items.setStackInSlot(freeFry(), young);
        }
        server.playSound(null, worldPosition, SoundEvents.TADPOLE_GROW_UP, SoundSource.BLOCKS, 0.7f, 1.2f);
        server.sendParticles(ParticleTypes.HEART, worldPosition.getX() + 0.5, worldPosition.getY() + 1.2, worldPosition.getZ() + 0.5, 5, 0.4, 0.3, 0.4, 0);
        if (brood.match() == ReefMath.Match.CROSS) {
            award("first_cross");
        }
        if (brood.quality() >= ReefMath.MAX_QUALITY) {
            award("perfect_fish");
        }
    }

    /** Lässt einen Fisch frei. Er bedankt sich mit Traumperlen. */
    private void release(ItemStack stack) {
        if (stack.getItem() instanceof FishItem fish) {
            addPearls(ReefMath.pearls(fish.species, FishItem.quality(stack)));
        }
    }

    private void addPearls(int amount) {
        ItemStack pearls = items.getStackInSlot(PEARL);
        items.setStackInSlot(PEARL, ModContent.PEARL.toStack(Math.min(64, pearls.getCount() + amount)));
    }

    /** Leert den Freilassen-Platz im Menü. */
    public void releaseSlot() {
        ItemStack stack = items.getStackInSlot(RELEASE);
        if (level != null && !level.isClientSide && !stack.isEmpty()) {
            discovered |= stack.getItem() instanceof FishItem fish ? fish.species.bit() : 0;
            release(stack);
            items.setStackInSlot(RELEASE, ItemStack.EMPTY);
            level.playSound(null, worldPosition, SoundEvents.PLAYER_SPLASH, SoundSource.BLOCKS, 0.3f, 1.6f);
        }
    }

    // ---------------------------------------------------------------- Fortschritte

    private void reward() {
        if (swimming != 0) {
            award("root");
        }
        if (Integer.bitCount(rooted) == Coral.values().length) {
            award("all_corals");
        }
        if (tier >= ReefMath.MAX_TIER) {
            award("great_reef");
        }
        for (int i = FISH; i < CORAL; i++) {
            Species species = (swimming >> i & 1) == 0 ? null : species(i);
            if (species == Species.STERNENWAL) {
                award("star_whale");
            } else if (species == Species.HIMMELSMANTA) {
                award("sky_manta");
            } else if (species == Species.ERZWELS) {
                award("ore_catfish");
            }
        }
        if (Integer.bitCount(discovered) == Species.values().length) {
            award("full_book");
        }
    }

    private void award(String advancement) {
        if (level instanceof ServerLevel server) {
            for (ServerPlayer player : server.players()) {
                if (player.distanceToSqr(worldPosition.getCenter()) < PLAYER_RANGE * PLAYER_RANGE) {
                    Traumaquarium.award(player, advancement);
                }
            }
        }
    }

    // ---------------------------------------------------------------- Bedienung

    /** Muscheln heben die Stufe, Fische und Korallen ziehen direkt ein, Futter wandert in den Vorrat. */
    public boolean useByHand(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (held.getItem() instanceof UpgradeItem shell) {
            if (level != null && !level.isClientSide) {
                if (shell.tier == tier + 1) {
                    tier++;
                    held.consume(1, player);
                    stale = true;
                    changed();
                    level.playSound(null, worldPosition, SoundEvents.CONDUIT_ACTIVATE, SoundSource.BLOCKS, 1, 1.2f);
                    player.displayClientMessage(Component.translatable("message.traumaquarium.upgraded", tier), true);
                } else {
                    player.displayClientMessage(Component.translatable(shell.tier <= tier ? "message.traumaquarium.has_tier" : "message.traumaquarium.needs_tier",
                            shell.tier - 1), true);
                }
            }
            return true;
        }
        int slot = -1;
        if (held.getItem() instanceof FishItem fish) {
            slot = slotOf(fish.species, -1);
            for (int i = FISH; i < CORAL && slot < 0; i++) {
                slot = items.getStackInSlot(i).isEmpty() ? i : -1;
            }
        } else if (held.getItem() instanceof CoralItem coral) {
            slot = CORAL + coral.coral.ordinal();
        } else if (held.is(ModContent.FOOD)) {
            if (!player.level().isClientSide) {
                player.setItemInHand(hand, items.insertItem(FOOD, held, false));
            }
            return true;
        }
        if (slot < 0) {
            return false;
        }
        if (!player.level().isClientSide) {
            ItemStack old = items.getStackInSlot(slot).copy();
            items.setStackInSlot(slot, held.copyWithCount(1));
            held.consume(1, player);
            if (!old.isEmpty()) {
                ItemHandlerHelper.giveItemToPlayer(player, old);
            }
            player.level().playSound(null, worldPosition, SoundEvents.BUCKET_EMPTY_FISH, SoundSource.BLOCKS, 1, 1);
        }
        return true;
    }

    public void open(Player player) {
        measure();
        player.openMenu(this, worldPosition);
    }

    public void watch(int change) {
        viewers = Math.max(0, viewers + change);
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.traumaquarium.reef_heart");
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new HeartMenu(id, inventory, this);
    }

    public void toggleMuted(Species species) {
        muted ^= species.bit();
        stale = true;
        changed();
    }

    public boolean isMuted(Species species) {
        return (muted & species.bit()) != 0;
    }

    public void toggleRefine() {
        refine = !refine;
        changed();
    }

    public boolean refine() {
        return refine;
    }

    public ItemStackHandler items() {
        return items;
    }

    public IItemHandler automation() {
        return automation;
    }

    public int tier() {
        return tier;
    }

    public void setTier(int value) {
        tier = Math.clamp(value, 1, ReefMath.MAX_TIER);
        stale = true;
        changed();
    }

    public int water() {
        return water;
    }

    public int places() {
        return ReefMath.places(tier, water);
    }

    public int usedPlaces() {
        return usedPlaces;
    }

    public boolean asleep() {
        return asleep;
    }

    public Nest nest() {
        return nest;
    }

    public double progress() {
        return progress;
    }

    public boolean discovered(Species species) {
        return (discovered & species.bit()) != 0;
    }

    /** Schwimmt der Fisch auf diesem Platz wirklich im Becken, oder fehlt ihm der Raum? */
    public boolean swims(int slot) {
        return (swimming >> slot & 1) != 0;
    }

    public boolean roots(Coral coral) {
        return (rooted >> coral.ordinal() & 1) != 0;
    }

    /** Nie benutzt? Dann lässt sich der Gegenstand wieder stapeln wie neu. */
    public boolean isUntouched() {
        for (int i = 0; i < SLOTS; i++) {
            if (!items.getStackInSlot(i).isEmpty()) {
                return false;
            }
        }
        return tier == 1 && discovered == 0;
    }

    // ---------------------------------------------------------------- Speichern

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("items", items.serializeNBT(registries));
        tag.putInt("tier", tier);
        tag.putInt("water", water);
        tag.putLong("born", born);
        tag.putInt("muted", muted);
        tag.putInt("discovered", discovered);
        tag.putBoolean("refine", refine);
        tag.putDouble("progress", progress);
        tag.putBoolean("fed", fed);
        tag.putDouble("pearl_debt", pearlDebt);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        CompoundTag saved = tag.getCompound("items");
        // Kommen später Plätze dazu, darf ein alter Stand sie nicht wieder wegnehmen.
        saved.putInt("Size", SLOTS);
        items.deserializeNBT(registries, saved);
        tier = Math.clamp(tag.getInt("tier"), 1, ReefMath.MAX_TIER);
        water = tag.getInt("water");
        born = tag.getLong("born");
        muted = tag.getInt("muted");
        discovered = tag.getInt("discovered");
        refine = !tag.contains("refine") || tag.getBoolean("refine");
        progress = tag.getDouble("progress");
        fed = tag.getBoolean("fed");
        pearlDebt = tag.getDouble("pearl_debt");
        stale = true;
        if (tag.contains("nest")) {
            nest = Nest.values()[tag.getInt("nest")];
            asleep = tag.getBoolean("asleep");
            usedPlaces = tag.getInt("used");
            swimming = tag.getInt("swimming");
            rooted = tag.getInt("rooted");
            double whale = rawEffect(Species.STERNENWAL, 0);
            for (Species species : Species.values()) {
                effects[species.ordinal()] = asleep ? 0 : rawEffect(species, whale);
            }
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = saveCustomOnly(registries);
        tag.putInt("nest", nest.ordinal());
        tag.putBoolean("asleep", asleep);
        tag.putInt("used", usedPlaces);
        tag.putInt("swimming", swimming);
        tag.putInt("rooted", rooted);
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    /** Das Wasser, so wie es jetzt im Becken steht. */
    public List<BlockPos> waterCells() {
        return level == null ? List.of() : Tank.water(level, worldPosition);
    }
}
