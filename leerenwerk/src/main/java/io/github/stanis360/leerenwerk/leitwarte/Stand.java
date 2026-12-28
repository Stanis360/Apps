package io.github.stanis360.leerenwerk.leitwarte;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.Fluid;

/** Alles, was die Leitwarte zu einem Zeitpunkt weiß. Bildschirm und Menü zeichnen genau das. */
public record Stand(long zeit, boolean netz, int laufen, int warten, int stehen, Strombild strom, List<Gruppe> stehend, List<Stoff> stoffe, List<Posten> posten,
                    List<Eintrag> maschinen, int signal) {
    public static final Stand LEER = new Stand(-1, false, 0, 0, 0, new Strombild(0, 0, 0, 0, 0, 0, new long[0], new long[0]), List.of(), List.of(), List.of(), List.of(), 0);

    /** Mengen in FE und FE je Tick. {@code je} ist, um wie viel sich die Akkus je Tick füllen. */
    public record Strombild(long erzeugt, long verbraucht, long speicher, long platz, long je, int akkus, long[] erzeugtVorher, long[] verbrauchtVorher) {}

    /** Gleiche Maschinen, die aus demselben Grund stehen. */
    public record Gruppe(Block block, String grund, int anzahl) {}

    /** {@code was} ist ein Item oder ein Fluid, die Menge gilt für eine Minute. */
    public record Stoff(Object was, long menge) {
        /** Damit Flüssigkeiten in mB nicht immer oben stehen. */
        double rang() {
            return was instanceof Fluid ? menge / 250.0 : menge;
        }
    }

    public record Posten(Block block, int anzahl, long erzeugt, long verbraucht) {}

    public record Eintrag(Block block, GlobalPos ort, Meldend.Betrieb betrieb, String grund, int stufe) {}

    public int alle() {
        return laufen + warten + stehen;
    }

    /** @param voll mit der ganzen Maschinenliste, die braucht nur das Menü */
    public CompoundTag nbt(boolean voll) {
        CompoundTag t = new CompoundTag();
        t.putLong("zeit", zeit);
        t.putBoolean("netz", netz);
        t.putIntArray("zahl", new int[] {laufen, warten, stehen, strom.akkus, signal});
        t.putLongArray("strom", new long[] {strom.erzeugt, strom.verbraucht, strom.speicher, strom.platz, strom.je});
        t.putLongArray("erzeugt", strom.erzeugtVorher);
        t.putLongArray("verbraucht", strom.verbrauchtVorher);
        List<String> texte = new ArrayList<>();
        int g = voll ? stehend.size() : Math.min(24, stehend.size());
        int[] gruppen = new int[g * 3];
        for (int i = 0; i < g; i++) {
            gruppen[i * 3] = id(stehend.get(i).block);
            gruppen[i * 3 + 1] = nummer(texte, stehend.get(i).grund);
            gruppen[i * 3 + 2] = stehend.get(i).anzahl;
        }
        t.putIntArray("stehend", gruppen);
        int s = voll ? stoffe.size() : Math.min(24, stoffe.size());
        long[] mengen = new long[s * 2];
        for (int i = 0; i < s; i++) {
            Object was = stoffe.get(i).was;
            mengen[i * 2] = was instanceof Fluid f ? -1L - BuiltInRegistries.FLUID.getId(f) : BuiltInRegistries.ITEM.getId((Item) was);
            mengen[i * 2 + 1] = stoffe.get(i).menge;
        }
        t.putLongArray("stoffe", mengen);
        if (voll) {
            long[] p = new long[posten.size() * 4];
            for (int i = 0; i < posten.size(); i++) {
                Posten x = posten.get(i);
                p[i * 4] = id(x.block);
                p[i * 4 + 1] = x.anzahl;
                p[i * 4 + 2] = x.erzeugt;
                p[i * 4 + 3] = x.verbraucht;
            }
            t.putLongArray("posten", p);
            // Felder statt einer Liste von Einträgen: 300 Maschinen sind so gut fünf Kilobyte.
            int n = maschinen.size();
            List<String> welten = new ArrayList<>();
            long[] orte = new long[n];
            int[] arten = new int[n];
            byte[] lagen = new byte[n * 4];
            for (int i = 0; i < n; i++) {
                Eintrag e = maschinen.get(i);
                orte[i] = e.ort.pos().asLong();
                arten[i] = id(e.block);
                lagen[i * 4] = (byte) e.betrieb.ordinal();
                lagen[i * 4 + 1] = (byte) nummer(texte, e.grund);
                lagen[i * 4 + 2] = (byte) e.stufe;
                lagen[i * 4 + 3] = (byte) nummer(welten, e.ort.dimension().location().toString());
            }
            t.putLongArray("orte", orte);
            t.putIntArray("arten", arten);
            t.putByteArray("lagen", lagen);
            t.put("welten", liste(welten));
        }
        t.put("texte", liste(texte));
        return t;
    }

    public static Stand lesen(CompoundTag t) {
        int[] zahl = t.getIntArray("zahl");
        long[] s = t.getLongArray("strom");
        if (zahl.length < 5 || s.length < 5) {
            return LEER;
        }
        List<String> texte = texte(t, "texte");
        List<Gruppe> gruppen = new ArrayList<>();
        int[] g = t.getIntArray("stehend");
        for (int i = 0; i + 2 < g.length; i += 3) {
            gruppen.add(new Gruppe(BuiltInRegistries.BLOCK.byId(g[i]), texte.get(g[i + 1]), g[i + 2]));
        }
        List<Stoff> stoffe = new ArrayList<>();
        long[] m = t.getLongArray("stoffe");
        for (int i = 0; i + 1 < m.length; i += 2) {
            stoffe.add(new Stoff(m[i] < 0 ? BuiltInRegistries.FLUID.byId((int) (-1 - m[i])) : BuiltInRegistries.ITEM.byId((int) m[i]), m[i + 1]));
        }
        List<Posten> posten = new ArrayList<>();
        long[] p = t.getLongArray("posten");
        for (int i = 0; i + 3 < p.length; i += 4) {
            posten.add(new Posten(BuiltInRegistries.BLOCK.byId((int) p[i]), (int) p[i + 1], p[i + 2], p[i + 3]));
        }
        List<ResourceKey<net.minecraft.world.level.Level>> welten = texte(t, "welten").stream().map(w -> ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(w))).toList();
        List<Eintrag> maschinen = new ArrayList<>();
        long[] orte = t.getLongArray("orte");
        int[] arten = t.getIntArray("arten");
        byte[] lagen = t.getByteArray("lagen");
        for (int i = 0; i < orte.length; i++) {
            maschinen.add(new Eintrag(BuiltInRegistries.BLOCK.byId(arten[i]), GlobalPos.of(welten.get(lagen[i * 4 + 3]), BlockPos.of(orte[i])), Meldend.Betrieb.values()[lagen[i * 4]],
                    texte.get(lagen[i * 4 + 1]), lagen[i * 4 + 2]));
        }
        return new Stand(t.getLong("zeit"), t.getBoolean("netz"), zahl[0], zahl[1], zahl[2],
                new Strombild(s[0], s[1], s[2], s[3], s[4], zahl[3], t.getLongArray("erzeugt"), t.getLongArray("verbraucht")), gruppen, stoffe, posten, maschinen, zahl[4]);
    }

    private static int id(Block b) {
        return BuiltInRegistries.BLOCK.getId(b);
    }

    private static int nummer(List<String> liste, String text) {
        int i = liste.indexOf(text);
        if (i < 0) {
            i = liste.size();
            liste.add(text);
        }
        return i;
    }

    private static ListTag liste(List<String> texte) {
        ListTag l = new ListTag();
        texte.forEach(x -> l.add(StringTag.valueOf(x)));
        return l;
    }

    private static List<String> texte(CompoundTag t, String name) {
        return t.getList(name, Tag.TAG_STRING).stream().map(Tag::getAsString).toList();
    }
}
