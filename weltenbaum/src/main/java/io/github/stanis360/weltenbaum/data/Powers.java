package io.github.stanis360.weltenbaum.data;

import io.github.stanis360.weltenbaum.ModContent;
import io.github.stanis360.weltenbaum.Weltenbaum;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;

public final class Powers {
    private Powers() {}

    public static int count(Player player, Power power) {
        return player.getData(ModContent.POWERS).getOrDefault(power, 0);
    }

    public static void grant(Player player, Power power) {
        int count = Math.min(power.max, count(player, power) + 1);
        Map<Power, Integer> powers = new EnumMap<>(Power.class);
        powers.putAll(player.getData(ModContent.POWERS));
        powers.put(power, count);
        player.setData(ModContent.POWERS, powers);
        apply(player);
        if (power == Power.HEART) {
            player.heal(2);
        }
        player.displayClientMessage(Component.translatable("message.weltenbaum.power",
                Component.translatable("power.weltenbaum." + power.id() + ".effect"), count, power.max), true);
        player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8f, 1.3f);
    }

    /** Die Zahl der Früchte ist die Wahrheit, die Attribute werden immer daraus neu gesetzt. */
    public static void apply(Player player) {
        for (Power power : Power.values()) {
            int count = count(player, power);
            ResourceLocation id = Weltenbaum.id("power_" + power.id());
            for (Power.Boost boost : power.boosts) {
                AttributeInstance attribute = player.getAttribute(boost.attribute());
                if (attribute == null) {
                    continue;
                }
                attribute.removeModifier(id);
                if (count > 0) {
                    attribute.addPermanentModifier(new AttributeModifier(id, boost.amount() * count, boost.operation()));
                }
            }
        }
    }
}
