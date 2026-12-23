package io.github.stanis360.leviathan.net;

import io.github.stanis360.leviathan.Leviathan;
import io.github.stanis360.leviathan.body.Species;
import io.github.stanis360.leviathan.data.SpeciesOres;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Sagt dem Spieler, welche Art welche Erze trägt. */
public record OresPayload(List<List<SpeciesOres.Ore>> ores) implements CustomPacketPayload {
    private static final StreamCodec<RegistryFriendlyByteBuf, SpeciesOres.Ore> ORE = StreamCodec.composite(
            ByteBufCodecs.registry(Registries.BLOCK), SpeciesOres.Ore::block, ByteBufCodecs.DOUBLE, SpeciesOres.Ore::weight,
            ByteBufCodecs.VAR_INT, SpeciesOres.Ore::minTier, SpeciesOres.Ore::new);
    public static final Type<OresPayload> TYPE = new Type<>(Leviathan.id("ores"));
    public static final StreamCodec<RegistryFriendlyByteBuf, OresPayload> CODEC = StreamCodec.composite(
            ORE.apply(ByteBufCodecs.list()).apply(ByteBufCodecs.list()), OresPayload::ores, OresPayload::new);

    public static OresPayload create() {
        return new OresPayload(List.copyOf(SpeciesOres.INSTANCE.all().values()));
    }

    @Override
    public Type<OresPayload> type() {
        return TYPE;
    }

    public static void handle(OresPayload payload, IPayloadContext context) {
        Map<Species, List<SpeciesOres.Ore>> map = new EnumMap<>(Species.class);
        for (Species species : Species.values()) {
            if (species.ordinal() < payload.ores.size()) {
                map.put(species, payload.ores.get(species.ordinal()));
            }
        }
        SpeciesOres.receive(map);
    }
}
