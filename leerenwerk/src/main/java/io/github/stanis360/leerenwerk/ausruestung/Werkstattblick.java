package io.github.stanis360.leerenwerk.ausruestung;

import io.github.stanis360.leerenwerk.Leerenwerk;
import io.github.stanis360.leerenwerk.anlage.AnlagenBE;
import io.github.stanis360.leerenwerk.maschine.MaschinenBE;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/** Sucht stehende Maschinen in der Umgebung. Der Server kennt den Grund, gezeichnet wird er im Client. */
public final class Werkstattblick {
    /** So weit reicht der Blick. */
    public static final int WEITE = 40;
    private static final int HOECHSTENS = 128;

    public enum Art { STROM, VOLL, FEHLT, STEHT }

    public record Halt(BlockPos ort, Art art, Component grund) {
        static final StreamCodec<RegistryFriendlyByteBuf, Halt> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, Halt::ort, ByteBufCodecs.VAR_INT.map(i -> Art.values()[Math.floorMod(i, 4)], Art::ordinal), Halt::art,
                ComponentSerialization.STREAM_CODEC, Halt::grund, Halt::new);
    }

    public record Liste(List<Halt> halte) implements CustomPacketPayload {
        public static final Type<Liste> TYPE = new Type<>(Leerenwerk.id("werkstattblick"));
        static final StreamCodec<RegistryFriendlyByteBuf, Liste> CODEC = Halt.CODEC.apply(ByteBufCodecs.list()).map(Liste::new, Liste::halte);

        @Override
        public Type<Liste> type() {
            return TYPE;
        }
    }

    /** Nur im Client gefüllt. */
    public static List<Halt> gesehen = List.of();
    public static long gesehenUm;

    private Werkstattblick() {}

    static void senden(ServerPlayer p) {
        PacketDistributor.sendToPlayer(p, new Liste(suche(p)));
    }

    public static List<Halt> suche(ServerPlayer p) {
        BlockPos hier = p.blockPosition();
        List<Halt> aus = new ArrayList<>();
        for (int x = SectionPos.blockToSectionCoord(hier.getX() - WEITE); x <= SectionPos.blockToSectionCoord(hier.getX() + WEITE); x++) {
            for (int z = SectionPos.blockToSectionCoord(hier.getZ() - WEITE); z <= SectionPos.blockToSectionCoord(hier.getZ() + WEITE); z++) {
                LevelChunk c = p.serverLevel().getChunkSource().getChunkNow(x, z);
                if (c == null) {
                    continue;
                }
                for (BlockEntity be : c.getBlockEntities().values()) {
                    if ((be instanceof MaschinenBE || be instanceof AnlagenBE) && be.getBlockPos().closerThan(hier, WEITE)) {
                        Halt h = halt(be);
                        if (h != null) {
                            aus.add(h);
                        }
                    }
                }
            }
        }
        aus.sort(Comparator.comparingDouble(h -> h.ort().distSqr(hier)));
        return aus.size() > HOECHSTENS ? List.copyOf(aus.subList(0, HOECHSTENS)) : aus;
    }

    /** Wer nur auf Arbeit wartet, steht nicht. Gezeigt wird, wo jemand etwas tun muss. */
    @Nullable
    static Halt halt(BlockEntity be) {
        if (be instanceof MaschinenBE m) {
            String fehlt = m.me().vorratFehlt();
            return switch (m.lage()) {
                case STROM -> new Halt(be.getBlockPos(), Art.STROM, Component.translatable("leerenwerk.lage.strom"));
                case VOLL -> new Halt(be.getBlockPos(), Art.VOLL, Component.translatable("leerenwerk.lage.voll"));
                case PROBE -> new Halt(be.getBlockPos(), Art.FEHLT, Component.translatable("leerenwerk.lage.probe"));
                case WARTET -> {
                    Component was = fehlt.isEmpty() ? null : Component.Serializer.fromJson(fehlt, be.getLevel().registryAccess());
                    yield was == null ? null : new Halt(be.getBlockPos(), Art.FEHLT, Component.translatable("leerenwerk.vorrat.fehlt", was));
                }
                case LAEUFT -> null;
            };
        }
        String lage = ((AnlagenBE) be).lage();
        Art art = switch (lage) {
            case "strom", "ohnestrom" -> Art.STROM;
            case "voll" -> Art.VOLL;
            case "auslauf", "brennstoff", "kraftstoff", "vorlage" -> Art.FEHLT;
            case "spiegel", "himmel", "bau" -> Art.STEHT;
            default -> null;
        };
        return art == null ? null : new Halt(be.getBlockPos(), art, Component.translatable("leerenwerk.anlage.lage." + lage));
    }
}
