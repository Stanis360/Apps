package io.github.stanis360.himmelszentrale.net;

import io.github.stanis360.himmelszentrale.Himmelszentrale;
import io.github.stanis360.himmelszentrale.hub.Hub;
import java.util.Optional;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Gibt einer Anlage einen Namen, oder schaltet sie ohne Namen stumm und wieder laut. */
public record EditPayload(int station, Optional<String> name) implements CustomPacketPayload {
    public static final Type<EditPayload> TYPE = new Type<>(Himmelszentrale.id("edit"));
    public static final StreamCodec<RegistryFriendlyByteBuf, EditPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, EditPayload::station,
            ByteBufCodecs.optional(ByteBufCodecs.stringUtf8(Hub.MAX_NAME)), EditPayload::name,
            EditPayload::new);

    @Override
    public Type<EditPayload> type() {
        return TYPE;
    }

    public static void handle(EditPayload payload, IPayloadContext context) {
        Hub hub = Hub.get();
        if (hub != null && context.player() instanceof ServerPlayer player) {
            payload.name.ifPresentOrElse(name -> hub.rename(player, payload.station, name), () -> hub.toggleMute(player, payload.station));
        }
    }
}
