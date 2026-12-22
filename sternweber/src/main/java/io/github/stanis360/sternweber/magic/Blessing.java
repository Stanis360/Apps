package io.github.stanis360.sternweber.magic;

import io.github.stanis360.sternweber.ModContent;
import io.github.stanis360.sternweber.logic.StarColor;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;

/** Der Segen eines Dreiecks. */
public final class Blessing {
    private Blessing() {}

    public static void give(Player player, StarColor color, int level, int ticks) {
        switch (color) {
            case RED -> {
                add(player, MobEffects.DAMAGE_BOOST, Math.min(level, 5), ticks);
                add(player, MobEffects.FIRE_RESISTANCE, 1, ticks);
            }
            case GOLD -> {
                add(player, MobEffects.DIG_SPEED, Math.min(level, 6), ticks);
                add(player, MobEffects.LUCK, Math.min(level, 5), ticks);
            }
            case GREEN -> {
                add(player, MobEffects.REGENERATION, Math.min(1 + level / 3, 4), ticks);
                if (level >= 4) {
                    add(player, MobEffects.SATURATION, 1, ticks);
                }
            }
            case BLUE -> {
                add(player, MobEffects.MOVEMENT_SPEED, Math.min(level, 4), ticks);
                add(player, MobEffects.WATER_BREATHING, 1, ticks);
            }
            case VIOLET -> add(player, ModContent.STAR_FLIGHT, 1, ticks);
            case WHITE -> {
                add(player, MobEffects.NIGHT_VISION, 1, ticks);
                add(player, MobEffects.DAMAGE_RESISTANCE, Math.min(1 + level / 3, 3), ticks);
            }
        }
    }

    private static void add(Player player, Holder<MobEffect> effect, int strength, int ticks) {
        player.addEffect(new MobEffectInstance(effect, ticks, strength - 1, true, false, true));
    }
}
