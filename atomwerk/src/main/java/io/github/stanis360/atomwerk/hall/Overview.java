package io.github.stanis360.atomwerk.hall;

import io.github.stanis360.atomwerk.Element;
import io.github.stanis360.atomwerk.machine.Kind;
import io.github.stanis360.atomwerk.machine.MachineBlock;
import io.github.stanis360.atomwerk.machine.Output;
import io.github.stanis360.atomwerk.machine.Status;
import io.github.stanis360.atomwerk.ring.Ring;
import io.github.stanis360.atomwerk.ring.Rings;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;

/** Alles, was die Leitzentrale zeigt: geladene Maschinen, was zu tun ist zuerst, und den Inhalt aller Ringe. */
public record Overview(List<Row> rows, int total, int standing, long use, int[] atoms, int capacity, int lit) {
    public static final Overview EMPTY = new Overview(List.of(), 0, 0, 0, new int[Element.COUNT], 0, 0);
    /** Maschinen mit einer Nummer, die gilt, solange das Spiel läuft. */
    private static final Map<BlockEntity, Integer> MACHINES = new WeakHashMap<>();
    private static int next;

    /** limit und stored sind -1, wenn die Maschine keinen Vorrat kennt. */
    public record Row(int id, Kind kind, Status status, boolean off, ItemStack making, Element element, int limit, long stored, BlockPos pos, String world) {}

    public static synchronized void add(BlockEntity machine) {
        if (machine.getLevel() != null && !machine.getLevel().isClientSide) {
            MACHINES.putIfAbsent(machine, next++);
        }
    }

    public static synchronized void remove(BlockEntity machine) {
        MACHINES.remove(machine);
    }

    public static synchronized void clear() {
        MACHINES.clear();
    }

    @Nullable
    public static synchronized Remote find(MinecraftServer server, int id) {
        return MACHINES.entrySet().stream().filter(e -> e.getValue() == id && here(e.getKey(), server)).map(e -> (Remote) e.getKey()).findFirst().orElse(null);
    }

    private static boolean here(BlockEntity m, MinecraftServer server) {
        return !m.isRemoved() && m.getLevel() != null && m.getLevel().getServer() == server;
    }

    /** Worum man sich kümmern muss. Volle Lager und ausgeschaltete Maschinen gehören nicht dazu. */
    public static boolean stands(Status status) {
        return switch (status) {
            case RUNS, WAITS, LIMIT, NOBODY, OFF -> false;
            default -> true;
        };
    }

    public static synchronized Overview of(MinecraftServer server, int most) {
        List<Row> rows = new ArrayList<>();
        long use = 0;
        for (Map.Entry<BlockEntity, Integer> entry : MACHINES.entrySet()) {
            BlockEntity m = entry.getKey();
            if (!here(m, server) || !(m.getBlockState().getBlock() instanceof MachineBlock block)) {
                continue;
            }
            Remote remote = (Remote) m;
            use += remote.status() == Status.RUNS ? remote.use() : 0;
            rows.add(new Row(entry.getValue(), block.kind, remote.status(), remote.off(), remote.making(), remote instanceof io.github.stanis360.atomwerk.machine.Catcher c ? c.element() : null,
                    m instanceof Output o ? o.limit() : -1, m instanceof Output o ? o.stored() : -1, m.getBlockPos(), m.getLevel().dimension().location().toString()));
        }
        rows.sort(Comparator.comparing((Row r) -> !stands(r.status)).thenComparing(Row::kind).thenComparingInt(Row::id));
        int[] atoms = new int[Element.COUNT];
        int capacity = 0;
        for (Ring ring : Rings.loaded(server)) {
            capacity += ring.capacity();
            for (int i = 0; i < atoms.length; i++) {
                atoms[i] += ring.amounts()[i];
            }
        }
        return new Overview(rows.size() > most ? List.copyOf(rows.subList(0, most)) : rows, rows.size(), (int) rows.stream().filter(r -> stands(r.status)).count(), use, atoms, capacity,
                Progress.of(server).size());
    }

    public CompoundTag save(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        ListTag list = new ListTag();
        for (Row r : rows) {
            CompoundTag t = new CompoundTag();
            t.putInt("id", r.id);
            t.putByte("kind", (byte) r.kind.ordinal());
            t.putByte("status", (byte) r.status.ordinal());
            t.putBoolean("off", r.off);
            t.put("making", r.making.saveOptional(registries));
            t.putByte("element", (byte) (r.element == null ? -1 : r.element.ordinal()));
            t.putInt("limit", r.limit);
            t.putLong("stored", r.stored);
            t.putLong("pos", r.pos.asLong());
            t.putString("world", r.world);
            list.add(t);
        }
        tag.put("rows", list);
        tag.putInt("total", total);
        tag.putInt("standing", standing);
        tag.putLong("use", use);
        tag.putIntArray("atoms", atoms);
        tag.putInt("capacity", capacity);
        tag.putInt("lit", lit);
        return tag;
    }

    public static Overview load(CompoundTag tag, HolderLookup.Provider registries) {
        List<Row> rows = new ArrayList<>();
        for (Tag each : tag.getList("rows", Tag.TAG_COMPOUND)) {
            CompoundTag t = (CompoundTag) each;
            int e = t.getByte("element");
            rows.add(new Row(t.getInt("id"), Kind.values()[t.getByte("kind")], Status.ALL[t.getByte("status")], t.getBoolean("off"), ItemStack.parseOptional(registries, t.getCompound("making")),
                    e < 0 ? null : Element.ALL[e], t.getInt("limit"), t.getLong("stored"), BlockPos.of(t.getLong("pos")), t.getString("world")));
        }
        int[] atoms = tag.getIntArray("atoms");
        return new Overview(rows, tag.getInt("total"), tag.getInt("standing"), tag.getLong("use"), atoms.length == Element.COUNT ? atoms : new int[Element.COUNT], tag.getInt("capacity"), tag.getInt("lit"));
    }
}
