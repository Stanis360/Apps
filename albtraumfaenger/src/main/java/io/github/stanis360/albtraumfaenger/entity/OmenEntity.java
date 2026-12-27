package io.github.stanis360.albtraumfaenger.entity;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Ein Zeichen am Boden, das ankündigt, wo gleich etwas passiert. */
public final class OmenEntity extends Entity {
    public enum Kind {
        /** Ring, der nach außen läuft. Drüberspringen. */
        WAVE,
        /** Hier schlägt gleich Glut ein. Weggehen. */
        EMBER,
        /** Nur hier ist es gleich sicher. Hineinstellen. */
        REFUGE,
        /** Hierher zieht das Maul. Weglaufen. */
        MAW
    }

    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(OmenEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> RADIUS = SynchedEntityData.defineId(OmenEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> FUSE = SynchedEntityData.defineId(OmenEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> TARGET = SynchedEntityData.defineId(OmenEntity.class, EntityDataSerializers.INT);

    /** So lange bleibt der Einschlag zu sehen. */
    public static final int AFTER = 12;
    public static final double WAVE_SPEED = 0.42;
    private static final double WAVE_WIDTH = 0.5;

    @Nullable
    private NightmareEntity owner;
    @Nullable
    private ServerPlayer target;

    public OmenEntity(EntityType<? extends OmenEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    void prepare(NightmareEntity owner, ServerPlayer target, Kind kind, Vec3 where, float radius, int fuse) {
        this.owner = owner;
        this.target = target;
        entityData.set(KIND, kind.ordinal());
        entityData.set(RADIUS, radius);
        entityData.set(FUSE, fuse);
        entityData.set(TARGET, target.getId());
        setPos(where);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(KIND, 0).define(RADIUS, 1f).define(FUSE, 1).define(TARGET, -1);
    }

    public Kind kind() {
        return Kind.values()[entityData.get(KIND)];
    }

    public float radius() {
        return entityData.get(RADIUS);
    }

    public int fuse() {
        return entityData.get(FUSE);
    }

    public boolean isTarget(Player player) {
        return entityData.get(TARGET) == player.getId();
    }

    /** Wie weit die Welle schon gelaufen ist, negativ solange sie sich sammelt. */
    public double waveRadius(float partialTick) {
        return (tickCount + partialTick - fuse()) * WAVE_SPEED;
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
        if (owner == null || owner.isRemoved() || target == null || !target.isAlive()) {
            discard();
            return;
        }
        double distance = target.position().subtract(position()).horizontalDistance();
        switch (kind()) {
            case WAVE -> {
                if (tickCount == fuse()) {
                    level.playSound(null, getX(), getY(), getZ(), SoundEvents.PLAYER_SPLASH_HIGH_SPEED, SoundSource.HOSTILE, 1, 0.7f);
                }
                boolean low = target.onGround() || target.getAbilities().flying;
                if (low && waveRadius(0) > 0 && Math.abs(distance - waveRadius(0)) < WAVE_WIDTH) {
                    owner.scare(target);
                }
                if (waveRadius(0) > radius()) {
                    discard();
                }
            }
            case EMBER -> {
                if (tickCount == fuse()) {
                    level.playSound(null, getX(), getY(), getZ(), SoundEvents.FIRECHARGE_USE, SoundSource.HOSTILE, 0.8f, 0.8f);
                    level.sendParticles(ParticleTypes.LAVA, getX(), getY() + 0.2, getZ(), 12, radius() * 0.4, 0.1, radius() * 0.4, 0);
                    if (distance < radius()) {
                        owner.scare(target);
                    }
                }
                endAfterFuse();
            }
            case REFUGE -> {
                if (tickCount == fuse()) {
                    level.playSound(null, getX(), getY(), getZ(), SoundEvents.PHANTOM_FLAP, SoundSource.HOSTILE, 1.5f, 0.5f);
                    if (distance > radius()) {
                        owner.scare(target);
                    }
                }
                endAfterFuse();
            }
            case MAW -> {
                if (tickCount > 15 && distance < radius()) {
                    owner.scare(target);
                }
                if (tickCount > fuse()) {
                    discard();
                }
            }
        }
    }

    private void endAfterFuse() {
        if (tickCount > fuse() + AFTER) {
            discard();
        }
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 64 * 64;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
