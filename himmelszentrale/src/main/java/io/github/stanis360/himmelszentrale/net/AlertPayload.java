package io.github.stanis360.himmelszentrale.net;

import io.github.stanis360.himmelszentrale.Himmelszentrale;
import io.github.stanis360.himmelszentrale.client.ClientHub;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Etwas ist stehen geblieben. Geht nur an Spieler mit Tablet. */
public record AlertPayload(ItemStack icon, Component title, Component text) implements CustomPacketPayload {
    public static final Type<AlertPayload> TYPE = new Type<>(Himmelszentrale.id("alert"));
    public static final StreamCodec<RegistryFriendlyByteBuf, AlertPayload> STREAM_CODEC = StreamCodec.composite(
            ItemStack.OPTIONAL_STREAM_CODEC, AlertPayload::icon,
            ComponentSerialization.STREAM_CODEC, AlertPayload::title,
            ComponentSerialization.STREAM_CODEC, AlertPayload::text,
            AlertPayload::new);

    @Override
    public Type<AlertPayload> type() {
        return TYPE;
    }

    public static void handle(AlertPayload payload, IPayloadContext context) {
        ClientHub.alert(payload);
    }
}
