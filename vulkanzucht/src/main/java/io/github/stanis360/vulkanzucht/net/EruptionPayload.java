package io.github.stanis360.vulkanzucht.net;

import io.github.stanis360.vulkanzucht.Vulkanzucht;
import io.github.stanis360.vulkanzucht.block.CoreBlockEntity;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Sagt den Spielern in der Nähe, dass der Vulkan ausbricht und wohin seine Bomben fliegen. */
public record EruptionPayload(BlockPos core, boolean collapse, List<Bomb> bombs) implements CustomPacketPayload {
    /** Wann die Bombe startet und wie lange sie fliegt, in Ticks ab Beginn des Ausbruchs. */
    public record Bomb(BlockPos target, int launch, int flight, boolean caught) {
        static final StreamCodec<RegistryFriendlyByteBuf, Bomb> CODEC = StreamCodec.composite(
                BlockPos.STREAM_CODEC, Bomb::target,
                ByteBufCodecs.VAR_INT, Bomb::launch,
                ByteBufCodecs.VAR_INT, Bomb::flight,
                ByteBufCodecs.BOOL, Bomb::caught,
                Bomb::new);

        public int landing() {
            return launch + flight;
        }
    }

    public static final Type<EruptionPayload> TYPE = new Type<>(Vulkanzucht.id("eruption"));
    public static final StreamCodec<RegistryFriendlyByteBuf, EruptionPayload> CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, EruptionPayload::core,
            ByteBufCodecs.BOOL, EruptionPayload::collapse,
            Bomb.CODEC.apply(ByteBufCodecs.list(128)), EruptionPayload::bombs,
            EruptionPayload::new);

    @Override
    public Type<EruptionPayload> type() {
        return TYPE;
    }

    public static void handle(EruptionPayload payload, IPayloadContext context) {
        if (context.player().level().getBlockEntity(payload.core) instanceof CoreBlockEntity core) {
            core.showEruption(payload.collapse, payload.bombs);
        }
    }
}
