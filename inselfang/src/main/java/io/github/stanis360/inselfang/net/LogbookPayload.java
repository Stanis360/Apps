package io.github.stanis360.inselfang.net;

import io.github.stanis360.inselfang.Inselfang;
import io.github.stanis360.inselfang.island.IslandKind;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Stand des Logbuchs für die Anzeige im Menü. */
public record LogbookPayload(int[] landmarks, int[] caught) implements CustomPacketPayload {
    public static final Type<LogbookPayload> TYPE = new Type<>(Inselfang.id("logbook"));
    private static final StreamCodec<ByteBuf, int[]> INTS = ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list(64))
            .map(l -> l.stream().mapToInt(Integer::intValue).toArray(), a -> java.util.Arrays.stream(a).boxed().toList());
    public static final StreamCodec<ByteBuf, LogbookPayload> CODEC = StreamCodec.composite(
            INTS, LogbookPayload::landmarks, INTS, LogbookPayload::caught, LogbookPayload::new);

    /** Letzter Stand auf der Spielerseite. */
    public static volatile LogbookPayload current = new LogbookPayload(new int[IslandKind.values().length], new int[IslandKind.values().length]);

    @Override
    public Type<LogbookPayload> type() {
        return TYPE;
    }

    public static void handle(LogbookPayload payload, IPayloadContext context) {
        if (payload.landmarks.length == IslandKind.values().length && payload.caught.length == IslandKind.values().length) {
            current = payload;
        }
    }
}
