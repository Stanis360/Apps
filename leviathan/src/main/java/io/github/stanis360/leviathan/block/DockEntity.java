package io.github.stanis360.leviathan.block;

import io.github.stanis360.leviathan.LevConfig;
import io.github.stanis360.leviathan.ModContent;
import io.github.stanis360.leviathan.body.Body;
import io.github.stanis360.leviathan.data.Bait;
import io.github.stanis360.leviathan.data.Creature;
import io.github.stanis360.leviathan.data.SpeciesOres;
import io.github.stanis360.leviathan.entity.LeviathanEntity;
import io.github.stanis360.leviathan.item.PearlItem;
import io.github.stanis360.leviathan.item.UpgradeItem;
import io.github.stanis360.leviathan.item.UpgradeType;
import io.github.stanis360.leviathan.logic.LevMath;
import io.github.stanis360.leviathan.menu.DockMenu;
import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Liegeplatz für einen zahmen Leviathan. Er frisst, wächst und liefert Erz, und man kann auf ihm reiten. */
public final class DockEntity extends MachineEntity {
    public static final int PEARL_SLOT = 0;
    public static final int FOOD_SLOT = 1;
    public static final int FOOD_SLOTS = 3;
    public static final int BRUSH_SLOT = 4;
    public static final int FEEDER_SLOT = 5;
    public static final int SLOTS = 6;
    public static final int MAX_GAP = 32;
    public static final int MAX_HEIGHT = 48;
    private static final double HERD_RANGE = 128;
    private static final double RESCUE_RANGE = 160;
    /** So viel schneller frisst er, solange er noch wachsen kann. */
    private static final double GROWING_APPETITE = 5;

    private int gap = 2;
    private int height;
    private int turn;
    /** Gefressen, aber noch nicht verdaut. */
    private double belly;
    private double pending;
    private boolean hungry = true;
    private int herd;
    private double rate;
    @Nullable
    private LeviathanEntity body;

    public DockEntity(BlockPos pos, BlockState state) {
        super(ModContent.DOCK_ENTITY.get(), pos, state, SLOTS);
    }

    @Override
    public boolean fits(int slot, ItemStack stack) {
        return switch (slot) {
            case PEARL_SLOT -> PearlItem.creature(stack) != null;
            case BRUSH_SLOT -> stack.getItem() instanceof UpgradeItem upgrade && upgrade.type == UpgradeType.BRUSH;
            case FEEDER_SLOT -> stack.getItem() instanceof UpgradeItem upgrade && upgrade.type == UpgradeType.FEEDER;
            default -> Bait.taste(stack) != null;
        };
    }

    @Override
    protected boolean acceptsFromPipe(int slot, ItemStack stack) {
        return slot >= FOOD_SLOT && slot < FOOD_SLOT + FOOD_SLOTS && fits(slot, stack);
    }

    @Override
    public int slotLimit(int slot) {
        return switch (slot) {
            case PEARL_SLOT -> 1;
            case BRUSH_SLOT -> UpgradeType.BRUSH.max;
            case FEEDER_SLOT -> UpgradeType.FEEDER.max;
            default -> 64;
        };
    }

    @Override
    protected int upgradeSlot(UpgradeType type) {
        return type == UpgradeType.BRUSH ? BRUSH_SLOT : type == UpgradeType.FEEDER ? FEEDER_SLOT : -1;
    }

    @Override
    protected void slotChanged(int slot) {
        if (slot == PEARL_SLOT && level instanceof ServerLevel server) {
            Creature creature = creature();
            if (creature != null) {
                award(server, "docked");
                if (creature.hybrid()) {
                    award(server, "hybrid");
                }
            }
            sync();
        }
    }

    @Nullable
    public Creature creature() {
        return PearlItem.creature(items.getStackInSlot(PEARL_SLOT));
    }

    private void setCreature(Creature creature) {
        ItemStack pearl = items.getStackInSlot(PEARL_SLOT).copy();
        pearl.set(ModContent.CREATURE.get(), creature);
        items.setStackInSlot(PEARL_SLOT, pearl);
    }

    // ---------------------------------------------------------------- Ablauf

    @Override
    protected void tick(ServerLevel server, long time) {
        Creature creature = creature();
        if (creature == null) {
            rate = 0;
            if (body != null) {
                body.bringAshore();
                body.discard();
                body = null;
            }
            return;
        }
        if (time % 100 == 0 || rate == 0) {
            int mask = 0;
            for (DockEntity other : MachineIndex.near(server, worldPosition, HERD_RANGE, DockEntity.class)) {
                Creature neighbour = other.creature();
                mask |= neighbour == null ? 0 : neighbour.species().bit();
            }
            herd = Integer.bitCount(mask & ~creature.species().bit());
        }
        if (time % 20 == 0) {
            live(server, creature);
        }
        keepBody(server, Objects.requireNonNull(creature()));
        if (time % 5 == 0) {
            rescue(server);
        }
    }

    /** Eine Sekunde Leben: fressen, wachsen, Erz tragen. */
    private void live(ServerLevel server, Creature creature) {
        int zone = creature.species().zone;
        double appetite = LevMath.appetite(zone, creature.level(), creature.thrift(), upgrades(UpgradeType.FEEDER)) * LevConfig.FOOD.get();
        double meal = creature.level() < LevMath.MAX_LEVEL ? appetite * GROWING_APPETITE : appetite;
        double gained = 0;
        for (int i = 0; i < FOOD_SLOTS && belly < meal; i++) {
            int slot = FOOD_SLOT + i;
            ItemStack food = items.getStackInSlot(slot);
            if (food.isEmpty()) {
                continue;
            }
            int value = Bait.value(food);
            int pieces = Math.min(food.getCount(), (int) Math.ceil((meal - belly) / value));
            boolean favourite = Bait.taste(food) == creature.species().taste;
            items.extractItem(slot, pieces, false);
            belly += pieces * value;
            // Vom Lieblingsfutter wächst er doppelt so schnell.
            gained += pieces * value * (favourite ? 2 : 1);
        }
        hungry = belly < appetite;
        belly = Math.max(0, belly - meal);
        if (gained > 0 && creature.level() < LevMath.MAX_LEVEL) {
            grow(server, creature, gained);
        }
        rate = LevMath.dockRate(zone, creature.level(), creature.rich(), creature.molts(), upgrades(UpgradeType.BRUSH), herd) * LevConfig.YIELD.get()
                * (hungry ? LevMath.HUNGRY : 1);
        pending += rate;
        long whole = (long) pending;
        if (whole > 0) {
            pending -= whole;
            shed(server, creature, whole);
        }
        setChanged();
    }

    private void grow(ServerLevel server, Creature creature, double food) {
        Creature grown = creature.fed(food);
        setCreature(grown);
        if (grown.level() > creature.level() && body != null) {
            server.playSound(null, body.getX(), body.getY(), body.getZ(), ModContent.SONG.get(), SoundSource.NEUTRAL, 1.5f, CraneEntity.songPitch(creature.species()));
            server.sendParticles(ParticleTypes.HAPPY_VILLAGER, body.getX(), body.getY() + 1, body.getZ(), 40, 3, 1, 3, 0.1);
        }
    }

    private void shed(ServerLevel server, Creature creature, long amount) {
        ItemStack tool = CraneEntity.tool(server, 0);
        SpeciesOres.pick(SpeciesOres.INSTANCE.of(creature.lineage(), LevMath.MAX_TIER), amount, server.random)
                .forEach((block, count) -> SpeciesOres.drops(server, worldPosition, block, count, tool, this::store));
    }

    /** Häutung: zurück auf Stufe 1, dafür dauerhaft stärker, dazu Urschuppen und ein Berg Erz. */
    public void molt() {
        Creature creature = creature();
        if (!(level instanceof ServerLevel server) || creature == null || !creature.canMolt()) {
            return;
        }
        shed(server, creature, (long) LevMath.moltOres(rate));
        store(ModContent.ELDER_SCALE.toStack(), LevMath.elderScales(creature.molts()));
        store(ModContent.GLOW_SCALE.toStack(), 16L * creature.species().zone);
        setCreature(creature.molted());
        if (body != null) {
            Body shape = body.species().body();
            double spread = shape.length() * body.voxel() * 0.25;
            server.sendParticles(ParticleTypes.END_ROD, body.getX(), body.getY(), body.getZ(), 400, spread, spread * 0.4, spread, 0.25);
            server.sendParticles(ParticleTypes.FLASH, body.getX(), body.getY(), body.getZ(), 3, 1, 1, 1, 0);
            server.playSound(null, body.getX(), body.getY(), body.getZ(), ModContent.SONG.get(), SoundSource.NEUTRAL, 4, 0.7f);
            server.playSound(null, body.getX(), body.getY(), body.getZ(), SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.NEUTRAL, 4, 0.5f);
        }
        award(server, "molt");
        sync();
    }

    // ---------------------------------------------------------------- Der Körper am Liegeplatz

    public boolean owns(LeviathanEntity entity) {
        if (body == entity) {
            return true;
        }
        // Nach einem weiten Ausritt wurde das Dock neu geladen. Dann gilt der Leviathan mit dem Reiter.
        if (entity.isVehicle() && creature() != null && creature().species() == entity.species()) {
            if (body != null) {
                body.discard();
            }
            body = entity;
            return true;
        }
        return false;
    }

    private void keepBody(ServerLevel server, Creature creature) {
        float size = (float) creature.size();
        float yaw = berthYaw();
        Vec3 place = berth(creature, size);
        if (body != null && (body.isRemoved() || body.species() != creature.species() || body.lineage() != creature.lineage())) {
            body.discard();
            body = null;
        }
        if (body == null) {
            body = new LeviathanEntity(server, worldPosition, creature.species(), creature.lineage(), size, creature.molts() > 0, LeviathanEntity.Mode.DOCKED);
            body.moveTo(place.x, place.y, place.z, yaw, 0);
            server.addFreshEntity(body);
        }
        if (Math.abs(body.size() - size) > 0.001f) {
            body.setSize(size);
        }
        if (body.isVehicle()) {
            return;
        }
        body.setDeltaMovement(Vec3.ZERO);
        Vec3 way = place.subtract(body.position());
        double distance = way.length();
        if (distance > 200 || distance < 0.05) {
            body.setPos(place);
            body.setYRot(yaw);
            body.setXRot(0);
            return;
        }
        // Er schwimmt von allein nach Hause.
        double step = Math.min(distance, 0.15 + distance * 0.04);
        body.setPos(body.position().add(way.scale(step / distance)));
        float wanted = distance > 6 ? (float) Math.toDegrees(Math.atan2(-way.x, way.z)) : yaw;
        body.setYRot(body.getYRot() + Mth.clamp(Mth.wrapDegrees(wanted - body.getYRot()), -5, 5));
        body.setXRot(body.getXRot() * 0.9f);
    }

    private float berthYaw() {
        Direction direction = facing().getClockWise();
        for (int i = 0; i < turn; i++) {
            direction = direction.getClockWise();
        }
        return direction.toYRot();
    }

    /** Mitte des Körpers am Liegeplatz. */
    private Vec3 berth(Creature creature, float size) {
        Body shape = creature.species().body();
        double v = creature.species().scale * size;
        // Quer zählt die halbe Breite, längs die Strecke bis zur Nase oder bis zum Schwanz.
        double reach = switch (turn) {
            case 1 -> shape.front;
            case 3 -> -shape.back;
            default -> shape.halfWidth;
        };
        double away = 0.6 + gap + reach * v;
        return Vec3.atBottomCenterOf(worldPosition).add(facing().getStepX() * away, height - (shape.top - 1) * v, facing().getStepZ() * away);
    }

    /** Wer abstürzt, wird aufgefangen und sitzt danach auf dem Leviathan. */
    private void rescue(ServerLevel server) {
        if (body == null || body.isVehicle() || !LevConfig.RESCUE.get()) {
            return;
        }
        for (ServerPlayer player : server.players()) {
            if (player.isSpectator() || player.isPassenger() || player.getAbilities().flying || player.isFallFlying() || player.fallDistance < 12
                    || player.getDeltaMovement().y > -0.4 || player.getY() > worldPosition.getY() - 12
                    || player.position().subtract(Vec3.atCenterOf(worldPosition)).horizontalDistance() > RESCUE_RANGE) {
                continue;
            }
            Vec3 from = player.position();
            if (server.clip(new ClipContext(from, from.add(0, -48, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, player)).getType() != HitResult.Type.MISS) {
                continue;
            }
            body.setPos(from.x, from.y - 3, from.z);
            player.resetFallDistance();
            if (player.startRiding(body, true)) {
                player.displayClientMessage(Component.translatable("message.leviathan.rescued", PearlItem.speciesName(body.species())), true);
                server.playSound(null, from.x, from.y, from.z, ModContent.SONG.get(), SoundSource.NEUTRAL, 2, 1);
                return;
            }
        }
    }

    @Override
    public void clientTick() {
        findBody();
    }

    // ---------------------------------------------------------------- Umgang mit Spielern

    /** Rechtsklick auf den Leviathan: füttern oder aufsteigen. */
    public InteractionResult touch(Player player, InteractionHand hand, ItemStack stack) {
        Creature creature = creature();
        if (!(level instanceof ServerLevel server) || creature == null || body == null || body.isVehicle()) {
            return InteractionResult.PASS;
        }
        if (Bait.taste(stack) != null) {
            if (creature.level() >= LevMath.MAX_LEVEL) {
                player.displayClientMessage(Component.translatable("message.leviathan.full"), true);
                return InteractionResult.SUCCESS;
            }
            int value = Bait.value(stack) * (Bait.taste(stack) == creature.species().taste ? 2 : 1);
            double open = (LevMath.levelCost(creature.level(), creature.molts()) - creature.xp()) / LevMath.growthFactor(creature.growth());
            int pieces = player.isSecondaryUseActive() ? Math.min(stack.getCount(), (int) Math.ceil(open / value)) : 1;
            stack.consume(pieces, player);
            grow(server, creature, pieces * value);
            Body shape = body.species().body();
            Vec3 head = body.point(0, shape.top + 1, shape.collarZ);
            server.sendParticles(ParticleTypes.HEART, head.x, head.y, head.z, 3, 0.8, 0.4, 0.8, 0.02);
            sound(server, body.blockPosition(), SoundEvents.GENERIC_EAT, 1, 0.6f);
            Creature now = Objects.requireNonNull(creature());
            player.displayClientMessage(Component.translatable("message.leviathan.fed", PearlItem.speciesName(now.species()), now.level(), (int) (now.levelProgress() * 100)), true);
            return InteractionResult.SUCCESS;
        }
        if (hand == InteractionHand.MAIN_HAND && !player.isSecondaryUseActive()) {
            ride(player);
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    public boolean ride(Player player) {
        if (body == null || body.isVehicle() || !(level instanceof ServerLevel server) || !player.startRiding(body)) {
            return false;
        }
        award(server, "ride");
        return true;
    }

    public void shift(int moreGap, int moreHeight, int moreTurn) {
        gap = Math.clamp(gap + moreGap, 0, MAX_GAP);
        height = Math.clamp(height + moreHeight, -MAX_HEIGHT, MAX_HEIGHT);
        turn = Math.floorMod(turn + moreTurn, 4);
        setChanged();
        sync();
    }

    void letGo() {
        if (body != null) {
            body.ejectPassengers();
            body.bringAshore();
            body.discard();
            body = null;
        }
    }

    // ---------------------------------------------------------------- Werte

    @Nullable
    public LeviathanEntity body() {
        return body;
    }

    public int gap() {
        return gap;
    }

    public int height() {
        return height;
    }

    public boolean hungry() {
        return hungry;
    }

    public int herd() {
        return herd;
    }

    public double rate() {
        return rate;
    }

    /** Verbrauch in Futter pro Minute, so wie er gerade frisst. */
    public double foodPerMinute() {
        Creature creature = creature();
        return creature == null ? 0 : 60 * LevConfig.FOOD.get()
                * LevMath.appetite(creature.species().zone, creature.level(), creature.thrift(), upgrades(UpgradeType.FEEDER))
                * (creature.level() < LevMath.MAX_LEVEL ? GROWING_APPETITE : 1);
    }

    @Override
    public long energyCapacity() {
        return 0;
    }

    @Override
    public long storeLimit() {
        Creature creature = creature();
        return LevMath.storeLimit(creature == null ? LevMath.MAX_TIER : LevMath.tierFor(creature.species().zone));
    }

    @Override
    public int signal() {
        Creature creature = creature();
        return creature == null ? 0 : hungry ? 1 : 4 + creature.level();
    }

    @Override
    protected int look() {
        Creature creature = creature();
        return Objects.hash(creature == null ? 0 : creature.species(), creature == null ? 0 : creature.level(), hungry);
    }

    @Override
    protected int details() {
        return Objects.hash((float) rate, herd, creature());
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new DockMenu(id, inventory, this);
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries) {
        super.write(tag, registries);
        tag.putInt("gap", gap);
        tag.putInt("height", height);
        tag.putInt("turn", turn);
        tag.putDouble("belly", belly);
        tag.putDouble("pending", pending);
        tag.putBoolean("hungry", hungry);
        tag.putInt("herd", herd);
        tag.putDouble("rate", rate);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries) {
        super.read(tag, registries);
        gap = tag.contains("gap") ? Math.clamp(tag.getInt("gap"), 0, MAX_GAP) : 2;
        height = Math.clamp(tag.getInt("height"), -MAX_HEIGHT, MAX_HEIGHT);
        turn = Math.floorMod(tag.getInt("turn"), 4);
        belly = tag.getDouble("belly");
        pending = tag.getDouble("pending");
        hungry = !tag.contains("hungry") || tag.getBoolean("hungry");
        herd = tag.getInt("herd");
        rate = tag.getDouble("rate");
    }
}
