package io.github.stanis360.sturmzucht.block;

import io.github.stanis360.sturmzucht.ModContent;
import io.github.stanis360.sturmzucht.StormConfig;
import io.github.stanis360.sturmzucht.item.UpgradeItem;
import io.github.stanis360.sturmzucht.item.UpgradeType;
import io.github.stanis360.sturmzucht.logic.StormMath;
import io.github.stanis360.sturmzucht.menu.KettleMenu;
import io.github.stanis360.sturmzucht.net.StrikePayload;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.fluids.FluidActionResult;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/** Herz der Mod: hält Wasser, Wärme und Staub, lässt den Sturm wachsen und verteilt seine Blitze auf die Masten. */
public final class KettleBlockEntity extends BlockEntity implements MenuProvider {
    public static final int WATER_SLOT = 0;
    public static final int FUEL_SLOT = 1;
    public static final int DUST_SLOT = 2;
    public static final int FIRST_UPGRADE_SLOT = 3;
    public static final int SLOTS = FIRST_UPGRADE_SLOT + UpgradeType.values().length;
    /** Masten zählen in diesem Umkreis, waagerecht und senkrecht. */
    public static final int RANGE = 16;

    private static final double GROWTH_PER_TICK = 0.005;
    private static final double SHRINK_PER_TICK = 0.05;
    private static final double STARVE_PER_TICK = 0.01;
    private static final int COIL_FE_PER_WARMTH = 20;
    /** So lange hält die Reserve der Heizspule. Zwischen zwei Blitzen eines kleinen Sturms vergehen bis zu 200 Ticks. */
    private static final int COIL_RESERVE_TICKS = 400;
    /** Zeit, um ein Sturmherz herauszunehmen und mit ihm das nächste zu bauen. */
    private static final int HEART_SWAP_TICKS = 1200;
    private static final int MAST_SEARCH_INTERVAL = 40;
    /** Nach dem Laden sind die Chunks der Masten oft noch nicht da, darum wird am Anfang öfter gesucht. */
    private static final int EAGER_SEARCH_TICKS = 100;
    private static final int STATS_INTERVAL = 100;
    private static final int SYNC_INTERVAL = 10;
    /** Mehr Blitze pro Sekunde zeigen wir nicht, der Strom zählt trotzdem voll. */
    private static final int VISIBLE_STRIKE_INTERVAL = 4;
    private static final int MAX_BOLTS = 12;

    public enum Status { NO_WATER, NO_HEAT, OFF, NO_MAST, STRAY, WEAK_MAST, FULL, GROWING, STABLE }

    /** Nur auf der Spielerseite: ein gerade sichtbarer Blitz. */
    public record Bolt(BlockPos target, boolean caught, long born, long seed) {}

    private int waterSetting = 50;
    private int heatSetting = 50;
    private double waterDebt;
    private double warmth;
    private int energy;
    private double size;
    private int dustTier;
    private double dustLeft;
    private double strikeProgress;
    private Status status = Status.NO_WATER;
    private int heartMissingTicks;
    private long lastTick = -1;
    private int age;

    private long madeEnergy;
    private int strikes;
    private int caughtStrikes;
    private boolean overload;
    private boolean shownOverload;
    private int shownOutput;
    private int shownCaught = 100;
    private int mastCount;

    private final List<BlockPos> masts = new ArrayList<>();
    private final EnergyPusher pusher = new EnergyPusher();
    private long lastVisibleStrike;
    private int lastSyncHash;
    private final List<Bolt> bolts = new ArrayList<>();

    private final FluidTank tank = new FluidTank(StormMath.waterCapacity(1), stack -> stack.is(FluidTags.WATER)) {
        /** Ohne Sturmherz kann mehr Wasser im Tank sein, als hineinpasst. Das Original meldet dann negative Mengen. */
        @Override
        public int fill(FluidStack resource, FluidAction action) {
            return getSpace() <= 0 ? 0 : super.fill(resource, action);
        }

        @Override
        protected void onContentsChanged() {
            setChanged();
        }
    };

    private final IFluidHandler waterInput = new IFluidHandler() {
        @Override
        public int getTanks() {
            return 1;
        }

        @Override
        public FluidStack getFluidInTank(int index) {
            return tank.getFluid();
        }

        @Override
        public int getTankCapacity(int index) {
            return tank.getCapacity();
        }

        @Override
        public boolean isFluidValid(int index, FluidStack stack) {
            return tank.isFluidValid(stack);
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            return tank.fill(resource, action);
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            return FluidStack.EMPTY;
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            return FluidStack.EMPTY;
        }
    };

    private final ItemStackHandler items = new ItemStackHandler(SLOTS) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return switch (slot) {
                case WATER_SLOT -> FluidUtil.getFluidContained(stack).filter(tank::isFluidValid).isPresent();
                case FUEL_SLOT -> stack.getBurnTime(null) > 0;
                case DUST_SLOT -> ModContent.dustTier(stack) > 0;
                default -> stack.getItem() instanceof UpgradeItem upgrade && upgrade.type.ordinal() == slot - FIRST_UPGRADE_SLOT;
            };
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot < FIRST_UPGRADE_SLOT ? 64 : UpgradeType.values()[slot - FIRST_UPGRADE_SLOT].max;
        }

        @Override
        protected void onContentsChanged(int slot) {
            itemsChanged();
        }
    };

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
            return items.insertItem(slot, stack, simulate);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            // Nur leere Eimer und Ähnliches dürfen wieder heraus.
            return items.isItemValid(slot, items.getStackInSlot(slot)) ? ItemStack.EMPTY : items.extractItem(slot, amount, simulate);
        }

        @Override
        public int getSlotLimit(int slot) {
            return items.getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return items.isItemValid(slot, stack);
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

    public KettleBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.KETTLE_ENTITY.get(), pos, state);
    }

    // ---------------------------------------------------------------- Ablauf

    public void serverTick() {
        if (!(level instanceof ServerLevel server)) {
            return;
        }
        long time = server.getGameTime();
        // Zeitbeschleuniger rufen den Kessel mehrmals pro Tick auf und würden den Strom vervielfachen.
        if (time == lastTick) {
            return;
        }
        lastTick = time;
        age = Math.min(age + 1, EAGER_SEARCH_TICKS);
        if ((time + (worldPosition.asLong() & 31)) % MAST_SEARCH_INTERVAL == 0 || masts.isEmpty() && age < EAGER_SEARCH_TICKS && time % 5 == 0) {
            findMasts(server);
        }
        takeWater(server);
        takeFuel();
        grow(server);
        strike(server, time);
        pusher.push(server, worldPosition, this);
        if (time % STATS_INTERVAL == 0) {
            refreshStats();
        }
        if (time % SYNC_INTERVAL == 0) {
            syncIfNeeded(server);
        }
    }

    private void takeWater(ServerLevel server) {
        ItemStack stack = items.getStackInSlot(WATER_SLOT);
        if (!stack.isEmpty() && tank.getSpace() >= FluidType.BUCKET_VOLUME) {
            FluidActionResult result = FluidUtil.tryEmptyContainer(stack, tank, tank.getSpace(), null, true);
            if (result.isSuccess()) {
                if (stack.getCount() == 1) {
                    items.setStackInSlot(WATER_SLOT, result.getResult());
                } else {
                    items.setStackInSlot(WATER_SLOT, stack.copyWithCount(stack.getCount() - 1));
                    drop(result.getResult());
                }
            }
        }
        if (server.getGameTime() % 20 == 0 && server.isRainingAt(worldPosition.above())) {
            tank.fill(new FluidStack(Fluids.WATER, 100), IFluidHandler.FluidAction.EXECUTE);
        }
    }

    private void takeFuel() {
        if (warmth >= warmthCapacity() / 4.0) {
            return;
        }
        ItemStack fuel = items.getStackInSlot(FUEL_SLOT);
        int gain = fuel.isEmpty() ? 0 : fuel.getBurnTime(null);
        if (gain <= 0) {
            return;
        }
        // Sehr heißer Brennstoff wird auch angenommen, wenn ein Teil verpufft, sonst bliebe er ewig liegen.
        warmth = Math.min(warmthCapacity(), warmth + gain);
        ItemStack remainder = fuel.getCraftingRemainingItem();
        if (fuel.getCount() == 1) {
            items.setStackInSlot(FUEL_SLOT, remainder);
        } else {
            items.setStackInSlot(FUEL_SLOT, fuel.copyWithCount(fuel.getCount() - 1));
            drop(remainder);
        }
        setChanged();
    }

    private void grow(ServerLevel server) {
        double target = StormMath.targetSize(tier(), waterSetting, heatSetting);
        heartMissingTicks = size > tier() * StormMath.SIZE_PER_STAGE ? heartMissingTicks + 1 : 0;
        if (target <= 0 && size <= 0) {
            status = Status.OFF;
            return;
        }
        double upkeep = StormMath.upkeep(size, upgrades(UpgradeType.SAVING)) * StormConfig.UPKEEP.get();
        boolean hasWater = tank.getFluidAmount() >= waterDebt + upkeep;
        boolean hasHeat = useHeat(upkeep, server.getBlockState(worldPosition.below()), !hasWater);
        if (hasWater && hasHeat) {
            waterDebt += upkeep;
            int whole = (int) waterDebt;
            waterDebt -= whole;
            tank.drain(whole, IFluidHandler.FluidAction.EXECUTE);
            double growth = GROWTH_PER_TICK * StormConfig.GROWTH_SPEED.get();
            if (size < target) {
                size = Math.min(target, size + growth);
            } else if (!waitsForHeart()) {
                size = Math.max(target, size - SHRINK_PER_TICK);
            }
            useDust();
        } else {
            size = Math.max(0, size - STARVE_PER_TICK);
            if (size >= StormMath.MIN_STRIKE_SIZE) {
                useDust();
            }
        }
        setChanged();
        if (!hasWater) {
            status = Status.NO_WATER;
        } else if (!hasHeat) {
            status = Status.NO_HEAT;
        } else if (masts.isEmpty()) {
            status = Status.NO_MAST;
        } else if (shownCaught < 95) {
            status = Status.STRAY;
        } else if (shownOverload) {
            status = Status.WEAK_MAST;
        } else if (energy >= energyCapacity()) {
            status = Status.FULL;
        } else {
            status = size < target ? Status.GROWING : Status.STABLE;
        }
    }

    /** Das nächste Sturmherz braucht das alte als Zutat. Solange es fehlt, wartet der Sturm eine Weile mit dem Schrumpfen. */
    private boolean waitsForHeart() {
        return heartMissingTicks > 0 && heartMissingTicks <= HEART_SWAP_TICKS
                && size <= StormMath.targetSize(StormMath.MAX_TIER, waterSetting, heatSetting);
    }

    /** Erst die heiße Stelle unter dem Kessel, dann Brennstoff, dann mit Heizspule der eigene Strom. */
    private boolean useHeat(double needed, BlockState below, boolean simulate) {
        double rest = Math.max(0, needed - heatFrom(below));
        if (warmth >= rest) {
            warmth -= simulate ? 0 : rest;
            return true;
        }
        int cost = (int) Math.ceil(rest * COIL_FE_PER_WARMTH);
        if (upgrades(UpgradeType.COIL) > 0 && energy >= cost) {
            if (!simulate) {
                takeEnergy(cost);
            }
            return true;
        }
        return false;
    }

    /** Wärme pro Tick. Lava reicht dauerhaft bis zum Gewitter, eine Magmaplatte für das Wölkchen. */
    public static double heatFrom(BlockState below) {
        if (below.getFluidState().is(FluidTags.LAVA)) {
            return 1;
        }
        if (below.is(Blocks.MAGMA_BLOCK)) {
            return 0.5;
        }
        boolean burning = below.is(BlockTags.FIRE) || CampfireBlock.isLitCampfire(below);
        return burning ? 0.3 : 0;
    }

    private void useDust() {
        int offered = ModContent.dustTier(items.getStackInSlot(DUST_SLOT));
        // Besserer Staub wirkt sofort, der Rest vom alten verfällt.
        if (dustLeft <= 0 || offered > dustTier) {
            dustTier = offered;
            if (offered == 0) {
                return;
            }
            items.extractItem(DUST_SLOT, 1, false);
            dustLeft = Math.min(dustLeft, 0) + 1;
        }
        dustLeft -= StormMath.dustPerTick(size, upgrades(UpgradeType.SAVING)) * StormConfig.UPKEEP.get();
    }

    // ---------------------------------------------------------------- Blitze

    private void strike(ServerLevel server, long time) {
        if (size < StormMath.MIN_STRIKE_SIZE) {
            return;
        }
        double perTick = StormMath.strikesPerSecond(size, waterSetting, heatSetting, upgrades(UpgradeType.SPEED)) / 20;
        strikeProgress = Math.min(strikeProgress + perTick, 2);
        while (strikeProgress >= 1) {
            strikeProgress -= 1;
            double power = StormMath.energyPerTick(size, dustTier, upgrades(UpgradeType.POWER), upgrades(UpgradeType.SPEED))
                    * StormConfig.ENERGY.get() / perTick;
            MastBlockEntity mast = pickMast(server, time, power);
            strikes++;
            boolean visible = time - lastVisibleStrike >= VISIBLE_STRIKE_INTERVAL;
            if (mast != null) {
                caughtStrikes++;
                mast.strike(time);
                int caught = (int) Math.min(power, mast.tier().maxPerStrike);
                overload |= caught < power * 0.99;
                madeEnergy += caught;
                // Ohne Sturmherz kann mehr gespeichert sein, als hineinpasst. Das bleibt erhalten.
                energy = (int) Math.max(energy, Math.min(energyCapacity(), (long) energy + caught));
                if (visible) {
                    show(server, mast.getBlockPos(), true);
                }
            } else if (visible) {
                BlockPos hit = strayTarget(server);
                show(server, hit, false);
                hurt(server, hit);
            }
            if (visible) {
                lastVisibleStrike = time;
            }
        }
    }

    /** Der schwächste Mast, der den Blitz ganz aushält, sonst der stärkste freie. So bleiben die guten frei. */
    @Nullable
    private MastBlockEntity pickMast(ServerLevel server, long time, double power) {
        MastBlockEntity best = null;
        for (BlockPos pos : masts) {
            if (!server.isLoaded(pos) || !(server.getBlockEntity(pos) instanceof MastBlockEntity mast)
                    || !mast.belongsTo(this) || !mast.ready(time)) {
                continue;
            }
            if (best == null) {
                best = mast;
                continue;
            }
            int limit = mast.tier().maxPerStrike;
            int bestLimit = best.tier().maxPerStrike;
            if (bestLimit < power ? limit > bestLimit : limit >= power && limit < bestLimit) {
                best = mast;
            }
        }
        return best;
    }

    private BlockPos strayTarget(ServerLevel server) {
        double angle = server.random.nextDouble() * Math.PI * 2;
        double distance = 3 + server.random.nextDouble() * 7;
        BlockPos column = worldPosition.offset((int) (Math.cos(angle) * distance), 0, (int) (Math.sin(angle) * distance));
        if (!server.isLoaded(column)) {
            return worldPosition.above();
        }
        int y = server.getHeight(Heightmap.Types.MOTION_BLOCKING, column.getX(), column.getZ());
        // Neben der Insel ist nur Leere, dort verschwindet der Blitz ein Stück unter dem Kessel.
        return column.atY(Math.clamp(y, worldPosition.getY() - 12, worldPosition.getY() + StormConfig.STORM_HEIGHT.get() - 4));
    }

    private static void hurt(ServerLevel server, BlockPos hit) {
        if (!StormConfig.STRAY_DAMAGE.get()) {
            return;
        }
        for (LivingEntity entity : server.getEntitiesOfClass(LivingEntity.class, new AABB(hit).inflate(1.5))) {
            if (entity instanceof Player || entity instanceof Enemy) {
                entity.hurt(server.damageSources().lightningBolt(), 4);
            }
        }
    }

    private void show(ServerLevel server, BlockPos target, boolean caught) {
        PacketDistributor.sendToPlayersTrackingChunk(server, new ChunkPos(worldPosition), new StrikePayload(worldPosition, target, caught));
    }

    private void findMasts(ServerLevel server) {
        masts.clear();
        for (int x = (worldPosition.getX() - RANGE) >> 4; x <= (worldPosition.getX() + RANGE) >> 4; x++) {
            for (int z = (worldPosition.getZ() - RANGE) >> 4; z <= (worldPosition.getZ() + RANGE) >> 4; z++) {
                LevelChunk chunk = server.getChunkSource().getChunkNow(x, z);
                if (chunk == null) {
                    continue;
                }
                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    if (be instanceof MastBlockEntity mast && inRange(worldPosition, mast.getBlockPos()) && mast.claim(this)) {
                        masts.add(mast.getBlockPos());
                    }
                }
            }
        }
        mastCount = masts.size();
    }

    static boolean inRange(BlockPos kettle, BlockPos mast) {
        return Math.abs(mast.getX() - kettle.getX()) <= RANGE && Math.abs(mast.getZ() - kettle.getZ()) <= RANGE
                && Math.abs(mast.getY() - kettle.getY()) <= RANGE;
    }

    private void refreshStats() {
        shownOutput = (int) Math.min(Integer.MAX_VALUE, (shownOutput + madeEnergy / STATS_INTERVAL) / 2);
        if (strikes > 0) {
            shownCaught = (shownCaught + 100 * caughtStrikes / strikes) / 2;
        } else {
            shownCaught = 100;
        }
        // Das Mitteln soll nicht ewig knapp unter dem echten Wert hängen bleiben.
        if (strikes > 0 && strikes == caughtStrikes && shownCaught >= 90) {
            shownCaught = 100;
        }
        // Kleine Stürme blitzen seltener als einmal pro Messung, dann gilt die letzte weiter.
        if (strikes > 0) {
            shownOverload = overload;
        }
        overload = false;
        madeEnergy = 0;
        strikes = 0;
        caughtStrikes = 0;
    }

    /** Auf der Spielerseite: merkt sich den Blitz fürs Zeichnen. */
    public boolean addBolt(BlockPos target, boolean caught) {
        if (level == null || !level.isClientSide) {
            return false;
        }
        bolts.removeIf(bolt -> level.getGameTime() - bolt.born() > 10);
        if (bolts.size() >= MAX_BOLTS) {
            return false;
        }
        bolts.add(new Bolt(target, caught, level.getGameTime(), level.random.nextLong()));
        return true;
    }

    public List<Bolt> bolts() {
        return bolts;
    }

    // ---------------------------------------------------------------- Werte

    public void setSettings(int water, int heat) {
        waterSetting = Math.clamp(water, 0, StormMath.MAX_SETTING);
        heatSetting = Math.clamp(heat, 0, StormMath.MAX_SETTING);
        overload = false;
        shownOverload = false;
        setChanged();
    }

    /** Auch das Menü meldet sich hier, weil es Stapel an der Kiste vorbei auffüllt. */
    public void itemsChanged() {
        tank.setCapacity(StormMath.waterCapacity(tier()));
        setChanged();
    }

    /** Strom, der nach außen darf. Mit Heizspule bleibt eine kleine Reserve, sonst geht der Sturm an gierigen Leitungen ein. */
    int availableEnergy() {
        if (upgrades(UpgradeType.COIL) == 0) {
            return energy;
        }
        double perTick = StormMath.upkeep(size, upgrades(UpgradeType.SAVING)) * StormConfig.UPKEEP.get() * COIL_FE_PER_WARMTH;
        int reserve = (int) Math.min(energyCapacity() / 2.0, Math.ceil(perTick) * COIL_RESERVE_TICKS);
        return Math.max(0, energy - reserve);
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

    public int stage() {
        return StormMath.stage(size);
    }

    public double size() {
        return size;
    }

    /** Setzt die Sturmgröße direkt, gedacht für Tests. */
    public void setSize(double newSize) {
        size = Math.clamp(newSize, 0, StormMath.MAX_SIZE);
        setChanged();
    }

    public int waterSetting() {
        return waterSetting;
    }

    public int heatSetting() {
        return heatSetting;
    }

    public int water() {
        return tank.getFluidAmount();
    }

    public int waterCapacity() {
        return tank.getCapacity();
    }

    public int warmth() {
        return (int) warmth;
    }

    public int warmthCapacity() {
        return StormMath.warmthCapacity(tier());
    }

    public int energy() {
        return energy;
    }

    public int energyCapacity() {
        return StormMath.energyCapacity(tier());
    }

    public int dust() {
        return dustTier;
    }

    public int output() {
        return shownOutput;
    }

    public int caughtPercent() {
        return shownCaught;
    }

    public int mastCount() {
        return mastCount;
    }

    public Status status() {
        return status;
    }

    public ItemStackHandler items() {
        return items;
    }

    public IItemHandler automationItems() {
        return automation;
    }

    public IFluidHandler waterInput() {
        return waterInput;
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
        return new KettleMenu(id, inventory, this);
    }

    public void dropContents() {
        for (int i = 0; i < SLOTS; i++) {
            drop(items.getStackInSlot(i));
        }
    }

    private void drop(ItemStack stack) {
        if (!stack.isEmpty() && level != null) {
            Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY() + 1, worldPosition.getZ(), stack);
        }
    }

    /** Ohne offenes Menü reicht die Sturmgröße, die ändert sich nur langsam. */
    private void syncIfNeeded(ServerLevel server) {
        boolean watched = server.players().stream()
                .anyMatch(p -> p.containerMenu instanceof KettleMenu menu && menu.kettle == this);
        int hash = watched
                ? Objects.hash(size, tank.getFluidAmount(), (int) warmth, energy, status, shownOutput, shownCaught, mastCount, dustTier, tier(),
                        waterSetting, heatSetting)
                : Objects.hash((int) (size * 4), tier(), waterSetting, heatSetting);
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
        tag.putInt("water_setting", waterSetting);
        tag.putInt("heat_setting", heatSetting);
        tag.putInt("water", tank.getFluidAmount());
        tag.putDouble("warmth", warmth);
        tag.putInt("energy", energy);
        tag.putDouble("size", size);
        tag.putInt("dust_tier", dustTier);
        tag.putDouble("dust_left", dustLeft);
        tag.putInt("heart_missing", heartMissingTicks);
        tag.putInt("output", shownOutput);
        tag.putInt("caught", shownCaught);
        tag.put("items", items.serializeNBT(registries));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        waterSetting = tag.getInt("water_setting");
        heatSetting = tag.getInt("heat_setting");
        warmth = tag.getDouble("warmth");
        energy = tag.getInt("energy");
        size = tag.getDouble("size");
        dustTier = Math.clamp(tag.getInt("dust_tier"), 0, StormMath.maxDust());
        dustLeft = tag.getDouble("dust_left");
        heartMissingTicks = tag.getInt("heart_missing");
        shownOutput = tag.getInt("output");
        shownCaught = tag.getInt("caught");
        items.deserializeNBT(registries, tag.getCompound("items"));
        tank.setCapacity(StormMath.waterCapacity(tier()));
        int water = tag.getInt("water");
        tank.setFluid(water > 0 ? new FluidStack(Fluids.WATER, water) : FluidStack.EMPTY);
        if (tag.contains("status")) {
            status = Status.values()[Math.clamp(tag.getInt("status"), 0, Status.values().length - 1)];
            mastCount = tag.getInt("masts");
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = saveWithoutMetadata(registries);
        tag.putInt("status", status.ordinal());
        tag.putInt("masts", mastCount);
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
