package io.github.stanis360.waldriese.entity;

import io.github.stanis360.waldriese.block.Giant;
import io.github.stanis360.waldriese.block.NestBlockEntity;
import io.github.stanis360.waldriese.logic.GiantMath;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

/** Die sichtbare Figur eines Riesen. Sie stößt mit nichts zusammen, und an ihr kann nichts verloren gehen. */
public final class GiantEntity extends Entity {
    public enum Doing { STAND, WALK, PULL, HAND, UNLOAD, SIT }

    /** Mit welchem Setzling er welches Aussehen annimmt. */
    public static final List<Item> LOOKS = List.of(Items.OAK_SAPLING, Items.BIRCH_SAPLING, Items.SPRUCE_SAPLING, Items.CHERRY_SAPLING, Items.DARK_OAK_SAPLING,
            Items.JUNGLE_SAPLING, Items.ACACIA_SAPLING, Items.MANGROVE_PROPAGULE);
    private static final int BONE_MEAL = 5;

    private static final EntityDataAccessor<Integer> STAGE = SynchedEntityData.defineId(GiantEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> LOOK = SynchedEntityData.defineId(GiantEntity.class, EntityDataSerializers.INT);
    /** Tätigkeit, Dauer und eine laufende Nummer, damit auch zweimal dasselbe neu anfängt. */
    private static final EntityDataAccessor<Integer> DOING = SynchedEntityData.defineId(GiantEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> CARGO = SynchedEntityData.defineId(GiantEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<BlockState> LOG = SynchedEntityData.defineId(GiantEntity.class, EntityDataSerializers.BLOCK_STATE);

    @Nullable
    private NestBlockEntity nest;
    @Nullable
    private Giant giant;

    // Nur im Client
    private int lerpSteps;
    private double lerpX;
    private double lerpY;
    private double lerpZ;
    private float lerpYaw;
    private float stride;
    private float lastStride;
    private float swing;
    private float lastSwing;
    private float sitting;
    private float lastSitting;
    private int doingTicks;
    @Nullable
    private LiftedTree lifted;

    public GiantEntity(EntityType<? extends GiantEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(STAGE, 0);
        builder.define(LOOK, 0);
        builder.define(DOING, 0);
        builder.define(CARGO, 0);
        builder.define(LOG, Blocks.OAK_LOG.defaultBlockState());
    }

    // ---------------------------------------------------------------- Vom Nest gesteuert

    public void attach(NestBlockEntity nest, Giant giant) {
        this.nest = nest;
        this.giant = giant;
    }

    public void show(int stage, int look, Doing doing, int ticks) {
        if (stage != stage()) {
            entityData.set(STAGE, stage);
            refreshDimensions();
        }
        entityData.set(LOOK, look);
        int old = entityData.get(DOING);
        if (doing() != doing || ticks > 0) {
            entityData.set(DOING, doing.ordinal() | ticks << 4 | ((old >> 20) + 1 & 0xFF) << 20);
            doingTicks = 0;
        }
    }

    public void showCargo(int count, int capacity, @Nullable Block log) {
        entityData.set(CARGO, count == 0 ? 0 : Mth.clamp((int) Math.ceil(count * 4.0 / capacity), 1, 4));
        if (log != null) {
            entityData.set(LOG, log.defaultBlockState());
        }
    }

    // ---------------------------------------------------------------- Für die Anzeige

    public int stage() {
        return entityData.get(STAGE);
    }

    public int look() {
        return entityData.get(LOOK);
    }

    public Doing doing() {
        return Doing.values()[entityData.get(DOING) & 15];
    }

    /** Füllstand des Korbs von 0 bis 4. */
    public int cargo() {
        return entityData.get(CARGO);
    }

    public BlockState log() {
        return entityData.get(LOG);
    }

    /** Fortschritt der laufenden Bewegung von 0 bis 1. */
    public float progress(float partial) {
        int length = entityData.get(DOING) >> 4 & 0xFFFF;
        return length == 0 ? 0 : Math.min(1, (doingTicks + partial) / length);
    }

    public float stride(float partial) {
        return Mth.lerp(partial, lastStride, stride);
    }

    public float swing(float partial) {
        return Mth.lerp(partial, lastSwing, swing);
    }

    public float sitting(float partial) {
        return Mth.lerp(partial, lastSitting, sitting);
    }

    @Nullable
    public LiftedTree lifted() {
        return lifted;
    }

    public void lift(LiftedTree tree) {
        lifted = tree;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (STAGE.equals(key)) {
            refreshDimensions();
        } else if (DOING.equals(key) && level().isClientSide) {
            doingTicks = 0;
        }
    }

    @Override
    public void tick() {
        super.tick();
        doingTicks++;
        if (!level().isClientSide) {
            if (nest == null || giant == null || nest.isRemoved() || giant.entity() != this) {
                discard();
            }
            return;
        }
        double x = getX();
        double z = getZ();
        if (lerpSteps > 0) {
            lerpPositionAndRotationStep(lerpSteps, lerpX, lerpY, lerpZ, lerpYaw, 0);
            lerpSteps--;
        }
        float scale = GiantMath.scale(stage());
        double moved = Math.hypot(getX() - x, getZ() - z);
        lastStride = stride;
        lastSwing = swing;
        lastSitting = sitting;
        swing += ((moved > 0.01 ? 1 : 0) - swing) * 0.3f;
        sitting += ((doing() == Doing.SIT ? 1 : 0) - sitting) * 0.12f;
        stride += (float) (moved / scale) * 1.55f;
        if (moved > 0.01 && Mth.floor(stride / Mth.PI) != Mth.floor(lastStride / Mth.PI)) {
            footfall(scale);
        }
        if (lifted != null && ++lifted.age > lifted.length) {
            lifted = null;
        }
    }

    private void footfall(float scale) {
        int stage = stage();
        level().playLocalSound(getX(), getY(), getZ(), stage < 2 ? SoundEvents.ROOTS_STEP : SoundEvents.MANGROVE_ROOTS_STEP, getSoundSource(), 0.12f + 0.09f * stage, 1.1f - 0.13f * stage, false);
        BlockState ground = level().getBlockState(BlockPos.containing(getX(), getY() - 0.5, getZ()));
        if (!ground.isAir()) {
            for (int i = 0; i < 2 + stage * 3; i++) {
                level().addParticle(new BlockParticleOption(ParticleTypes.BLOCK, ground), getX() + (random.nextDouble() - 0.5) * scale, getY() + 0.1,
                        getZ() + (random.nextDouble() - 0.5) * scale, 0, 0.05, 0);
            }
        }
    }

    @Override
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps) {
        lerpX = x;
        lerpY = y;
        lerpZ = z;
        lerpYaw = yaw;
        lerpSteps = 3;
    }

    // ---------------------------------------------------------------- Umgang

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (level().isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (nest == null || giant == null) {
            return InteractionResult.PASS;
        }
        ItemStack held = player.getItemInHand(hand);
        int looks = LOOKS.indexOf(held.getItem());
        int food = held.is(Items.BONE_MEAL) ? BONE_MEAL : held.is(Items.BONE_BLOCK) ? 9 * BONE_MEAL : 0;
        if (held.is(Items.NAME_TAG) && held.has(DataComponents.CUSTOM_NAME)) {
            nest.rename(giant, held.getHoverName().getString());
            held.consume(1, player);
        } else if (looks >= 0 && looks != look()) {
            nest.setLook(giant, looks);
            held.consume(1, player);
            playSound(SoundEvents.AZALEA_LEAVES_PLACE, 1, 0.8f);
        } else if (food > 0) {
            int count = player.isShiftKeyDown() ? held.getCount() : 1;
            nest.feed(giant, food * count);
            held.consume(count, player);
            playSound(SoundEvents.BONE_MEAL_USE, 1, 0.8f);
            player.displayClientMessage(Component.translatable("message.waldriese.fed", getName(), food * count), true);
        } else {
            nest.open(player);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public boolean isPickable() {
        return !isRemoved();
    }

    @Override
    public boolean skipAttackInteraction(Entity attacker) {
        return true;
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return true;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean isIgnoringBlockTriggers() {
        return true;
    }

    @Override
    public PushReaction getPistonPushReaction() {
        return PushReaction.IGNORE;
    }

    @Override
    public boolean canUsePortal(boolean passenger) {
        return false;
    }

    @Override
    protected MovementEmission getMovementEmission() {
        return MovementEmission.NONE;
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return super.getDimensions(pose).scale(GiantMath.scale(stage()));
    }

    /** Krone, Arme und getragene Bäume ragen weit über die Figur hinaus. */
    @Override
    public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(lifted == null ? 1.5 * GiantMath.scale(stage()) : 12);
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
