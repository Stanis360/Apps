package io.github.stanis360.sternweber.net;

import io.github.stanis360.sternweber.Sternweber;
import io.github.stanis360.sternweber.block.LoomBlockEntity;
import io.github.stanis360.sternweber.client.BeastBook;
import io.github.stanis360.sternweber.logic.StarColor;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Stand aller Sternentiere für das Menü des Stabs.
 *
 * @param stars größter freier Stern je Farbe
 */
public record BeastsPayload(CompoundTag beasts, List<Integer> stars, double light) implements CustomPacketPayload {
    public static final Type<BeastsPayload> TYPE = new Type<>(Sternweber.id("beasts"));
    public static final StreamCodec<RegistryFriendlyByteBuf, BeastsPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.COMPOUND_TAG, BeastsPayload::beasts,
            ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()), BeastsPayload::stars,
            ByteBufCodecs.DOUBLE, BeastsPayload::light, BeastsPayload::new);

    @Override
    public Type<BeastsPayload> type() {
        return TYPE;
    }

    public static void send(ServerPlayer player, LoomBlockEntity loom) {
        CompoundTag tag = new CompoundTag();
        tag.put("beasts", loom.beasts().save(player.registryAccess()));
        List<Integer> stars = new ArrayList<>();
        for (StarColor color : StarColor.values()) {
            stars.add(loom.pouch().best(color));
        }
        if (player.connection.hasChannel(TYPE)) {
            PacketDistributor.sendToPlayer(player, new BeastsPayload(tag, stars, loom.allLight()));
        }
    }

    public static void handle(BeastsPayload payload, IPayloadContext context) {
        BeastBook.update(payload, context.player().registryAccess());
    }
}
