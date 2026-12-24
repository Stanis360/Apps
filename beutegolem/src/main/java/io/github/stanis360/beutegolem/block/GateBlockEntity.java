package io.github.stanis360.beutegolem.block;

import io.github.stanis360.beutegolem.GolemConfig;
import io.github.stanis360.beutegolem.ModContent;
import io.github.stanis360.beutegolem.data.Area;
import io.github.stanis360.beutegolem.entity.GolemEntity;
import io.github.stanis360.beutegolem.item.BodyItem;
import io.github.stanis360.beutegolem.item.Rune;
import io.github.stanis360.beutegolem.item.RuneItem;
import io.github.stanis360.beutegolem.logic.GolemMath;
import io.github.stanis360.beutegolem.menu.GateMenu;
import io.github.stanis360.beutegolem.net.GatePayload;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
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
import net.minecraft.world.InteractionHand;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.damagesource.CombatRules;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.BlockCapabilityCache;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/**
 * Herz der Mod. Der Golem, seine Ausrüstung und seine Beute liegen immer hier. Die Kämpfe werden Schlag für Schlag
 * ausgerechnet, ohne dass dafür eine andere Welt geladen wird.
 */
public final class GateBlockEntity extends BlockEntity implements MenuProvider {
    public static final EquipmentSlot[] GEAR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET,
            EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND};
    public static final int WEAPON = 4;
    public static final int OFFHAND = 5;
    public static final int BODY = 6;
    public static final int FIRST_RUNE = 7;
    public static final int FIRST_SUPPLY = FIRST_RUNE + GolemMath.RUNE_SLOTS;
    public static final int SUPPLIES = 3;
    public static final int SLOTS = FIRST_SUPPLY + SUPPLIES;

    private static final int SYNC_INTERVAL = 4;
    private static final int PUSH_INTERVAL = 5;
    private static final int PUSH_STACKS = 64;
    private static final int MOB_ATTACK_TICKS = 30;
    /** Danach gilt ein Kampf als aussichtslos, und der Golem kehrt um. */
    private static final int MAX_FIGHT_TICKS = 2400;
    private static final int LEAVE_TICKS = 100;
    private static final int PATCH_TICKS = 40;
    private static final int PATCH_AMOUNT = 3;
    private static final int LOG_LINES = 8;
    private static final double READY_SHARE = 0.95;
    private static final double ANNOUNCE_DISTANCE = 64;

    public enum Phase { NONE, HOME, LEAVING, AWAY }

    // ---- Der Golem
    private Phase phase = Phase.NONE;
    @Nullable
    private Component golemName;
    private long experience;
    private double health = 1;
    private boolean fallen;

    // ---- Einstellungen
    @Nullable
    private ResourceLocation chosen;
    private final Map<ResourceLocation, Integer> stages = new HashMap<>();
    private boolean repeat;
    private boolean autoOutput = true;

    // ---- Fortschritt
    private final Map<ResourceLocation, Integer> cleared = new HashMap<>();
    private final Set<String> found = new HashSet<>();
    private long totalKills;
    private int trips;

    // ---- Laufende Reise
    @Nullable
    private ResourceLocation tripArea;
    private int tripStage = 1;
    private int fight;
    private boolean fighting;
    private int timer;
    private int fightTicks;
    @Nullable
    private ResourceLocation mob;
    private double mobHealth;
    private double mobMaxHealth;
    private int golemHits;
    private int mobHits;
    private int patchTimer;
    private final List<Component> log = new ArrayList<>();

    private double maxHealth = 1;
    @Nullable
    private GearStats stats;
    private final Map<ResourceLocation, LivingEntity> mobs = new HashMap<>();
    /** Steht nie in der Welt, trägt aber die Ausrüstung, damit Verzauberungen wie im Spiel wirken. */
    @Nullable
    private GolemEntity stunt;
    /** Der sichtbare Golem am Tor. */
    @Nullable
    private GolemEntity golem;

    private boolean dirty = true;
    /** Zählt hoch, wenn sich die Aussichten geändert haben können. */
    private int outlookVersion;
    private int signal;

    private final LootStore bag = new LootStore(this::setChanged);
    private final LootStore loot = new LootStore(this::setChanged);
    @SuppressWarnings("unchecked")
    private final BlockCapabilityCache<IItemHandler, Direction>[] neighbours = new BlockCapabilityCache[Direction.values().length];

    private final ItemStackHandler items = new ItemStackHandler(SLOTS) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return fits(slot, stack);
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot >= FIRST_SUPPLY ? 64 : slot >= FIRST_RUNE ? GolemMath.MAX_RUNE : 1;
        }

        @Override
        protected void onContentsChanged(int slot) {
            if (slot < FIRST_SUPPLY) {
                gearChanged();
            } else {
                touch();
            }
        }
    };

    /** Von oben kommt Flickzeug hinein. */
    private final IItemHandler supplyInput = new IItemHandler() {
        @Override
        public int getSlots() {
            return SUPPLIES;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return items.getStackInSlot(FIRST_SUPPLY + slot);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return items.insertItem(FIRST_SUPPLY + slot, stack, simulate);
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
            return items.isItemValid(FIRST_SUPPLY + slot, stack);
        }
    };

    /** Alle anderen Seiten geben Beute heraus. */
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
            return Integer.MAX_VALUE;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return false;
        }
    };

    public GateBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.GATE_ENTITY.get(), pos, state);
    }

    // ---------------------------------------------------------------- Ablauf

    public void serverTick() {
        if (!(level instanceof ServerLevel server)) {
            return;
        }
        long time = server.getGameTime();
        if (phase != Phase.NONE) {
            stats();
            health = Math.min(health, maxHealth);
            if (--patchTimer <= 0) {
                patchTimer = PATCH_TICKS;
                useSupplies();
            }
        }
        switch (phase) {
            case HOME -> tickHome(server);
            case LEAVING -> tickLeaving(server);
            case AWAY -> tickAway(server);
            default -> { }
        }
        if (autoOutput && time % PUSH_INTERVAL == 0) {
            pushLoot(server);
        }
        if (time % SYNC_INTERVAL == 0) {
            updateMenus(server);
            if (dirty) {
                dirty = false;
                sync();
            }
            int now = signal();
            if (now != signal) {
                signal = now;
                server.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
            }
        }
    }

    private void tickHome(ServerLevel server) {
        keepGolemAtHome(server);
        if (health < maxHealth) {
            health = Math.min(maxHealth, health + (1 + 0.01 * maxHealth) / 20);
            if (server.getGameTime() % 10 == 0 || health >= maxHealth) {
                touch();
            }
        }
        if (repeat && health >= maxHealth * READY_SHARE) {
            start();
        }
    }

    private void tickLeaving(ServerLevel server) {
        boolean arrived = golem == null || golem.isRemoved() || golem.position().distanceToSqr(doorstep()) < 1.4;
        if (!arrived && --timer > 0) {
            if (timer % 10 == 0) {
                golem.getNavigation().moveTo(worldPosition.getX() + 0.5, worldPosition.getY() + 1, worldPosition.getZ() + 0.5, 1.1);
            }
            return;
        }
        passGate(server);
        dismissGolem();
        phase = Phase.AWAY;
        fight = 0;
        nextWalk();
    }

    /** Hält genau einen sichtbaren Golem am Tor, auch wenn er heruntergefallen oder verschwunden ist. */
    private void keepGolemAtHome(ServerLevel server) {
        if (golem == null || golem.isRemoved() || golem.level() != level || golem.position().distanceToSqr(doorstep()) > 14 * 14) {
            dismissGolem();
            golem = ModContent.GOLEM.get().create(server);
            if (golem == null) {
                return;
            }
            float yaw = getBlockState().getValue(GateBlock.FACING).toYRot();
            Vec3 door = doorstep();
            golem.moveTo(door.x, door.y, door.z, yaw, 0);
            golem.setYHeadRot(yaw);
            golem.setYBodyRot(yaw);
            golem.attach(this);
            dressGolem();
            server.addFreshEntity(golem);
        }
    }

    private Vec3 doorstep() {
        return new Vec3(worldPosition.getX() + 0.5, worldPosition.getY() + 0.375, worldPosition.getZ() + 0.5);
    }

    private void dressGolem() {
        if (golem != null) {
            golem.dress(items, body(), golemName);
        }
    }

    void dismissGolem() {
        if (golem != null) {
            golem.discard();
            golem = null;
        }
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        // Der Golem merkt selbst, dass sein Tor weg ist. Beim Entladen eines Chunks darf man hier keine Wesen entfernen.
        golem = null;
    }

    private void passGate(ServerLevel server) {
        Vec3 center = doorstep().add(0, 1.7, 0);
        server.sendParticles(ParticleTypes.REVERSE_PORTAL, center.x, center.y, center.z, 50, 0.6, 0.9, 0.6, 0.05);
        server.playSound(null, worldPosition, SoundEvents.ENDERMAN_TELEPORT, SoundSource.BLOCKS, 0.6f, 0.6f);
    }

    /** Schickt den Golem los, wenn er kann. */
    public boolean start() {
        Area.Active area = chosenArea();
        if (phase != Phase.HOME || area == null) {
            return false;
        }
        tripArea = area.id();
        tripStage = stage(area);
        fallen = false;
        log.clear();
        log(Component.translatable("log.beutegolem.start", area.title(), tripStage));
        phase = Phase.LEAVING;
        timer = LEAVE_TICKS;
        fighting = false;
        fight = 0;
        mob = null;
        if (golem != null) {
            golem.getNavigation().moveTo(worldPosition.getX() + 0.5, worldPosition.getY() + 1, worldPosition.getZ() + 0.5, 1.1);
        }
        touch();
        return true;
    }

    /** Holt den Golem sofort zurück. Was er bis dahin hat, bringt er mit. */
    public void recall() {
        repeat = false;
        if (phase == Phase.LEAVING) {
            phase = Phase.HOME;
        } else if (phase == Phase.AWAY) {
            comeHome(Component.translatable("log.beutegolem.recalled").withStyle(ChatFormatting.GRAY));
        }
        touch();
    }

    private void comeHome(Component line) {
        log(line);
        bag.moveTo(loot);
        phase = Phase.HOME;
        fighting = false;
        mob = null;
        trips++;
        if (level instanceof ServerLevel server) {
            passGate(server);
            keepGolemAtHome(server);
            if (golem != null) {
                golem.walkOut(getBlockState().getValue(GateBlock.FACING));
            }
        }
        outlookVersion++;
        touch();
    }

    private void nextWalk() {
        fighting = false;
        mob = null;
        timer = GolemMath.walkTicks(rune(Rune.HASTE));
        touch();
    }

    // ---------------------------------------------------------------- Kampf

    private void tickAway(ServerLevel server) {
        Area.Active area = area(tripArea);
        if (area == null) {
            comeHome(Component.translatable("log.beutegolem.recalled").withStyle(ChatFormatting.GRAY));
            return;
        }
        if (!fighting) {
            if (--timer <= 0) {
                beginFight(server, area);
            }
            return;
        }
        Area.Encounter encounter = encounter(area);
        LivingEntity enemy = encounter == null ? null : mob(server, encounter);
        if (enemy == null) {
            fight++;
            nextWalk();
            return;
        }
        fightTicks++;
        int golemPace = GolemMath.attackTicks(stats().speed());
        // Der Golem schlägt zuerst zu, dann im Takt seiner Waffe.
        if (fightTicks % golemPace == golemPace / 2) {
            golemStrikes(server, enemy);
            if (mobHealth <= 0) {
                win(server, area, enemy);
                return;
            }
        }
        if (fightTicks % MOB_ATTACK_TICKS == MOB_ATTACK_TICKS - 1) {
            mobStrikes(server, area, encounter, enemy);
            if (health <= 0) {
                fall(enemy);
                return;
            }
        }
        if (fightTicks > MAX_FIGHT_TICKS) {
            comeHome(Component.translatable("log.beutegolem.stalemate", enemy.getType().getDescription()).withStyle(ChatFormatting.RED));
        }
    }

    private boolean isLeader() {
        return fight >= GolemMath.FIGHTS - 1;
    }

    private void beginFight(ServerLevel server, Area.Active area) {
        Area.Encounter next = isLeader() ? area.area().leader() : pick(server, area.mobs());
        LivingEntity enemy = mob(server, next);
        if (enemy == null) {
            fight++;
            if (fight >= GolemMath.FIGHTS) {
                comeHome(Component.translatable("log.beutegolem.recalled").withStyle(ChatFormatting.GRAY));
            } else {
                nextWalk();
            }
            return;
        }
        fighting = true;
        fightTicks = 0;
        mob = next.mob();
        mobMaxHealth = healthOf(next, enemy, isLeader(), tripStage);
        mobHealth = mobMaxHealth;
        log(Component.translatable(isLeader() ? "log.beutegolem.leader" : "log.beutegolem.fight", enemy.getType().getDescription()));
        touch();
    }

    private static Area.Encounter pick(ServerLevel server, List<Area.Encounter> mobs) {
        int roll = server.random.nextInt(mobs.stream().mapToInt(Area.Encounter::weight).sum());
        for (Area.Encounter encounter : mobs) {
            roll -= encounter.weight();
            if (roll < 0) {
                return encounter;
            }
        }
        return mobs.getLast();
    }

    @Nullable
    private Area.Encounter encounter(Area.Active area) {
        if (isLeader()) {
            return area.area().leader();
        }
        return area.mobs().stream().filter(e -> e.mob().equals(mob)).findFirst().orElse(null);
    }

    @Nullable
    private LivingEntity mob(ServerLevel server, Area.Encounter encounter) {
        return mobs.computeIfAbsent(encounter.mob(), id -> encounter.type().map(type -> MobLoot.create(server, type)).orElse(null));
    }

    private static double healthOf(Area.Encounter encounter, LivingEntity enemy, boolean leader, int stage) {
        double factor = encounter.health().orElse(leader ? GolemMath.LEADER_HEALTH : 1);
        return enemy.getAttributeBaseValue(Attributes.MAX_HEALTH) * factor * GolemMath.mobHealth(stage);
    }

    private static double damageOf(Area.Encounter encounter, LivingEntity enemy, boolean leader, int stage) {
        double damage = encounter.damage().orElseGet(() -> enemy.getAttributes().hasAttribute(Attributes.ATTACK_DAMAGE)
                ? enemy.getAttributeBaseValue(Attributes.ATTACK_DAMAGE) : 0.0);
        return damage * (leader ? GolemMath.LEADER_DAMAGE : 1) * GolemMath.mobDamage(stage) * GolemConfig.DANGER.get();
    }

    private void golemStrikes(ServerLevel server, LivingEntity enemy) {
        mobHealth -= golemDamage(server, enemy);
        golemHits++;
        ItemStack weapon = items.getStackInSlot(WEAPON);
        if (!weapon.isEmpty()) {
            wear(server, weapon, 1);
        }
        touch();
    }

    private double golemDamage(ServerLevel server, LivingEntity enemy) {
        GearStats stats = stats();
        GolemEntity attacker = stunt(server);
        DamageSource source = server.damageSources().mobAttack(attacker);
        ItemStack weapon = attacker.getMainHandItem();
        double damage = EnchantmentHelper.modifyDamage(server, weapon, enemy, source, (float) stats.damage()) * stats.strength();
        return CombatRules.getDamageAfterAbsorb(enemy, (float) damage, source, (float) enemy.getAttributeBaseValue(Attributes.ARMOR), 0);
    }

    private void mobStrikes(ServerLevel server, Area.Active area, Area.Encounter encounter, LivingEntity enemy) {
        double raw = damageOf(encounter, enemy, isLeader(), tripStage);
        if (raw <= 0) {
            return;
        }
        mobHits++;
        if (stats().shield() && mobHits % GolemMath.SHIELD_EVERY == 0) {
            wear(server, items.getStackInSlot(OFFHAND), 1 + (int) Math.min(raw, 20));
            touch();
            return;
        }
        health -= damageTaken(server, area, enemy, raw);
        int wear = (int) Math.clamp(raw / 4, 1, 4);
        for (int i = 0; i < 4; i++) {
            wear(server, items.getStackInSlot(i), wear);
        }
        if (health <= 0 && stats().totem()) {
            items.setStackInSlot(OFFHAND, ItemStack.EMPTY);
            health = maxHealth / 2;
            log(Component.translatable("log.beutegolem.totem").withStyle(ChatFormatting.GOLD));
        }
        touch();
    }

    private double damageTaken(ServerLevel server, Area.Active area, LivingEntity enemy, double raw) {
        GearStats stats = stats();
        double damage = raw * GolemMath.ward(rune(Rune.WARD));
        if (!stats.safeFrom().contains(area.area().hazard())) {
            damage *= GolemMath.HAZARD_DAMAGE;
        }
        if (stats.ranged()) {
            damage *= 0.65;
        }
        GolemEntity victim = stunt(server);
        DamageSource source = server.damageSources().mobAttack(enemy);
        float left = CombatRules.getDamageAfterAbsorb(victim, (float) damage, source, (float) stats.armor(), (float) stats.toughness());
        return CombatRules.getDamageAfterMagicAbsorb(left, EnchantmentHelper.getDamageProtection(server, victim, source));
    }

    private void win(ServerLevel server, Area.Active area, LivingEntity enemy) {
        boolean leader = isLeader();
        double factor = GolemConfig.LOOT.get() * GolemMath.stageLoot(tripStage) * GolemMath.hoard(rune(Rune.HOARD))
                * (leader ? GolemMath.LEADER_LOOT : 1) * (complete(area) ? GolemMath.COMPLETE_BONUS : 1);
        MobLoot.roll(server, worldPosition, enemy, stunt(server).getMainHandItem(), factor, bag, loot);
        mend(server, enemy.getExperienceReward(server, null));
        health = Math.min(maxHealth, health + maxHealth * GolemMath.leech(rune(Rune.LEECH)));
        totalKills++;
        int before = level();
        double base = enemy.getAttributeBaseValue(Attributes.MAX_HEALTH);
        experience += GolemMath.roundRandomly(GolemMath.experience(base, tripStage, leader) * GolemConfig.EXPERIENCE.get(), server.random.nextDouble());
        if (level() > before) {
            log(Component.translatable("log.beutegolem.level", level()).withStyle(ChatFormatting.AQUA));
            server.playSound(null, worldPosition, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 0.4f, 0.7f);
            gearChanged();
        }
        fight++;
        if (!leader) {
            nextWalk();
            return;
        }
        rollFinds(server, area);
        boolean first = cleared.getOrDefault(area.id(), 0) < tripStage;
        cleared.merge(area.id(), tripStage, Math::max);
        comeHome(Component.translatable(first ? "log.beutegolem.first_success" : "log.beutegolem.success", tripStage).withStyle(ChatFormatting.GREEN));
    }

    private void rollFinds(ServerLevel server, Area.Active area) {
        double factor = GolemConfig.FINDS.get() * GolemMath.stageFinds(tripStage) * GolemMath.luck(rune(Rune.LUCK));
        for (Area.Find find : area.finds()) {
            long times = GolemMath.roundRandomly(find.chance() * factor, server.random.nextDouble());
            if (times <= 0) {
                continue;
            }
            ItemStack stack = find.stack();
            if (stack.isEmpty()) {
                continue;
            }
            boolean first = found.add(findKey(area.id(), find));
            if (!loot.ignores(stack)) {
                bag.add(stack, times * find.count());
            }
            log(Component.translatable("log.beutegolem.find", stack.getHoverName()).withStyle(ChatFormatting.GOLD));
            if (GolemConfig.ANNOUNCE.get() && (first || find.chance() <= 0.05)) {
                Component text = Component.translatable(first ? "message.beutegolem.first_find" : "message.beutegolem.find", displayGolemName(),
                        stack.getDisplayName(), area.title()).withStyle(ChatFormatting.GOLD);
                for (ServerPlayer player : server.players()) {
                    if (player.position().distanceToSqr(worldPosition.getCenter()) < ANNOUNCE_DISTANCE * ANNOUNCE_DISTANCE) {
                        player.sendSystemMessage(text);
                    }
                }
            }
        }
        if (complete(area)) {
            outlookVersion++;
        }
    }

    private void fall(LivingEntity enemy) {
        health = 1;
        fallen = true;
        bag.keep(1 - GolemConfig.FALL_LOSS.get(), enemy.level().random);
        comeHome(Component.translatable("log.beutegolem.fallen", enemy.getType().getDescription()).withStyle(ChatFormatting.RED));
    }

    // ---------------------------------------------------------------- Ausrüstung

    /** Nutzt ein Teil ab, aber nie so weit, dass es zerbricht. */
    private void wear(ServerLevel server, ItemStack stack, int amount) {
        if (!stack.isDamageableItem() || GearStats.worn(stack) || server.random.nextDouble() >= GolemConfig.WEAR.get()) {
            return;
        }
        int limit = stack.getMaxDamage() - 1 - stack.getDamageValue();
        stack.hurtAndBreak(Math.min(amount, limit), server, (LivingEntity) null, item -> { });
        if (GearStats.worn(stack)) {
            log(Component.translatable("log.beutegolem.worn", stack.getHoverName()).withStyle(ChatFormatting.RED));
            gearChanged();
        }
    }

    /** Reparatur aus Erfahrung, wie beim Spieler. */
    private void mend(ServerLevel server, int experience) {
        for (int i = 0; i < GEAR.length && experience > 0; i++) {
            ItemStack stack = items.getStackInSlot(i);
            int repaired = stack.isDamaged() ? Math.min(stack.getDamageValue(), EnchantmentHelper.modifyDurabilityToRepairFromXp(server, stack, experience)) : 0;
            if (repaired > 0) {
                repair(stack, repaired);
                return;
            }
        }
    }

    private void repair(ItemStack stack, int amount) {
        boolean worn = GearStats.worn(stack);
        stack.setDamageValue(Math.max(0, stack.getDamageValue() - amount));
        if (worn) {
            gearChanged();
        }
        touch();
    }

    /** Vorräte flicken erst die Ausrüstung, dann den Golem selbst. */
    private void useSupplies() {
        for (int slot = FIRST_SUPPLY; slot < SLOTS; slot++) {
            ItemStack supply = items.getStackInSlot(slot);
            if (supply.isEmpty()) {
                continue;
            }
            for (int i = 0; i < GEAR.length; i++) {
                ItemStack gear = items.getStackInSlot(i);
                // Ein Stück repariert ein Viertel, so wie am Amboss. Vorher wäre es Verschwendung.
                if (gear.isDamageableItem() && gear.getDamageValue() * 4 >= gear.getMaxDamage() && gear.getItem().isValidRepairItem(gear, supply)) {
                    items.extractItem(slot, 1, false);
                    repair(gear, Math.max(1, gear.getMaxDamage() / 4));
                    return;
                }
            }
            float each = ModContent.patch(supply);
            if (each > 0 && health < maxHealth * 0.6 && phase != Phase.LEAVING) {
                int used = (int) Math.min(Math.min(PATCH_AMOUNT, supply.getCount()), Math.ceil((maxHealth - health) / each));
                items.extractItem(slot, used, false);
                health = Math.min(maxHealth, health + used * each);
                touch();
                return;
            }
        }
    }

    private void gearChanged() {
        stats = null;
        outlookVersion++;
        dressGolem();
        touch();
    }

    /** Alles, was gerade wirkt. */
    private Map<EquipmentSlot, ItemStack> activeGear() {
        Map<EquipmentSlot, ItemStack> gear = new EnumMap<>(EquipmentSlot.class);
        for (int i = 0; i < GEAR.length; i++) {
            ItemStack stack = items.getStackInSlot(i);
            if (!stack.isEmpty() && !GearStats.worn(stack)) {
                gear.put(GEAR[i], stack);
            }
        }
        return gear;
    }

    public GearStats stats() {
        if (stats == null) {
            Map<EquipmentSlot, ItemStack> gear = activeGear();
            stats = GearStats.of(gear, level(), body(), this::rune);
            maxHealth = stats.health();
            if (stunt != null) {
                for (EquipmentSlot slot : GEAR) {
                    stunt.setItemSlot(slot, gear.getOrDefault(slot, ItemStack.EMPTY).copy());
                }
            }
        }
        return stats;
    }

    private GolemEntity stunt(ServerLevel server) {
        if (stunt == null) {
            stunt = new GolemEntity(ModContent.GOLEM.get(), server);
            stats = null;
            stats();
        }
        return stunt;
    }

    @Nullable
    private static EquipmentSlot armorSlot(ItemStack stack) {
        EquipmentSlot special = stack.getEquipmentSlot();
        if (special != null) {
            return special;
        }
        Equipable equipable = Equipable.get(stack);
        return equipable == null ? null : equipable.getEquipmentSlot();
    }

    private static boolean isWeapon(ItemStack stack) {
        if (stack.getItem() instanceof BowItem || stack.getItem() instanceof CrossbowItem) {
            return true;
        }
        boolean[] damage = {false};
        stack.forEachModifier(EquipmentSlot.MAINHAND, (attribute, modifier) -> damage[0] |= attribute.is(Attributes.ATTACK_DAMAGE) && modifier.amount() > 0);
        return damage[0];
    }

    private static boolean isOffhand(ItemStack stack) {
        if (stack.canPerformAction(ItemAbilities.SHIELD_BLOCK) || stack.is(Items.TOTEM_OF_UNDYING)) {
            return true;
        }
        EquipmentSlot slot = armorSlot(stack);
        if (slot != null && slot.isArmor()) {
            return false;
        }
        for (Area.Hazard hazard : Area.Hazard.values()) {
            if (stack.is(hazard.items)) {
                return true;
            }
        }
        return false;
    }

    private boolean fits(int slot, ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        if (slot < WEAPON) {
            return armorSlot(stack) == GEAR[slot];
        }
        if (slot == WEAPON) {
            return isWeapon(stack);
        }
        if (slot == OFFHAND) {
            return isOffhand(stack);
        }
        if (slot == BODY) {
            return stack.getItem() instanceof BodyItem;
        }
        if (slot < FIRST_SUPPLY) {
            if (!(stack.getItem() instanceof RuneItem rune) || slot - FIRST_RUNE >= GolemMath.runeSlots(level())) {
                return false;
            }
            // Jede Rune nur in einem Platz, sonst wäre die Wahl keine.
            for (int i = FIRST_RUNE; i < FIRST_SUPPLY; i++) {
                if (i != slot && items.getStackInSlot(i).getItem() instanceof RuneItem other && other.rune == rune.rune) {
                    return false;
                }
            }
            return true;
        }
        return ModContent.patch(stack) > 0 || isRepairMaterial(stack);
    }

    private boolean isRepairMaterial(ItemStack stack) {
        for (int i = 0; i < GEAR.length; i++) {
            ItemStack gear = items.getStackInSlot(i);
            if (!gear.isEmpty() && gear.getItem().isValidRepairItem(gear, stack)) {
                return true;
            }
        }
        return false;
    }

    // ---------------------------------------------------------------- Bedienung in der Welt

    public void open(Player player) {
        player.openMenu(this);
    }

    /**
     * Kern, Ausrüstung, Runen und Flickzeug gehen direkt aus der Hand hinein. Ausrüstung wird getauscht, wenn schon etwas
     * da ist. Gibt {@code false} zurück, wenn der Gegenstand hier nichts bewirkt.
     */
    public boolean useByHand(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.isEmpty() || level == null) {
            return false;
        }
        boolean client = level.isClientSide;
        if (stack.is(ModContent.CORE)) {
            if (phase != Phase.NONE) {
                return false;
            }
            if (!client) {
                if (!player.hasInfiniteMaterials()) {
                    stack.shrink(1);
                }
                awaken();
            }
            return true;
        }
        if (phase == Phase.NONE) {
            return false;
        }
        for (int slot = 0; slot < SLOTS; slot++) {
            if (!fits(slot, stack)) {
                continue;
            }
            ItemStack old = items.getStackInSlot(slot);
            if (slot > BODY) {
                int room = items.getSlotLimit(slot) - old.getCount();
                if (!old.isEmpty() && !ItemStack.isSameItemSameComponents(old, stack) || room <= 0) {
                    continue;
                }
                if (!client) {
                    ItemStack rest = items.insertItem(slot, stack.copy(), false);
                    if (!player.hasInfiniteMaterials()) {
                        player.setItemInHand(hand, rest);
                    }
                }
                return true;
            }
            if (ItemStack.isSameItemSameComponents(old, stack)) {
                return false;
            }
            if (!client) {
                items.setStackInSlot(slot, stack.copyWithCount(1));
                stack.consume(1, player);
                if (!old.isEmpty()) {
                    player.getInventory().placeItemBackInInventory(old);
                }
                level.playSound(null, worldPosition, SoundEvents.ARMOR_EQUIP_IRON.value(), SoundSource.BLOCKS, 1, 0.8f);
            }
            return true;
        }
        return false;
    }

    /** Aus dem Kern wird ein Golem. */
    public void awaken() {
        if (phase != Phase.NONE) {
            return;
        }
        phase = Phase.HOME;
        stats = null;
        health = stats().health();
        log.clear();
        log(Component.translatable("log.beutegolem.awake").withStyle(ChatFormatting.AQUA));
        if (level instanceof ServerLevel server) {
            Vec3 door = doorstep();
            server.sendParticles(ParticleTypes.CLOUD, door.x, door.y + 1, door.z, 30, 0.4, 0.8, 0.4, 0.05);
            server.playSound(null, worldPosition, SoundEvents.IRON_GOLEM_REPAIR, SoundSource.BLOCKS, 1, 0.6f);
            keepGolemAtHome(server);
            if (golem != null) {
                golem.walkOut(getBlockState().getValue(GateBlock.FACING));
            }
        }
        outlookVersion++;
        touch();
    }

    public void setGolemName(@Nullable Component name) {
        golemName = name;
        dressGolem();
        touch();
    }

    @Nullable
    public Component golemName() {
        return golemName;
    }

    public Component displayGolemName() {
        return golemName == null ? Component.translatable("entity.beutegolem.golem") : golemName;
    }

    // ---------------------------------------------------------------- Gebiete

    public List<Area.Active> areas() {
        return level == null ? List.of() : Area.active(level.registryAccess());
    }

    @Nullable
    public Area.Active area(@Nullable ResourceLocation id) {
        return id == null ? null : areas().stream().filter(a -> a.id().equals(id)).findFirst().orElse(null);
    }

    /** Das gewählte Gebiet, am Anfang einfach das erste. */
    @Nullable
    public Area.Active chosenArea() {
        Area.Active area = area(chosen);
        if (area == null || !unlocked(area)) {
            area = areas().stream().filter(this::unlocked).findFirst().orElse(null);
        }
        return area;
    }

    public boolean unlocked(Area.Active area) {
        return area.area().requires().map(id -> cleared.getOrDefault(id, 0) >= area.area().requiresStage() || area(id) == null).orElse(true);
    }

    public int clearedStage(Area.Active area) {
        return cleared.getOrDefault(area.id(), 0);
    }

    public int openStages(Area.Active area) {
        return Math.min(GolemMath.MAX_STAGE, clearedStage(area) + 1);
    }

    /** Eingestellte Stufe dieses Gebiets. */
    public int stage(Area.Active area) {
        return Math.clamp(stages.getOrDefault(area.id(), 1), 1, openStages(area));
    }

    public void choose(int index) {
        List<Area.Active> areas = areas();
        if (index >= 0 && index < areas.size() && unlocked(areas.get(index))) {
            chosen = areas.get(index).id();
            touch();
        }
    }

    public void changeStage(int by) {
        Area.Active area = chosenArea();
        if (area != null) {
            stages.put(area.id(), Math.clamp(stage(area) + by, 1, openStages(area)));
            outlookVersion++;
            touch();
        }
    }

    private static String findKey(ResourceLocation area, Area.Find find) {
        return area + "|" + find.item();
    }

    public boolean found(Area.Active area, Area.Find find) {
        return found.contains(findKey(area.id(), find));
    }

    /** Wer alle Funde eines Gebiets hat, bekommt dort mehr Beute. */
    public boolean complete(Area.Active area) {
        return !area.finds().isEmpty() && area.finds().stream().allMatch(f -> found(area, f));
    }

    /** Wie die Reise in dieses Gebiet auf der eingestellten Stufe wohl ausgeht. */
    public GolemMath.Outlook outlook(ServerLevel server, Area.Active area) {
        int stage = stage(area);
        double sum = 0;
        double weights = 0;
        for (Area.Encounter encounter : area.mobs()) {
            sum += expectedLoss(server, area, encounter, false, stage) * encounter.weight();
            weights += encounter.weight();
        }
        double leader = expectedLoss(server, area, area.area().leader(), true, stage);
        return GolemMath.outlook(sum / weights, leader, stats().health() * GolemMath.leech(rune(Rune.LEECH)), stats().health());
    }

    private double expectedLoss(ServerLevel server, Area.Active area, Area.Encounter encounter, boolean leader, int stage) {
        LivingEntity enemy = mob(server, encounter);
        if (enemy == null) {
            return 0;
        }
        double hits = Math.ceil(healthOf(encounter, enemy, leader, stage) / Math.max(0.01, golemDamage(server, enemy)));
        double pace = GolemMath.attackTicks(stats().speed());
        double ticks = pace / 2 + (hits - 1) * pace;
        if (ticks > MAX_FIGHT_TICKS) {
            return Double.MAX_VALUE / 100;
        }
        double raw = damageOf(encounter, enemy, leader, stage);
        double struck = Math.floor((ticks + 1) / MOB_ATTACK_TICKS) * (stats().shield() ? 1 - 1.0 / GolemMath.SHIELD_EVERY : 1);
        return raw <= 0 ? 0 : struck * damageTaken(server, area, enemy, raw);
    }

    // ---------------------------------------------------------------- Beute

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
            if (target == null || server.getBlockEntity(worldPosition.relative(side)) instanceof GateBlockEntity) {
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

    // ---------------------------------------------------------------- Werte

    private void log(Component line) {
        log.add(line);
        while (log.size() > LOG_LINES) {
            log.removeFirst();
        }
        touch();
    }

    private void touch() {
        dirty = true;
        setChanged();
    }

    public int rune(Rune rune) {
        int open = GolemMath.runeSlots(level());
        for (int i = 0; i < open; i++) {
            ItemStack stack = items.getStackInSlot(FIRST_RUNE + i);
            if (stack.getItem() instanceof RuneItem item && item.rune == rune) {
                return Math.min(GolemMath.MAX_RUNE, stack.getCount());
            }
        }
        return 0;
    }

    public int body() {
        return items.getStackInSlot(BODY).getItem() instanceof BodyItem body ? body.tier : 0;
    }

    public int level() {
        return GolemMath.level(experience);
    }

    public long experience() {
        return experience;
    }

    /** Setzt die Erfahrung direkt, gedacht für Tests. */
    public void setExperience(long value) {
        experience = value;
        gearChanged();
    }

    /** Schaltet ein Gebiet frei, gedacht für Tests. */
    public void setCleared(ResourceLocation area, int stage) {
        cleared.put(area, stage);
        outlookVersion++;
        touch();
    }

    public void setHealth(double value) {
        health = Math.clamp(value, 1, stats().health());
        touch();
    }

    public Phase phase() {
        return phase;
    }

    public boolean hasGolem() {
        return phase != Phase.NONE;
    }

    @Nullable
    public GolemEntity golem() {
        return golem;
    }

    public boolean fallen() {
        return fallen;
    }

    public double health() {
        return health;
    }

    public double maxHealth() {
        return maxHealth;
    }

    public boolean fighting() {
        return fighting;
    }

    /** Wie viele Kämpfe dieser Reise schon vorbei sind. */
    public int fight() {
        return fight;
    }

    @Nullable
    public ResourceLocation mob() {
        return mob;
    }

    public double mobHealth() {
        return mobHealth;
    }

    public double mobMaxHealth() {
        return mobMaxHealth;
    }

    public int golemHits() {
        return golemHits;
    }

    public int mobHits() {
        return mobHits;
    }

    @Nullable
    public ResourceLocation tripArea() {
        return tripArea;
    }

    public int tripStage() {
        return tripStage;
    }

    public boolean repeat() {
        return repeat;
    }

    public void toggleRepeat() {
        repeat = !repeat;
        touch();
    }

    public boolean autoOutput() {
        return autoOutput;
    }

    public void toggleAutoOutput() {
        autoOutput = !autoOutput;
        touch();
    }

    public List<Component> log() {
        return log;
    }

    public long totalKills() {
        return totalKills;
    }

    public int trips() {
        return trips;
    }

    public ItemStackHandler items() {
        return items;
    }

    public LootStore loot() {
        return loot;
    }

    public LootStore bag() {
        return bag;
    }

    public IItemHandler automationItems(@Nullable Direction side) {
        return side == Direction.UP ? supplyInput : lootOutput;
    }

    int signal() {
        return switch (phase) {
            case NONE -> 0;
            case HOME -> 1;
            case LEAVING -> 2;
            case AWAY -> Math.min(15, 2 + 13 * fight / GolemMath.FIGHTS);
        };
    }

    boolean isEmpty() {
        for (int i = 0; i < SLOTS; i++) {
            if (!items.getStackInSlot(i).isEmpty()) {
                return false;
            }
        }
        return phase == Phase.NONE && loot.isEmpty();
    }

    // ---------------------------------------------------------------- Spielerseite

    /** Nur auf der Spielerseite: merkt sich, wann zuletzt zugeschlagen wurde. */
    private long golemHitTime = Long.MIN_VALUE / 2;
    private long mobHitTime = Long.MIN_VALUE / 2;

    public long golemHitTime() {
        return golemHitTime;
    }

    public long mobHitTime() {
        return mobHitTime;
    }

    // ---------------------------------------------------------------- Menü, Speichern, Abgleich

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        sync();
        return new GateMenu(id, inventory, this);
    }

    @Override
    public void writeClientSideData(AbstractContainerMenu menu, RegistryFriendlyByteBuf buffer) {
        buffer.writeBlockPos(worldPosition);
    }

    private void updateMenus(ServerLevel server) {
        for (ServerPlayer player : server.players()) {
            if (player.containerMenu instanceof GateMenu menu && menu.gate == this
                    && (menu.sentLoot != loot.version() || menu.sentBag != bag.version() || menu.sentOutlook != outlookVersion)) {
                menu.sentLoot = loot.version();
                menu.sentBag = bag.version();
                menu.sentOutlook = outlookVersion;
                List<Integer> outlooks = phase == Phase.NONE ? List.of()
                        : areas().stream().map(a -> outlook(server, a).ordinal()).toList();
                PacketDistributor.sendToPlayer(player, GatePayload.of(menu.containerId, loot, bag, outlooks));
            }
        }
    }

    private void sync() {
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    private void saveBasics(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt("phase", phase.ordinal());
        if (golemName != null) {
            tag.putString("name", Component.Serializer.toJson(golemName, registries));
        }
        tag.putLong("experience", experience);
        tag.putDouble("health", health);
        tag.putBoolean("fallen", fallen);
        if (chosen != null) {
            tag.putString("chosen", chosen.toString());
        }
        tag.put("stages", saveMap(stages));
        tag.put("cleared", saveMap(cleared));
        ListTag finds = new ListTag();
        found.forEach(key -> finds.add(StringTag.valueOf(key)));
        tag.put("found", finds);
        tag.putBoolean("repeat", repeat);
        tag.putBoolean("auto_output", autoOutput);
        tag.putLong("kills", totalKills);
        tag.putInt("trips", trips);
        if (tripArea != null) {
            tag.putString("trip_area", tripArea.toString());
        }
        tag.putInt("trip_stage", tripStage);
        tag.putInt("fight", fight);
        tag.putBoolean("fighting", fighting);
        if (mob != null) {
            tag.putString("mob", mob.toString());
        }
        tag.putDouble("mob_health", mobHealth);
        tag.putDouble("mob_max_health", mobMaxHealth);
        ListTag lines = new ListTag();
        log.forEach(line -> lines.add(StringTag.valueOf(Component.Serializer.toJson(line, registries))));
        tag.put("log", lines);
        tag.put("items", items.serializeNBT(registries));
    }

    private static CompoundTag saveMap(Map<ResourceLocation, Integer> map) {
        CompoundTag tag = new CompoundTag();
        map.forEach((key, value) -> tag.putInt(key.toString(), value));
        return tag;
    }

    private static void loadMap(Map<ResourceLocation, Integer> map, CompoundTag tag) {
        map.clear();
        for (String key : tag.getAllKeys()) {
            ResourceLocation id = ResourceLocation.tryParse(key);
            if (id != null) {
                map.put(id, tag.getInt(key));
            }
        }
    }

    @Nullable
    private static ResourceLocation loadId(CompoundTag tag, String key) {
        return tag.contains(key) ? ResourceLocation.tryParse(tag.getString(key)) : null;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        saveBasics(tag, registries);
        tag.putInt("timer", timer);
        tag.putInt("fight_ticks", fightTicks);
        tag.put("bag", bag.save(registries));
        tag.put("loot", loot.save(registries));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        phase = Phase.values()[Math.clamp(tag.getInt("phase"), 0, Phase.values().length - 1)];
        golemName = tag.contains("name") ? Component.Serializer.fromJson(tag.getString("name"), registries) : null;
        experience = tag.getLong("experience");
        health = tag.getDouble("health");
        fallen = tag.getBoolean("fallen");
        chosen = loadId(tag, "chosen");
        loadMap(stages, tag.getCompound("stages"));
        loadMap(cleared, tag.getCompound("cleared"));
        found.clear();
        tag.getList("found", Tag.TAG_STRING).forEach(key -> found.add(key.getAsString()));
        repeat = tag.getBoolean("repeat");
        autoOutput = !tag.contains("auto_output") || tag.getBoolean("auto_output");
        totalKills = tag.getLong("kills");
        trips = tag.getInt("trips");
        tripArea = loadId(tag, "trip_area");
        tripStage = Math.clamp(tag.getInt("trip_stage"), 1, GolemMath.MAX_STAGE);
        fight = tag.getInt("fight");
        fighting = tag.getBoolean("fighting");
        mob = loadId(tag, "mob");
        mobHealth = tag.getDouble("mob_health");
        mobMaxHealth = tag.getDouble("mob_max_health");
        log.clear();
        for (Tag line : tag.getList("log", Tag.TAG_STRING)) {
            Component text = Component.Serializer.fromJson(line.getAsString(), registries);
            if (text != null) {
                log.add(text);
            }
        }
        items.deserializeNBT(registries, tag.getCompound("items"));
        stats = null;
        if (tag.contains("loot")) {
            timer = tag.getInt("timer");
            fightTicks = tag.getInt("fight_ticks");
            bag.load(tag.getList("bag", Tag.TAG_COMPOUND), registries);
            loot.load(tag.getList("loot", Tag.TAG_COMPOUND), registries);
        }
        if (tag.contains("max_health")) {
            maxHealth = tag.getDouble("max_health");
            long now = level == null ? 0 : level.getGameTime();
            if (tag.getInt("golem_hits") != golemHits) {
                golemHits = tag.getInt("golem_hits");
                golemHitTime = now;
            }
            if (tag.getInt("mob_hits") != mobHits) {
                mobHits = tag.getInt("mob_hits");
                mobHitTime = now;
            }
        }
    }

    /** Die Beute bleibt hier weg, sie geht nur an offene Menüs. */
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        saveBasics(tag, registries);
        tag.putDouble("max_health", maxHealth);
        tag.putInt("golem_hits", golemHits);
        tag.putInt("mob_hits", mobHits);
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
