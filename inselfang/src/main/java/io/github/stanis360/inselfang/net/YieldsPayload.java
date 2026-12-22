package io.github.stanis360.inselfang.net;

import io.github.stanis360.inselfang.Inselfang;
import io.github.stanis360.inselfang.data.IslandYields;
import io.github.stanis360.inselfang.data.IslandYields.Yield;
import io.github.stanis360.inselfang.data.IslandYields.Yields;
import io.github.stanis360.inselfang.island.IslandKind;
import java.util.Arrays;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Erträge aller Inselarten für das Menü. Die Datenpakete selbst kennt nur der Server. */
public record YieldsPayload(List<Yields> yields) implements CustomPacketPayload {
    public static final Type<YieldsPayload> TYPE = new Type<>(Inselfang.id("yields"));
    private static final StreamCodec<RegistryFriendlyByteBuf, Yield> YIELD = StreamCodec.composite(
            ByteBufCodecs.registry(Registries.ITEM), Yield::item, ByteBufCodecs.FLOAT, Yield::weight, ByteBufCodecs.VAR_INT, Yield::level, Yield::new);
    private static final StreamCodec<RegistryFriendlyByteBuf, Yields> YIELDS = StreamCodec.composite(
            YIELD.apply(ByteBufCodecs.list()), Yields::items, ByteBufCodecs.registry(Registries.FLUID), Yields::fluid, Yields::new);
    public static final StreamCodec<RegistryFriendlyByteBuf, YieldsPayload> CODEC =
            YIELDS.apply(ByteBufCodecs.list()).map(YieldsPayload::new, YieldsPayload::yields);

    public static YieldsPayload create() {
        return new YieldsPayload(Arrays.stream(IslandKind.values()).map(IslandYields.INSTANCE::of).toList());
    }

    @Override
    public Type<YieldsPayload> type() {
        return TYPE;
    }

    public static void handle(YieldsPayload payload, IPayloadContext context) {
        IslandYields.receive(payload.yields);
    }
}
