package io.github.stanis360.wetterwerkstatt.entity;

import io.github.stanis360.wetterwerkstatt.ModContent;
import io.github.stanis360.wetterwerkstatt.item.BottleItem;
import io.github.stanis360.wetterwerkstatt.logic.Weather;
import io.github.stanis360.wetterwerkstatt.logic.WeatherMath;
import io.github.stanis360.wetterwerkstatt.world.WeatherMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;

/** Eine fliegende Wetterflasche. Aus der Hand platzt sie beim Aufprall, aus der Kanone hoch oben. */
public final class BottleEntity extends ThrowableItemProjectile {
    /** Auch über dem Nichts soll keine Flasche verloren gehen. */
    private static final int HAND_FLIGHT = 40;
    private static final int CANNON_FLIGHT = 20;

    private BlockPos home;
    private int radius = WeatherMath.HAND_RADIUS;
    private int duration = WeatherMath.HAND_TICKS;

    public BottleEntity(EntityType<BottleEntity> type, Level level) {
        super(type, level);
    }

    public BottleEntity(Level level, LivingEntity thrower, ItemStack bottle) {
        super(ModContent.BOTTLE_ENTITY.get(), thrower, level);
        setItem(bottle);
    }

    /** Schuss aus der Kanone: Das Wetter breitet sich genau um sie herum aus. */
    public BottleEntity(Level level, BlockPos cannon, ItemStack bottle, int radius, int duration) {
        super(ModContent.BOTTLE_ENTITY.get(), cannon.getX() + 0.5, cannon.getY() + 1.3, cannon.getZ() + 0.5, level);
        setItem(bottle);
        home = cannon;
        this.radius = radius;
        this.duration = duration;
        setDeltaMovement(0, 1.5, 0);
    }

    @Override
    protected Item getDefaultItem() {
        return ModContent.BOTTLES.get(Weather.SUN).get();
    }

    @Override
    protected double getDefaultGravity() {
        return home == null ? 0.05 : 0.03;
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && isAlive() && tickCount >= (home == null ? HAND_FLIGHT : CANNON_FLIGHT)) {
            burst();
        }
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (!level().isClientSide && isAlive()) {
            burst();
        }
    }

    private void burst() {
        ItemStack bottle = getItem();
        Weather weather = BottleItem.weather(bottle);
        if (level() instanceof ServerLevel server && weather != null) {
            int grade = BottleItem.grade(bottle);
            WeatherMap.of(server).release(server, home == null ? blockPosition() : home, weather, grade, radius, duration);
            server.sendParticles(ParticleTypes.CLOUD, getX(), getY(), getZ(), 60, 1.2, 0.5, 1.2, 0.12);
            server.sendParticles(ParticleTypes.END_ROD, getX(), getY(), getZ(), 20, 0.4, 0.4, 0.4, 0.15);
            server.playSound(null, getX(), getY(), getZ(), SoundEvents.SPLASH_POTION_BREAK, SoundSource.NEUTRAL, 1.5f, 1);
            if (getOwner() instanceof ServerPlayer player) {
                player.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.wetterwerkstatt.released",
                        BottleItem.title(weather, grade), radius), true);
            }
        }
        discard();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (home != null) {
            tag.put("home", NbtUtils.writeBlockPos(home));
            tag.putInt("radius", radius);
            tag.putInt("duration", duration);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        NbtUtils.readBlockPos(tag, "home").ifPresent(pos -> {
            home = pos;
            radius = tag.getInt("radius");
            duration = tag.getInt("duration");
        });
    }
}
