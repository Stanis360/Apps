package io.github.stanis360.wolkenweide;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Die Rettungswolke fängt auf, wer in die Leere fällt. Das Goldene Vlies tut dasselbe, ohne verbraucht zu werden. */
public final class CloudRescue {
    private static final Map<UUID, GlobalPos> SAFE = new ConcurrentHashMap<>();

    private CloudRescue() {}

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.isSpectator() || !player.isAlive()) {
            return;
        }
        ServerLevel level = player.serverLevel();
        if (player.getY() < level.getMinBuildHeight()) {
            if (!player.isCreative() && !player.getAbilities().flying) {
                rescue(player, level);
            }
        } else if (player.tickCount % 10 == 0 && player.onGround()) {
            BlockPos below = player.getOnPos();
            // Nur ein fester Block zählt, damit niemand auf einem Boot oder einem fallenden Block landet.
            if (level.getBlockState(below).isFaceSturdy(level, below, net.minecraft.core.Direction.UP)) {
                SAFE.put(player.getUUID(), GlobalPos.of(level.dimension(), below.above()));
            }
        }
    }

    private static void rescue(ServerPlayer player, ServerLevel level) {
        boolean fleece = has(player, ModContent.FLEECE.toStack());
        if (!fleece && !has(player, ModContent.RESCUE.toStack())) {
            return;
        }
        GlobalPos safe = SAFE.get(player.getUUID());
        BlockPos to = safe != null && safe.dimension() == level.dimension() && standable(level, safe.pos()) ? safe.pos()
                : player.getRespawnDimension() == level.dimension() && player.getRespawnPosition() != null ? player.getRespawnPosition().above() : level.getSharedSpawnPos();
        player.stopRiding();
        player.setDeltaMovement(0, 0, 0);
        player.teleportTo(level, to.getX() + 0.5, to.getY() + 0.1, to.getZ() + 0.5, player.getYRot(), player.getXRot());
        player.resetFallDistance();
        player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 60, 0, false, false));
        level.sendParticles(ParticleTypes.CLOUD, to.getX() + 0.5, to.getY() + 0.3, to.getZ() + 0.5, 40, 0.6, 0.2, 0.6, 0.05);
        level.playSound(null, to, SoundEvents.WOOL_FALL, SoundSource.PLAYERS, 1.5f, 0.8f);
        if (!fleece) {
            player.getInventory().clearOrCountMatchingItems(s -> s.is(ModContent.RESCUE), 1, player.inventoryMenu.getCraftSlots());
        }
        player.displayClientMessage(Component.translatable("message.wolkenweide.rescued"), true);
        Wolkenweide.award(player, "rescued");
    }

    private static boolean standable(ServerLevel level, BlockPos pos) {
        return level.getBlockState(pos).getCollisionShape(level, pos).isEmpty() && !level.getBlockState(pos.below()).getCollisionShape(level, pos.below()).isEmpty();
    }

    private static boolean has(Player player, ItemStack stack) {
        return player.getInventory().contains(stack);
    }

    @SubscribeEvent
    public static void onFall(LivingFallEvent event) {
        if (event.getEntity() instanceof Player player && player.getInventory().contains(s -> s.is(ModContent.FLEECE))) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLeave(PlayerEvent.PlayerLoggedOutEvent event) {
        SAFE.remove(event.getEntity().getUUID());
    }
}
