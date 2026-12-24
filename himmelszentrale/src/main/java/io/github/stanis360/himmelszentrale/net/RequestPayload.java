package io.github.stanis360.himmelszentrale.net;

import io.github.stanis360.himmelszentrale.Himmelszentrale;
import io.github.stanis360.himmelszentrale.hub.Hub;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Der Spieler will das Tablet per Taste öffnen oder hat die Zentrale geschlossen. */
public record RequestPayload(boolean open) implements CustomPacketPayload {
    public static final Type<RequestPayload> TYPE = new Type<>(Himmelszentrale.id("request"));
    public static final StreamCodec<RegistryFriendlyByteBuf, RequestPayload> STREAM_CODEC =
            StreamCodec.composite(ByteBufCodecs.BOOL, RequestPayload::open, RequestPayload::new);

    @Override
    public Type<RequestPayload> type() {
        return TYPE;
    }

    public static void handle(RequestPayload payload, IPayloadContext context) {
        Hub hub = Hub.get();
        if (hub == null || !(context.player() instanceof ServerPlayer player)) {
            return;
        }
        if (!payload.open) {
            hub.close(player);
        } else if (Hub.hasTablet(player)) {
            hub.open(player);
        }
    }
}
