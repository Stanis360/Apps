package io.github.stanis360.weltenbaum.net;

import io.github.stanis360.weltenbaum.Weltenbaum;
import io.github.stanis360.weltenbaum.client.FruitFlightParticle;
import io.github.stanis360.weltenbaum.logic.Sort;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Glühwürmchen tragen eine Frucht vom Baum zum Erntekorb. Reine Zierde, die Frucht liegt da schon im Korb. */
public record FruitFlightPayload(BlockPos from, BlockPos to, int sort) implements CustomPacketPayload {
    public static final Type<FruitFlightPayload> TYPE = new Type<>(Weltenbaum.id("fruit_flight"));
    public static final StreamCodec<RegistryFriendlyByteBuf, FruitFlightPayload> CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, FruitFlightPayload::from,
            BlockPos.STREAM_CODEC, FruitFlightPayload::to,
            ByteBufCodecs.VAR_INT, FruitFlightPayload::sort,
            FruitFlightPayload::new);

    @Override
    public Type<FruitFlightPayload> type() {
        return TYPE;
    }

    public static void handle(FruitFlightPayload payload, IPayloadContext context) {
        FruitFlightParticle.spawn(payload.from(), payload.to(), Sort.byIndex(payload.sort()));
    }
}
