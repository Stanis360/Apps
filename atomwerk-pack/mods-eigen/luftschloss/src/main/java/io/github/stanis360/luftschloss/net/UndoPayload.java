package io.github.stanis360.luftschloss.net;

import io.github.stanis360.luftschloss.Luftschloss;
import io.github.stanis360.luftschloss.job.Sites;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Macht das letzte Gebäude rückgängig. */
public record UndoPayload() implements CustomPacketPayload {
    public static final Type<UndoPayload> TYPE = new Type<>(Luftschloss.id("undo"));
    public static final StreamCodec<RegistryFriendlyByteBuf, UndoPayload> CODEC = StreamCodec.unit(new UndoPayload());

    @Override
    public Type<UndoPayload> type() {
        return TYPE;
    }

    public static void handle(UndoPayload payload, IPayloadContext context) {
        ServerPlayer player = (ServerPlayer) context.player();
        boolean found = Sites.of(player.server).undo(player);
        player.displayClientMessage(Component.translatable(found ? "luftschloss.undoing" : "luftschloss.nothing"), true);
    }
}
