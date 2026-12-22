package io.github.stanis360.inselfang.data;

import io.github.stanis360.inselfang.island.IslandKind;
import io.github.stanis360.inselfang.net.LogbookPayload;
import java.util.Arrays;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.neoforge.network.PacketDistributor;

/** Logbuch der Welt: welche Inseln gefangen und welche Fundorte entdeckt sind. Alle Spieler teilen es sich. */
public final class Logbook extends SavedData {
    private static final String FILE = "inselfang_logbuch";
    private static final Factory<Logbook> FACTORY = new Factory<>(Logbook::new, Logbook::load);
    public static final int TOTAL = IslandKind.values().length * IslandKind.LANDMARKS_PER_KIND;

    private final int[] landmarks = new int[IslandKind.values().length];
    private final int[] caught = new int[IslandKind.values().length];

    public static Logbook of(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, FILE);
    }

    private static Logbook load(CompoundTag tag, HolderLookup.Provider registries) {
        Logbook book = new Logbook();
        copy(tag.getIntArray("landmarks"), book.landmarks);
        copy(tag.getIntArray("caught"), book.caught);
        return book;
    }

    private static void copy(int[] from, int[] to) {
        System.arraycopy(from, 0, to, 0, Math.min(from.length, to.length));
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putIntArray("landmarks", landmarks);
        tag.putIntArray("caught", caught);
        return tag;
    }

    /** @return true, wenn der Fundort neu ist */
    public boolean discover(MinecraftServer server, IslandKind kind, int landmark) {
        int bit = 1 << landmark;
        if ((landmarks[kind.ordinal()] & bit) != 0) {
            return false;
        }
        landmarks[kind.ordinal()] |= bit;
        changed(server);
        return true;
    }

    public void caught(MinecraftServer server, IslandKind kind) {
        caught[kind.ordinal()]++;
        changed(server);
    }

    private void changed(MinecraftServer server) {
        setDirty();
        PacketDistributor.sendToAllPlayers(payload());
    }

    public LogbookPayload payload() {
        return new LogbookPayload(landmarks.clone(), caught.clone());
    }

    public static boolean complete(int mask) {
        return mask == (1 << IslandKind.LANDMARKS_PER_KIND) - 1;
    }

    public boolean complete(IslandKind kind) {
        return complete(landmarks[kind.ordinal()]);
    }

    public int found() {
        return Arrays.stream(landmarks).map(Integer::bitCount).sum();
    }

    public int percent() {
        return found() * 100 / TOTAL;
    }
}
