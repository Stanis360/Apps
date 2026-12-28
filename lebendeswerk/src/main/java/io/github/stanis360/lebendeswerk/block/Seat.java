package io.github.stanis360.lebendeswerk.block;

import io.github.stanis360.lebendeswerk.Content;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Ein unsichtbarer Sitz auf einem Möbel. Verschwindet, sobald niemand mehr sitzt. */
public final class Seat extends Entity {
    public Seat(EntityType<? extends Seat> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    /** Setzt den Spieler hin, wenn der Platz frei ist. */
    static boolean sit(Player player, BlockPos pos, int height, float yaw) {
        Level level = player.level();
        if (player.isPassenger() || !level.getEntitiesOfClass(Seat.class, new AABB(pos)).isEmpty()) {
            return false;
        }
        Seat seat = new Seat(Content.SEAT.get(), level);
        seat.moveTo(pos.getX() + 0.5, pos.getY() + height / 16.0, pos.getZ() + 0.5, yaw, 0);
        level.addFreshEntity(seat);
        player.setYRot(yaw);
        return player.startRiding(seat);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && (!isVehicle() || !level().getBlockState(blockPosition()).is(Content.FURNITURE))) {
            ejectPassengers();
            discard();
        }
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
        return Vec3.ZERO;
    }

    /** Aufstehen, wo Platz ist: erst neben dem Möbel, sonst darauf. */
    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        for (int turn : new int[] {0, 90, -90, 180}) {
            Vec3 at = Vec3.atBottomCenterOf(blockPosition()).add(Vec3.directionFromRotation(0, getYRot() + turn));
            if (level().noCollision(passenger, passenger.getDimensions(Pose.STANDING).makeBoundingBox(at))) {
                return at;
            }
        }
        return position().add(0, 0.6, 0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {}

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
