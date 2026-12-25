package io.github.stanis360.wetterwerkstatt.net;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

/** Schickt nur an Spieler, deren Verbindung die Mod kennt. Nachgestellte Spieler anderer Mods haben keine. */
public final class Send {
    private Send() {}

    public static void to(ServerPlayer player, CustomPacketPayload payload) {
        if (player.connection != null && player.connection.hasChannel(payload)) {
            PacketDistributor.sendToPlayer(player, payload);
        }
    }

    public static void to(Iterable<ServerPlayer> players, CustomPacketPayload payload) {
        players.forEach(player -> to(player, payload));
    }
}
