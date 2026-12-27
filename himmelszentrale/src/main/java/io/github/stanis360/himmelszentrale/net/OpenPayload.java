package io.github.stanis360.himmelszentrale.net;

import io.github.stanis360.himmelszentrale.Himmelszentrale;
import io.github.stanis360.himmelszentrale.client.ClientHub;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Öffnet die Zentrale beim Spieler. Der Stand kommt direkt davor mit {@link BoardPayload}. */
public final class OpenPayload implements CustomPacketPayload {
    public static final OpenPayload INSTANCE = new OpenPayload();
    public static final Type<OpenPayload> TYPE = new Type<>(Himmelszentrale.id("open"));
    public static final StreamCodec<RegistryFriendlyByteBuf, OpenPayload> STREAM_CODEC = StreamCodec.unit(INSTANCE);

    private OpenPayload() {}

    @Override
    public Type<OpenPayload> type() {
        return TYPE;
    }

    public static void handle(OpenPayload payload, IPayloadContext context) {
        ClientHub.openScreen();
    }
}
