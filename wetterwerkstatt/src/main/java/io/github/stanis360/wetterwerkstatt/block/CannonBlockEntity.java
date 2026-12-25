package io.github.stanis360.wetterwerkstatt.block;

import io.github.stanis360.wetterwerkstatt.ModContent;
import io.github.stanis360.wetterwerkstatt.entity.BottleEntity;
import io.github.stanis360.wetterwerkstatt.item.BottleItem;
import io.github.stanis360.wetterwerkstatt.logic.WeatherMath;
import io.github.stanis360.wetterwerkstatt.menu.CannonMenu;
import io.github.stanis360.wetterwerkstatt.world.Milestones;
import io.github.stanis360.wetterwerkstatt.world.WeatherCell;
import io.github.stanis360.wetterwerkstatt.world.WeatherMap;
import io.github.stanis360.wetterwerkstatt.world.Weathers;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.IItemHandlerModifiable;

/** Schießt Wetterflaschen in den Himmel, von Hand oder der Reihe nach von selbst. */
public final class CannonBlockEntity extends SyncedBlockEntity implements MenuProvider {
    public static final int STEPS = 9;
    public static final int RANGE = STEPS;
    public static final int DURATION = STEPS + 1;
    public static final int SAVING = STEPS + 2;
    public static final int SLOTS = STEPS + 3;
    private static final int COOLDOWN = 40;
    /** So kurz vor dem Ende kommt schon der nächste Schuss, damit der Himmel nie leer ist. */
    private static final int HANDOVER = 40;

    public enum Status { NO_SKY, EMPTY, READY, WAITING, PAUSED, ACTIVE }

    private final Store items = new Store(SLOTS) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            if (slot >= STEPS) {
                return stack.is(upgrade(slot));
            }
            ItemStack wanted = plan.get(slot);
            return stack.getItem() instanceof BottleItem && (wanted.isEmpty() || ItemStack.isSameItemSameComponents(wanted, stack));
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot >= STEPS ? WeatherMath.MAX_UPGRADES : super.getSlotLimit(slot);
        }

        @Override
        protected void onContentsChanged(int slot) {
            super.onContentsChanged(slot);
            if (slot < STEPS && !getStackInSlot(slot).isEmpty() && plan.get(slot).isEmpty()) {
                plan.set(slot, getStackInSlot(slot).copyWithCount(1));
            }
        }
    };
    /** Welche Sorte in welchen Platz gehört. Bleibt stehen, wenn der Platz leer wird, damit Rohre richtig nachfüllen. */
    private final NonNullList<ItemStack> plan = NonNullList.withSize(STEPS, ItemStack.EMPTY);
    private boolean automatic;
    private int next;
    private int cooldown;
    /** So viele Schritte ist die Reichweite kleiner gestellt, als sie sein könnte. */
    private int narrowed;
    private int lastSignal;
    private int shots;
    private int recoil;

    private final IItemHandler automation = new IItemHandler() {
        @Override
        public int getSlots() {
            return STEPS;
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
            return ItemStack.EMPTY;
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

    public CannonBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.CANNON_ENTITY.get(), pos, state);
    }

    public static Item upgrade(int slot) {
        return switch (slot) {
            case RANGE -> ModContent.RANGE_UPGRADE.get();
            case DURATION -> ModContent.DURATION_UPGRADE.get();
            default -> ModContent.SAVING_UPGRADE.get();
        };
    }

    public IItemHandler automation() {
        return automation;
    }

    public IItemHandlerModifiable items() {
        return items;
    }

    public ItemStack planned(int slot) {
        return plan.get(slot);
    }

    private int count(int slot) {
        return Math.min(WeatherMath.MAX_UPGRADES, items.getStackInSlot(slot).getCount());
    }

    public int maxRadius() {
        return WeatherMath.cannonRadius(count(RANGE));
    }

    public int radius() {
        return Math.max(WeatherMath.MIN_RADIUS, maxRadius() - narrowed * WeatherMath.RADIUS_STEP);
    }

    public int duration() {
        return WeatherMath.cannonTicks(count(DURATION));
    }

    public double saving() {
        return WeatherMath.saving(count(SAVING));
    }

    public boolean automatic() {
        return automatic;
    }

    /** Das Wetter, das gerade über der Kanone hängt. */
    @Nullable
    public WeatherCell current() {
        return level == null ? null : Weathers.at(level, worldPosition);
    }

    public Status status() {
        if (level == null || !level.canSeeSky(worldPosition.above())) {
            return Status.NO_SKY;
        }
        if (automatic && level.hasNeighborSignal(worldPosition)) {
            return Status.PAUSED;
        }
        if (current() != null) {
            return Status.ACTIVE;
        }
        if (nextStep() < 0) {
            return Status.EMPTY;
        }
        return automatic ? Status.WAITING : Status.READY;
    }

    /** Der nächste gefüllte Platz, leere werden übersprungen. */
    public int nextStep() {
        for (int i = 0; i < STEPS; i++) {
            int slot = (next + i) % STEPS;
            if (!items.getStackInSlot(slot).isEmpty()) {
                return slot;
            }
        }
        return -1;
    }

    void serverTick() {
        if (!firstThisTick() || !(level instanceof ServerLevel server)) {
            return;
        }
        if (cooldown > 0) {
            cooldown--;
        } else if (automatic && lastTick % 10 == 0 && !level.hasNeighborSignal(worldPosition)) {
            WeatherCell cell = current();
            if (cell == null || cell.left(lastTick) <= HANDOVER) {
                shoot();
            }
        }
        if (lastTick % 20 == 0 && signal() != lastSignal) {
            lastSignal = signal();
            server.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        }
        syncIfNeeded();
    }

    /** Komparator: 15 heißt frisch, 0 heißt kein Wetter. */
    int signal() {
        WeatherCell cell = current();
        return cell == null || level == null ? 0 : Math.clamp(1 + 14L * cell.left(level.getGameTime()) / Math.max(1, cell.end() - cell.start()), 1, 15);
    }

    public boolean shoot() {
        int slot = nextStep();
        if (slot < 0 || cooldown > 0 || !(level instanceof ServerLevel server) || !server.canSeeSky(worldPosition.above())) {
            return false;
        }
        ItemStack bottle = items.getStackInSlot(slot).copyWithCount(1);
        if (server.random.nextDouble() >= saving()) {
            items.extractItem(slot, 1, false);
        }
        next = (slot + 1) % STEPS;
        cooldown = COOLDOWN;
        shots++;
        server.addFreshEntity(new BottleEntity(server, worldPosition, bottle, radius(), duration()));
        double x = worldPosition.getX() + 0.5;
        double z = worldPosition.getZ() + 0.5;
        server.sendParticles(ParticleTypes.CLOUD, x, worldPosition.getY() + 1.4, z, 24, 0.15, 0.1, 0.15, 0.08);
        server.playSound(null, worldPosition, SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.BLOCKS, 2, 0.6f);
        Milestones.reach(server, worldPosition, "cannon");
        changed();
        return true;
    }

    // ---------------------------------------------------------------- Knöpfe

    public void toggleAutomatic() {
        automatic = !automatic;
        changed();
    }

    public void changeRadius(int steps) {
        int most = (maxRadius() - WeatherMath.MIN_RADIUS) / WeatherMath.RADIUS_STEP;
        narrowed = Math.clamp(Math.min(narrowed, most) - steps, 0, most);
        changed();
    }

    /** Vergisst die gemerkten Sorten leerer Plätze. */
    public void forgetPlan() {
        for (int slot = 0; slot < STEPS; slot++) {
            ItemStack here = items.getStackInSlot(slot);
            plan.set(slot, here.isEmpty() ? ItemStack.EMPTY : here.copyWithCount(1));
        }
        changed();
    }

    public void stopWeather() {
        WeatherCell cell = current();
        if (cell != null && level instanceof ServerLevel server) {
            WeatherMap.of(server).end(cell);
            automatic = false;
            changed();
        }
    }

    // ---------------------------------------------------------------- Fürs Zeichnen

    void clientTick() {
        if (recoil > 0) {
            recoil--;
        }
    }

    /** Rückstoß von 1 (gerade geschossen) bis 0. */
    public float recoil(float partialTick) {
        return Math.max(0, recoil - partialTick) / 10;
    }

    // ---------------------------------------------------------------- Menü und Speichern

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new CannonMenu(id, inventory, this);
    }

    @Override
    void dropContents() {
        drop(items);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("items", items.serializeNBT(registries));
        ListTag steps = new ListTag();
        plan.forEach(stack -> steps.add(stack.saveOptional(registries)));
        tag.put("plan", steps);
        tag.putBoolean("automatic", automatic);
        tag.putInt("next", next);
        tag.putInt("cooldown", cooldown);
        tag.putInt("narrowed", narrowed);
        tag.putInt("shots", shots);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items.load(registries, tag.getCompound("items"));
        ListTag steps = tag.getList("plan", Tag.TAG_COMPOUND);
        for (int slot = 0; slot < STEPS; slot++) {
            plan.set(slot, slot < steps.size() ? ItemStack.parseOptional(registries, steps.getCompound(slot)) : ItemStack.EMPTY);
        }
        automatic = tag.getBoolean("automatic");
        next = Math.floorMod(tag.getInt("next"), STEPS);
        cooldown = tag.getInt("cooldown");
        narrowed = tag.getInt("narrowed");
        if (level != null && level.isClientSide && tag.getInt("shots") > shots) {
            recoil = 10;
        }
        shots = tag.getInt("shots");
    }
}
