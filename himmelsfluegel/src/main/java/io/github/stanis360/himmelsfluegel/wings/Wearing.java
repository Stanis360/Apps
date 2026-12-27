package io.github.stanis360.himmelsfluegel.wings;

import io.github.stanis360.himmelsfluegel.Himmelsfluegel;
import io.github.stanis360.himmelsfluegel.WingConfig;
import io.github.stanis360.himmelsfluegel.logic.Mode;
import io.github.stanis360.himmelsfluegel.logic.Trick;
import io.github.stanis360.himmelsfluegel.logic.WingMath;
import io.github.stanis360.himmelsfluegel.net.FlightNews;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Die Seite des Servers: wer fliegen darf, wie weit jemand geflogen ist und was die Tricks bewirken. */
public final class Wearing {
    private static final ResourceLocation FLY = Himmelsfluegel.id("free_flight");

    private Wearing() {}

    public static void allowFlight(Player player) {
        AttributeInstance flight = player.getAttribute(NeoForgeMod.CREATIVE_FLIGHT);
        if (flight == null) {
            return;
        }
        boolean wanted = Wings.of(player).uses(Trick.FREE);
        if (wanted != flight.hasModifier(FLY)) {
            if (wanted) {
                flight.addTransientModifier(new AttributeModifier(FLY, 1, AttributeModifier.Operation.ADD_VALUE));
            } else {
                flight.removeModifier(FLY);
            }
        }
    }

    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        allowFlight(event.getEntity());
    }

    public static void onTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            tick(player);
        }
    }

    public static void tick(ServerPlayer player) {
        allowFlight(player);
        Wings wings = Wings.of(player);
        Flight flight = Flight.of(player);
        if (!wings.worn() || player.isSpectator()) {
            if (flight.mode != Mode.NONE) {
                stop(player);
            }
            flight.last = null;
            return;
        }
        if (flight.mode == Mode.DIVE && player.onGround()) {
            stop(player);
        }
        flight.tick(player, wings);
        boolean over = switch (flight.mode) {
            case NONE -> false;
            case GLIDE -> player.onGround();
            case ROLL_LEFT, ROLL_RIGHT -> flight.modeTicks > WingMath.ROLL_TICKS;
            case BOOST, DIVE -> !player.getAbilities().flying || !flight.windy();
            case HOVER -> !player.getAbilities().flying;
        };
        if (over || flight.mode.trick() != null && !wings.uses(flight.mode.trick())) {
            stop(player);
        }
        distance(player, flight);
        if (player.tickCount % 20 == 0) {
            save(player, flight);
            if (flight.wind < 1) {
                PacketDistributor.sendToPlayer(player, FlightNews.wind(player));
            }
        }
        if (player.tickCount % 10 == 0) {
            remember(player, flight);
        }
        if (player.tickCount % 4 == 0 && wings.uses(Trick.CATCH) && falls(player)) {
            catchFalling(player, flight);
        }
    }

    // ---------------------------------------------------------------- Strecke

    private static void distance(ServerPlayer player, Flight flight) {
        Vec3 now = player.position();
        if (flight.last != null && (player.getAbilities().flying || flight.mode == Mode.GLIDE || player.isFallFlying()) && !player.isPassenger()) {
            double step = now.distanceTo(flight.last);
            if (step < WingMath.LONGEST_STEP) {
                flight.unsavedMetres += step * WingConfig.GROWTH.get();
            }
        }
        flight.last = now;
    }

    static void save(ServerPlayer player, Flight flight) {
        if (flight.unsavedMetres <= 0) {
            return;
        }
        Wings before = Wings.of(player);
        double metres = flight.unsavedMetres;
        flight.unsavedMetres = 0;
        if (before.readyToGrow()) {
            return;
        }
        Wings after = before.withMetres(before.metres() + metres);
        Wings.set(player, after);
        if (after.readyToGrow()) {
            player.displayClientMessage(Component.translatable("message.himmelsfluegel.ready", Component.keybind("key.himmelsfluegel.menu")), false);
            player.level().playSound(null, player.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.8f, 0.7f);
        }
    }

    // ---------------------------------------------------------------- Tricks

    /** Der Spieler möchte in diesen Zustand. Geht das nicht, bleibt es beim alten, und der Client erfährt es. */
    public static void request(ServerPlayer player, Mode mode) {
        Wings wings = Wings.of(player);
        Flight flight = Flight.of(player);
        boolean allowed = wings.worn() && (mode.trick() == null || wings.uses(mode.trick()) && player.getAbilities().flying)
                && (!mode.usesWind() || flight.windy())
                && (!mode.rolls() || flight.rollCooldown == 0);
        if (!allowed) {
            PacketDistributor.sendToPlayer(player, FlightNews.of(player));
            return;
        }
        change(player, mode, false);
    }

    /** Der Server beendet einen Zustand von sich aus, das muss auch der eigene Client erfahren. */
    private static void stop(ServerPlayer player) {
        change(player, Mode.NONE, true);
    }

    private static void change(ServerPlayer player, Mode mode, boolean tellSelf) {
        Flight flight = Flight.of(player);
        if (flight.mode == mode) {
            return;
        }
        if (flight.mode == Mode.DIVE && player.onGround()) {
            shock(player);
        }
        flight.change(mode);
        if (mode.rolls()) {
            flight.rollCooldown = WingMath.ROLL_COOLDOWN;
            Goals.give(player, "rolled");
            player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.7f, 1.5f);
        } else if (mode == Mode.BOOST) {
            Goals.give(player, "boosted");
            player.level().playSound(null, player.blockPosition(), SoundEvents.ENDER_DRAGON_FLAP, SoundSource.PLAYERS, 0.35f, 1.6f);
        } else if (mode == Mode.HOVER) {
            Goals.give(player, "hovered");
        }
        PacketDistributor.sendToPlayersTrackingEntity(player, FlightNews.of(player));
        if (tellSelf) {
            PacketDistributor.sendToPlayer(player, FlightNews.of(player));
        }
    }

    private static void shock(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        double radius = WingMath.SHOCK_RADIUS;
        float damage = WingMath.shockDamage(Wings.of(player).stage());
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, new AABB(player.blockPosition()).inflate(radius, 3, radius), e -> e instanceof Enemy && e.isAlive())) {
            if (target.distanceTo(player) <= radius + 1) {
                target.hurt(level.damageSources().playerAttack(player), damage);
                Vec3 away = target.position().subtract(player.position());
                target.knockback(1.6, -away.x, -away.z);
                target.push(0, 0.35, 0);
            }
        }
        for (int ring = 1; ring <= 3; ring++) {
            int count = 14 * ring;
            for (int i = 0; i < count; i++) {
                double angle = Math.PI * 2 * i / count;
                level.sendParticles(ParticleTypes.CLOUD, player.getX() + Math.cos(angle) * ring * 1.6, player.getY() + 0.15, player.getZ() + Math.sin(angle) * ring * 1.6, 0, Math.cos(angle), 0.05, Math.sin(angle), 0.35);
            }
        }
        level.sendParticles(ParticleTypes.GUST_EMITTER_SMALL, player.getX(), player.getY() + 0.3, player.getZ(), 1, 0, 0, 0, 0);
        level.playSound(null, player.blockPosition(), SoundEvents.MACE_SMASH_GROUND_HEAVY, SoundSource.PLAYERS, 1, 0.9f);
        Goals.give(player, "shockwave");
    }

    /** Merkt sich den letzten Boden, auf dem man sicher steht. */
    private static void remember(ServerPlayer player, Flight flight) {
        BlockPos under = player.getOnPos();
        if (player.onGround() && !player.isPassenger() && player.level().getBlockState(under).isFaceSturdy(player.level(), under, Direction.UP)) {
            flight.safe = GlobalPos.of(player.level().dimension(), player.blockPosition());
        }
    }

    private static boolean falls(ServerPlayer player) {
        if (player.isCreative() || player.isPassenger() || !player.isAlive()) {
            return false;
        }
        int bottom = player.level().getMinBuildHeight();
        if (player.getY() < bottom) {
            return true;
        }
        if (player.onGround() || player.getAbilities().flying || player.isFallFlying()) {
            return false;
        }
        if (player.fallDistance < WingMath.CATCH_AFTER) {
            return false;
        }
        BlockPos.MutableBlockPos pos = player.blockPosition().mutable();
        while (pos.getY() >= bottom) {
            if (!player.level().getBlockState(pos).isAir()) {
                return false;
            }
            pos.move(0, -1, 0);
        }
        return true;
    }

    private static void catchFalling(ServerPlayer player, Flight flight) {
        whirl(player);
        GlobalPos safe = flight.safe;
        if (safe != null && safe.dimension() == player.level().dimension() && fits(player, safe.pos())) {
            Vec3 at = Vec3.atBottomCenterOf(safe.pos());
            player.teleportTo(at.x, at.y, at.z);
        } else {
            goHome(player);
        }
        settle(player, flight);
        Goals.give(player, "caught");
        player.displayClientMessage(Component.translatable("message.himmelsfluegel.caught"), true);
    }

    private static boolean fits(ServerPlayer player, BlockPos pos) {
        ServerLevel level = player.serverLevel();
        return !level.getBlockState(pos.below()).getCollisionShape(level, pos.below()).isEmpty()
                && level.noCollision(player, player.getDimensions(player.getPose()).makeBoundingBox(Vec3.atBottomCenterOf(pos)).deflate(0.01));
    }

    public static void flyHome(ServerPlayer player) {
        Flight flight = Flight.of(player);
        if (!Wings.of(player).uses(Trick.HOME) || flight.homeCooldown > 0 || player.isPassenger()) {
            return;
        }
        flight.homeCooldown = WingMath.HOME_COOLDOWN;
        whirl(player);
        goHome(player);
        settle(player, flight);
        Goals.give(player, "home");
    }

    private static void goHome(ServerPlayer player) {
        GlobalPos home = Wings.of(player).home().orElse(null);
        ServerLevel level = home == null ? null : player.server.getLevel(home.dimension());
        if (level != null) {
            Vec3 at = Vec3.atBottomCenterOf(home.pos());
            player.changeDimension(new DimensionTransition(level, at, Vec3.ZERO, player.getYRot(), 0, DimensionTransition.DO_NOTHING));
        } else {
            player.changeDimension(player.findRespawnPositionAndUseSpawnBlock(true, DimensionTransition.DO_NOTHING));
        }
    }

    private static void settle(ServerPlayer player, Flight flight) {
        player.setDeltaMovement(Vec3.ZERO);
        player.hurtMarked = true;
        player.resetFallDistance();
        flight.last = null;
        whirl(player);
    }

    private static void whirl(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        level.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 0.6, player.getZ(), 25, 0.6, 0.6, 0.6, 0.08);
        level.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1, player.getZ(), 25, 0.8, 0.8, 0.8, 0.05);
        level.playSound(null, player.blockPosition(), SoundEvents.ENDER_DRAGON_FLAP, SoundSource.PLAYERS, 0.6f, 1.3f);
    }

    // ---------------------------------------------------------------- Kleinigkeiten

    public static void onFall(LivingFallEvent event) {
        if (event.getEntity() instanceof Player player && Wings.of(player).worn()) {
            event.setDamageMultiplier(0);
        }
    }

    public static void onDamage(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && Flight.of(player).mode.rolls() && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            event.setCanceled(true);
        }
    }

    /** Minecraft gräbt in der Luft nur mit einem Fünftel des Tempos. */
    public static void onDig(PlayerEvent.BreakSpeed event) {
        Player player = event.getEntity();
        if (!player.onGround() && player.getAbilities().flying && Wings.of(player).uses(Trick.HOVER)) {
            event.setNewSpeed(event.getNewSpeed() * 5);
        }
    }

    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof ServerPlayer target && event.getEntity() instanceof ServerPlayer watcher && Flight.of(target).mode != Mode.NONE) {
            PacketDistributor.sendToPlayer(watcher, FlightNews.of(target));
        }
    }
}
