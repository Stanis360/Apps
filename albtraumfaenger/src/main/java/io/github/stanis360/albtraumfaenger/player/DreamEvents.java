package io.github.stanis360.albtraumfaenger.player;

import io.github.stanis360.albtraumfaenger.Albtraumfaenger;
import io.github.stanis360.albtraumfaenger.DreamConfig;
import io.github.stanis360.albtraumfaenger.block.CatcherBlockEntity;
import io.github.stanis360.albtraumfaenger.block.CushionBlockEntity;
import io.github.stanis360.albtraumfaenger.logic.DreamMath;
import io.github.stanis360.albtraumfaenger.logic.Fear;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.MobSpawnEvent;
import net.neoforged.neoforge.event.entity.player.CanContinueSleepingEvent;
import net.neoforged.neoforge.event.entity.player.CanPlayerSleepEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerWakeUpEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Schlafen neben dem Traumfänger und die Wirkung der Gaben. */
public final class DreamEvents {
    /** Vor Tick 100 würde das Spiel sonst die Zeit vorspulen. Ein Nickerchen am Tag soll das nicht tun. */
    private static final int NAP_TICKS = 90;
    /** Schlafen nachts nicht alle Spieler, träumt man trotzdem nach dieser Zeit. */
    private static final int LONELY_NIGHT_TICKS = 140;
    private static final int DEEP_SLEEP = 90;
    private static final int NIGHT_VISION_TICKS = 400;
    private static final int NIGHT_VISION_RENEW = 260;
    private static final int AIR_RENEW = 10;
    private static final int FULL = 18;
    private static final int VOID_MARGIN = 12;
    private static final ResourceLocation WATER_ID = Albtraumfaenger.id("tiefsee");

    private static final class Sleeper {
        double tired = 1;
        int ticks;
        Vec3 safe;
    }

    private static final Map<ServerPlayer, Sleeper> SLEEPERS = new WeakHashMap<>();

    private DreamEvents() {}

    private static Sleeper sleeper(ServerPlayer player) {
        return SLEEPERS.computeIfAbsent(player, p -> new Sleeper());
    }

    public static void award(ServerPlayer player, String name) {
        AdvancementHolder advancement = player.server.getAdvancements().get(Albtraumfaenger.id(name));
        if (advancement != null) {
            player.getAdvancements().getOrStartProgress(advancement).getRemainingCriteria()
                    .forEach(criterion -> player.getAdvancements().award(advancement, criterion));
        }
    }

    // ---------------------------------------------------------------- Schlafen

    @SubscribeEvent
    static void beforeSleep(CanPlayerSleepEvent event) {
        ServerPlayer player = event.getEntity();
        Sleeper sleeper = sleeper(player);
        // Beim Einschlafen setzt das Spiel diesen Zähler zurück, darum jetzt merken.
        sleeper.tired = DreamMath.tired(player.getStats().getValue(Stats.CUSTOM.get(Stats.TIME_SINCE_REST)));
        sleeper.ticks = 0;
        if (event.getProblem() == Player.BedSleepingProblem.NOT_POSSIBLE_NOW && DreamConfig.NAPS.get()
                && CatcherBlockEntity.nearBed(player, event.getPos()) != null) {
            event.setProblem(null);
        }
    }

    @SubscribeEvent
    static void stayAsleep(CanContinueSleepingEvent event) {
        if (event.getProblem() == Player.BedSleepingProblem.NOT_POSSIBLE_NOW && DreamConfig.NAPS.get() && event.getEntity() instanceof ServerPlayer player
                && player.getSleepingPos().map(bed -> CatcherBlockEntity.nearBed(player, bed)).orElse(null) != null) {
            event.setContinueSleeping(true);
        }
    }

    /** Die Nacht wurde übersprungen, während jemand neben einem Fänger schlief. */
    @SubscribeEvent
    static void wakeUp(PlayerWakeUpEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && player.getSleepTimer() >= DEEP_SLEEP) {
            player.getSleepingPos().ifPresent(bed -> dream(player, bed));
        }
    }

    private static void dream(ServerPlayer player, BlockPos bed) {
        CatcherBlockEntity catcher = CatcherBlockEntity.nearBed(player, bed);
        if (catcher == null) {
            return;
        }
        catcher.beginDream(sleeper(player).tired);
        player.displayClientMessage(Component.translatable("message.albtraumfaenger.caught"), true);
        player.level().playSound(null, catcher.getBlockPos(), SoundEvents.PHANTOM_AMBIENT, SoundSource.HOSTILE, 1, 0.6f);
        award(player, "first_dream");
    }

    // ---------------------------------------------------------------- Gaben

    @SubscribeEvent
    static void playerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (player.isSleeping()) {
            int ticks = ++sleeper(player).ticks;
            if (ticks >= (player.level().isDay() ? NAP_TICKS : LONELY_NIGHT_TICKS)
                    && player.getSleepingPos().map(bed -> CatcherBlockEntity.nearBed(player, bed)).orElse(null) != null) {
                player.stopSleepInBed(false, true);
            }
        }
        Gifts gifts = Gifts.of(player);
        if (gifts.owned() == 0) {
            return;
        }
        if (gifts.active(Fear.DARK)) {
            MobEffectInstance now = player.getEffect(MobEffects.NIGHT_VISION);
            if (now == null || now.endsWithin(NIGHT_VISION_RENEW)) {
                player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, NIGHT_VISION_TICKS, 0, true, false, false));
            }
        }
        if (gifts.active(Fear.DEEP) && player.tickCount % AIR_RENEW == 0) {
            player.setAirSupply(player.getMaxAirSupply());
        }
        if (player.tickCount % 20 == 0) {
            water(player, Attributes.SUBMERGED_MINING_SPEED, 0.8, gifts.active(Fear.DEEP));
            water(player, Attributes.WATER_MOVEMENT_EFFICIENCY, 0.6, gifts.active(Fear.DEEP));
        }
        if (gifts.active(Fear.FIRE) && player.isOnFire()) {
            player.clearFire();
        }
        if (gifts.active(Fear.HUNGER) && player.tickCount % 40 == 0 && player.getFoodData().getFoodLevel() < FULL) {
            player.getFoodData().setFoodLevel(player.getFoodData().getFoodLevel() + 1);
        }
        if (gifts.active(Fear.HEIGHT) && DreamConfig.VOID_RESCUE.get()) {
            rescue(player);
        }
    }

    private static void water(ServerPlayer player, Holder<Attribute> attribute, double amount, boolean on) {
        AttributeInstance value = player.getAttribute(attribute);
        if (value == null || value.hasModifier(WATER_ID) == on) {
            return;
        }
        if (on) {
            value.addTransientModifier(new AttributeModifier(WATER_ID, amount, AttributeModifier.Operation.ADD_VALUE));
        } else {
            value.removeModifier(WATER_ID);
        }
    }

    /** Wer ins Nichts fällt, steht wieder dort, wo er zuletzt festen Boden hatte. */
    private static void rescue(ServerPlayer player) {
        Sleeper memory = sleeper(player);
        if (player.onGround() && !player.isPassenger() && player.level().getBlockState(player.getOnPos()).isCollisionShapeFullBlock(player.level(), player.getOnPos())) {
            memory.safe = Vec3.atBottomCenterOf(player.getOnPos().above());
        } else if (player.getY() < player.level().getMinBuildHeight() - VOID_MARGIN && memory.safe != null && !player.isSpectator()) {
            player.setDeltaMovement(Vec3.ZERO);
            player.hurtMarked = true;
            player.teleportTo(memory.safe.x, memory.safe.y, memory.safe.z);
            player.resetFallDistance();
            player.level().playSound(null, player.blockPosition(), SoundEvents.PHANTOM_FLAP, SoundSource.PLAYERS, 1, 1.2f);
        }
    }

    @SubscribeEvent
    static void changeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            sleeper(player).safe = null;
        }
    }

    @SubscribeEvent
    static void hurt(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getSource().is(DamageTypeTags.IS_FIRE) && Gifts.active(player, Fear.FIRE)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    static void fall(LivingFallEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && Gifts.active(player, Fear.HEIGHT)) {
            event.setCanceled(true);
        }
    }

    /** Monster beachten den Spieler erst, wenn er sie angreift. Bosse lassen sich nicht täuschen. */
    @SubscribeEvent
    static void target(LivingChangeTargetEvent event) {
        LivingEntity hunter = event.getEntity();
        if (event.getNewAboutToBeSetTarget() instanceof ServerPlayer player && hunter instanceof Mob && hunter.getLastHurtByMob() != player
                && !hunter.getType().is(Tags.EntityTypes.BOSSES) && Gifts.active(player, Fear.SILENCE)) {
            event.setCanceled(true);
        }
    }

    // ---------------------------------------------------------------- Wächter

    @SubscribeEvent
    static void spawn(MobSpawnEvent.SpawnPlacementCheck event) {
        MobSpawnType type = event.getSpawnType();
        if (event.getDefaultResult() && event.getEntityType().getCategory() == MobCategory.MONSTER
                && (type == MobSpawnType.NATURAL || type == MobSpawnType.PATROL || type == MobSpawnType.REINFORCEMENT)
                && CushionBlockEntity.guarded(event.getLevel().getLevel(), event.getPos())) {
            event.setResult(MobSpawnEvent.SpawnPlacementCheck.Result.FAIL);
        }
    }
}
