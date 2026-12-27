package io.github.stanis360.leviathan.block;

import io.github.stanis360.leviathan.LevConfig;
import io.github.stanis360.leviathan.ModContent;
import io.github.stanis360.leviathan.body.Body;
import io.github.stanis360.leviathan.body.Species;
import io.github.stanis360.leviathan.data.Bait;
import io.github.stanis360.leviathan.data.CatchBook;
import io.github.stanis360.leviathan.data.Creature;
import io.github.stanis360.leviathan.data.SpeciesOres;
import io.github.stanis360.leviathan.entity.LeviathanEntity;
import io.github.stanis360.leviathan.item.PearlItem;
import io.github.stanis360.leviathan.item.UpgradeItem;
import io.github.stanis360.leviathan.item.UpgradeType;
import io.github.stanis360.leviathan.logic.LevMath;
import io.github.stanis360.leviathan.logic.Taste;
import io.github.stanis360.leviathan.menu.CraneMenu;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import org.jetbrains.annotations.Nullable;

/** Der Kettenkran: wirft den Köder aus, zieht den Fang hoch und erntet ihn ab. */
public final class CraneEntity extends MachineEntity {
    public static final UpgradeType[] UPGRADES = {UpgradeType.CHAIN, UpgradeType.MOTOR, UpgradeType.LURE, UpgradeType.HOOKS,
            UpgradeType.CLAW, UpgradeType.CHARM, UpgradeType.PILOT};
    public static final int BAIT_SLOT = UPGRADES.length;
    public static final int SLOTS = BAIT_SLOT + Taste.values().length;
    /** So viel freie Luft braucht es unter dem Ausleger. */
    private static final int VOID_CHECK = 20;
    private static final int CLAW_INTERVAL = 10;
    /** Von Hand ist ein Fang nach ungefähr so vielen Schlägen leer. */
    private static final int SWINGS = 12;
    private static final int TOWER_TIMEOUT = 200;

    public enum Phase { IDLE, SINKING, WAITING, BITE, HAULING, HOOKED }

    public enum Problem { NONE, NO_VOID, TOO_DEEP }

    private Phase phase = Phase.IDLE;
    private Problem problem = Problem.NONE;
    private Species target = Species.PEBBLEFIN;
    private boolean pilotOn = true;
    /** Den Fang hängen lassen, auch wenn er leer ist, etwa zum Zähmen. */
    private boolean hold;
    private double progress;
    private double speed;
    private boolean powered;
    private boolean baited;
    private int wait;
    private int idle;

    // Der Fang
    @Nullable
    private Creature prey;
    private double mass = 1;
    private boolean trophy;
    private boolean struck;
    private double oresTotal = 1;
    private double oresLeft;
    private double trust;
    /** Seine Schuppen hat der Fang schon verloren. */
    private boolean scaled;
    @Nullable
    private LeviathanEntity body;

    /** Harpunentürme, die hier mitjagen, mit dem Zeitpunkt der letzten Meldung. */
    private final Map<BlockPos, Long> towers = new HashMap<>();

    /** Nur auf der Spielerseite. */
    private double shown;
    private double lastShown;
    private double drum;
    private double lastDrum;

    public CraneEntity(BlockPos pos, BlockState state) {
        super(ModContent.CRANE_ENTITY.get(), pos, state, SLOTS);
    }

    @Override
    public boolean fits(int slot, ItemStack stack) {
        return slot >= BAIT_SLOT ? Bait.taste(stack) == Taste.values()[slot - BAIT_SLOT]
                : stack.getItem() instanceof UpgradeItem upgrade && upgrade.type == UPGRADES[slot];
    }

    @Override
    protected boolean acceptsFromPipe(int slot, ItemStack stack) {
        return slot >= BAIT_SLOT && fits(slot, stack);
    }

    @Override
    public int slotLimit(int slot) {
        return slot >= BAIT_SLOT ? 64 : UPGRADES[slot].max;
    }

    @Override
    protected int upgradeSlot(UpgradeType type) {
        for (int i = 0; i < UPGRADES.length; i++) {
            if (UPGRADES[i] == type) {
                return i;
            }
        }
        return -1;
    }

    @Override
    protected void slotChanged(int slot) {
        if (slot == 0 && level instanceof ServerLevel server) {
            problem = Problem.NONE;
            for (int tier = 2; tier <= tier(); tier++) {
                award(server, "chain_" + tier);
            }
        }
    }

    // ---------------------------------------------------------------- Ablauf

    @Override
    protected void tick(ServerLevel server, long time) {
        switch (phase) {
            case IDLE -> {
                if (pilot() && ++idle >= (problem == Problem.NONE ? 10 : 100)) {
                    idle = 0;
                    cast(server);
                }
            }
            case SINKING -> {
                move(server, LevMath.sinkTicks(target.zone));
                if (progress >= 1) {
                    startWaiting(server);
                }
            }
            case WAITING -> {
                if (--wait <= 0) {
                    bite(server);
                }
            }
            case BITE -> {
                if (--wait <= 0) {
                    haul(server);
                } else if (pilot() && wait < LevMath.BITE_TICKS - 12) {
                    strike(server);
                }
            }
            case HAULING -> {
                move(server, LevMath.haulTicks(Objects.requireNonNull(prey).species().zone));
                if (progress >= 1) {
                    land(server);
                }
            }
            case HOOKED -> hooked(server, time);
        }
        if (prey != null && phase.ordinal() >= Phase.BITE.ordinal()) {
            keepBody(server);
        }
    }

    private boolean pilot() {
        return pilotOn && upgrades(UpgradeType.PILOT) > 0;
    }

    private void move(ServerLevel server, double ticks) {
        int motors = upgrades(UpgradeType.MOTOR);
        powered = motors > 0 && pay(Math.round(LevMath.motorCost(motors, target.zone) * LevConfig.ENERGY.get()));
        speed = LevMath.winchSpeed(tier(), target.zone, powered ? motors : 0) * LevConfig.SPEED.get() / ticks;
        progress = Math.min(1, progress + speed);
        setChanged();
        if (server.getGameTime() % 16 == 0) {
            sound(server, worldPosition, SoundEvents.CHAIN_STEP, 0.6f, 0.6f);
        }
    }

    /** Wirft den Köder für die gewählte Art aus. */
    public boolean cast(ServerLevel server) {
        if (phase != Phase.IDLE) {
            return false;
        }
        problem = LevMath.tierFor(target.zone) > tier() ? Problem.TOO_DEEP : overVoid(server) ? Problem.NONE : Problem.NO_VOID;
        if (problem != Problem.NONE) {
            sync();
            return false;
        }
        baited = takeBait();
        progress = 0;
        phase = Phase.SINKING;
        sound(server, worldPosition, SoundEvents.CHAIN_PLACE, 1, 0.5f);
        setChanged();
        sync();
        return true;
    }

    private boolean overVoid(ServerLevel server) {
        BlockPos tip = BlockPos.containing(tip(3));
        for (int y = 1; y <= VOID_CHECK; y++) {
            BlockPos pos = tip.below(y);
            if (!server.isOutsideBuildHeight(pos) && !server.getBlockState(pos).isAir()) {
                return false;
            }
        }
        return true;
    }

    /** Tiefere Zonen brauchen mehr Futter am Haken. */
    private boolean takeBait() {
        int slot = BAIT_SLOT + target.taste.ordinal();
        ItemStack bait = items.getStackInSlot(slot);
        if (bait.isEmpty()) {
            return false;
        }
        int needed = Math.ceilDiv(1 + target.zone, Bait.value(bait));
        if (bait.getCount() < needed) {
            return false;
        }
        items.extractItem(slot, needed, false);
        return true;
    }

    private void startWaiting(ServerLevel server) {
        phase = Phase.WAITING;
        double average = LevMath.waitTicks(upgrades(UpgradeType.LURE), baited) / LevConfig.SPEED.get();
        wait = (int) Math.max(5, average * (0.6 + 0.8 * server.random.nextDouble()));
        setChanged();
        sync();
    }

    private void bite(ServerLevel server) {
        RandomSource random = server.random;
        // Ohne Köder beißt irgendwer aus der Zone an.
        Species species = baited ? target : Species.of(target.zone, Taste.values()[random.nextInt(Taste.values().length)]);
        trophy = random.nextDouble() < LevMath.trophyChance(upgrades(UpgradeType.LURE));
        mass = (0.7 + 0.7 * random.nextDouble()) * (trophy ? LevMath.TROPHY_FACTOR : 1);
        prey = Creature.wild(species, random, trophy);
        struck = false;
        scaled = false;
        trust = 0;
        hold = false;
        oresTotal = 1;
        oresLeft = 1;
        progress = 0;
        phase = Phase.BITE;
        wait = LevMath.BITE_TICKS;
        server.playSound(null, worldPosition, ModContent.BITE_SOUND.get(), SoundSource.BLOCKS, 1.2f, 1);
        setChanged();
        sync();
    }

    /** Anschlag: Wer rechtzeitig reagiert, bekommt mehr Erz. */
    public boolean strike(ServerLevel server) {
        if (phase != Phase.BITE || prey == null) {
            return false;
        }
        struck = true;
        Vec3 at = tip(armLength());
        server.sendParticles(ParticleTypes.CRIT, at.x, at.y - 0.6, at.z, 14, 0.2, 0.3, 0.2, 0.3);
        sound(server, worldPosition, SoundEvents.CROSSBOW_LOADING_END.value(), 1, 0.8f);
        haul(server);
        return true;
    }

    private void haul(ServerLevel server) {
        phase = Phase.HAULING;
        progress = 0;
        Species species = Objects.requireNonNull(prey).species();
        oresTotal = Math.max(1, Math.round(LevMath.catchOres(species.zone, mass, struck, upgrades(UpgradeType.HOOKS)) * LevConfig.YIELD.get()));
        oresLeft = oresTotal;
        Vec3 deep = berth(species, size()).add(0, -LevMath.depth(species.zone), 0);
        server.playSound(null, deep.x, deep.y, deep.z, ModContent.SONG.get(), SoundSource.NEUTRAL, 3, songPitch(species));
        setChanged();
        sync();
    }

    /** Große Tiere singen tiefer. */
    static float songPitch(Species species) {
        return 1.45f - 0.11f * species.zone;
    }

    private void land(ServerLevel server) {
        phase = Phase.HOOKED;
        wait = 0;
        CatchBook book = CatchBook.of(server.getServer());
        book.add(server.getServer(), Objects.requireNonNull(prey).species());
        award(server, "first_catch");
        if (book.complete()) {
            award(server, "all_species");
        }
        sound(server, worldPosition, SoundEvents.CHAIN_PLACE, 1, 0.5f);
        setChanged();
        sync();
    }

    private void hooked(ServerLevel server, long time) {
        int zone = Objects.requireNonNull(prey).species().zone;
        int claws = upgrades(UpgradeType.CLAW);
        if (oresLeft > 0 && claws > 0 && time % CLAW_INTERVAL == 0) {
            powered = pay(Math.round(LevMath.clawCost(claws, zone) * CLAW_INTERVAL * LevConfig.ENERGY.get()));
            double share = LevMath.clawShare(claws, powered) * CLAW_INTERVAL * LevConfig.SPEED.get();
            harvest(server, (long) Math.ceil(Math.min(oresTotal * share, oresLeft)));
        }
        if (oresLeft > 0) {
            return;
        }
        if (!scaled) {
            scaled = true;
            int scales = LevMath.scales(zone, mass);
            store(ModContent.SCALE.toStack(), scales);
            if (zone >= 3) {
                store(ModContent.GLOW_SCALE.toStack(), Math.max(1, scales / 2));
            }
            setChanged();
        }
        if (!hold && ++wait >= (pilot() ? 10 : 60)) {
            release(server);
        }
    }

    private void harvest(ServerLevel server, long amount) {
        take(amount);
        ItemStack tool = tool(server, upgrades(UpgradeType.CHARM));
        List<SpeciesOres.Ore> ores = SpeciesOres.INSTANCE.of(Objects.requireNonNull(prey).species().bit(), tier());
        Map<Block, Long> picked = SpeciesOres.pick(ores, amount, server.random);
        picked.forEach((block, count) -> SpeciesOres.drops(server, worldPosition, block, count, tool, this::store));
        if (body != null && !picked.isEmpty()) {
            Block some = picked.keySet().iterator().next();
            Body shape = body.species().body();
            Vec3 at = body.point(0, shape.top, (server.random.nextFloat() - 0.5f) * shape.length() * 0.5f);
            server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, some.defaultBlockState()), at.x, at.y, at.z, 14, 0.8, 0.2, 0.8, 0.1);
            server.playSound(null, at.x, at.y, at.z, SoundEvents.STONE_BREAK, SoundSource.BLOCKS, 0.5f, 0.8f);
        }
    }

    /** Netherit-Spitzhacke, mit Glück je nach Talisman. */
    public static ItemStack tool(ServerLevel server, int fortune) {
        ItemStack tool = new ItemStack(Items.NETHERITE_PICKAXE);
        if (fortune > 0) {
            server.registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolder(Enchantments.FORTUNE).ifPresent(e -> tool.enchant(e, fortune));
        }
        return tool;
    }

    private void take(double amount) {
        oresLeft = Math.max(0, oresLeft - amount);
        if (body != null) {
            body.setLoad((float) loadShare());
        }
        setChanged();
    }

    public void release(ServerLevel server) {
        if (prey == null) {
            return;
        }
        if (body != null) {
            body.leave();
            server.playSound(null, body.getX(), body.getY(), body.getZ(), ModContent.SONG.get(), SoundSource.NEUTRAL, 2, songPitch(prey.species()) * 1.1f);
        }
        forget();
    }

    private void forget() {
        body = null;
        prey = null;
        hold = false;
        trust = 0;
        idle = 0;
        phase = Phase.IDLE;
        setChanged();
        sync();
    }

    /** Beim Abbauen des Krans schwimmt der Fang davon. */
    void letGo() {
        if (level instanceof ServerLevel server) {
            release(server);
        }
        phase = Phase.IDLE;
    }

    // ---------------------------------------------------------------- Der Körper am Haken

    public boolean owns(LeviathanEntity entity) {
        return body == entity;
    }

    private void keepBody(ServerLevel server) {
        Creature caught = Objects.requireNonNull(prey);
        double depth = phase == Phase.HOOKED ? 0 : LevMath.depth(caught.species().zone) * (1 - ease(progress));
        Vec3 at = berth(caught.species(), size()).add(0, -depth, 0);
        float yaw = facing().getClockWise().toYRot();
        if (body == null || body.isRemoved()) {
            body = new LeviathanEntity(server, worldPosition, caught.species(), caught.lineage(), size(), trophy, LeviathanEntity.Mode.HOOKED);
            body.setLoad((float) loadShare());
            body.moveTo(at.x, at.y, at.z, yaw, 0);
            server.addFreshEntity(body);
        }
        body.setPos(at);
        body.setYRot(yaw + (phase == Phase.HAULING ? (float) Math.sin(server.getGameTime() * 0.2) * 7 : 0));
        body.setXRot(0);
    }

    private static double ease(double t) {
        return t * t * (3 - 2 * t);
    }

    private float size() {
        return (float) Math.clamp(Math.cbrt(mass), 0.85, 1.4);
    }

    /** Hier hängt der Fang: seitlich vor der Inselkante, der Rücken auf Höhe des Bodens. */
    private Vec3 berth(Species species, float size) {
        Body shape = species.body();
        double v = species.scale * size;
        double away = 1.1 + shape.halfWidth * v;
        return Vec3.atBottomCenterOf(worldPosition).add(facing().getStepX() * away, -(shape.top - 1) * v + 0.1, facing().getStepZ() * away);
    }

    /** Der Ausleger reicht bis über den Fang. */
    public double armLength() {
        return prey == null || phase.ordinal() < Phase.BITE.ordinal() ? 3
                : Math.clamp(1.1 + prey.species().body().halfWidth * prey.species().scale * size(), 3, 14);
    }

    public Vec3 tip(double arm) {
        return Vec3.atBottomCenterOf(worldPosition).add(facing().getStepX() * arm, 3.35, facing().getStepZ() * arm);
    }

    // ---------------------------------------------------------------- Umgang mit Spielern

    /** Ein Schlag mit der Spitzhacke löst Erz vom Rücken. */
    public void mine(Player player, AABB where) {
        if (!(level instanceof ServerLevel server) || prey == null || phase != Phase.HOOKED || oresLeft <= 0
                || player.getAttackStrengthScale(0.5f) < 0.7f) {
            return;
        }
        player.resetAttackStrengthTicker();
        ItemStack tool = player.getMainHandItem();
        List<SpeciesOres.Ore> possible = SpeciesOres.INSTANCE.of(prey.species().bit(), tier()).stream()
                .filter(o -> canMine(tool, o.block().defaultBlockState())).toList();
        if (possible.isEmpty()) {
            player.displayClientMessage(Component.translatable("message.leviathan.weak_tool"), true);
            return;
        }
        float power = Math.clamp(tool.getDestroySpeed(Blocks.STONE.defaultBlockState()) / 6, 0.5f, 2);
        long amount = (long) Math.ceil(Math.min(oresTotal / SWINGS * power, oresLeft));
        take(amount);
        Vec3 at = new Vec3(where.getCenter().x, where.maxY, where.getCenter().z);
        SpeciesOres.pick(possible, amount, server.random).forEach((block, count) -> {
            // Direkt ins Inventar, sonst fällt die Hälfte in die Leere.
            SpeciesOres.drops(server, worldPosition, block, count, tool, (item, n) -> {
                for (long left = n; left > 0; left -= item.getMaxStackSize()) {
                    ItemHandlerHelper.giveItemToPlayer(player, item.copyWithCount((int) Math.min(left, item.getMaxStackSize())));
                }
            });
            server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, block.defaultBlockState()), at.x, at.y, at.z, 24, 0.4, 0.2, 0.4, 0.15);
        });
        server.playSound(null, at.x, at.y, at.z, SoundEvents.STONE_BREAK, SoundSource.BLOCKS, 1, 0.9f);
        if (tool.isDamageableItem()) {
            tool.hurtAndBreak(1, player, EquipmentSlot.MAINHAND);
        }
        wait = 0;
        sync();
    }

    private static boolean canMine(ItemStack tool, BlockState ore) {
        return !ore.requiresCorrectToolForDrops() || tool.isCorrectToolForDrops(ore);
    }

    /** Rechtsklick auf den Fang: füttern, einfangen oder fragen, was er mag. */
    public InteractionResult touch(Player player, InteractionHand hand, ItemStack stack) {
        if (!(level instanceof ServerLevel server) || prey == null || phase != Phase.HOOKED) {
            return InteractionResult.PASS;
        }
        Species species = prey.species();
        Component name = PearlItem.speciesName(species);
        Component likes = Component.translatable("taste.leviathan." + species.taste.id());
        int needed = LevMath.feedNeeded(species.zone);
        if (stack.is(ModContent.PEARL.get()) && PearlItem.creature(stack) == null) {
            if (trust < needed) {
                player.displayClientMessage(Component.translatable("message.leviathan.not_tame", name, likes), true);
            } else {
                capture(server, player, stack);
            }
            return InteractionResult.SUCCESS;
        }
        Taste taste = Bait.taste(stack);
        if (taste != species.taste) {
            player.displayClientMessage(Component.translatable(taste == null ? "message.leviathan.likes" : "message.leviathan.dislikes", name, likes), true);
            return InteractionResult.SUCCESS;
        }
        if (trust < needed) {
            hold = true;
            // Geduckt gibt es gleich so viel, wie er noch braucht.
            int value = Bait.value(stack);
            int pieces = Math.min(stack.getCount(), player.isSecondaryUseActive() ? (int) Math.ceil((needed - trust) / value) : 1);
            stack.consume(pieces, player);
            trust = Math.min(needed, trust + pieces * value);
            if (body != null) {
                Body shape = species.body();
                Vec3 head = body.point(0, shape.top + 1, shape.collarZ);
                server.sendParticles(ParticleTypes.HEART, head.x, head.y, head.z, trust >= needed ? 16 : 3, 0.8, 0.4, 0.8, 0.02);
                if (trust >= needed) {
                    server.playSound(null, body.getX(), body.getY(), body.getZ(), ModContent.SONG.get(), SoundSource.NEUTRAL, 2, songPitch(species) * 1.15f);
                }
            }
            sound(server, worldPosition, SoundEvents.GENERIC_EAT, 1, 0.6f);
            setChanged();
            sync();
        }
        player.displayClientMessage(trust >= needed ? Component.translatable("message.leviathan.tame", name)
                : Component.translatable("message.leviathan.trust", name, (int) (trust * 100 / needed)), true);
        return InteractionResult.SUCCESS;
    }

    private void capture(ServerLevel server, Player player, ItemStack pearl) {
        pearl.consume(1, player);
        ItemHandlerHelper.giveItemToPlayer(player, PearlItem.of(Objects.requireNonNull(prey)));
        if (body != null) {
            server.sendParticles(ParticleTypes.END_ROD, body.getX(), body.getY(), body.getZ(), 80, 1.5, 0.8, 1.5, 0.12);
            body.bringAshore();
            body.discard();
        }
        sound(server, worldPosition, SoundEvents.PLAYER_LEVELUP, 1, 0.7f);
        award(server, "tamed");
        forget();
    }

    /** Der eine Knopf: auswerfen, anschlagen oder freilassen. */
    public void act() {
        if (level instanceof ServerLevel server) {
            switch (phase) {
                case IDLE -> cast(server);
                case BITE -> strike(server);
                case HOOKED -> release(server);
                default -> {}
            }
        }
    }

    public void select(Species species) {
        if (LevMath.tierFor(species.zone) <= tier()) {
            target = species;
            problem = Problem.NONE;
            setChanged();
            sync();
        }
    }

    public void togglePilot() {
        pilotOn = !pilotOn;
        setChanged();
        sync();
    }

    public void toggleHold() {
        hold = !hold;
        wait = 0;
        setChanged();
        sync();
    }

    // ---------------------------------------------------------------- Harpunentürme

    /** Meldet einen Turm an. Mehr als vier jagen nicht mit. */
    public boolean join(BlockPos tower, long now) {
        towers.values().removeIf(last -> now - last > TOWER_TIMEOUT);
        if (!towers.containsKey(tower) && towers.size() >= LevMath.MAX_TOWERS) {
            return false;
        }
        towers.put(tower.immutable(), now);
        return true;
    }

    /** Beute eines Turms: Erze aller drei Arten der gewählten Zone. */
    public void spear(ServerLevel server, int amount) {
        int lineage = 0;
        for (Taste taste : Taste.values()) {
            lineage |= Species.of(target.zone, taste).bit();
        }
        ItemStack tool = tool(server, upgrades(UpgradeType.CHARM));
        SpeciesOres.pick(SpeciesOres.INSTANCE.of(lineage, tier()), Math.round(amount * LevConfig.YIELD.get()), server.random)
                .forEach((block, count) -> SpeciesOres.drops(server, worldPosition, block, count, tool, this::store));
    }

    // ---------------------------------------------------------------- Spielerseite

    @Override
    public void clientTick() {
        findBody();
        lastShown = shown;
        lastDrum = drum;
        if (phase == Phase.SINKING || phase == Phase.HAULING) {
            progress = Math.min(1, progress + speed);
            drum += Math.min(40, speed * 900) * (phase == Phase.SINKING ? -1 : 1);
        }
        double wanted = switch (phase) {
            case IDLE, HAULING, HOOKED -> 0;
            case SINKING -> ease(progress);
            case WAITING, BITE -> 1;
        };
        shown += (wanted - shown) * 0.3;
    }

    /** Wie weit der leere Haken unten ist, 0 bis 1. */
    public double lowered(float partialTick) {
        return lastShown + (shown - lastShown) * partialTick;
    }

    public double drum(float partialTick) {
        return lastDrum + (drum - lastDrum) * partialTick;
    }

    // ---------------------------------------------------------------- Werte

    public int tier() {
        return items.getStackInSlot(0).getItem() instanceof UpgradeItem chain ? chain.tier : 1;
    }

    public Phase phase() {
        return phase;
    }

    public Problem problem() {
        return problem;
    }

    public Species target() {
        return target;
    }

    @Nullable
    public Creature prey() {
        return prey;
    }

    public boolean trophy() {
        return trophy;
    }

    public double progress() {
        return progress;
    }

    public double trustShare() {
        return prey == null ? 0 : trust / LevMath.feedNeeded(prey.species().zone);
    }

    public double loadShare() {
        return oresLeft / oresTotal;
    }

    public long oresLeft() {
        return Math.round(oresLeft);
    }

    public boolean hold() {
        return hold;
    }

    public boolean pilotOn() {
        return pilotOn;
    }

    public boolean baited() {
        return baited;
    }

    public boolean powered() {
        return powered;
    }

    @Nullable
    public LeviathanEntity body() {
        return body;
    }

    /** Für Tests und den Befehl: Der laufende Abschnitt endet mit dem nächsten Tick. */
    public void hurry() {
        progress = 1;
        wait = Math.min(wait, 1);
    }

    @Override
    public long energyCapacity() {
        return LevMath.craneEnergy(tier());
    }

    @Override
    public long storeLimit() {
        return LevMath.storeLimit(tier());
    }

    @Override
    public int signal() {
        return switch (phase) {
            case IDLE -> 0;
            case BITE -> 15;
            case HOOKED -> 1 + (int) Math.ceil(loadShare() * 9);
            default -> 11;
        };
    }

    @Override
    protected int look() {
        return Objects.hash(phase, target, problem, tier(), trophy, (int) (progress * 10), (float) speed);
    }

    @Override
    protected int details() {
        return Objects.hash((int) oresLeft, (int) trust, hold, pilotOn, powered);
    }

    @Override
    public boolean isEmpty() {
        return super.isEmpty() && target == Species.PEBBLEFIN;
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new CraneMenu(id, inventory, this);
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries) {
        super.write(tag, registries);
        tag.putString("phase", phase.name().toLowerCase(Locale.ROOT));
        tag.putInt("problem", problem.ordinal());
        tag.putString("target", target.id());
        tag.putBoolean("pilot", pilotOn);
        tag.putBoolean("hold", hold);
        tag.putDouble("progress", progress);
        tag.putDouble("speed", speed);
        tag.putBoolean("powered", powered);
        tag.putBoolean("baited", baited);
        tag.putInt("wait", wait);
        if (prey != null) {
            Creature.CODEC.encodeStart(NbtOps.INSTANCE, prey).result().ifPresent(t -> tag.put("prey", t));
            tag.putDouble("mass", mass);
            tag.putBoolean("trophy", trophy);
            tag.putBoolean("struck", struck);
            tag.putDouble("ores_total", oresTotal);
            tag.putDouble("ores_left", oresLeft);
            tag.putDouble("trust", trust);
            tag.putBoolean("scaled", scaled);
        }
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries) {
        super.read(tag, registries);
        phase = Phase.IDLE;
        for (Phase p : Phase.values()) {
            if (p.name().toLowerCase(Locale.ROOT).equals(tag.getString("phase"))) {
                phase = p;
            }
        }
        problem = Problem.values()[Math.clamp(tag.getInt("problem"), 0, Problem.values().length - 1)];
        for (Species s : Species.values()) {
            if (s.id().equals(tag.getString("target"))) {
                target = s;
            }
        }
        pilotOn = !tag.contains("pilot") || tag.getBoolean("pilot");
        hold = tag.getBoolean("hold");
        progress = tag.getDouble("progress");
        speed = tag.getDouble("speed");
        powered = tag.getBoolean("powered");
        baited = tag.getBoolean("baited");
        wait = tag.getInt("wait");
        prey = tag.contains("prey") ? Creature.CODEC.parse(NbtOps.INSTANCE, tag.get("prey")).result().orElse(null) : null;
        if (prey != null) {
            mass = tag.getDouble("mass");
            trophy = tag.getBoolean("trophy");
            struck = tag.getBoolean("struck");
            oresTotal = Math.max(1, tag.getDouble("ores_total"));
            oresLeft = tag.getDouble("ores_left");
            trust = tag.getDouble("trust");
            scaled = tag.getBoolean("scaled");
        } else if (phase.ordinal() >= Phase.BITE.ordinal()) {
            phase = Phase.IDLE;
        }
    }
}
