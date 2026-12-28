package io.github.stanis360.wurmloch.net;

import io.github.stanis360.wurmloch.Wurmloch;
import io.github.stanis360.wurmloch.menu.MachineMenu;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Inhalt der Leitzentrale, einmal pro Sekunde an jeden, der sie offen hat. */
public record OverviewPayload(int menu, List<Row> rows, List<Part> parts, int segments, long made, long used, boolean connected) implements CustomPacketPayload {
    public static final Type<OverviewPayload> TYPE = new Type<>(Wurmloch.id("overview"));
    public static final StreamCodec<RegistryFriendlyByteBuf, OverviewPayload> CODEC = StreamCodec.of(OverviewPayload::write, OverviewPayload::read);

    public record Row(int kind, int tier, int status, int needed, boolean open, BlockPos pos, ResourceLocation dimension) {}

    public record Part(ItemStack stack, int need, long have) {}

    private static void write(RegistryFriendlyByteBuf out, OverviewPayload p) {
        out.writeVarInt(p.menu);
        out.writeCollection(p.rows, (b, r) -> {
            b.writeByte(r.kind);
            b.writeByte(r.tier);
            b.writeByte(r.status);
            b.writeVarInt(r.needed);
            b.writeBoolean(r.open);
            b.writeBlockPos(r.pos);
            b.writeResourceLocation(r.dimension);
        });
        out.writeVarInt(p.parts.size());
        for (Part part : p.parts) {
            ItemStack.OPTIONAL_STREAM_CODEC.encode(out, part.stack);
            out.writeVarInt(part.need);
            out.writeVarLong(part.have);
        }
        out.writeVarInt(p.segments);
        out.writeVarLong(p.made);
        out.writeVarLong(p.used);
        out.writeBoolean(p.connected);
    }

    private static OverviewPayload read(RegistryFriendlyByteBuf in) {
        int menu = in.readVarInt();
        List<Row> rows = in.readList(b -> new Row(b.readByte(), b.readByte(), b.readByte(), b.readVarInt(), b.readBoolean(), b.readBlockPos(), b.readResourceLocation()));
        Part[] parts = new Part[in.readVarInt()];
        for (int i = 0; i < parts.length; i++) {
            parts[i] = new Part(ItemStack.OPTIONAL_STREAM_CODEC.decode(in), in.readVarInt(), in.readVarLong());
        }
        return new OverviewPayload(menu, rows, List.of(parts), in.readVarInt(), in.readVarLong(), in.readVarLong(), in.readBoolean());
    }

    public static void handle(OverviewPayload payload, IPayloadContext context) {
        if (context.player().containerMenu instanceof MachineMenu menu && menu.containerId == payload.menu) {
            menu.overview = payload;
        }
    }

    @Override
    public Type<OverviewPayload> type() {
        return TYPE;
    }
}
