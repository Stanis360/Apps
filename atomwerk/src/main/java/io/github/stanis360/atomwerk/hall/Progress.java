package io.github.stanis360.atomwerk.hall;

import io.github.stanis360.atomwerk.Atomwerk;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

/** Welche Elemente leuchten, für die ganze Welt gemeinsam. Hängt nicht an der Tafel, sie darf also jederzeit umziehen. */
public final class Progress extends SavedData {
    private static final Factory<Progress> FACTORY = new Factory<>(Progress::new, Progress::load, null);
    private final int[] counts = new int[Bonus.values().length];
    private long lit;
    private boolean born;

    public static Progress of(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, "atomwerk_tafel");
    }

    /** So oft wirkt der Bonus. */
    public static int count(Level level, Bonus bonus) {
        return level.getServer() == null ? 0 : of(level.getServer()).counts[bonus.ordinal()];
    }

    public long lit() {
        return lit;
    }

    public boolean has(Cell cell) {
        return (lit & cell.bit()) != 0;
    }

    public int size() {
        return Long.bitCount(lit);
    }

    public boolean born() {
        return born;
    }

    public void born(MinecraftServer server) {
        born = true;
        setDirty();
        server.getPlayerList().getPlayers().forEach(this::give);
    }

    /** false, wenn es schon leuchtet. */
    public boolean light(MinecraftServer server, Cell cell) {
        if (has(cell)) {
            return false;
        }
        lit |= cell.bit();
        count();
        setDirty();
        server.getPlayerList().getPlayers().forEach(this::give);
        return true;
    }

    private void count() {
        java.util.Arrays.fill(counts, 0);
        for (Cell cell : Cell.ALL) {
            if (has(cell)) {
                counts[cell.bonus.ordinal()]++;
            }
        }
    }

    /** Werte und Fortschritte an den Spieler geben. */
    public void give(ServerPlayer player) {
        for (Bonus bonus : Bonus.values()) {
            bonus.apply(player, counts[bonus.ordinal()]);
        }
        award(player, "tafel_erstes", size() > 0);
        award(player, "tafel_zehn", size() >= 10);
        award(player, "tafel_ring", java.util.Arrays.stream(Cell.ALL).allMatch(c -> c.ring == null || has(c)));
        award(player, "tafel_voll", lit == Cell.EVERY);
        award(player, "urknall", born);
    }

    private static void award(ServerPlayer player, String name, boolean earned) {
        var advancement = earned ? player.server.getAdvancements().get(Atomwerk.id(name)) : null;
        if (advancement != null && !player.getAdvancements().getOrStartProgress(advancement).isDone()) {
            player.getAdvancements().award(advancement, "code");
        }
    }

    private static Progress load(CompoundTag tag, HolderLookup.Provider registries) {
        Progress progress = new Progress();
        progress.lit = tag.getLong("lit") & Cell.EVERY;
        progress.born = tag.getBoolean("born");
        progress.count();
        return progress;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putLong("lit", lit);
        tag.putBoolean("born", born);
        return tag;
    }
}
