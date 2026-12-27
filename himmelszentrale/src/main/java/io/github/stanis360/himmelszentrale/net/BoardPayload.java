package io.github.stanis360.himmelszentrale.net;

import io.github.stanis360.himmelszentrale.Himmelszentrale;
import io.github.stanis360.himmelszentrale.client.ClientHub;
import io.github.stanis360.himmelszentrale.hub.StationView;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Der ganze Stand für Bildschirme und Tablets. {@code history} ist die Stromkurve, das Neueste hinten. */
public record BoardPayload(List<StationView> stations, long power, long[] history) implements CustomPacketPayload {
    public static final Type<BoardPayload> TYPE = new Type<>(Himmelszentrale.id("board"));
    private static final StreamCodec<RegistryFriendlyByteBuf, List<StationView>> STATIONS = StationView.STREAM_CODEC.apply(ByteBufCodecs.list());
    public static final StreamCodec<RegistryFriendlyByteBuf, BoardPayload> STREAM_CODEC = StreamCodec.of((buf, board) -> {
        STATIONS.encode(buf, board.stations);
        buf.writeVarLong(board.power);
        buf.writeLongArray(board.history);
    }, buf -> new BoardPayload(STATIONS.decode(buf), buf.readVarLong(), buf.readLongArray()));

    @Override
    public Type<BoardPayload> type() {
        return TYPE;
    }

    public static void handle(BoardPayload payload, IPayloadContext context) {
        ClientHub.receive(payload);
    }
}
