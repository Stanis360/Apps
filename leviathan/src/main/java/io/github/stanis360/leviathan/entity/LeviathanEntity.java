package io.github.stanis360.leviathan.entity;

import io.github.stanis360.leviathan.ModContent;
import io.github.stanis360.leviathan.block.CraneEntity;
import io.github.stanis360.leviathan.block.DockEntity;
import io.github.stanis360.leviathan.body.Body;
import io.github.stanis360.leviathan.body.Species;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;
import org.jetbrains.annotations.Nullable;

/**
 * Ein Leviathan zum Anfassen: am Haken, am Dock oder unter einem Reiter. Alles Wichtige steht im Kran oder Dock,
 * dieses Wesen ist nur sein Körper in der Welt und wird deshalb nie gespeichert.
 */
public final class LeviathanEntity extends Entity {
    public enum Mode { HOOKED, DOCKED, LEAVING }

    private static final EntityDataAccessor<Integer> SPECIES = SynchedEntityData.defineId(LeviathanEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> LINEAGE = SynchedEntityData.defineId(LeviathanEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(LeviathanEntity.class, EntityDataSerializers.FLOAT);
    /** Anteil der Erze, die noch auf dem Rücken sitzen. */
    private static final EntityDataAccessor<Float> LOAD = SynchedEntityData.defineId(LeviathanEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> MODE = SynchedEntityData.defineId(LeviathanEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<BlockPos> HOME = SynchedEntityData.defineId(LeviathanEntity.class, EntityDataSerializers.BLOCK_POS);
    private static final EntityDataAccessor<Boolean> TROPHY = SynchedEntityData.defineId(LeviathanEntity.class, EntityDataSerializers.BOOLEAN);

    private static final int LEAVING_TICKS = 110;
    private static final double RIDE_SPEED = 0.75;

    private final LeviathanPart[] parts = new LeviathanPart[Body.BOXES];
    private int leaving;
    private int lerpSteps;
    private double lerpX;
    private double lerpY;
    private double lerpZ;
    private double lerpYaw;
    private double lerpPitch;
    /** Nur auf der Spielerseite: Takt der Schwimmbewegung. */
    private float swim;
    private float lastSwim;
    private float tempo = 1;

    public LeviathanEntity(EntityType<?> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
        for (int i = 0; i < parts.length; i++) {
            parts[i] = new LeviathanPart(this);
        }
        // Die Teile brauchen fortlaufende Nummern gleich hinter dem Körper, sonst findet der Server sie beim Anklicken nicht.
        setId(ENTITY_COUNTER.getAndAdd(parts.length + 1) + 1);
    }

    public LeviathanEntity(ServerLevel level, BlockPos home, Species species, int lineage, float size, boolean trophy, Mode mode) {
        this(ModContent.LEVIATHAN.get(), level);
        entityData.set(HOME, home);
        entityData.set(SPECIES, species.ordinal());
        entityData.set(LINEAGE, lineage);
        entityData.set(SIZE, size);
        entityData.set(TROPHY, trophy);
        entityData.set(MODE, mode.ordinal());
    }

    @Override
    public void setId(int id) {
        super.setId(id);
        for (int i = 0; i < parts.length; i++) {
            parts[i].setId(id + i + 1);
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(SPECIES, Species.PEBBLEFIN.ordinal()).define(LINEAGE, 0).define(SIZE, 1f).define(LOAD, 1f)
                .define(MODE, 0).define(HOME, BlockPos.ZERO).define(TROPHY, false);
    }

    // ---------------------------------------------------------------- Eigenschaften

    public Species species() {
        return Species.byId(entityData.get(SPECIES));
    }

    public int lineage() {
        return entityData.get(LINEAGE);
    }

    public float size() {
        return entityData.get(SIZE);
    }

    public void setSize(float size) {
        entityData.set(SIZE, size);
    }

    /** Kantenlänge eines Körperwürfels in Blöcken. */
    public float voxel() {
        return (float) species().scale * size();
    }

    public float load() {
        return entityData.get(LOAD);
    }

    public void setLoad(float share) {
        entityData.set(LOAD, share);
    }

    public Mode mode() {
        return Mode.values()[Math.clamp(entityData.get(MODE), 0, Mode.values().length - 1)];
    }

    public BlockPos home() {
        return entityData.get(HOME);
    }

    public boolean trophy() {
        return entityData.get(TROPHY);
    }

    public float swim(float partialTick) {
        return Mth.lerp(partialTick, lastSwim, swim);
    }

    boolean touchable() {
        return mode() != Mode.LEAVING && !isVehicle();
    }

    /** Setzt alle zurück auf die Insel, die noch auf dem Rücken stehen. Vor dem Verschwinden aufrufen. */
    public void bringAshore() {
        if (!(level() instanceof ServerLevel server)) {
            return;
        }
        for (ServerPlayer player : server.players()) {
            AABB feet = player.getBoundingBox();
            if (player.isSpectator() || player.isPassenger() || player.getAbilities().flying || !standsOn(feet)
                    || !server.noBlockCollision(player, feet.move(0, -0.6, 0))) {
                continue;
            }
            Vec3 ground = findGround(Vec3.atCenterOf(home()));
            if (ground == null) {
                player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 400));
            } else {
                player.teleportTo(ground.x, ground.y, ground.z);
                player.resetFallDistance();
            }
        }
    }

    private boolean standsOn(AABB feet) {
        for (LeviathanPart part : parts) {
            AABB box = part.getBoundingBox();
            // Zwei Blöcke Luft nach oben, falls jemand gerade springt.
            if (box.getSize() > 0.1 && box.expandTowards(0, 2, 0).inflate(0.2).intersects(feet)) {
                return true;
            }
        }
        return false;
    }

    /** Lässt den Leviathan davonschwimmen. */
    public void leave() {
        bringAshore();
        entityData.set(MODE, Mode.LEAVING.ordinal());
        ejectPassengers();
    }

    // ---------------------------------------------------------------- Bewegung

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            animate();
        } else if (mode() == Mode.LEAVING) {
            swimAway();
        } else if (tickCount % 20 == 0) {
            checkHome();
        }
        if (isControlledByLocalInstance() && getControllingPassenger() instanceof Player rider) {
            lerpSteps = 0;
            steer(rider);
        } else if (level().isClientSide) {
            follow();
        }
        placeParts();
    }

    private void animate() {
        lastSwim = swim;
        double speed = position().distanceTo(new Vec3(xo, yo, zo));
        float wanted = mode() == Mode.LEAVING ? 3 : isVehicle() ? 1 + (float) Math.min(2.2, speed * 3) : mode() == Mode.HOOKED && speed > 0.02 ? 2.4f : 0.8f;
        tempo += (wanted - tempo) * 0.08f;
        // Große Tiere schlagen langsamer.
        swim += tempo * 0.13f / (0.75f + 0.035f * species().body().length() * voxel());
        if (random.nextInt(isVehicle() ? 2 : 7) == 0) {
            Body body = species().body();
            Vec3 at = point(random.nextFloat() * 2 * body.span - body.span, body.bottom * 0.5f, body.back + random.nextFloat() * body.length());
            level().addParticle(trophy() ? ParticleTypes.END_ROD : ParticleTypes.WHITE_ASH, at.x, at.y, at.z, 0, 0.01, 0);
        }
    }

    private void swimAway() {
        leaving++;
        float push = Math.min(1, leaving / 50f);
        setPos(position().add(getForward().scale(0.05 + push * 0.55)).add(0, -0.03 - push * 0.22, 0));
        setYRot(getYRot() + 0.5f);
        setXRot(Math.min(25, leaving * 0.5f));
        if (leaving > LEAVING_TICKS) {
            discard();
        }
    }

    /** Ohne Kran oder Dock gibt es auch keinen Leviathan. */
    private void checkHome() {
        BlockPos home = home();
        if (!level().isLoaded(home)) {
            if (!isVehicle()) {
                discard();
            }
            return;
        }
        BlockEntity owner = level().getBlockEntity(home);
        boolean mine = mode() == Mode.HOOKED ? owner instanceof CraneEntity crane && crane.owns(this)
                : owner instanceof DockEntity dock && dock.owns(this);
        if (!mine) {
            ejectPassengers();
            discard();
        }
    }

    private void steer(Player rider) {
        float forward = rider.zza;
        float side = rider.xxa;
        Vec3 look = Vec3.directionFromRotation(rider.getXRot(), rider.getYRot());
        Vec3 wanted = Vec3.ZERO;
        if (forward != 0 || side != 0) {
            Vec3 across = Vec3.directionFromRotation(0, rider.getYRot() - 90);
            wanted = look.scale(forward).add(across.scale(side * 0.4)).scale(RIDE_SPEED * (rider.isSprinting() ? 1.7 : 1));
        }
        int floor = level().getMinBuildHeight() - 24;
        if (getY() < floor + 12 && wanted.y < 0) {
            wanted = new Vec3(wanted.x, getY() < floor ? 0.3 : 0, wanted.z);
        } else if (getY() > level().getMaxBuildHeight() + 60 && wanted.y > 0) {
            wanted = new Vec3(wanted.x, 0, wanted.z);
        }
        setDeltaMovement(getDeltaMovement().lerp(wanted, 0.07));
        // Der Körper folgt der Flugrichtung träge, das gibt ihm Gewicht.
        if (getDeltaMovement().horizontalDistanceSqr() > 0.0025 && forward >= 0) {
            float yaw = (float) Math.toDegrees(Math.atan2(-getDeltaMovement().x, getDeltaMovement().z));
            setYRot(getYRot() + Mth.clamp(Mth.wrapDegrees(yaw - getYRot()), -4, 4));
        }
        float pitch = (float) -Math.toDegrees(Math.atan2(getDeltaMovement().y, 0.35 + getDeltaMovement().horizontalDistance()));
        setXRot(getXRot() + Mth.clamp(pitch * 0.7f - getXRot(), -2, 2));
        noPhysics = false;
        move(MoverType.SELF, getDeltaMovement());
        noPhysics = true;
    }

    private void follow() {
        if (lerpSteps > 0) {
            lerpPositionAndRotationStep(lerpSteps, lerpX, lerpY, lerpZ, lerpYaw, lerpPitch);
            lerpSteps--;
        }
    }

    @Override
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps) {
        lerpX = x;
        lerpY = y;
        lerpZ = z;
        lerpYaw = yaw;
        lerpPitch = pitch;
        lerpSteps = 3;
    }

    @Override
    public double lerpTargetX() {
        return lerpSteps > 0 ? lerpX : getX();
    }

    @Override
    public double lerpTargetY() {
        return lerpSteps > 0 ? lerpY : getY();
    }

    @Override
    public double lerpTargetZ() {
        return lerpSteps > 0 ? lerpZ : getZ();
    }

    @Override
    public float lerpTargetXRot() {
        return lerpSteps > 0 ? (float) lerpPitch : getXRot();
    }

    @Override
    public float lerpTargetYRot() {
        return lerpSteps > 0 ? (float) lerpYaw : getYRot();
    }

    /** Punkt am Körper in Weltkoordinaten. */
    public Vec3 point(float x, float y, float z) {
        return position().add(turn(getYRot(), x * voxel(), y * voxel(), z * voxel()));
    }

    /** Dreht einen Körperpunkt in die Welt. */
    public static Vec3 turn(float yaw, double x, double y, double z) {
        double a = Math.toRadians(yaw);
        return new Vec3(x * Math.cos(a) - z * Math.sin(a), y, x * Math.sin(a) + z * Math.cos(a));
    }

    private void placeParts() {
        Body body = species().body();
        for (int i = 0; i < parts.length; i++) {
            LeviathanPart part = parts[i];
            part.xo = part.getX();
            part.yo = part.getY();
            part.zo = part.getZ();
            part.xOld = part.xo;
            part.yOld = part.yo;
            part.zOld = part.zo;
            AABB box = box(body.boxes.get(i));
            Vec3 middle = box.getCenter();
            part.setPos(middle.x, box.minY, middle.z);
            part.setBoundingBox(box);
        }
    }

    private AABB box(Body.Box b) {
        float v = voxel();
        Vec3 a = turn(getYRot(), b.x0() * v, b.y0() * v, b.z0() * v);
        Vec3 c = turn(getYRot(), b.x1() * v, b.y1() * v, b.z1() * v);
        Vec3 d = turn(getYRot(), b.x0() * v, b.y0() * v, b.z1() * v);
        Vec3 e = turn(getYRot(), b.x1() * v, b.y1() * v, b.z0() * v);
        return new AABB(a, c).minmax(new AABB(d, e)).move(position());
    }

    // ---------------------------------------------------------------- Umgang mit Spielern

    /** Ein Spieler schlägt zu. Mit der Spitzhacke löst das Erz vom Rücken, weh tut es nicht. */
    void struck(Player player, LeviathanPart part) {
        if (!level().isClientSide && mode() == Mode.HOOKED && level().getBlockEntity(home()) instanceof CraneEntity crane && crane.owns(this)) {
            crane.mine(player, part.getBoundingBox());
        }
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (level().isClientSide) {
            return InteractionResult.SUCCESS;
        }
        ItemStack stack = player.getItemInHand(hand);
        BlockEntity owner = level().getBlockEntity(home());
        if (owner instanceof CraneEntity crane && crane.owns(this)) {
            return crane.touch(player, hand, stack);
        }
        if (owner instanceof DockEntity dock && dock.owns(this)) {
            return dock.touch(player, hand, stack);
        }
        return InteractionResult.PASS;
    }

    @Nullable
    @Override
    public LivingEntity getControllingPassenger() {
        return getFirstPassenger() instanceof Player player ? player : null;
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
        Body body = species().body();
        // Reiter sitzen im Nacken, kurz vor den Erzen.
        double z = body.seatZ * voxel();
        double y = body.seatY * voxel();
        double pitch = Math.toRadians(getXRot());
        return turn(getYRot(), 0, y * Math.cos(pitch) - z * Math.sin(pitch), z * Math.cos(pitch) + y * Math.sin(pitch));
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        Vec3 ground = findGround(position());
        if (ground != null) {
            return ground;
        }
        return level().getBlockEntity(home()) instanceof DockEntity ? Vec3.atBottomCenterOf(home()).add(0, 1.6, 0) : super.getDismountLocationForPassenger(passenger);
    }

    /** Fester Boden in der Nähe, damit niemand in die Leere absteigt. */
    @Nullable
    private Vec3 findGround(Vec3 near) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        Vec3 best = null;
        double nearest = Double.MAX_VALUE;
        for (int x = -7; x <= 7; x++) {
            for (int z = -7; z <= 7; z++) {
                for (int y = 4; y >= -12; y--) {
                    pos.set(near.x + x, near.y + y, near.z + z);
                    if (level().getBlockState(pos).getCollisionShape(level(), pos).isEmpty()
                            || !level().getBlockState(pos.above()).getCollisionShape(level(), pos.above()).isEmpty()
                            || !level().getBlockState(pos.above(2)).getCollisionShape(level(), pos.above(2)).isEmpty()) {
                        continue;
                    }
                    double distance = x * x + z * z + y * y * 0.3;
                    if (distance < nearest) {
                        nearest = distance;
                        best = Vec3.atBottomCenterOf(pos.above());
                    }
                    break;
                }
            }
        }
        return best;
    }

    // ---------------------------------------------------------------- Kleinkram

    @Override
    public boolean isMultipartEntity() {
        return true;
    }

    @Override
    public PartEntity<?>[] getParts() {
        return parts;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        double r = species().body().length() * voxel() * 0.65 + 2;
        return new AABB(position(), position()).inflate(r);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 256 * 256;
    }

    @Override
    public boolean canCollideWith(Entity other) {
        return !(other instanceof LeviathanPart) && !(other instanceof Player) && super.canCollideWith(other);
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    /** Die Leere ist sein Zuhause. */
    @Override
    protected void onBelowWorld() {}

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
