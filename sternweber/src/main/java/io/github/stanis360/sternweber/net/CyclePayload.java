package io.github.stanis360.sternweber.net;

import io.github.stanis360.sternweber.Sternweber;
import io.github.stanis360.sternweber.item.WandItem;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Der Spieler hat beim Schleichen am Mausrad gedreht und will ein anderes Sternbild wirken. */
public record CyclePayload(boolean forward) implements CustomPacketPayload {
    public static final Type<CyclePayload> TYPE = new Type<>(Sternweber.id("cycle"));
    public static final StreamCodec<RegistryFriendlyByteBuf, CyclePayload> CODEC =
            StreamCodec.composite(ByteBufCodecs.BOOL, CyclePayload::forward, CyclePayload::new);

    @Override
    public Type<CyclePayload> type() {
        return TYPE;
    }

    public static void handle(CyclePayload payload, IPayloadContext context) {
        if (context.player().getMainHandItem().getItem() instanceof WandItem) {
            WandItem.cycle(context.player(), context.player().getMainHandItem(), payload.forward());
        }
    }
}
