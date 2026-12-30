package io.github.stanis360.stadtimglas.net;

import io.github.stanis360.stadtimglas.StadtImGlas;
import io.github.stanis360.stadtimglas.menu.CityMenu;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Was im angeschlossenen ME-Netz liegt, damit das Menü es mitzählen kann. Kommt jede Sekunde, solange das Menü offen ist. */
public record NetworkPayload(int menuId, Map<Item, Long> goods) implements CustomPacketPayload {
    public static final Type<NetworkPayload> TYPE = new Type<>(StadtImGlas.id("network"));
    public static final StreamCodec<RegistryFriendlyByteBuf, NetworkPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, NetworkPayload::menuId,
            ByteBufCodecs.map(HashMap::new, ByteBufCodecs.registry(Registries.ITEM), ByteBufCodecs.VAR_LONG), NetworkPayload::goods,
            NetworkPayload::new);

    @Override
    public Type<NetworkPayload> type() {
        return TYPE;
    }

    public static void send(ServerPlayer player, Map<Item, Long> goods) {
        PacketDistributor.sendToPlayer(player, new NetworkPayload(player.containerMenu.containerId, Map.copyOf(goods)));
    }

    public static void handle(NetworkPayload payload, IPayloadContext context) {
        if (context.player().containerMenu instanceof CityMenu menu && menu.containerId == payload.menuId) {
            menu.city.setNetworkGoods(payload.goods);
        }
    }
}
