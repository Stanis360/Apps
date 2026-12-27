package io.github.stanis360.klangkraftwerk.world;

import io.github.stanis360.klangkraftwerk.logic.Chord;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/** Das Klangbuch: alle entdeckten Klänge. Es gilt für die ganze Welt und überlebt den Abbau des Klangherzens. */
public final class SongBook extends SavedData {
    private static final Factory<SongBook> FACTORY = new Factory<>(SongBook::new, SongBook::load);

    private int known;

    public static SongBook of(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(FACTORY, "klangkraftwerk_songbook");
    }

    private static SongBook load(CompoundTag tag, HolderLookup.Provider registries) {
        SongBook book = new SongBook();
        book.known = tag.getInt("known");
        return book;
    }

    public int known() {
        return known;
    }

    public void setKnown(int chords) {
        known = chords;
        setDirty();
    }

    /** Gibt an, ob der Klang neu war. */
    public boolean discover(Chord chord) {
        if ((known & chord.bit()) != 0) {
            return false;
        }
        setKnown(known | chord.bit());
        return true;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt("known", known);
        return tag;
    }
}
