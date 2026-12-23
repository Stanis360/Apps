package io.github.stanis360.zeitriss.entity;

import io.github.stanis360.zeitriss.ModContent;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;

/** Echos sind schwache Abbilder von Monstern. Sie verschwinden, sobald sich der Riss schließt, und machen nichts kaputt. */
public final class Echoes {
    private static final String TAG = "zeitriss_echo";
    private static final int MAX_ALIVE = 3;
    private static final int LIFETIME = 900;

    private record Echo(Mob mob, long until) {}

    private final List<Echo> alive = new ArrayList<>();

    public void spawn(ServerLevel level, List<ResourceLocation> kinds, Vec3 at) {
        alive.removeIf(e -> !e.mob.isAlive());
        BlockPos pos = BlockPos.containing(at);
        if (kinds.isEmpty() || alive.size() >= MAX_ALIVE || level.getDifficulty() == Difficulty.PEACEFUL
                || level.getBlockState(pos.below()).getCollisionShape(level, pos.below()).isEmpty()) {
            return;
        }
        Entity entity = BuiltInRegistries.ENTITY_TYPE.getOptional(kinds.get(level.random.nextInt(kinds.size()))).map(t -> t.create(level)).orElse(null);
        if (!(entity instanceof Mob mob)) {
            return;
        }
        mob.moveTo(at.x, at.y, at.z, level.random.nextFloat() * 360, 0);
        if (!level.noCollision(mob)) {
            return;
        }
        mob.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.EVENT, null);
        AttributeInstance health = mob.getAttribute(Attributes.MAX_HEALTH);
        if (health != null) {
            health.setBaseValue(Math.max(1, health.getBaseValue() * 0.5));
            mob.setHealth(mob.getMaxHealth());
        }
        mob.getPersistentData().putBoolean(TAG, true);
        level.addFreshEntity(mob);
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, at.x, at.y + 1, at.z, 50, 0.3, 0.7, 0.3, 0.05);
        level.playSound(null, pos, SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 0.8f, 0.6f);
        alive.add(new Echo(mob, level.getGameTime() + LIFETIME));
    }

    /** Läuft jede Sekunde. */
    public void tick(ServerLevel level, boolean open) {
        alive.removeIf(echo -> {
            Mob mob = echo.mob;
            if (mob.isAlive() && (!open || level.getGameTime() > echo.until)) {
                level.sendParticles(ParticleTypes.REVERSE_PORTAL, mob.getX(), mob.getY(0.5), mob.getZ(), 40, 0.3, 0.6, 0.3, 0.05);
                mob.discard();
            } else if (mob.isAlive()) {
                level.sendParticles(ParticleTypes.PORTAL, mob.getX(), mob.getY(0.5), mob.getZ(), 10, 0.3, 0.6, 0.3, 0.3);
            }
            return !mob.isAlive();
        });
    }

    public static void onDrops(LivingDropsEvent event) {
        Entity mob = event.getEntity();
        if (mob.getPersistentData().getBoolean(TAG) && event.isRecentlyHit()) {
            event.getDrops().add(new ItemEntity(mob.level(), mob.getX(), mob.getY(), mob.getZ(), ModContent.SHARD.toStack(2)));
        }
    }

    /** Nach einem Neustart weiß kein Anker mehr von ihnen, darum kommen sie gar nicht erst zurück. */
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.loadedFromDisk() && event.getEntity().getPersistentData().getBoolean(TAG)) {
            event.setCanceled(true);
        }
    }
}
