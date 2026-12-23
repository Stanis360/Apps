package io.github.stanis360.albtraumfaenger.player;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.stanis360.albtraumfaenger.ModContent;
import io.github.stanis360.albtraumfaenger.logic.Fear;
import net.minecraft.network.chat.Component;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;

/**
 * Gaben eines Spielers. Wer eine Angst tief genug besiegt, dem kann sie nichts mehr anhaben.
 *
 * @param owned welche Gaben er hat, ein Bit je Angst
 * @param off   welche davon er gerade ausgeschaltet hat
 */
public record Gifts(int owned, int off) {
    public static final Gifts NONE = new Gifts(0, 0);
    public static final Codec<Gifts> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.INT.fieldOf("owned").forGetter(Gifts::owned),
            Codec.INT.fieldOf("off").forGetter(Gifts::off)).apply(i, Gifts::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, Gifts> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, Gifts::owned, ByteBufCodecs.VAR_INT, Gifts::off, Gifts::new);

    public static Gifts of(Player player) {
        return player.getData(ModContent.GIFTS.get());
    }

    public boolean owns(Fear fear) {
        return (owned & 1 << fear.ordinal()) != 0;
    }

    public boolean active(Fear fear) {
        return (owned & ~off & 1 << fear.ordinal()) != 0;
    }

    public static boolean active(Player player, Fear fear) {
        return of(player).active(fear);
    }

    public static void give(ServerPlayer player, Fear fear) {
        Gifts gifts = of(player);
        if (gifts.owns(fear)) {
            return;
        }
        Gifts more = new Gifts(gifts.owned | 1 << fear.ordinal(), gifts.off);
        player.setData(ModContent.GIFTS.get(), more);
        player.sendSystemMessage(Component.translatable("message.albtraumfaenger.gift", Component.translatable("gift.albtraumfaenger." + fear.key())
                .withStyle(s -> s.withColor(fear.glow)), Component.translatable("gift.albtraumfaenger." + fear.key() + ".text")));
        player.level().playSound(null, player.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.7f, 1.2f);
        DreamEvents.award(player, "first_gift");
        if (more.owned == (1 << Fear.values().length) - 1) {
            DreamEvents.award(player, "all_gifts");
        }
    }

    public static void toggle(Player player, Fear fear) {
        Gifts gifts = of(player);
        if (gifts.owns(fear)) {
            player.setData(ModContent.GIFTS.get(), new Gifts(gifts.owned, gifts.off ^ 1 << fear.ordinal()));
            if (fear == Fear.DARK) {
                player.removeEffect(MobEffects.NIGHT_VISION);
            }
        }
    }
}
