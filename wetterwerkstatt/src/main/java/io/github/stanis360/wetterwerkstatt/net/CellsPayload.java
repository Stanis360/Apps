package io.github.stanis360.wetterwerkstatt.net;

import io.github.stanis360.wetterwerkstatt.Wetterwerkstatt;
import io.github.stanis360.wetterwerkstatt.world.WeatherCell;
import io.github.stanis360.wetterwerkstatt.world.Weathers;
import io.netty.buffer.ByteBuf;
import java.util.List;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Alle Wetter der Welt, in der der Spieler gerade ist. */
public record CellsPayload(List<WeatherCell> cells) implements CustomPacketPayload {
    public static final Type<CellsPayload> TYPE = new Type<>(Wetterwerkstatt.id("cells"));
    public static final StreamCodec<ByteBuf, CellsPayload> CODEC = WeatherCell.STREAM_CODEC.apply(ByteBufCodecs.list()).map(CellsPayload::new, CellsPayload::cells);

    @Override
    public Type<CellsPayload> type() {
        return TYPE;
    }

    public static void handle(CellsPayload payload, IPayloadContext context) {
        Weathers.show(payload.cells);
    }
}
