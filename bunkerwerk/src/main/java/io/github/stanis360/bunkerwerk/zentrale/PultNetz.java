package io.github.stanis360.bunkerwerk.zentrale;

import io.github.stanis360.bunkerwerk.Bunkerwerk;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/** Pakete des Kontrollzentrums. */
public final class PultNetz {
    /** Neues für das offene Pult. */
    public record Lage(int menue, CompoundTag daten) implements CustomPacketPayload {
        public static final Type<Lage> ART = new Type<>(Bunkerwerk.id("pult_lage"));
        static final StreamCodec<RegistryFriendlyByteBuf, Lage> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Lage::menue, ByteBufCodecs.TRUSTED_COMPOUND_TAG, Lage::daten, Lage::new);

        @Override
        public Type<Lage> type() {
            return ART;
        }
    }

    /** Ein Knopfdruck am Pult. */
    public record Befehl(int menue, String was, CompoundTag daten) implements CustomPacketPayload {
        public static final Type<Befehl> ART = new Type<>(Bunkerwerk.id("pult_befehl"));
        static final StreamCodec<RegistryFriendlyByteBuf, Befehl> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Befehl::menue, ByteBufCodecs.STRING_UTF8, Befehl::was,
                ByteBufCodecs.COMPOUND_TAG, Befehl::daten, Befehl::new);

        @Override
        public Type<Befehl> type() {
            return ART;
        }
    }

    /** Was eine Bildwand zeigt. Geht nur an Spieler in der Nähe. */
    public record Bild(BlockPos pos, CompoundTag daten) implements CustomPacketPayload {
        public static final Type<Bild> ART = new Type<>(Bunkerwerk.id("wandbild"));
        static final StreamCodec<RegistryFriendlyByteBuf, Bild> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, Bild::pos, ByteBufCodecs.TRUSTED_COMPOUND_TAG, Bild::daten, Bild::new);

        @Override
        public Type<Bild> type() {
            return ART;
        }
    }

    /** Aus einem ferngeöffneten Gerät zurück ans Pult. */
    public record Zurueck(BlockPos pos) implements CustomPacketPayload {
        public static final Type<Zurueck> ART = new Type<>(Bunkerwerk.id("pult_zurueck"));
        static final StreamCodec<RegistryFriendlyByteBuf, Zurueck> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, Zurueck::pos, Zurueck::new);

        @Override
        public Type<Zurueck> type() {
            return ART;
        }
    }

    private PultNetz() {}

    static void anmelden(PayloadRegistrar r) {
        r.playToClient(Lage.ART, Lage.CODEC, (p, c) -> {
            if (c.player().containerMenu instanceof PultMenu m && m.containerId == p.menue) {
                m.empfangen(p.daten);
            }
        });
        r.playToClient(Bild.ART, Bild.CODEC, (p, c) -> {
            if (c.player().level().isLoaded(p.pos) && c.player().level().getBlockEntity(p.pos) instanceof GrossbildschirmBE b) {
                b.empfangen(p.daten);
            }
        });
        r.playToServer(Befehl.ART, Befehl.CODEC, (p, c) -> {
            if (c.player() instanceof ServerPlayer s && s.containerMenu instanceof PultMenu m && m.containerId == p.menue && m.stillValid(s)) {
                m.befehl(s, p.was, p.daten);
            }
        });
        r.playToServer(Zurueck.ART, Zurueck.CODEC, (p, c) -> {
            if (c.player() instanceof ServerPlayer s && s.level().isLoaded(p.pos) && s.canInteractWithBlock(p.pos, 4) && s.level().getBlockEntity(p.pos) instanceof KommandopultBE b) {
                b.oeffnen(s);
            }
        });
    }

    /** Vom Bildschirm aus. */
    public static void druecken(PultMenu m, String was, CompoundTag daten) {
        PacketDistributor.sendToServer(new Befehl(m.containerId, was, daten));
    }
}
