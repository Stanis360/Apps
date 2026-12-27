package io.github.stanis360.spiegelinsel.net;

import io.github.stanis360.spiegelinsel.Spiegelinsel;
import io.github.stanis360.spiegelinsel.menu.MirrorMenu;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Klick auf eine Sorte im Ausgabelager. Schickt die Sorte statt der Nummer, weil sich die Liste inzwischen geändert haben kann. */
public record StoreClickPayload(int containerId, ItemStack item, int action) implements CustomPacketPayload {
    public static final int TAKE = 0;
    public static final int TAKE_TO_INVENTORY = 1;
    public static final int TOGGLE_DISCARDED = 2;

    public static final Type<StoreClickPayload> TYPE = new Type<>(Spiegelinsel.id("store_click"));
    public static final StreamCodec<RegistryFriendlyByteBuf, StoreClickPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, StoreClickPayload::containerId,
            ItemStack.STREAM_CODEC, StoreClickPayload::item,
            ByteBufCodecs.VAR_INT, StoreClickPayload::action,
            StoreClickPayload::new);

    @Override
    public Type<StoreClickPayload> type() {
        return TYPE;
    }

    public static void handle(StoreClickPayload payload, IPayloadContext context) {
        if (context.player().containerMenu instanceof MirrorMenu menu && menu.containerId == payload.containerId && menu.stillValid(context.player())
                && !context.player().isSpectator()) {
            menu.clickStore(context.player(), payload.item, payload.action);
        }
    }
}
