package io.github.stanis360.schwarzesloch.net;

import io.github.stanis360.schwarzesloch.SchwarzesLoch;
import io.github.stanis360.schwarzesloch.block.LootStore;
import io.github.stanis360.schwarzesloch.menu.HoleMenu;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Das ganze Beutelager für ein offenes Menü. */
public record LootListPayload(int containerId, List<Row> rows) implements CustomPacketPayload {
    public record Row(ItemStack item, long count, boolean eaten) {
        static final StreamCodec<RegistryFriendlyByteBuf, Row> CODEC = StreamCodec.composite(
                ItemStack.STREAM_CODEC, Row::item, ByteBufCodecs.VAR_LONG, Row::count, ByteBufCodecs.BOOL, Row::eaten, Row::new);
    }

    public static final Type<LootListPayload> TYPE = new Type<>(SchwarzesLoch.id("loot_list"));
    public static final StreamCodec<RegistryFriendlyByteBuf, LootListPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, LootListPayload::containerId,
            Row.CODEC.apply(ByteBufCodecs.list()), LootListPayload::rows,
            LootListPayload::new);

    public static LootListPayload of(int containerId, LootStore store) {
        return new LootListPayload(containerId, store.entries().stream().map(e -> new Row(e.item, e.count(), e.eaten())).toList());
    }

    @Override
    public Type<LootListPayload> type() {
        return TYPE;
    }

    public static void handle(LootListPayload payload, IPayloadContext context) {
        if (context.player().containerMenu instanceof HoleMenu menu && menu.containerId == payload.containerId) {
            menu.setLoot(payload.rows);
        }
    }
}
