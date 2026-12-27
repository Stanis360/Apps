package io.github.stanis360.inselfang.entity;

import io.github.stanis360.inselfang.ModContent;
import io.github.stanis360.inselfang.logic.ChainPath;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Rolle auf der Kette, an der ein Spieler hängt. Weg und Tempo rechnen beide Seiten selbst aus, darum ruckelt nichts. */
public final class ChainRide extends Entity {
    /** Strecke relativ zum Startpunkt, damit die Genauigkeit auch weit draußen reicht. */
    private static final EntityDataAccessor<Vector3f> TRAVEL = SynchedEntityData.defineId(ChainRide.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<BlockPos> ORIGIN = SynchedEntityData.defineId(ChainRide.class, EntityDataSerializers.BLOCK_POS);
    private static final EntityDataAccessor<Vector3f> OFFSET = SynchedEntityData.defineId(ChainRide.class, EntityDataSerializers.VECTOR3);
    private static final double BLOCKS_PER_TICK = 0.9;
    /** Der Spieler hängt mit den Händen an der Rolle. */
    private static final double HANG = 2.15;

    private Vec3 exit = Vec3.ZERO;
    private int age;
    private boolean arrived;

    public ChainRide(EntityType<? extends ChainRide> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    public static boolean start(Level level, Player player, Vec3 from, Vec3 to, Vec3 exit) {
        if (player.isPassenger()) {
            return false;
        }
        ChainRide ride = new ChainRide(ModContent.CHAIN_RIDE.get(), level);
        BlockPos origin = BlockPos.containing(from);
        ride.entityData.set(ORIGIN, origin);
        ride.entityData.set(OFFSET, from.subtract(Vec3.atLowerCornerOf(origin)).toVector3f());
        ride.entityData.set(TRAVEL, to.subtract(from).toVector3f());
        ride.exit = exit;
        ride.setPos(ride.at(0));
        level.addFreshEntity(ride);
        level.playSound(null, player.blockPosition(), SoundEvents.CHAIN_PLACE, SoundSource.PLAYERS, 1, 0.8f);
        return player.startRiding(ride, true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(TRAVEL, new Vector3f());
        builder.define(ORIGIN, BlockPos.ZERO);
        builder.define(OFFSET, new Vector3f());
    }

    private double duration() {
        return Math.max(12, entityData.get(TRAVEL).length() / BLOCKS_PER_TICK);
    }

    private Vec3 at(double time) {
        Vec3 from = Vec3.atLowerCornerOf(entityData.get(ORIGIN)).add(new Vec3(entityData.get(OFFSET)));
        Vec3 travel = new Vec3(entityData.get(TRAVEL));
        double p = Math.clamp(time / duration(), 0, 1);
        double eased = p * p * (3 - 2 * p);
        return ChainPath.point(from, from.add(travel), eased, ChainPath.sag(travel.length(), 0));
    }

    @Override
    public void tick() {
        xo = getX();
        yo = getY();
        zo = getZ();
        age++;
        setPos(at(age));
        if (level().isClientSide) {
            return;
        }
        if (age % 8 == 0) {
            level().playSound(null, blockPosition(), SoundEvents.CHAIN_STEP, SoundSource.PLAYERS, 0.6f, 1.3f);
        }
        if (getPassengers().isEmpty() && age > 3) {
            discard();
        } else if (age >= duration()) {
            arrived = true;
            Entity rider = getFirstPassenger();
            ejectPassengers();
            if (rider != null) {
                rider.teleportTo(exit.x, exit.y, exit.z);
                rider.resetFallDistance();
            }
            discard();
        }
    }

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
        // Die Bahn steht fest, Korrekturen vom Server würden nur zittern.
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float partialTick) {
        return new Vec3(0, -HANG, 0);
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        return arrived ? exit : position().add(0, -HANG, 0);
    }

    @Override
    public boolean shouldRiderSit() {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
