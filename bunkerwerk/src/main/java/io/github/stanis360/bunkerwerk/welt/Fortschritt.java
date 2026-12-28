package io.github.stanis360.bunkerwerk.welt;

import io.github.stanis360.bunkerwerk.Bunkerwerk;
import io.github.stanis360.bunkerwerk.Inhalt;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

/** Wie weit der Bunker ist: offene Hallen, abgegebene Ware, gelöste Riegel. Gilt für alle auf dem Server gemeinsam. */
public final class Fortschritt extends SavedData {
    private static final Factory<Fortschritt> ART = new Factory<>(Fortschritt::new, Fortschritt::lesen);
    /** Drei Hallen der Reihe nach, vier in freier Wahl, dann wieder zwei der Reihe nach. */
    private static final Map<String, List<String>> DAVOR = Map.of("schmelzen", List.of("zerlegen"), "mechanik", List.of("schmelzen"),
            "chemie", List.of("mechanik"), "leben", List.of("mechanik"), "baustoffe", List.of("mechanik"), "recycling", List.of("mechanik"),
            "elektronik", List.of("chemie", "leben", "baustoffe", "recycling"), "hochtechnik", List.of("elektronik"));

    private final Set<String> offen = new LinkedHashSet<>();
    private final Set<String> riegel = new LinkedHashSet<>();
    private final Map<String, Map<String, Long>> abgegeben = new HashMap<>();
    /** Hallen, deren Panzerbeton schon zu Werkbeton geworden ist. */
    final Set<String> umgebaut = new LinkedHashSet<>();
    private boolean torOffen;
    /** Mitte des Gangs am Anfang, auf Bodenhöhe. Null, solange kein Bunker steht. */
    @Nullable
    BlockPos ursprung;

    private Fortschritt() {}

    public static Fortschritt von(MinecraftServer s) {
        return s.overworld().getDataStorage().computeIfAbsent(ART, Bunkerwerk.ID + "_fortschritt");
    }

    public boolean offen(String halle) {
        return offen.contains(halle);
    }

    public Set<String> offeneHallen() {
        return Collections.unmodifiableSet(offen);
    }

    /** Was der Tür noch fehlt, Item-Id zu Anzahl. Leer, wenn sie offen ist. */
    public Map<String, Long> fehlt(String halle) {
        Map<String, Long> m = new LinkedHashMap<>();
        Inhalt.Halle h = Inhalt.halle(halle);
        if (h != null && !offen(halle)) {
            for (Inhalt.Ware w : h.preis()) {
                long n = w.anzahl() - abgegeben(halle, w.item());
                if (n > 0) {
                    m.put(w.item(), n);
                }
            }
        }
        return m;
    }

    public long abgegeben(String halle, String item) {
        return abgegeben.getOrDefault(halle, Map.of()).getOrDefault(item, 0L);
    }

    /** Hallen, die vor dieser offen sein müssen und es noch nicht sind. */
    public List<String> davor(String halle) {
        List<String> l = new ArrayList<>(DAVOR.getOrDefault(halle, List.of()));
        l.removeAll(offen);
        return l;
    }

    public int riegel() {
        return riegel.size();
    }

    public Set<String> riegelDa() {
        return Collections.unmodifiableSet(riegel);
    }

    public boolean torOffen() {
        return torOffen;
    }

    @Nullable
    public BlockPos ursprung() {
        return ursprung;
    }

    void abgeben(String halle, String item, long n) {
        abgegeben.computeIfAbsent(halle, k -> new LinkedHashMap<>()).merge(item, n, Long::sum);
        setDirty();
    }

    /** Nur der Eintrag, die Welt ändert {@code Bunker}. */
    boolean merkeOffen(String halle) {
        setDirty();
        return offen.add(halle);
    }

    boolean merkeRiegel(String halle) {
        setDirty();
        return riegel.add(halle);
    }

    boolean merkeTor() {
        boolean neu = !torOffen;
        torOffen = true;
        setDirty();
        return neu;
    }

    /** Alles auf Anfang, nur für die GameTests. */
    void zuruecksetzen() {
        offen.clear();
        riegel.clear();
        abgegeben.clear();
        umgebaut.clear();
        torOffen = false;
        setDirty();
    }

    private static Fortschritt lesen(CompoundTag t, HolderLookup.Provider p) {
        Fortschritt f = new Fortschritt();
        t.getList("offen", Tag.TAG_STRING).forEach(s -> f.offen.add(s.getAsString()));
        t.getList("riegel", Tag.TAG_STRING).forEach(s -> f.riegel.add(s.getAsString()));
        t.getList("umgebaut", Tag.TAG_STRING).forEach(s -> f.umgebaut.add(s.getAsString()));
        CompoundTag a = t.getCompound("abgegeben");
        for (String h : a.getAllKeys()) {
            CompoundTag w = a.getCompound(h);
            w.getAllKeys().forEach(i -> f.abgegeben.computeIfAbsent(h, k -> new LinkedHashMap<>()).put(i, w.getLong(i)));
        }
        f.torOffen = t.getBoolean("tor");
        f.ursprung = NbtUtils.readBlockPos(t, "ursprung").orElse(null);
        return f;
    }

    @Override
    public CompoundTag save(CompoundTag t, HolderLookup.Provider p) {
        t.put("offen", liste(offen));
        t.put("riegel", liste(riegel));
        t.put("umgebaut", liste(umgebaut));
        CompoundTag a = new CompoundTag();
        abgegeben.forEach((h, m) -> {
            CompoundTag w = new CompoundTag();
            m.forEach(w::putLong);
            a.put(h, w);
        });
        t.put("abgegeben", a);
        t.putBoolean("tor", torOffen);
        if (ursprung != null) {
            t.put("ursprung", NbtUtils.writeBlockPos(ursprung));
        }
        return t;
    }

    private static ListTag liste(Set<String> s) {
        ListTag l = new ListTag();
        s.forEach(x -> l.add(StringTag.valueOf(x)));
        return l;
    }
}
