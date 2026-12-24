package io.github.stanis360.beutegolem.entity;

import io.github.stanis360.beutegolem.block.GateBlockEntity;
import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

/** Der sichtbare Golem am Tor. Er trägt nur Kopien, deshalb kann man an ihm nichts verlieren. */
public final class GolemEntity extends PathfinderMob {
    private static final EntityDataAccessor<Integer> BODY = SynchedEntityData.defineId(GolemEntity.class, EntityDataSerializers.INT);
    private static final int HOME_RADIUS = 6;

    @Nullable
    private GateBlockEntity gate;

    public GolemEntity(EntityType<? extends GolemEntity> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder attributes() {
        return createMobAttributes().add(Attributes.MAX_HEALTH, 100).add(Attributes.MOVEMENT_SPEED, 0.24)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.STEP_HEIGHT, 1);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.7, 0.004f) {
            @Override
            public boolean canUse() {
                return !isOnTheMove() && super.canUse();
            }
        });
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 7));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(BODY, 0);
    }

    public int body() {
        return entityData.get(BODY);
    }

    public void setBody(int body) {
        entityData.set(BODY, body);
    }

    public void attach(GateBlockEntity gate) {
        this.gate = gate;
        restrictTo(gate.getBlockPos(), HOME_RADIUS);
    }

    private boolean isOnTheMove() {
        return gate == null || gate.phase() != GateBlockEntity.Phase.HOME;
    }

    public void dress(IItemHandler items, int body, @Nullable Component name) {
        for (int i = 0; i < GateBlockEntity.GEAR.length; i++) {
            ItemStack shown = items.getStackInSlot(i);
            if (!ItemStack.matches(getItemBySlot(GateBlockEntity.GEAR[i]), shown)) {
                setItemSlot(GateBlockEntity.GEAR[i], shown.copy());
            }
            setDropChance(GateBlockEntity.GEAR[i], 0);
        }
        setBody(body);
        setCustomName(name);
    }

    /** Geht nach der Rückkehr ein paar Schritte vor das Tor, wenn dort Boden ist. */
    public void walkOut(Direction facing) {
        if (gate != null) {
            BlockPos target = gate.getBlockPos().relative(facing, 3);
            getNavigation().moveTo(target.getX() + 0.5, target.getY(), target.getZ() + 0.5, 0.9);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            return;
        }
        if (gate == null || gate.isRemoved() || gate.golem() != this) {
            discard();
        } else if (!Objects.equals(getCustomName(), gate.golemName())) {
            // Ein Namensschild wirkt direkt auf die Figur, merken muss sich den Namen aber das Tor.
            gate.setGolemName(getCustomName());
        }
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (!level().isClientSide && gate != null) {
            if (!gate.useByHand(player, hand)) {
                gate.open(player);
            }
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return true;
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public boolean canPickUpLoot() {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected void dropAllDeathLoot(ServerLevel level, DamageSource source) {}

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.IRON_GOLEM_STEP, 0.25f, 0.8f);
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return null;
    }
}
