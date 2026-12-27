package io.github.stanis360.sternweber.net;

import io.github.stanis360.sternweber.Sternweber;
import io.github.stanis360.sternweber.client.SkyFx;
import io.github.stanis360.sternweber.logic.StarColor;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Ein kurzer Lichteffekt in der Welt. */
public record FxPayload(Kind kind, StarColor color, StarColor end, Vec3 from, Vec3 to, int ticks) implements CustomPacketPayload {
    /** BOLT ist ein gezackter Strahl, STAR eine Sternschnuppe mit Schweif, NOVA ein Ring aus Licht, BEAM ein gerader Strahl mit Farbverlauf. */
    public enum Kind { BOLT, STAR, NOVA, BEAM }

    private static final double SEEN_FROM = 160;
    private static final StreamCodec<RegistryFriendlyByteBuf, Vec3> VEC3 = StreamCodec.composite(
            ByteBufCodecs.DOUBLE, Vec3::x, ByteBufCodecs.DOUBLE, Vec3::y, ByteBufCodecs.DOUBLE, Vec3::z, Vec3::new);
    public static final Type<FxPayload> TYPE = new Type<>(Sternweber.id("fx"));
    private static final StreamCodec<RegistryFriendlyByteBuf, StarColor> COLOR = ByteBufCodecs.VAR_INT.<StarColor>map(StarColor::byIndex, StarColor::ordinal).cast();
    /** Beide Farben gehen als Paar übers Netz, weil composite höchstens sechs Felder kennt. */
    private static final StreamCodec<RegistryFriendlyByteBuf, StarColor[]> COLORS = StreamCodec.composite(
            COLOR, c -> c[0], COLOR, c -> c[1], (first, second) -> new StarColor[] {first, second});
    public static final StreamCodec<RegistryFriendlyByteBuf, FxPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT.map(i -> Kind.values()[Math.floorMod(i, Kind.values().length)], Kind::ordinal), FxPayload::kind,
            COLORS, fx -> new StarColor[] {fx.color, fx.end},
            VEC3, FxPayload::from,
            VEC3, FxPayload::to,
            ByteBufCodecs.VAR_INT, FxPayload::ticks,
            (kind, colors, from, to, ticks) -> new FxPayload(kind, colors[0], colors[1], from, to, ticks));

    @Override
    public Type<FxPayload> type() {
        return TYPE;
    }

    public static void send(ServerLevel level, Kind kind, StarColor color, Vec3 from, Vec3 to, int ticks) {
        send(level, kind, color, color, from, to, ticks);
    }

    public static void send(ServerLevel level, Kind kind, StarColor color, StarColor end, Vec3 from, Vec3 to, int ticks) {
        FxPayload payload = new FxPayload(kind, color, end, from, to, ticks);
        for (ServerPlayer player : level.players()) {
            if (player.position().closerThan(to, SEEN_FROM) && player.connection.hasChannel(TYPE)) {
                PacketDistributor.sendToPlayer(player, payload);
            }
        }
    }

    public static void handle(FxPayload payload, IPayloadContext context) {
        SkyFx.add(payload);
    }
}
