package io.github.stanis360.schwarzesloch.block;

import io.github.stanis360.schwarzesloch.HoleConfig;
import io.github.stanis360.schwarzesloch.ModContent;
import io.github.stanis360.schwarzesloch.fusion.FusionRecipe;
import io.github.stanis360.schwarzesloch.fusion.TransformRecipe;
import io.github.stanis360.schwarzesloch.item.ShadowData;
import io.github.stanis360.schwarzesloch.item.ShadowItem;
import io.github.stanis360.schwarzesloch.item.UpgradeItem;
import io.github.stanis360.schwarzesloch.item.UpgradeType;
import io.github.stanis360.schwarzesloch.logic.HoleMath;
import io.github.stanis360.schwarzesloch.menu.HoleMenu;
import io.github.stanis360.schwarzesloch.net.LootListPayload;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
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
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.capabilities.BlockCapabilityCache;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/** Herz der Mod: frisst Masse, lässt Schatten um das Loch kreisen und sammelt ihre Beute. */
public final class HoleBlockEntity extends BlockEntity implements MenuProvider {
    public static final int FIRST_UPGRADE_SLOT = HoleMath.MAX_ORBITS;
    public static final int SLOTS = FIRST_UPGRADE_SLOT + UpgradeType.values().length;
    private static final int SYNC_INTERVAL = 10;
    private static final int PUSH_INTERVAL = 5;
    /** So viele Stapel schiebt der Sockel pro Durchgang und Seite höchstens weiter. */
    private static final int PUSH_STACKS = 64;
    private static final int SUCK_RADIUS = 4;
    private static final double SWALLOW_DISTANCE = 1.3;
    /** So lange nach dem Füttern sieht man noch Brocken aufsteigen. */
    private static final int FEEDING_TICKS = 60;
    private static final int LEVELS_PER_CLICK = 10;
    private static final int FLASH_EVENT = 1;
    private static final int HUM_INTERVAL = 80;

    public enum Status { EMPTY, NO_SHADOW, TOO_SMALL, NO_POWER, FULL, WORKING }

    private long mass;
    private long energy;
    private long experience;
    private int nearness = 0;
    private boolean autoOutput = true;
    private double massDebt;
    private long darkMatterProgress;
    private Status status = Status.EMPTY;

    /** Angefangene Mobs je Umlaufbahn. */
    private final double[] pending = new double[HoleMath.MAX_ORBITS];
    private final LivingEntity[] mobs = new LivingEntity[HoleMath.MAX_ORBITS];
    /** Wessen angefangene Mobs in {@link #pending} stehen. */
    private final ResourceLocation[] pendingMob = new ResourceLocation[HoleMath.MAX_ORBITS];
    /** Bei dieser Umlaufbahn hat zuletzt nichts mehr ins Lager gepasst. */
    private final boolean[] blocked = new boolean[HoleMath.MAX_ORBITS];
    private int activeOrbits;
    private boolean pushing;

    private long lastFed = Long.MIN_VALUE / 2;
    private boolean feeding;
    private double killRate;
    private double energyRate;
    private int machineCount;
    private int lastSyncHash;
    private int comparator;

    /** Nur auf der Spielerseite. */
    private long flashTime = Long.MIN_VALUE / 2;
    private float shownStage;
    private float lastShownStage;

    private final TimeLens lens = new TimeLens();
    private final LootStore loot = new LootStore(this::setChanged);
    @SuppressWarnings("unchecked")
    private final BlockCapabilityCache<IItemHandler, Direction>[] neighbours = new BlockCapabilityCache[Direction.values().length];

    private final ItemStackHandler items = new ItemStackHandler(SLOTS) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            if (slot < FIRST_UPGRADE_SLOT) {
                return slot < HoleMath.orbits(ringTier()) && stack.is(ModContent.SHADOW) && ShadowItem.data(stack) != null;
            }
            return stack.getItem() instanceof UpgradeItem upgrade && upgrade.type.ordinal() == slot - FIRST_UPGRADE_SLOT;
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot < FIRST_UPGRADE_SLOT ? 1 : UpgradeType.values()[slot - FIRST_UPGRADE_SLOT].max;
        }

        @Override
        protected void onContentsChanged(int slot) {
            if (slot < FIRST_UPGRADE_SLOT) {
                blocked[slot] = false;
            }
            setChanged();
        }
    };

    /**
     * Oben ist der Schlund und frisst alles. Er ist von der Beute getrennt, sonst würde ein ME-Speicherbus
     * Gegenstände aus dem Netz im Loch einlagern wollen, und sie wären weg.
     */
    private final IItemHandler mouth = new IItemHandler() {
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
            // Während die eigene Beute hinausgeht, darf sie nicht im Kreis zurückkommen.
            return pushing ? stack : feed(stack, simulate);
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
            return ModContent.mass(stack) > 0 || transform(stack) != null;
        }
    };

    /** Alle anderen Seiten geben nur Beute heraus. */
    private final IItemHandler lootOutput = new IItemHandler() {
        @Override
        public int getSlots() {
            return LootStore.SLOTS;
        }

        @Nullable
        private LootStore.Entry entry(int slot) {
            return slot >= 0 && slot < loot.entries().size() ? loot.entries().get(slot) : null;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            LootStore.Entry entry = entry(slot);
            return entry == null || entry.count() == 0 ? ItemStack.EMPTY : entry.item.copyWithCount((int) Math.min(Integer.MAX_VALUE, entry.count()));
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            LootStore.Entry entry = entry(slot);
            return entry == null ? ItemStack.EMPTY : loot.take(entry, amount, simulate);
        }

        @Override
        public int getSlotLimit(int slot) {
            return (int) Math.min(Integer.MAX_VALUE, HoleMath.lootLimit(ringTier()));
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return false;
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
            // Bei großen Speichern anteilig, damit andere Mods nicht glauben, es sei schon voll.
            long capacity = energyCapacity();
            long stored = Math.min(energy, capacity);
            return capacity <= Integer.MAX_VALUE ? (int) stored : (int) ((double) stored / capacity * Integer.MAX_VALUE);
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

    public HoleBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.HOLE_ENTITY.get(), pos, state);
    }

    // ---------------------------------------------------------------- Ablauf

    public void serverTick() {
        if (!(level instanceof ServerLevel server)) {
            return;
        }
        long time = server.getGameTime();
        if (time % 2 == 0) {
            suckItems(server);
        }
        int stage = stage();
        orbit(server, time, stage);
        useLens(server, stage);
        if (autoOutput && time % PUSH_INTERVAL == 0) {
            pushing = true;
            try {
                pushLoot(server);
            } finally {
                pushing = false;
            }
        }
        if (time % SYNC_INTERVAL == 0) {
            syncIfNeeded(server);
        }
    }

    private void orbit(ServerLevel server, long time, int stage) {
        int saving = upgrades(UpgradeType.SAVING);
        double power = HoleMath.killsPerTick(stage, nearness, upgrades(UpgradeType.PULL), upgrades(UpgradeType.TWIN));
        int active = 0;
        double kills = 0;
        double spent = 0;
        boolean anyShadow = false;
        boolean tooSmall = false;
        boolean noPower = false;
        boolean full = false;
        for (int i = 0; i < HoleMath.MAX_ORBITS; i++) {
            ShadowData shadow = ShadowItem.data(items.getStackInSlot(i));
            LivingEntity mob = shadow == null ? null : mob(server, i, shadow);
            if (mob == null) {
                pending[i] = 0;
                continue;
            }
            if (!shadow.mob().equals(pendingMob[i])) {
                // Sonst ließe sich mit einem billigen Mob vorarbeiten und kurz vor der Beute ein Boss einsetzen.
                pending[i] = pendingMob[i] == null ? pending[i] : 0;
                pendingMob[i] = shadow.mob();
            }
            anyShadow = true;
            double health = ShadowItem.maxHealth(mob.getType());
            if (i >= HoleMath.orbits(stage) || HoleMath.stageFor(health) > stage) {
                tooSmall = true;
                continue;
            }
            boolean arrived = (time + phaseOffset(i)) % HoleMath.CYCLE_TICKS == 0;
            if (blocked[i]) {
                full = true;
                // Jede Runde ein neuer Versuch, ob inzwischen Platz ist.
                blocked[i] = !arrived;
                continue;
            }
            boolean boss = mob.getType().is(Tags.EntityTypes.BOSSES);
            double wanted = power / HoleMath.effort(health, boss);
            double cost = HoleMath.energyPerKill(stage, health, boss, nearness, saving) * HoleConfig.ENERGY.get();
            double affordable = cost <= 0 ? wanted : Math.min(wanted, energy / cost);
            if (affordable < wanted * 0.01) {
                noPower = true;
                continue;
            }
            long price = (long) Math.ceil(affordable * cost);
            energy = Math.max(0, energy - price);
            pending[i] += affordable;
            massDebt += HoleMath.massPerTick(stage, saving) * HoleConfig.APPETITE.get();
            noPower |= affordable < wanted * 0.95;
            active |= 1 << i;
            kills += affordable;
            spent += price;
            if (arrived && pending[i] >= 1) {
                long whole = (long) pending[i];
                pending[i] -= whole;
                tearApart(server, i, shadow, mob, whole);
            }
        }
        activeOrbits = active;
        long eaten = (long) massDebt;
        massDebt -= eaten;
        mass = Math.max(0, mass - eaten);
        killRate += (kills * 20 - killRate) * 0.05;
        energyRate += (spent - energyRate) * 0.05;
        if (active != 0) {
            setChanged();
        }
        if (stage == 0) {
            status = Status.EMPTY;
        } else if (!anyShadow) {
            status = Status.NO_SHADOW;
        } else if (noPower) {
            status = Status.NO_POWER;
        } else if (full) {
            status = Status.FULL;
        } else {
            status = tooSmall ? Status.TOO_SMALL : Status.WORKING;
        }
    }

    /** Verteilt die Ankunft der Schatten gleichmäßig, das sieht besser aus und verteilt die Arbeit. */
    public static int phaseOffset(int orbit) {
        return orbit * HoleMath.CYCLE_TICKS / HoleMath.MAX_ORBITS;
    }

    @Nullable
    private LivingEntity mob(ServerLevel server, int orbit, ShadowData shadow) {
        EntityType<?> type = shadow.type().orElse(null);
        if (type == null) {
            return null;
        }
        if (mobs[orbit] == null || mobs[orbit].getType() != type) {
            mobs[orbit] = MobLoot.create(server, type);
        }
        return mobs[orbit];
    }

    private void tearApart(ServerLevel server, int orbit, ShadowData shadow, LivingEntity mob, long kills) {
        long[] amounts = new long[2];
        double factor = HoleMath.lootFactor(shadow.level()) * HoleConfig.LOOT.get();
        MobLoot.roll(server, worldPosition, mob, kills, factor, upgrades(UpgradeType.LOOTING), upgrades(UpgradeType.LUCK), (stack, amount) -> {
            LootStore.Entry entry = loot.find(stack);
            long rest = loot.add(stack, amount, HoleMath.lootLimit(ringTier()));
            if (entry == null || !entry.eaten()) {
                amounts[0] += amount;
                amounts[1] += amount - rest;
            }
            // Was nicht ins Lager passt oder unerwünscht ist, fällt zurück ins Loch.
            swallow(ModContent.mass(stack), rest);
        });
        blocked[orbit] = amounts[0] > 0 && amounts[1] == 0;
        experience += (long) (kills * mob.getExperienceReward(server, null) * HoleConfig.EXPERIENCE.get());
        items.getStackInSlot(orbit).set(ModContent.SHADOW_DATA, new ShadowData(shadow.mob(), shadow.kills() + kills));
        setChanged();
    }

    private void useLens(ServerLevel server, int stage) {
        int lenses = upgrades(UpgradeType.LENS);
        if (lenses == 0 || stage == 0 || !HoleConfig.TIME_LENS.get()) {
            lens.clear();
        } else {
            long used = lens.run(server, worldPosition, stage, lenses, energy);
            energy -= used;
            energyRate += used * 0.05;
        }
        machineCount = lens.count();
    }

    private void pushLoot(ServerLevel server) {
        for (Direction side : Direction.values()) {
            if (side == Direction.UP) {
                continue;
            }
            int index = side.ordinal();
            if (neighbours[index] == null) {
                neighbours[index] = BlockCapabilityCache.create(Capabilities.ItemHandler.BLOCK, server, worldPosition.relative(side), side.getOpposite());
            }
            IItemHandler target = neighbours[index].getCapability();
            if (target == null || server.getBlockEntity(worldPosition.relative(side)) instanceof HoleBlockEntity) {
                continue;
            }
            int budget = PUSH_STACKS;
            for (LootStore.Entry entry : List.copyOf(loot.entries())) {
                while (budget > 0 && entry.count() > 0) {
                    ItemStack offered = loot.take(entry, Long.MAX_VALUE, true);
                    int moved = offered.getCount() - ItemHandlerHelper.insertItemStacked(target, offered, false).getCount();
                    if (moved <= 0) {
                        break;
                    }
                    loot.take(entry, moved, false);
                    budget--;
                }
            }
        }
    }

    // ---------------------------------------------------------------- Füttern

    /** Nimmt Futter in den Schlund und gibt den Rest zurück. */
    public ItemStack feed(ItemStack stack, boolean simulate) {
        TransformRecipe transform = transform(stack);
        if (transform != null) {
            return transform(transform, stack, simulate);
        }
        long each = ModContent.mass(stack);
        if (stack.isEmpty() || each <= 0) {
            return stack;
        }
        int taken = stack.getCount();
        if (stage() < HoleMath.DARK_MATTER_STAGE) {
            // Kleine Löcher verschwenden nichts. Ein einzelnes schweres Stück darf aber über den Rand hinaus.
            long space = massCapacity() - mass;
            taken = (int) Math.min(taken, (space + each - 1) / each);
        }
        if (taken <= 0) {
            return stack;
        }
        if (!simulate) {
            swallow(each, taken);
            if (level != null) {
                lastFed = level.getGameTime();
            }
        }
        return stack.copyWithCount(stack.getCount() - taken);
    }

    @Nullable
    private TransformRecipe transform(ItemStack stack) {
        return level == null || stack.isEmpty() ? null : TransformRecipe.find(level, stack);
    }

    /** Verwandelt, so viel Strom und Platz da sind. Den Rest nimmt das Loch nicht an, gefressen wird davon nie etwas. */
    private ItemStack transform(TransformRecipe recipe, ItemStack stack, boolean simulate) {
        if (stage() < recipe.stage()) {
            return stack;
        }
        long limit = HoleMath.lootLimit(ringTier());
        long count = Math.min(stack.getCount(), loot.room(recipe.result(), limit) / recipe.result().getCount());
        count = recipe.energy() <= 0 ? count : Math.min(count, energy / recipe.energy());
        if (count <= 0) {
            return stack;
        }
        if (!simulate) {
            energy -= recipe.energy() * count;
            loot.add(recipe.result(), count * recipe.result().getCount(), limit);
            lastFed = level.getGameTime();
            level.blockEvent(worldPosition, getBlockState().getBlock(), FLASH_EVENT, 0);
            level.playSound(null, worldPosition, SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 0.4f, 0.6f);
            setChanged();
        }
        return stack.copyWithCount(stack.getCount() - (int) count);
    }

    private void swallow(long each, long amount) {
        long gained = each * amount;
        if (gained <= 0) {
            return;
        }
        if (stage() >= HoleMath.DARK_MATTER_STAGE) {
            darkMatterProgress += gained;
            long made = darkMatterProgress / HoleMath.MASS_PER_DARK_MATTER;
            if (made > 0) {
                darkMatterProgress %= HoleMath.MASS_PER_DARK_MATTER;
                loot.addReserved(ModContent.DARK_MATTER.toStack(), made, HoleMath.lootLimit(ringTier()));
            }
        }
        // Ohne Haltering kann mehr da sein, als hineinpasst. Das bleibt erhalten, damit ein Ringtausch nichts kostet.
        mass = Math.max(mass, Math.min(massCapacity(), mass + gained));
        setChanged();
    }

    private void suckItems(ServerLevel server) {
        Vec3 center = Vec3.atBottomCenterOf(worldPosition).add(0, 1, 0);
        for (ItemEntity item : server.getEntitiesOfClass(ItemEntity.class, new AABB(worldPosition).inflate(SUCK_RADIUS),
                e -> !e.hasPickUpDelay() && (e.getItem().is(ModContent.FOOD) || transform(e.getItem()) != null))) {
            if (item.position().distanceTo(center) < SWALLOW_DISTANCE) {
                ItemStack rest = feed(item.getItem(), false);
                if (rest.isEmpty()) {
                    item.discard();
                } else {
                    item.setItem(rest.copy());
                }
            } else if (feed(item.getItem(), true).getCount() < item.getItem().getCount()) {
                item.setDeltaMovement(item.getDeltaMovement().scale(0.8).add(center.subtract(item.position()).normalize().scale(0.12)));
                item.hasImpulse = true;
            }
        }
    }

    private boolean isBetterRing(ItemStack stack) {
        return stack.getItem() instanceof UpgradeItem upgrade && upgrade.type == UpgradeType.RING && upgrade.tier > ringTier();
    }

    /** Passt der Gegenstand per Rechtsklick direkt hinein? Sonst öffnet sich das Menü. */
    public boolean accepts(ItemStack stack) {
        if (stack.is(ModContent.FOOD) || transform(stack) != null) {
            return feed(stack, true).getCount() < stack.getCount();
        }
        return isBetterRing(stack) || (stack.is(ModContent.SHADOW) || stack.getItem() instanceof UpgradeItem)
                && ItemHandlerHelper.insertItem(items, stack, true).getCount() < stack.getCount();
    }

    public ItemStack insertByHand(ItemStack stack) {
        if (stack.is(ModContent.FOOD) || transform(stack) != null) {
            return feed(stack, false);
        }
        if (isBetterRing(stack)) {
            // Ein besserer Ring tauscht den alten direkt aus.
            ItemStack old = items.getStackInSlot(FIRST_UPGRADE_SLOT);
            items.setStackInSlot(FIRST_UPGRADE_SLOT, stack.copyWithCount(1));
            if (!old.isEmpty() && level != null) {
                Block.popResource(level, worldPosition.above(), old);
            }
            return stack.copyWithCount(stack.getCount() - 1);
        }
        return ItemHandlerHelper.insertItem(items, stack, false);
    }

    // ---------------------------------------------------------------- Kollision

    /** Schatten der Art mit der nötigen Stufe auf einer Umlaufbahn? */
    public boolean hasShadow(ResourceLocation mob, int neededLevel) {
        for (int i = 0; i < HoleMath.MAX_ORBITS; i++) {
            ShadowData data = ShadowItem.data(items.getStackInSlot(i));
            if (data != null && data.mob().equals(mob) && data.level() >= neededLevel) {
                return true;
            }
        }
        return false;
    }

    public boolean canFuse(FusionRecipe recipe) {
        return stage() >= recipe.stage() && energy >= recipe.energy()
                && hasShadow(recipe.first(), recipe.level()) && hasShadow(recipe.second(), recipe.level());
    }

    /** Beide Schatten bleiben erhalten, nur der Strom ist weg. */
    public boolean fuse(Player player, FusionRecipe recipe) {
        if (level == null || level.isClientSide || !canFuse(recipe)) {
            return false;
        }
        energy -= recipe.energy();
        player.getInventory().placeItemBackInInventory(ShadowItem.of(recipe.result(), 0));
        level.blockEvent(worldPosition, getBlockState().getBlock(), FLASH_EVENT, 0);
        level.playSound(null, worldPosition, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.BLOCKS, 1, 0.7f);
        setChanged();
        sync();
        return true;
    }

    @Override
    public boolean triggerEvent(int id, int param) {
        if (id != FLASH_EVENT) {
            return super.triggerEvent(id, param);
        }
        if (level != null) {
            flashTime = level.getGameTime();
        }
        return true;
    }

    public void giveExperience(Player player) {
        for (int i = 0; i < LEVELS_PER_CLICK && experience > 0; i++) {
            int needed = Math.max(1, Mth.ceil(player.getXpNeededForNextLevel() * (1 - player.experienceProgress)));
            int given = (int) Math.min(needed, experience);
            player.giveExperiencePoints(given);
            experience -= given;
        }
        setChanged();
    }

    // ---------------------------------------------------------------- Spielerseite

    public void clientTick() {
        if (level == null) {
            return;
        }
        lastShownStage = shownStage;
        shownStage += (exactStage() - shownStage) * 0.04f;
        float volume = HoleConfig.VOLUME.get().floatValue();
        if (stage() > 0 && volume > 0 && level.getGameTime() % HUM_INTERVAL == 0) {
            level.playLocalSound(worldPosition, SoundEvents.BEACON_AMBIENT, SoundSource.BLOCKS, volume * (0.5f + 0.25f * stage()), 0.5f, false);
        }
    }

    /** Stufe mit Nachkommastellen, damit das Loch zwischen zwei Stufen sichtbar wächst. */
    private float exactStage() {
        int stage = stage();
        if (stage == 0) {
            return 0;
        }
        double from = HoleMath.threshold(stage);
        double to = stage < HoleMath.MAX_STAGE ? HoleMath.threshold(stage + 1) : from * 4;
        return stage + 0.9f * (float) Math.clamp((mass - from) / (to - from), 0, 1);
    }

    public float shownStage(float partialTick) {
        return Mth.lerp(partialTick, lastShownStage, shownStage);
    }

    /** Für das Bild im Menü und Tests: ohne langsames Wachsen sofort zeigen. */
    public void showImmediately() {
        shownStage = exactStage();
        lastShownStage = shownStage;
    }

    public long flashTime() {
        return flashTime;
    }

    public boolean feeding() {
        return feeding;
    }

    public boolean active(int orbit) {
        return (activeOrbits & 1 << orbit) != 0;
    }

    // ---------------------------------------------------------------- Werte

    public int ringTier() {
        return items.getStackInSlot(FIRST_UPGRADE_SLOT).getItem() instanceof UpgradeItem ring ? ring.tier : 1;
    }

    public int upgrades(UpgradeType type) {
        return Math.min(type.max, items.getStackInSlot(FIRST_UPGRADE_SLOT + type.ordinal()).getCount());
    }

    public int stage() {
        return HoleMath.stage(mass, ringTier());
    }

    public long mass() {
        return mass;
    }

    public long massCapacity() {
        return HoleMath.massCapacity(ringTier());
    }

    /** Setzt die Masse direkt, gedacht für Tests. */
    public void setMass(long value) {
        mass = Math.clamp(value, 0, massCapacity());
        setChanged();
    }

    /** Füllstand der Masse für Komparatoren von 0 bis 15. */
    int fillSignal() {
        return (int) Math.min(15, 15 * mass / massCapacity());
    }

    public long energy() {
        return energy;
    }

    public long energyCapacity() {
        return HoleMath.energyCapacity(ringTier());
    }

    /** Setzt den Strom direkt, gedacht für Tests. */
    public void setEnergy(long value) {
        energy = Math.clamp(value, 0, energyCapacity());
        setChanged();
    }

    public long experience() {
        return experience;
    }

    public int nearness() {
        return nearness;
    }

    public void setNearness(int value) {
        nearness = Math.clamp(value, 0, HoleMath.MAX_NEARNESS);
        setChanged();
    }

    public boolean autoOutput() {
        return autoOutput;
    }

    public void toggleAutoOutput() {
        autoOutput = !autoOutput;
        setChanged();
    }

    public Status status() {
        return status;
    }

    public double killRate() {
        return killRate;
    }

    public double energyRate() {
        return energyRate;
    }

    public int machineCount() {
        return machineCount;
    }

    public static int lensRadius(int stage) {
        return TimeLens.radius(stage);
    }

    public ItemStackHandler items() {
        return items;
    }

    public LootStore loot() {
        return loot;
    }

    public IItemHandler automationItems(@Nullable Direction side) {
        return side == Direction.UP ? mouth : lootOutput;
    }

    public IEnergyStorage energyInput() {
        return energyInput;
    }

    /** Füllt das Lager einer Sorte bis zum Rand, gedacht für Tests. */
    public void fillForTest(ItemStack stack) {
        loot.add(stack, Long.MAX_VALUE, HoleMath.lootLimit(ringTier()));
    }

    boolean isEmpty() {
        for (int i = 0; i < SLOTS; i++) {
            if (!items.getStackInSlot(i).isEmpty()) {
                return false;
            }
        }
        return mass == 0 && energy == 0 && experience == 0 && loot.isEmpty();
    }

    // ---------------------------------------------------------------- Menü, Speichern, Abgleich

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        sync();
        return new HoleMenu(id, inventory, this);
    }

    /** Das Menü auf der Spielerseite muss wissen, zu welchem Sockel es gehört. */
    @Override
    public void writeClientSideData(AbstractContainerMenu menu, RegistryFriendlyByteBuf buffer) {
        buffer.writeBlockPos(worldPosition);
    }

    private void syncIfNeeded(ServerLevel server) {
        boolean watched = false;
        for (ServerPlayer player : server.players()) {
            if (player.containerMenu instanceof HoleMenu menu && menu.hole == this) {
                watched = true;
                if (menu.sentLootVersion != loot.version()) {
                    menu.sentLootVersion = loot.version();
                    PacketDistributor.sendToPlayer(player, LootListPayload.of(menu.containerId, loot));
                }
            }
        }
        feeding = server.getGameTime() - lastFed < FEEDING_TICKS;
        int look = Objects.hash((int) (exactStage() * 50), activeOrbits, feeding, ringTier(), upgrades(UpgradeType.LENS), mobHash());
        int hash = watched
                ? Objects.hash(look, mass, energy, experience, nearness, autoOutput, status, (int) (killRate * 100), (int) energyRate, machineCount)
                : look;
        if (hash != lastSyncHash) {
            lastSyncHash = hash;
            sync();
        }
        int signal = fillSignal();
        if (signal != comparator) {
            comparator = signal;
            server.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        }
    }

    private int mobHash() {
        Object[] kinds = new Object[HoleMath.MAX_ORBITS];
        for (int i = 0; i < kinds.length; i++) {
            ShadowData data = ShadowItem.data(items.getStackInSlot(i));
            kinds[i] = data == null ? null : data.mob();
        }
        return Arrays.hashCode(kinds);
    }

    private void sync() {
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    private void saveBasics(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putLong("mass", mass);
        tag.putLong("energy", energy);
        tag.putLong("experience", experience);
        tag.putInt("nearness", nearness);
        tag.putBoolean("auto_output", autoOutput);
        tag.put("items", items.serializeNBT(registries));
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        saveBasics(tag, registries);
        tag.putLong("dark_matter", darkMatterProgress);
        long[] bits = Arrays.stream(pending).mapToLong(Double::doubleToLongBits).toArray();
        tag.putLongArray("pending", bits);
        tag.put("loot", loot.save(registries));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        mass = tag.getLong("mass");
        energy = tag.getLong("energy");
        experience = tag.getLong("experience");
        nearness = Math.clamp(tag.getInt("nearness"), 0, HoleMath.MAX_NEARNESS);
        autoOutput = !tag.contains("auto_output") || tag.getBoolean("auto_output");
        items.deserializeNBT(registries, tag.getCompound("items"));
        if (tag.contains("loot")) {
            darkMatterProgress = tag.getLong("dark_matter");
            long[] bits = tag.getLongArray("pending");
            for (int i = 0; i < Math.min(bits.length, pending.length); i++) {
                pending[i] = Double.longBitsToDouble(bits[i]);
            }
            loot.load(tag.getList("loot", Tag.TAG_COMPOUND), registries);
        }
        if (tag.contains("status")) {
            status = Status.values()[Math.clamp(tag.getInt("status"), 0, Status.values().length - 1)];
            activeOrbits = tag.getInt("active");
            feeding = tag.getBoolean("feeding");
            killRate = tag.getDouble("kill_rate");
            energyRate = tag.getDouble("energy_rate");
            machineCount = tag.getInt("machines");
        }
    }

    /** Die Beuteliste bleibt hier weg, sie geht nur an offene Menüs. */
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        saveBasics(tag, registries);
        tag.putInt("status", status.ordinal());
        tag.putInt("active", activeOrbits);
        tag.putBoolean("feeding", feeding);
        tag.putDouble("kill_rate", killRate);
        tag.putDouble("energy_rate", energyRate);
        tag.putInt("machines", machineCount);
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    public List<FusionRecipe> fusions() {
        return level == null ? List.of() : FusionRecipe.all(level.getRecipeManager());
    }
}
