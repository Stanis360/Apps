package io.github.stanis360.inselfang.net;

import io.github.stanis360.inselfang.Inselfang;
import io.github.stanis360.inselfang.ModContent;
import io.github.stanis360.inselfang.block.WinchBlockEntity;
import io.github.stanis360.inselfang.menu.WinchMenu;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Der Spieler schießt auf eine Insel, aus dem Menü oder mit der Harpune. */
public record HookPayload(BlockPos winch, int candidate, boolean salvage) implements CustomPacketPayload {
    public static final int RANGE = 64;
    public static final Type<HookPayload> TYPE = new Type<>(Inselfang.id("hook"));
    public static final StreamCodec<ByteBuf, HookPayload> CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, HookPayload::winch, ByteBufCodecs.VAR_INT, HookPayload::candidate, ByteBufCodecs.BOOL, HookPayload::salvage, HookPayload::new);

    @Override
    public Type<HookPayload> type() {
        return TYPE;
    }

    public static void handle(HookPayload payload, IPayloadContext context) {
        Player player = context.player();
        if (player.isSpectator() || !player.level().isLoaded(payload.winch) || !player.blockPosition().closerThan(payload.winch, RANGE)
                || !(player.level().getBlockEntity(payload.winch) instanceof WinchBlockEntity winch)) {
            return;
        }
        boolean menu = player.containerMenu instanceof WinchMenu open && open.winch == winch;
        if (menu || player.isHolding(ModContent.HARPOON.get())) {
            WinchBlockEntity.Result result = winch.hook(payload.candidate, payload.salvage);
            if (result != WinchBlockEntity.Result.OK) {
                player.displayClientMessage(result.message(), true);
            }
        }
    }
}
