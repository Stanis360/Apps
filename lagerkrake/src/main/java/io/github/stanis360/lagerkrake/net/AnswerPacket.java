package io.github.stanis360.lagerkrake.net;

import io.github.stanis360.lagerkrake.Lagerkrake;
import io.github.stanis360.lagerkrake.menu.KrakenMenu;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Was die Krake zu einem Klick sagt, etwa welche Zutaten fehlen. */
public record AnswerPacket(Component text, boolean good) implements CustomPacketPayload {
    public static final Type<AnswerPacket> TYPE = new Type<>(Lagerkrake.id("answer"));
    public static final StreamCodec<RegistryFriendlyByteBuf, AnswerPacket> CODEC = StreamCodec.composite(
            ComponentSerialization.STREAM_CODEC, AnswerPacket::text, ByteBufCodecs.BOOL, AnswerPacket::good, AnswerPacket::new);

    @Override
    public Type<AnswerPacket> type() {
        return TYPE;
    }

    public static void handle(AnswerPacket packet, IPayloadContext context) {
        if (context.player().containerMenu instanceof KrakenMenu menu) {
            menu.receive(packet);
        }
    }
}
