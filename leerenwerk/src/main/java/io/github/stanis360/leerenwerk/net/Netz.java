package io.github.stanis360.leerenwerk.net;

import io.github.stanis360.leerenwerk.Leerenwerk;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/** Zwei Nachrichten genügen: Der Server schickt den Zustand des offenen Menüs, der Client schickt, was gedrückt wurde. */
public final class Netz {
    /** Ein Menü, das seinen Zustand als NBT bekommt und Knöpfe versteht. */
    public interface Bedienbar {
        void zustand(CompoundTag t);

        void aktion(ServerPlayer p, String was, String text, int wert);
    }

    public record Zustand(int menue, CompoundTag daten) implements CustomPacketPayload {
        public static final Type<Zustand> TYPE = new Type<>(Leerenwerk.id("zustand"));
        static final StreamCodec<RegistryFriendlyByteBuf, Zustand> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Zustand::menue, ByteBufCodecs.TRUSTED_COMPOUND_TAG, Zustand::daten, Zustand::new);

        @Override
        public Type<Zustand> type() {
            return TYPE;
        }

        void behandeln(IPayloadContext ctx) {
            if (ctx.player().containerMenu.containerId == menue && ctx.player().containerMenu instanceof Bedienbar b) {
                b.zustand(daten);
            }
        }
    }

    public record Aktion(int menue, String was, String text, int wert) implements CustomPacketPayload {
        public static final Type<Aktion> TYPE = new Type<>(Leerenwerk.id("aktion"));
        static final StreamCodec<RegistryFriendlyByteBuf, Aktion> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Aktion::menue, ByteBufCodecs.stringUtf8(32), Aktion::was,
                ByteBufCodecs.stringUtf8(256), Aktion::text, ByteBufCodecs.VAR_INT, Aktion::wert, Aktion::new);

        @Override
        public Type<Aktion> type() {
            return TYPE;
        }

        void behandeln(IPayloadContext ctx) {
            if (ctx.player() instanceof ServerPlayer p && p.containerMenu.containerId == menue && p.containerMenu instanceof Bedienbar b && p.containerMenu.stillValid(p)) {
                b.aktion(p, was, text, wert);
            }
        }
    }

    private Netz() {}

    public static void anmelden(RegisterPayloadHandlersEvent e) {
        PayloadRegistrar r = e.registrar("1");
        r.playToClient(Zustand.TYPE, Zustand.CODEC, Zustand::behandeln);
        r.playToServer(Aktion.TYPE, Aktion.CODEC, Aktion::behandeln);
    }
}
