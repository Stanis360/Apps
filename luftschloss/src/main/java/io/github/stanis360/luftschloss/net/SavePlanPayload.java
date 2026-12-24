package io.github.stanis360.luftschloss.net;

import io.github.stanis360.luftschloss.Luftschloss;
import io.github.stanis360.luftschloss.item.BlueprintItem;
import io.github.stanis360.luftschloss.plan.Plan;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.InteractionHand;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Schreibt den Plan auf den Bauplan in der Hand. */
public record SavePlanPayload(Plan plan) implements CustomPacketPayload {
    public static final Type<SavePlanPayload> TYPE = new Type<>(Luftschloss.id("save_plan"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SavePlanPayload> CODEC = Plan.STREAM_CODEC.map(SavePlanPayload::new, SavePlanPayload::plan).cast();

    @Override
    public Type<SavePlanPayload> type() {
        return TYPE;
    }

    public static void handle(SavePlanPayload payload, IPayloadContext context) {
        InteractionHand hand = BlueprintItem.hand(context.player());
        if (hand != null) {
            context.player().getItemInHand(hand).set(Luftschloss.PLAN.get(), payload.plan);
        }
    }
}
