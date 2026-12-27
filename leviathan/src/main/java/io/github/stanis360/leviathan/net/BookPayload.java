package io.github.stanis360.leviathan.net;

import io.github.stanis360.leviathan.Leviathan;
import io.github.stanis360.leviathan.body.Species;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record BookPayload(int[] caught) implements CustomPacketPayload {
    public static final Type<BookPayload> TYPE = new Type<>(Leviathan.id("book"));
    public static final StreamCodec<RegistryFriendlyByteBuf, BookPayload> CODEC = StreamCodec.of(
            (buffer, payload) -> buffer.writeVarIntArray(payload.caught), buffer -> new BookPayload(buffer.readVarIntArray(64)));
    /** Letzter Stand auf der Spielerseite. */
    private static volatile int[] current = new int[Species.values().length];

    @Override
    public Type<BookPayload> type() {
        return TYPE;
    }

    public static void handle(BookPayload payload, IPayloadContext context) {
        current = payload.caught;
    }

    public static int count(Species species) {
        int[] now = current;
        return species.ordinal() < now.length ? now[species.ordinal()] : 0;
    }
}
