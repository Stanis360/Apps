package io.github.stanis360.klangkraftwerk.net;

import io.github.stanis360.klangkraftwerk.Klangkraftwerk;
import io.github.stanis360.klangkraftwerk.menu.HeartMenu;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Ein Spieler hat im Menü die Töne eines Takts geändert. */
public record SetBarPayload(int containerId, int bar, int tones) implements CustomPacketPayload {
    public static final Type<SetBarPayload> TYPE = new Type<>(Klangkraftwerk.id("set_bar"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SetBarPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SetBarPayload::containerId,
            ByteBufCodecs.VAR_INT, SetBarPayload::bar,
            ByteBufCodecs.VAR_INT, SetBarPayload::tones,
            SetBarPayload::new);

    @Override
    public Type<SetBarPayload> type() {
        return TYPE;
    }

    public static void handle(SetBarPayload payload, IPayloadContext context) {
        if (context.player().containerMenu instanceof HeartMenu menu && menu.containerId == payload.containerId
                && menu.stillValid(context.player())) {
            menu.heart.setBar(payload.bar, payload.tones);
        }
    }
}
