package io.github.stanis360.himmelszentrale.net;

import io.github.stanis360.himmelszentrale.Himmelszentrale;
import io.github.stanis360.himmelszentrale.client.ClientTerrain;
import io.netty.buffer.ByteBuf;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Neu gemalte Stücke der Karte. Sie gilt für alle Bildschirme in dieser Welt. */
public record TerrainPayload(ResourceKey<Level> level, List<Tile> tiles) implements CustomPacketPayload {
    /** Ein Chunk von oben, eine Kartenfarbe je Block. 0 ist Leere. */
    public static final int SIZE = 256;

    public record Tile(long chunk, byte[] colors) {
        static final StreamCodec<ByteBuf, Tile> STREAM_CODEC =
                StreamCodec.composite(ByteBufCodecs.VAR_LONG, Tile::chunk, ByteBufCodecs.byteArray(SIZE), Tile::colors, Tile::new);
    }

    public static final Type<TerrainPayload> TYPE = new Type<>(Himmelszentrale.id("terrain"));
    public static final StreamCodec<ByteBuf, TerrainPayload> STREAM_CODEC = StreamCodec.composite(
            ResourceKey.streamCodec(Registries.DIMENSION), TerrainPayload::level, Tile.STREAM_CODEC.apply(ByteBufCodecs.list()), TerrainPayload::tiles, TerrainPayload::new);

    @Override
    public Type<TerrainPayload> type() {
        return TYPE;
    }

    public static void handle(TerrainPayload payload, IPayloadContext context) {
        ClientTerrain.receive(payload);
    }
}
