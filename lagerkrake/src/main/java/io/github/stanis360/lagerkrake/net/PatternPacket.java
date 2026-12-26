package io.github.stanis360.lagerkrake.net;

import io.github.stanis360.lagerkrake.Lagerkrake;
import io.github.stanis360.lagerkrake.menu.KrakenMenu;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Ein Rezept aus JEI, das auf die Werkbank gelegt werden soll. */
public record PatternPacket(int containerId, List<ItemStack> pattern, boolean full) implements CustomPacketPayload {
    public static final Type<PatternPacket> TYPE = new Type<>(Lagerkrake.id("pattern"));
    public static final StreamCodec<RegistryFriendlyByteBuf, PatternPacket> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, PatternPacket::containerId,
            ItemStack.OPTIONAL_STREAM_CODEC.apply(ByteBufCodecs.list(9)), PatternPacket::pattern,
            ByteBufCodecs.BOOL, PatternPacket::full,
            PatternPacket::new);

    @Override
    public Type<PatternPacket> type() {
        return TYPE;
    }

    public static void handle(PatternPacket packet, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player && player.containerMenu instanceof KrakenMenu menu && menu.containerId == packet.containerId
                && menu.stillValid(player) && !player.isSpectator() && packet.pattern.size() == 9) {
            menu.lay(player, packet.pattern, packet.full);
        }
    }
}
