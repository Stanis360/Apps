package io.github.stanis360.lebendeswerk.net;

import io.github.stanis360.lebendeswerk.Lebendeswerk;
import io.github.stanis360.lebendeswerk.logic.Growth;
import io.github.stanis360.lebendeswerk.menu.WorkMenu;
import io.github.stanis360.lebendeswerk.work.Metabolism.Status;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Was das offene Menü anzeigt und sich ständig ändert. {@code orders} sind offene Aufträge aus AE2, -1 ohne AE2 und -2 ohne Verbindung.
 * {@code net} ist, was von den Dingen für das angezeigte Ziel im ME-Lager liegt, {@code crafts}, ob das Netz einen Crafting-Speicher hat. */
public record WorkState(int containerId, long energy, long energyCap, double usage, int itemCap, int juiceCap, List<Thing> stock, Map<String, Integer> juices,
        List<Report> reports, int jobs, long orders, Growth.View growth, Wish wish, Map<Item, Integer> net, boolean crafts) implements CustomPacketPayload {
    public static final WorkState EMPTY = new WorkState(0, 0, 1, 0, 1, 1, List.of(), Map.of(), List.of(), 1, -1, Growth.View.NONE, Wish.NONE, Map.of(), false);

    /** Der Einkaufszettel, an dem das Haus gerade arbeitet. {@code id} ist leer, wenn es keinen gibt. */
    public record Wish(String id, int count, boolean done) {
        public static final Wish NONE = new Wish("", 0, false);
    }

    public record Thing(ItemStack item, int count, int spare) {
        static final StreamCodec<RegistryFriendlyByteBuf, Thing> CODEC = StreamCodec.composite(ItemStack.STREAM_CODEC, Thing::item, ByteBufCodecs.VAR_INT, Thing::count,
                ByteBufCodecs.VAR_INT, Thing::spare, Thing::new);
    }

    /** Wie es einem Organ geht. {@code key} nennt das Fehlende so, dass das Menü den Weg dorthin zeigen kann. */
    public record Report(int chamber, Status status, Optional<Component> missing, String key) {
        static final StreamCodec<RegistryFriendlyByteBuf, Report> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Report::chamber,
                ByteBufCodecs.idMapper(i -> Status.values()[Math.clamp(i, 0, Status.values().length - 1)], Status::ordinal), Report::status,
                ByteBufCodecs.optional(ComponentSerialization.STREAM_CODEC), Report::missing, ByteBufCodecs.STRING_UTF8, Report::key, Report::new);
    }

    public static final Type<WorkState> TYPE = new Type<>(Lebendeswerk.id("state"));
    private static final StreamCodec<RegistryFriendlyByteBuf, List<Thing>> THINGS = Thing.CODEC.apply(ByteBufCodecs.collection(ArrayList::new));
    private static final StreamCodec<RegistryFriendlyByteBuf, List<Report>> REPORTS = Report.CODEC.apply(ByteBufCodecs.collection(ArrayList::new));
    private static final StreamCodec<io.netty.buffer.ByteBuf, Map<String, Integer>> JUICES = ByteBufCodecs.map(LinkedHashMap::new, ByteBufCodecs.STRING_UTF8, ByteBufCodecs.VAR_INT);
    private static final StreamCodec<RegistryFriendlyByteBuf, Map<Item, Integer>> NET = ByteBufCodecs.map(HashMap::new, ByteBufCodecs.registry(Registries.ITEM), ByteBufCodecs.VAR_INT);
    public static final StreamCodec<RegistryFriendlyByteBuf, WorkState> CODEC = StreamCodec.of((buf, s) -> {
        buf.writeVarInt(s.containerId);
        buf.writeVarLong(s.energy);
        buf.writeVarLong(s.energyCap);
        buf.writeDouble(s.usage);
        buf.writeVarInt(s.itemCap);
        buf.writeVarInt(s.juiceCap);
        THINGS.encode(buf, s.stock);
        JUICES.encode(buf, s.juices);
        REPORTS.encode(buf, s.reports);
        buf.writeVarInt(s.jobs);
        buf.writeVarLong(s.orders);
        buf.writeVarInt(s.growth.limit());
        buf.writeVarInt(s.growth.level());
        buf.writeDouble(s.growth.progress());
        buf.writeVarInt(s.growth.sorts());
        buf.writeVarIntArray(s.growth.spent());
        buf.writeUtf(s.wish.id());
        buf.writeVarInt(s.wish.count());
        buf.writeBoolean(s.wish.done());
        NET.encode(buf, s.net);
        buf.writeBoolean(s.crafts);
    }, buf -> new WorkState(buf.readVarInt(), buf.readVarLong(), buf.readVarLong(), buf.readDouble(), buf.readVarInt(), buf.readVarInt(), THINGS.decode(buf), JUICES.decode(buf),
            REPORTS.decode(buf), buf.readVarInt(), buf.readVarLong(),
            new Growth.View(buf.readVarInt(), buf.readVarInt(), buf.readDouble(), buf.readVarInt(), buf.readVarIntArray(Growth.Branch.values().length)),
            new Wish(buf.readUtf(), buf.readVarInt(), buf.readBoolean()), NET.decode(buf), buf.readBoolean()));

    @Override
    public Type<WorkState> type() {
        return TYPE;
    }

    public static void handle(WorkState state, IPayloadContext context) {
        if (context.player().containerMenu instanceof WorkMenu menu && menu.containerId == state.containerId) {
            menu.state = state;
        }
    }
}
