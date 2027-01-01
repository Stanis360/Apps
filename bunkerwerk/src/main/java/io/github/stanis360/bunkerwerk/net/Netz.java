package io.github.stanis360.bunkerwerk.net;

import io.github.stanis360.bunkerwerk.Bunkerwerk;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Die zwei Pakete aller Menüs: Stand vom Server, Knopfdruck vom Spieler. */
public final class Netz {
    public record Stand(int menue, CompoundTag daten) implements CustomPacketPayload {
        public static final Type<Stand> ART = new Type<>(Bunkerwerk.id("stand"));
        static final StreamCodec<RegistryFriendlyByteBuf, Stand> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Stand::menue, ByteBufCodecs.TRUSTED_COMPOUND_TAG, Stand::daten, Stand::new);

        @Override
        public Type<Stand> type() {
            return ART;
        }
    }

    public record Aktion(int menue, String was, CompoundTag daten) implements CustomPacketPayload {
        public static final Type<Aktion> ART = new Type<>(Bunkerwerk.id("aktion"));
        static final StreamCodec<RegistryFriendlyByteBuf, Aktion> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Aktion::menue, ByteBufCodecs.STRING_UTF8, Aktion::was,
                ByteBufCodecs.COMPOUND_TAG, Aktion::daten, Aktion::new);

        @Override
        public Type<Aktion> type() {
            return ART;
        }
    }

    private Netz() {}

    public static void anmelden(RegisterPayloadHandlersEvent e) {
        var r = e.registrar("1");
        r.playToClient(Stand.ART, Stand.CODEC, (p, c) -> {
            if (c.player().containerMenu instanceof WerksMenu m && m.containerId == p.menue) {
                m.daten = p.daten;
            }
        });
        r.playToServer(Aktion.ART, Aktion.CODEC, (p, c) -> {
            if (c.player() instanceof ServerPlayer s && s.containerMenu instanceof WerksMenu m && m.containerId == p.menue && m.stillValid(s)) {
                m.be.aktion(s, p.was, p.daten);
            }
        });
    }

    /** Vom Bildschirm aus. */
    public static void druecken(WerksMenu m, String was, CompoundTag daten) {
        PacketDistributor.sendToServer(new Aktion(m.containerId, was, daten));
    }
}
