package io.github.stanis360.albtraumfaenger.entity;

import io.github.stanis360.albtraumfaenger.logic.Fear;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Ein Schatten. Er fliegt dem Träumer nach, bis der ihn zurückschlägt. */
public final class OrbEntity extends Entity {
    private static final EntityDataAccessor<Integer> FEAR = SynchedEntityData.defineId(OrbEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> RETURNED = SynchedEntityData.defineId(OrbEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> WAITING = SynchedEntityData.defineId(OrbEntity.class, EntityDataSerializers.BOOLEAN);
    private static final int LIFE = 170;
    private static final double TURN = 0.14;
    private static final double RETURN_SPEED = 0.95;

    @Nullable
    private NightmareEntity owner;
    @Nullable
    private ServerPlayer target;
    private int delay;
    private double speed;

    public OrbEntity(EntityType<? extends OrbEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    void prepare(NightmareEntity owner, ServerPlayer target, Vec3 from, int delay, double speed, Fear fear) {
        this.owner = owner;
        this.target = target;
        this.delay = delay;
        this.speed = speed;
        entityData.set(FEAR, fear.ordinal());
        setPos(from.subtract(0, getBbHeight() / 2, 0));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(FEAR, 0).define(RETURNED, false).define(WAITING, true);
    }

    public Fear fear() {
        return Fear.values()[entityData.get(FEAR)];
    }

    public boolean returned() {
        return entityData.get(RETURNED);
    }

    public boolean waiting() {
        return entityData.get(WAITING);
    }

    boolean belongsTo(NightmareEntity nightmare) {
        return owner == nightmare;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) {
            return;
        }
        if (owner == null || owner.isRemoved() || target == null || !target.isAlive() || target.level() != level || tickCount > delay + LIFE) {
            fade(level);
            return;
        }
        if (returned()) {
            Vec3 way = owner.getBoundingBox().getCenter().subtract(getBoundingBox().getCenter());
            if (way.length() < RETURN_SPEED + owner.getBbWidth() / 2) {
                owner.crack();
                discard();
                return;
            }
            setPos(position().add(way.normalize().scale(RETURN_SPEED)));
            return;
        }
        if (tickCount < delay) {
            return;
        }
        Vec3 way = target.getBoundingBox().getCenter().add(0, 0.3, 0).subtract(getBoundingBox().getCenter());
        if (waiting()) {
            entityData.set(WAITING, false);
            setDeltaMovement(way.normalize().scale(speed));
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.ENDER_EYE_LAUNCH, SoundSource.HOSTILE, 0.7f, 0.5f);
        }
        setDeltaMovement(getDeltaMovement().lerp(way.normalize().scale(speed), TURN));
        setPos(position().add(getDeltaMovement()));
        if (getBoundingBox().inflate(-0.1).intersects(target.getBoundingBox())) {
            owner.scare(target);
            fade(level);
        }
    }

    private void fade(ServerLevel level) {
        level.sendParticles(ParticleTypes.SMOKE, getX(), getY() + 0.4, getZ(), 10, 0.2, 0.2, 0.2, 0.02);
        discard();
    }

    private void strike() {
        if (returned() || !(level() instanceof ServerLevel level)) {
            return;
        }
        entityData.set(RETURNED, true);
        entityData.set(WAITING, false);
        setDeltaMovement(Vec3.ZERO);
        level.sendParticles(ParticleTypes.CRIT, getX(), getY() + 0.4, getZ(), 8, 0.2, 0.2, 0.2, 0.3);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.PLAYERS, 1.5f, 1.3f);
    }

    @Override
    public boolean isPickable() {
        return !returned();
    }

    @Override
    public float getPickRadius() {
        return 0.25f;
    }

    /** Jeder Schlag zählt voll, auch mit leerer Hand und ohne Abklingzeit. */
    @Override
    public boolean skipAttackInteraction(Entity attacker) {
        if (attacker instanceof Player) {
            strike();
        }
        return true;
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        strike();
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    /** Auch Pfeile werfen Schatten zurück. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.getEntity() instanceof Player) {
            strike();
            return true;
        }
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
