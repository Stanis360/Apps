package io.github.stanis360.wetterwerkstatt.net;

import io.github.stanis360.wetterwerkstatt.Wetterwerkstatt;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Eine Sternschnuppe fällt. Gezeichnet wird sie nur auf der Spielerseite. */
public record MeteorPayload(Vec3 target, float angle) implements CustomPacketPayload {
    public static final Type<MeteorPayload> TYPE = new Type<>(Wetterwerkstatt.id("meteor"));
    private static final StreamCodec<ByteBuf, Vec3> POINT = StreamCodec.composite(ByteBufCodecs.DOUBLE, Vec3::x, ByteBufCodecs.DOUBLE, Vec3::y,
            ByteBufCodecs.DOUBLE, Vec3::z, Vec3::new);
    public static final StreamCodec<ByteBuf, MeteorPayload> CODEC = StreamCodec.composite(POINT, MeteorPayload::target,
            ByteBufCodecs.FLOAT, MeteorPayload::angle, MeteorPayload::new);

    public record Shown(MeteorPayload meteor, long born) {}

    private static final List<Shown> SHOWN = new ArrayList<>();

    /** Nur auf der Spielerseite und nur im Hauptfaden benutzt. */
    public static List<Shown> shown() {
        return SHOWN;
    }

    @Override
    public Type<MeteorPayload> type() {
        return TYPE;
    }

    public static void handle(MeteorPayload payload, IPayloadContext context) {
        SHOWN.add(new Shown(payload, context.player().level().getGameTime()));
    }
}
