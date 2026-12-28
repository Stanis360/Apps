package io.github.stanis360.wurmloch.net;

import io.github.stanis360.wurmloch.Wurmloch;
import io.github.stanis360.wurmloch.block.EternalWormhole;
import io.github.stanis360.wurmloch.menu.MachineMenu;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Wunsch ans Ewige Wurmloch, auch aus JEI hineingezogen. */
public record FetchPayload(ItemStack item) implements CustomPacketPayload {
    public static final Type<FetchPayload> TYPE = new Type<>(Wurmloch.id("fetch"));
    public static final StreamCodec<RegistryFriendlyByteBuf, FetchPayload> CODEC =
            StreamCodec.composite(ItemStack.OPTIONAL_STREAM_CODEC, FetchPayload::item, FetchPayload::new);

    @Override
    public Type<FetchPayload> type() {
        return TYPE;
    }

    public static void handle(FetchPayload payload, IPayloadContext context) {
        if (context.player().containerMenu instanceof MachineMenu menu && menu.stillValid(context.player()) && !context.player().isSpectator()
                && menu.machine instanceof EternalWormhole hole && hole.isOpen()) {
            hole.wish(payload.item);
        }
    }
}
