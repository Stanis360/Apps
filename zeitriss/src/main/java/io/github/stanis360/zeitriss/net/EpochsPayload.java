package io.github.stanis360.zeitriss.net;

import io.github.stanis360.zeitriss.Zeitriss;
import io.github.stanis360.zeitriss.data.Epochs;
import io.github.stanis360.zeitriss.data.Timeline;
import io.github.stanis360.zeitriss.menu.AnchorMenu;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Alle Epochen mit ihren Funden. Die Dateien dazu kennt nur der Server. */
public record EpochsPayload(int containerId, List<View> epochs) implements CustomPacketPayload {
    public record Find(ItemStack icon, float depth, int minTier, float weight, boolean filler) {
        static final StreamCodec<RegistryFriendlyByteBuf, Find> CODEC = StreamCodec.composite(
                ItemStack.STREAM_CODEC, Find::icon, ByteBufCodecs.FLOAT, Find::depth, ByteBufCodecs.VAR_INT, Find::minTier,
                ByteBufCodecs.FLOAT, Find::weight, ByteBufCodecs.BOOL, Find::filler, Find::new);
    }

    public record View(ResourceLocation id, int minTier, int color, boolean open, List<Find> finds) {
        static final StreamCodec<RegistryFriendlyByteBuf, View> CODEC = StreamCodec.composite(
                ResourceLocation.STREAM_CODEC, View::id, ByteBufCodecs.VAR_INT, View::minTier, ByteBufCodecs.INT, View::color,
                ByteBufCodecs.BOOL, View::open, Find.CODEC.apply(ByteBufCodecs.list()), View::finds, View::new);
    }

    public static final Type<EpochsPayload> TYPE = new Type<>(Zeitriss.id("epochs"));
    public static final StreamCodec<RegistryFriendlyByteBuf, EpochsPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, EpochsPayload::containerId, View.CODEC.apply(ByteBufCodecs.list()), EpochsPayload::epochs, EpochsPayload::new);

    public static EpochsPayload of(int containerId, ServerLevel level) {
        Timeline timeline = Timeline.of(level.getServer());
        List<View> views = new ArrayList<>();
        List<Epochs.Resolved> all = Epochs.INSTANCE.all();
        for (int i = 0; i < all.size(); i++) {
            Epochs.Resolved epoch = all.get(i);
            List<Find> finds = epoch.sources().stream().filter(s -> !s.icon().isEmpty()).map(s -> new Find(s.icon(), (float) s.entry().depth(),
                    s.entry().minTier(), (float) s.entry().weight(), s.entry().filler())).toList();
            views.add(new View(epoch.id(), epoch.epoch().minTier(), epoch.epoch().color(), timeline.open(i), finds));
        }
        return new EpochsPayload(containerId, views);
    }

    @Override
    public Type<EpochsPayload> type() {
        return TYPE;
    }

    public static void handle(EpochsPayload payload, IPayloadContext context) {
        if (context.player().containerMenu instanceof AnchorMenu menu && menu.containerId == payload.containerId) {
            menu.setEpochs(payload.epochs);
        }
    }
}
