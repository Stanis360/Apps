package io.github.stanis360.sternweber.net;

import io.github.stanis360.sternweber.Sternweber;
import io.github.stanis360.sternweber.menu.LoomMenu;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Was der Spieler im Menü des Webstuhls tut. */
public record LoomPayload(Action action, int a, int b) implements CustomPacketPayload {
    public enum Action {
        /** a = Zelle, b = Farbe * 16 + Größe. */
        PLACE,
        /** a = Zelle. */
        TAKE,
        /** a und b = Zellen. */
        LINK,
        /** a = eine Zelle des Sternbilds. */
        TOGGLE,
        /** a = Kraft. */
        BUY, AUTO, NEW_SKY,
        /** a kleiner 0 = eine Stufe zurück. */
        KEEP
    }

    public static final Type<LoomPayload> TYPE = new Type<>(Sternweber.id("loom"));
    public static final StreamCodec<RegistryFriendlyByteBuf, LoomPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT.map(i -> Action.values()[Math.floorMod(i, Action.values().length)], Action::ordinal), LoomPayload::action,
            ByteBufCodecs.VAR_INT, LoomPayload::a,
            ByteBufCodecs.VAR_INT, LoomPayload::b,
            LoomPayload::new);

    @Override
    public Type<LoomPayload> type() {
        return TYPE;
    }

    public static void handle(LoomPayload payload, IPayloadContext context) {
        if (context.player().containerMenu instanceof LoomMenu menu && menu.stillValid(context.player())) {
            menu.loom.act(payload);
        }
    }
}
