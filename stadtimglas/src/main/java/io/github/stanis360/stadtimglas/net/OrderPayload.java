package io.github.stanis360.stadtimglas.net;

import io.github.stanis360.stadtimglas.StadtImGlas;
import io.github.stanis360.stadtimglas.menu.CityMenu;
import java.util.Optional;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Der Spieler hat im Menü einen Gegenstand für einen Auftrag ausgesucht. Leer heißt, dass der Auftrag weg soll.
 * Aus JEI kommt auch das gewünschte Rezept mit.
 */
public record OrderPayload(int menuId, int slot, ItemStack target, Optional<ResourceLocation> recipe) implements CustomPacketPayload {
    public static final Type<OrderPayload> TYPE = new Type<>(StadtImGlas.id("order"));
    public static final StreamCodec<RegistryFriendlyByteBuf, OrderPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, OrderPayload::menuId,
            ByteBufCodecs.VAR_INT, OrderPayload::slot,
            ItemStack.OPTIONAL_STREAM_CODEC, OrderPayload::target,
            ByteBufCodecs.optional(ResourceLocation.STREAM_CODEC), OrderPayload::recipe,
            OrderPayload::new);

    @Override
    public Type<OrderPayload> type() {
        return TYPE;
    }

    public static void handle(OrderPayload payload, IPayloadContext context) {
        if (context.player().containerMenu instanceof CityMenu menu && menu.containerId == payload.menuId && menu.stillValid(context.player())) {
            menu.city.setOrder(payload.slot, payload.target, payload.recipe.orElse(null));
        }
    }
}
