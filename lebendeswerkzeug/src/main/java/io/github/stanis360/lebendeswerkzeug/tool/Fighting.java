package io.github.stanis360.lebendeswerkzeug.tool;

import io.github.stanis360.lebendeswerkzeug.logic.Talent;
import io.github.stanis360.lebendeswerkzeug.logic.Trait;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;

/** Kampftalent: Rundumschlag, Heilung, härtere Treffer. */
public final class Fighting {
    private Fighting() {}

    static void strike(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (!(attacker instanceof ServerPlayer player) || player instanceof FakePlayer) {
            return;
        }
        Life life = Life.of(stack);
        if (life.reach(Talent.FIGHT) >= 1 && target instanceof Enemy) {
            float damage = (float) player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE) * 0.6f;
            for (LivingEntity near : target.level().getEntitiesOfClass(LivingEntity.class, target.getBoundingBox().inflate(2.5))) {
                if (near != target && near instanceof Enemy && near.isAlive()) {
                    near.hurt(player.damageSources().playerAttack(player), damage);
                }
            }
            player.sweepAttack();
        }
        Growth.use(stack, player, null, 0, 1);
    }

    static float bonus(ItemStack stack, float damage) {
        return Life.of(stack).reach(Talent.FIGHT) >= 3 ? damage * 0.5f : 0;
    }

    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity().level() instanceof ServerLevel && event.getSource().getEntity() instanceof ServerPlayer player && !(player instanceof FakePlayer)
                && event.getSource().getDirectEntity() == player && Life.is(player.getMainHandItem()) && !(event.getEntity() instanceof Player)) {
            ItemStack stack = player.getMainHandItem();
            if (Life.of(stack).reach(Talent.FIGHT) >= 2) {
                player.heal(2);
            }
            Growth.use(stack, player, Talent.FIGHT, event.getEntity() instanceof Enemy ? 1 : 0, 0);
            // Ein Kampf zählt fürs Wachsen mehr als ein Stein.
            Growth.use(stack, player, null, 4, 0);
        }
    }

    /** Wer springen kann, fällt auch weich. */
    public static void onFall(LivingFallEvent event) {
        if (event.getEntity() instanceof Player player && (soft(player.getMainHandItem()) || soft(player.getOffhandItem()))) {
            event.setDamageMultiplier(0);
        }
    }

    private static boolean soft(ItemStack stack) {
        return Life.is(stack) && Life.of(stack).uses(Trait.LEAP);
    }
}
