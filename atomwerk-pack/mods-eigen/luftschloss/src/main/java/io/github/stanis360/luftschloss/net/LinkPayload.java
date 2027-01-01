package io.github.stanis360.luftschloss.net;

import io.github.stanis360.luftschloss.Luftschloss;
import io.github.stanis360.luftschloss.item.BlueprintItem;
import io.github.stanis360.luftschloss.job.Source;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Verbindet den Bauplan mit einer Kiste oder einem ME-Netz. */
public record LinkPayload(BlockPos pos) implements CustomPacketPayload {
    public static final Type<LinkPayload> TYPE = new Type<>(Luftschloss.id("link"));
    public static final StreamCodec<RegistryFriendlyByteBuf, LinkPayload> CODEC = BlockPos.STREAM_CODEC.map(LinkPayload::new, LinkPayload::pos).cast();

    @Override
    public Type<LinkPayload> type() {
        return TYPE;
    }

    public static void handle(LinkPayload payload, IPayloadContext context) {
        ServerPlayer player = (ServerPlayer) context.player();
        ServerLevel level = player.serverLevel();
        InteractionHand hand = BlueprintItem.hand(player);
        if (hand == null || !player.canInteractWithBlock(payload.pos, 1) || !level.mayInteract(player, payload.pos)) {
            return;
        }
        GlobalPos link = GlobalPos.of(level.dimension(), payload.pos);
        Component name = level.getBlockState(payload.pos).getBlock().getName();
        if (Source.at(level, link) == null) {
            player.displayClientMessage(Component.translatable("luftschloss.link.bad", name), true);
            return;
        }
        player.getItemInHand(hand).set(Luftschloss.LINK.get(), link);
        player.displayClientMessage(Component.translatable("luftschloss.link.ok", name), true);
    }
}
