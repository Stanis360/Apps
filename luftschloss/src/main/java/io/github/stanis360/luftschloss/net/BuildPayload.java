package io.github.stanis360.luftschloss.net;

import io.github.stanis360.luftschloss.Luftschloss;
import io.github.stanis360.luftschloss.item.BlueprintItem;
import io.github.stanis360.luftschloss.job.Sites;
import io.github.stanis360.luftschloss.plan.Plan;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Rotation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Baut den Plan aus der Hand an dieser Stelle. */
public record BuildPayload(BlockPos pos, int turns) implements CustomPacketPayload {
    public static final Type<BuildPayload> TYPE = new Type<>(Luftschloss.id("build"));
    public static final StreamCodec<RegistryFriendlyByteBuf, BuildPayload> CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, BuildPayload::pos, ByteBufCodecs.VAR_INT, BuildPayload::turns, BuildPayload::new);

    private static final int MAX_DISTANCE = 160;

    @Override
    public Type<BuildPayload> type() {
        return TYPE;
    }

    public static void handle(BuildPayload payload, IPayloadContext context) {
        ServerPlayer player = (ServerPlayer) context.player();
        InteractionHand hand = BlueprintItem.hand(player);
        if (hand == null || player.isSpectator() || !player.mayBuild() || !player.blockPosition().closerThan(payload.pos, MAX_DISTANCE)) {
            return;
        }
        ItemStack stack = player.getItemInHand(hand);
        Plan plan = stack.get(Luftschloss.PLAN.get());
        if (plan == null) {
            return;
        }
        Component error = Sites.of(player.server).start(player, plan, payload.pos, Rotation.values()[payload.turns & 3], stack.get(Luftschloss.LINK.get()));
        player.displayClientMessage(error != null ? error : Component.translatable("luftschloss.started"), true);
    }
}
