package io.github.stanis360.zeitriss.entity;

import io.github.stanis360.zeitriss.ModContent;
import io.github.stanis360.zeitriss.block.AnchorBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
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

/**
 * Ein Knoten in der Zeit. Er schwebt vor dem Riss und platzt nach ein paar Sekunden. Wer ihn vorher anfasst, schlägt
 * oder abschießt, beruhigt den Riss, sonst bebt er.
 */
public final class KnotEntity extends Entity {
    public static final int LIFETIME = 150;
    private static final EntityDataAccessor<Integer> AGE = SynchedEntityData.defineId(KnotEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<BlockPos> ANCHOR = SynchedEntityData.defineId(KnotEntity.class, EntityDataSerializers.BLOCK_POS);
    private static final EntityDataAccessor<Integer> COLOR = SynchedEntityData.defineId(KnotEntity.class, EntityDataSerializers.INT);

    private Vec3 target = Vec3.ZERO;

    public KnotEntity(EntityType<? extends KnotEntity> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    public static KnotEntity create(ServerLevel level, BlockPos anchor, int color, Vec3 from, Vec3 to) {
        KnotEntity knot = new KnotEntity(ModContent.KNOT.get(), level);
        knot.entityData.set(ANCHOR, anchor);
        knot.entityData.set(COLOR, color);
        knot.setPos(from);
        knot.target = to;
        return knot;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(AGE, 0).define(ANCHOR, BlockPos.ZERO).define(COLOR, 0xC060FF);
    }

    public BlockPos anchor() {
        return entityData.get(ANCHOR);
    }

    public int color() {
        return entityData.get(COLOR);
    }

    /** 0 beim Auftauchen, 1 beim Platzen. */
    public float progress() {
        return Math.min(1, entityData.get(AGE) / (float) LIFETIME);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel server)) {
            return;
        }
        AnchorBlockEntity anchor = server.isLoaded(anchor()) && server.getBlockEntity(anchor()) instanceof AnchorBlockEntity a ? a : null;
        if (anchor == null || !anchor.isOpen()) {
            discard();
            return;
        }
        int age = entityData.get(AGE) + 1;
        entityData.set(AGE, age);
        Vec3 bob = target.add(0, Math.sin(age * 0.12) * 0.12, 0);
        setPos(position().lerp(bob, 0.12));
        if (age >= LIFETIME) {
            server.sendParticles(ParticleTypes.REVERSE_PORTAL, getX(), getY(0.5), getZ(), 40, 0.2, 0.2, 0.2, 0.15);
            server.playSound(null, blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.BLOCKS, 0.8f, 0.6f);
            discard();
            anchor.knotBurst();
        }
    }

    private boolean untie() {
        if (level() instanceof ServerLevel server && !isRemoved()) {
            server.sendParticles(ParticleTypes.END_ROD, getX(), getY(0.5), getZ(), 24, 0.1, 0.1, 0.1, 0.12);
            server.playSound(null, blockPosition(), SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.BLOCKS, 1, 1.3f);
            discard();
            if (server.getBlockEntity(anchor()) instanceof AnchorBlockEntity anchor) {
                anchor.knotUntied(position());
            }
        }
        return true;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return source.getEntity() instanceof Player && untie();
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        untie();
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public boolean isPickable() {
        return !isRemoved();
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 96 * 96;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
