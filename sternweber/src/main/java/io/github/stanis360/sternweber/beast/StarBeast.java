package io.github.stanis360.sternweber.beast;

import io.github.stanis360.sternweber.block.LoomBlockEntity;
import io.github.stanis360.sternweber.logic.BeastKind;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Zeigt ein Sternentier in der Welt. Es hat keinen eigenen Willen und wird nie gespeichert. Man kann hindurchlaufen. */
public final class StarBeast extends Entity {
    /** Läuft auf der Insel, zieht als Komet vorbei oder steht als Sternbild am Himmel. */
    public static final int BODY = 0;
    public static final int COMET = 1;
    public static final int FIGURE = 2;

    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(StarBeast.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> LEVEL = SynchedEntityData.defineId(StarBeast.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> LOOKS = SynchedEntityData.defineId(StarBeast.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> BUSY = SynchedEntityData.defineId(StarBeast.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<ItemStack> CARGO = SynchedEntityData.defineId(StarBeast.class, EntityDataSerializers.ITEM_STACK);
    private static final int LERP_STEPS = 3;

    @Nullable
    private LoomBlockEntity loom;
    private int unseen;

    private int lerpSteps;
    private Vec3 lerpTo = Vec3.ZERO;
    private float lerpYaw;
    /** Nur für das Bild: zurückgelegter Weg, danach bewegen sich die Beine. */
    public float walked;
    public float walkedOld;
    public float pace;
    public float paceOld;

    public StarBeast(EntityType<? extends StarBeast> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    void bind(Beast beast, LoomBlockEntity newLoom) {
        loom = newLoom;
        entityData.set(KIND, beast.kind().ordinal());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(KIND, 0);
        builder.define(LEVEL, 1);
        builder.define(LOOKS, FIGURE);
        builder.define(BUSY, false);
        builder.define(CARGO, ItemStack.EMPTY);
    }

    public BeastKind kind() {
        return BeastKind.byIndex(entityData.get(KIND));
    }

    public int beastLevel() {
        return entityData.get(LEVEL);
    }

    public int looks() {
        return entityData.get(LOOKS);
    }

    public boolean busy() {
        return entityData.get(BUSY);
    }

    public ItemStack cargo() {
        return entityData.get(CARGO);
    }

    void follow(Vec3 at, int looks, boolean busy) {
        unseen = 0;
        Vec3 way = at.subtract(position());
        if (way.horizontalDistanceSqr() > 1e-4) {
            float yaw = (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90;
            setYRot(Mth.rotLerp(0.35f, getYRot(), yaw));
        }
        setPos(at);
        entityData.set(LOOKS, looks);
        entityData.set(BUSY, busy);
    }

    void look(int level, ItemStack cargo) {
        entityData.set(LEVEL, level);
        if (!ItemStack.isSameItemSameComponents(entityData.get(CARGO), cargo)) {
            entityData.set(CARGO, cargo.copyWithCount(1));
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            animate();
        } else if (loom == null || loom.isRemoved() || ++unseen > 40) {
            discard();
        }
    }

    private void animate() {
        Vec3 before = position();
        if (lerpSteps > 0) {
            setPos(before.lerp(lerpTo, 1.0 / lerpSteps));
            setYRot(Mth.rotLerp(1f / lerpSteps, getYRot(), lerpYaw));
            lerpSteps--;
        }
        float step = (float) Math.min(1, position().subtract(before).horizontalDistance());
        walkedOld = walked;
        walked += step;
        paceOld = pace;
        pace += (Math.min(1, step * 5) - pace) * 0.3f;
    }

    @Override
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps) {
        lerpTo = new Vec3(x, y, z);
        lerpYaw = yaw;
        lerpSteps = LERP_STEPS;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isAttackable() {
        return false;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    public PushReaction getPistonPushReaction() {
        return PushReaction.IGNORE;
    }

    @Override
    public boolean isIgnoringBlockTriggers() {
        return true;
    }

    @Override
    public boolean canChangeDimensions(Level from, Level to) {
        return false;
    }

    @Override
    public void playerTouch(Player player) {}

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(looks() == FIGURE ? 14 : kind() == BeastKind.WHALE ? 5 : 2.5);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 200 * 200;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
