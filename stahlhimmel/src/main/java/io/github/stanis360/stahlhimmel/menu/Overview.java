package io.github.stanis360.stahlhimmel.menu;

import io.github.stanis360.stahlhimmel.Kind;
import io.github.stanis360.stahlhimmel.Stahlhimmel;
import io.github.stanis360.stahlhimmel.block.Status;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Inhalt des Leitstands, einmal pro Sekunde an jeden, der ihn offen hat. */
public record Overview(int menu, List<Row> rows, List<Part> parts, int standing, int total, long made, long used) implements CustomPacketPayload {
    public static final Type<Overview> TYPE = new Type<>(Stahlhimmel.id("overview"));
    public static final StreamCodec<RegistryFriendlyByteBuf, Overview> CODEC = StreamCodec.of(Overview::write, Overview::read);

    public record Row(Kind kind, int tier, Status status, int needed, Item item, Fluid fluid, BlockPos pos, ResourceLocation dimension) {}

    public record Part(ItemStack stack, int need, long have) {}

    private static void write(RegistryFriendlyByteBuf out, Overview p) {
        out.writeVarInt(p.menu);
        out.writeCollection(p.rows, (b, r) -> {
            b.writeEnum(r.kind);
            b.writeByte(r.tier);
            b.writeEnum(r.status);
            b.writeVarInt(r.needed);
            b.writeVarInt(BuiltInRegistries.ITEM.getId(r.item));
            b.writeVarInt(BuiltInRegistries.FLUID.getId(r.fluid));
            b.writeBlockPos(r.pos);
            b.writeResourceLocation(r.dimension);
        });
        out.writeVarInt(p.parts.size());
        for (Part part : p.parts) {
            ItemStack.OPTIONAL_STREAM_CODEC.encode(out, part.stack);
            out.writeVarInt(part.need);
            out.writeVarLong(part.have);
        }
        out.writeVarInt(p.standing);
        out.writeVarInt(p.total);
        out.writeVarLong(p.made);
        out.writeVarLong(p.used);
    }

    private static Overview read(RegistryFriendlyByteBuf in) {
        int menu = in.readVarInt();
        List<Row> rows = in.readList(b -> new Row(b.readEnum(Kind.class), b.readByte(), b.readEnum(Status.class), b.readVarInt(), BuiltInRegistries.ITEM.byId(b.readVarInt()),
                BuiltInRegistries.FLUID.byId(b.readVarInt()), b.readBlockPos(), b.readResourceLocation()));
        Part[] parts = new Part[in.readVarInt()];
        for (int i = 0; i < parts.length; i++) {
            parts[i] = new Part(ItemStack.OPTIONAL_STREAM_CODEC.decode(in), in.readVarInt(), in.readVarLong());
        }
        return new Overview(menu, rows, List.of(parts), in.readVarInt(), in.readVarInt(), in.readVarLong(), in.readVarLong());
    }

    public static void handle(Overview overview, IPayloadContext context) {
        if (context.player().containerMenu instanceof MachineMenu menu && menu.containerId == overview.menu) {
            menu.overview = overview;
        }
    }

    @Override
    public Type<Overview> type() {
        return TYPE;
    }
}
