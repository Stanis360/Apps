package io.github.stanis360.leviathan.data;

import io.github.stanis360.leviathan.body.Species;
import io.github.stanis360.leviathan.net.BookPayload;
import java.util.Arrays;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.neoforge.network.PacketDistributor;

/** Fangbuch der Welt: wie oft jede Art schon am Haken hing. */
public final class CatchBook extends SavedData {
    private static final Factory<CatchBook> FACTORY = new Factory<>(CatchBook::new, CatchBook::load);
    private final int[] caught = new int[Species.values().length];

    public static CatchBook of(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, "leviathan_fangbuch");
    }

    private static CatchBook load(CompoundTag tag, HolderLookup.Provider registries) {
        CatchBook book = new CatchBook();
        for (Species species : Species.values()) {
            book.caught[species.ordinal()] = tag.getInt(species.id());
        }
        return book;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        for (Species species : Species.values()) {
            tag.putInt(species.id(), caught[species.ordinal()]);
        }
        return tag;
    }

    public void add(MinecraftServer server, Species species) {
        caught[species.ordinal()]++;
        setDirty();
        PacketDistributor.sendToAllPlayers(payload());
    }

    public boolean complete() {
        return Arrays.stream(caught).allMatch(n -> n > 0);
    }

    public BookPayload payload() {
        return new BookPayload(caught.clone());
    }
}
