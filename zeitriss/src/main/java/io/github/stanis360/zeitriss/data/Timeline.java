package io.github.stanis360.zeitriss.data;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/** Welche Epochen in dieser Welt schon ganz durchquert wurden. Gilt für alle Anker, ein zweiter fängt nicht von vorn an. */
public final class Timeline extends SavedData {
    private static final String NAME = "zeitriss_timeline";
    private final Set<ResourceLocation> crossed = new HashSet<>();

    public static Timeline of(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new Factory<>(Timeline::new, Timeline::load), NAME);
    }

    private static Timeline load(CompoundTag tag, HolderLookup.Provider registries) {
        Timeline timeline = new Timeline();
        for (Tag id : tag.getList("crossed", Tag.TAG_STRING)) {
            ResourceLocation parsed = ResourceLocation.tryParse(id.getAsString());
            if (parsed != null) {
                timeline.crossed.add(parsed);
            }
        }
        return timeline;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        crossed.forEach(id -> list.add(StringTag.valueOf(id.toString())));
        tag.put("crossed", list);
        return tag;
    }

    public boolean crossed(ResourceLocation epoch) {
        return crossed.contains(epoch);
    }

    public boolean cross(ResourceLocation epoch) {
        boolean fresh = crossed.add(epoch);
        if (fresh) {
            setDirty();
        }
        return fresh;
    }

    /** Die erste Epoche ist immer offen, jede weitere erst nach der vorigen. */
    public boolean open(int index) {
        Epochs.Resolved before = index <= 0 ? null : Epochs.INSTANCE.get(index - 1);
        return index == 0 || before != null && crossed(before.id());
    }
}
