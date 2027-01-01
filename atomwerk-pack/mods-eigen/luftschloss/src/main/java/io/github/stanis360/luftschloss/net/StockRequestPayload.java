package io.github.stanis360.luftschloss.net;

import io.github.stanis360.luftschloss.Luftschloss;
import io.github.stanis360.luftschloss.build.Model;
import io.github.stanis360.luftschloss.item.BlueprintItem;
import io.github.stanis360.luftschloss.job.Source;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Fragt, wie viel von diesen Sorten im Inventar und im verbundenen Lager liegt. */
public record StockRequestPayload(List<Item> items) implements CustomPacketPayload {
    public static final Type<StockRequestPayload> TYPE = new Type<>(Luftschloss.id("stock_request"));
    public static final StreamCodec<RegistryFriendlyByteBuf, StockRequestPayload> CODEC = ByteBufCodecs.registry(Registries.ITEM).apply(ByteBufCodecs.list(256))
            .map(StockRequestPayload::new, StockRequestPayload::items);

    @Override
    public Type<StockRequestPayload> type() {
        return TYPE;
    }

    public static void handle(StockRequestPayload payload, IPayloadContext context) {
        ServerPlayer player = (ServerPlayer) context.player();
        InteractionHand hand = BlueprintItem.hand(player);
        if (hand == null) {
            return;
        }
        List<Source> sources = Source.of(player, player.getItemInHand(hand).get(Luftschloss.LINK.get()));
        List<Integer> counts = new ArrayList<>();
        for (Item item : payload.items) {
            long sum = sources.stream().mapToLong(source -> source.count(item)).sum();
            if (item instanceof BlockItem block) {
                for (Block carved : Model.carved(block.getBlock().defaultBlockState())) {
                    sum += sources.stream().mapToLong(source -> source.count(carved.asItem())).sum();
                }
                for (Block other : Model.substitutes(block.getBlock().defaultBlockState())) {
                    sum += other.asItem() == item ? 0 : sources.stream().mapToLong(source -> source.count(other.asItem())).sum();
                }
            }
            counts.add((int) Math.min(sum, Integer.MAX_VALUE));
        }
        context.reply(new StockPayload(payload.items, counts, sources.size() > 1, Luftschloss.FREE.get() || player.hasInfiniteMaterials()));
    }
}
