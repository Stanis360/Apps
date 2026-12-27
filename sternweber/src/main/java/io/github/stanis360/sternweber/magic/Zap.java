package io.github.stanis360.sternweber.magic;

import io.github.stanis360.sternweber.logic.StarColor;
import io.github.stanis360.sternweber.logic.StarMath;
import io.github.stanis360.sternweber.net.FxPayload;
import java.util.List;
import java.util.function.UnaryOperator;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraft.tags.EntityTypeTags;
import net.neoforged.neoforge.common.util.FakePlayerFactory;

/** Ein Treffer der Kette. Die Farbe bestimmt, was zusätzlich passiert. */
public final class Zap {
    private Zap() {}

    /**
     * @param caster wer den Zauber wirkt, null für den Webstuhl selbst
     * @param loot   nimmt bei violetten Ketten die Beute auf und gibt zurück, was nicht passt
     */
    public static void hit(ServerLevel level, Vec3 from, LivingEntity target, StarColor color, int spellLevel, Player caster,
                           UnaryOperator<ItemStack> loot) {
        Player source = caster != null ? caster : color == StarColor.GOLD ? FakePlayerFactory.getMinecraft(level) : null;
        float damage = StarMath.zapDamage(spellLevel);
        switch (color) {
            case RED -> target.igniteForSeconds(4 + spellLevel);
            case GREEN -> target.addEffect(new MobEffectInstance(MobEffects.POISON, 200, Math.min(spellLevel - 1, 4)));
            case BLUE -> {
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 5));
                target.setTicksFrozen(target.getTicksRequiredToFreeze() + 100);
            }
            case WHITE -> damage *= target.getType().is(EntityTypeTags.UNDEAD) ? 2.5f : 1;
            default -> { }
        }
        FxPayload.send(level, FxPayload.Kind.BOLT, color, from, target.position().add(0, target.getBbHeight() * 0.6, 0), 8);
        var damageSource = source == null ? level.damageSources().magic() : level.damageSources().indirectMagic(source, source);
        if (color == StarColor.GOLD) {
            target.setLastHurtByPlayer(source);
        }
        target.hurt(damageSource, damage);
        if (color == StarColor.VIOLET && target.isDeadOrDying()) {
            collect(level, target, loot);
        }
    }

    private static void collect(ServerLevel level, LivingEntity target, UnaryOperator<ItemStack> loot) {
        List<ItemEntity> drops = level.getEntitiesOfClass(ItemEntity.class, target.getBoundingBox().inflate(1.5), e -> e.tickCount < 2);
        for (ItemEntity drop : drops) {
            ItemStack rest = loot.apply(drop.getItem());
            if (rest.isEmpty()) {
                drop.discard();
            } else {
                drop.setItem(rest);
            }
        }
    }

    public static boolean isEnemy(LivingEntity entity) {
        return entity.isAlive() && entity instanceof net.minecraft.world.entity.monster.Enemy
                && entity.getType() != EntityType.WITHER && entity.getType() != EntityType.ENDER_DRAGON;
    }
}
