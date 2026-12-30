package io.github.stanis360.stahlhimmel.data;

import io.github.stanis360.stahlhimmel.ModContent;
import java.util.Collection;
import java.util.TreeSet;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;

/** Was in dieser Welt schon einmal aus einer Maschine kam. Nur das kann die Weltmaschine herstellen. */
public final class Ledger extends SavedData {
    private static final Factory<Ledger> FACTORY = new Factory<>(Ledger::new, Ledger::load);
    private final TreeSet<String> made = new TreeSet<>();

    public static Ledger of(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, "stahlhimmel_rohstoffe");
    }

    private static Ledger load(CompoundTag tag, HolderLookup.Provider registries) {
        Ledger ledger = new Ledger();
        tag.getList("made", Tag.TAG_STRING).forEach(t -> ledger.made.add(t.getAsString()));
        return ledger;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        made.forEach(id -> list.add(StringTag.valueOf(id)));
        tag.put("made", list);
        return tag;
    }

    public void note(ItemStack stack) {
        if (stack.is(ModContent.WORLD_GOODS) && made.add(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString())) {
            setDirty();
        }
    }

    public Collection<String> made() {
        return made;
    }
}
