package io.github.stanis360.beutegolem.net;

import io.github.stanis360.beutegolem.Beutegolem;
import io.github.stanis360.beutegolem.menu.GateMenu;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Klick auf eine Beutesorte. Schickt die Sorte statt der Nummer, weil sich die Liste inzwischen geändert haben kann. */
public record LootClickPayload(int containerId, ItemStack item, int action) implements CustomPacketPayload {
    public static final int TAKE = 0;
    public static final int TAKE_TO_INVENTORY = 1;
    public static final int TOGGLE_IGNORED = 2;

    public static final Type<LootClickPayload> TYPE = new Type<>(Beutegolem.id("loot_click"));
    public static final StreamCodec<RegistryFriendlyByteBuf, LootClickPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, LootClickPayload::containerId,
            ItemStack.STREAM_CODEC, LootClickPayload::item,
            ByteBufCodecs.VAR_INT, LootClickPayload::action,
            LootClickPayload::new);

    @Override
    public Type<LootClickPayload> type() {
        return TYPE;
    }

    public static void handle(LootClickPayload payload, IPayloadContext context) {
        if (context.player().containerMenu instanceof GateMenu menu && menu.containerId == payload.containerId && menu.stillValid(context.player())
                && !context.player().isSpectator()) {
            menu.clickLoot(context.player(), payload.item, payload.action);
        }
    }
}
