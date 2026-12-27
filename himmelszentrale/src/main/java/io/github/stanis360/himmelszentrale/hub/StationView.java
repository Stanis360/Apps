package io.github.stanis360.himmelszentrale.hub;

import io.github.stanis360.himmelszentrale.logic.State;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;

/**
 * Eine Anlage, wie die Bildschirme sie sehen.
 *
 * @param number bei mehreren gleichen Anlagen ohne eigenen Namen die laufende Nummer, sonst 0
 */
public record StationView(int id, ItemStack icon, Component title, int number, boolean muted, Optional<GlobalPos> pos, Group group,
                          State state, Component headline, List<Component> notes, List<Gauge> gauges, long power) {
    private static final StreamCodec<RegistryFriendlyByteBuf, List<Component>> NOTES = ComponentSerialization.STREAM_CODEC.apply(ByteBufCodecs.list());
    private static final StreamCodec<RegistryFriendlyByteBuf, List<Gauge>> GAUGES = Gauge.STREAM_CODEC.<RegistryFriendlyByteBuf>cast().apply(ByteBufCodecs.list());
    private static final StreamCodec<RegistryFriendlyByteBuf, Optional<GlobalPos>> POS =
            ByteBufCodecs.optional(GlobalPos.STREAM_CODEC.<RegistryFriendlyByteBuf>cast());

    public static final StreamCodec<RegistryFriendlyByteBuf, StationView> STREAM_CODEC = StreamCodec.of((buf, s) -> {
        buf.writeVarInt(s.id);
        ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, s.icon);
        ComponentSerialization.STREAM_CODEC.encode(buf, s.title);
        buf.writeVarInt(s.number);
        buf.writeBoolean(s.muted);
        POS.encode(buf, s.pos);
        buf.writeEnum(s.group);
        buf.writeEnum(s.state);
        ComponentSerialization.STREAM_CODEC.encode(buf, s.headline);
        NOTES.encode(buf, s.notes);
        GAUGES.encode(buf, s.gauges);
        buf.writeVarLong(s.power);
    }, buf -> new StationView(buf.readVarInt(), ItemStack.OPTIONAL_STREAM_CODEC.decode(buf), ComponentSerialization.STREAM_CODEC.decode(buf),
            buf.readVarInt(), buf.readBoolean(), POS.decode(buf), buf.readEnum(Group.class), buf.readEnum(State.class),
            ComponentSerialization.STREAM_CODEC.decode(buf), NOTES.decode(buf), GAUGES.decode(buf), buf.readVarLong()));

    public Component name() {
        return number == 0 ? title : Component.empty().append(title).append(" " + number);
    }

    /** Stummgeschaltete Anlagen zählen nirgends als Problem. */
    public boolean isProblem() {
        return !muted && state.isProblem();
    }
}
