package io.github.stanis360.beutegolem.net;

import io.github.stanis360.beutegolem.Beutegolem;
import io.github.stanis360.beutegolem.block.LootStore;
import io.github.stanis360.beutegolem.menu.GateMenu;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Beutelager, Tasche des Golems und die Aussichten aller Gebiete für ein offenes Menü. */
public record GatePayload(int containerId, List<Row> loot, List<Row> bag, List<Integer> outlooks) implements CustomPacketPayload {
    public record Row(ItemStack item, long count, boolean ignored) {
        static final StreamCodec<RegistryFriendlyByteBuf, Row> CODEC = StreamCodec.composite(
                ItemStack.STREAM_CODEC, Row::item, ByteBufCodecs.VAR_LONG, Row::count, ByteBufCodecs.BOOL, Row::ignored, Row::new);
    }

    public static final Type<GatePayload> TYPE = new Type<>(Beutegolem.id("gate"));
    public static final StreamCodec<RegistryFriendlyByteBuf, GatePayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, GatePayload::containerId,
            Row.CODEC.apply(ByteBufCodecs.list()), GatePayload::loot,
            Row.CODEC.apply(ByteBufCodecs.list()), GatePayload::bag,
            ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()), GatePayload::outlooks,
            GatePayload::new);

    public static GatePayload of(int containerId, LootStore loot, LootStore bag, List<Integer> outlooks) {
        return new GatePayload(containerId, rows(loot), rows(bag), outlooks);
    }

    private static List<Row> rows(LootStore store) {
        return store.entries().stream().map(e -> new Row(e.item, e.count(), e.ignored())).toList();
    }

    @Override
    public Type<GatePayload> type() {
        return TYPE;
    }

    public static void handle(GatePayload payload, IPayloadContext context) {
        if (context.player().containerMenu instanceof GateMenu menu && menu.containerId == payload.containerId) {
            menu.receive(payload);
        }
    }
}
