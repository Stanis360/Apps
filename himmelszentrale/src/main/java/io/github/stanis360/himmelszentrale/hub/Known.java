package io.github.stanis360.himmelszentrale.hub;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/** Merkt sich über Neustarts hinweg, welche Anlagen es gibt, wie sie heißen und welche stumm sind. */
final class Known extends SavedData {
    private static final String FILE = "himmelszentrale";

    /** Alles, was von einer Anlage gespeichert wird. {@code pos} fehlt bei Flux-Netzen. */
    static final class Entry {
        final int id;
        final String kind;
        String name = "";
        boolean muted;

        Entry(int id, String kind) {
            this.id = id;
            this.kind = kind;
        }
    }

    final Map<GlobalPos, Entry> placed = new LinkedHashMap<>();
    final Map<String, Entry> extras = new HashMap<>();
    private int nextId = 1;

    static Known of(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new Factory<>(Known::new, Known::load), FILE);
    }

    Entry create(String kind) {
        setDirty();
        return new Entry(nextId++, kind);
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        placed.forEach((pos, entry) -> GlobalPos.CODEC.encodeStart(NbtOps.INSTANCE, pos).ifSuccess(encoded -> {
            CompoundTag one = write(entry);
            one.put("pos", encoded);
            list.add(one);
        }));
        extras.values().forEach(entry -> list.add(write(entry)));
        tag.put("stations", list);
        tag.putInt("next", nextId);
        return tag;
    }

    private static CompoundTag write(Entry entry) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("id", entry.id);
        tag.putString("kind", entry.kind);
        if (!entry.name.isEmpty()) {
            tag.putString("name", entry.name);
        }
        tag.putBoolean("muted", entry.muted);
        return tag;
    }

    private static Known load(CompoundTag tag, HolderLookup.Provider registries) {
        Known known = new Known();
        for (Tag each : tag.getList("stations", Tag.TAG_COMPOUND)) {
            CompoundTag one = (CompoundTag) each;
            Entry entry = new Entry(one.getInt("id"), one.getString("kind"));
            entry.name = one.getString("name");
            entry.muted = one.getBoolean("muted");
            if (one.contains("pos")) {
                GlobalPos.CODEC.parse(NbtOps.INSTANCE, one.get("pos")).ifSuccess(pos -> known.placed.put(pos, entry));
            } else {
                known.extras.put(entry.kind, entry);
            }
            known.nextId = Math.max(known.nextId, entry.id + 1);
        }
        known.nextId = Math.max(known.nextId, tag.getInt("next"));
        return known;
    }
}
