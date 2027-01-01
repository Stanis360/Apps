package io.github.stanis360.bunkerwerk.zentrale;

import appeng.api.networking.IGrid;
import appeng.api.networking.crafting.CraftingJobStatus;
import appeng.api.networking.crafting.ICraftingCPU;
import appeng.api.stacks.GenericStack;
import io.github.stanis360.bunkerwerk.Inhalt;
import io.github.stanis360.bunkerwerk.maschine.MaschinenBE;
import io.github.stanis360.bunkerwerk.me.WerksBE;
import io.github.stanis360.bunkerwerk.me.Werksnetz;
import io.github.stanis360.bunkerwerk.me.Zustand;
import io.github.stanis360.bunkerwerk.welt.Fortschritt;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import org.jetbrains.annotations.Nullable;

/**
 * Was an einem ME-Netz los ist, einmal für alle Pulte und Bildwände daran: Strom mit Verlauf, Maschinen nach Zustand, Störungen. Gerechnet wird höchstens alle
 * zehn Ticks und nur, solange jemand fragt.
 */
public final class Lagebild {
    /** Punkte der Stromkurve, einer alle zwei Sekunden. */
    public static final int PUNKTE = 90;
    private static final int TAKT = 10;
    /** So lange muss etwas klemmen, bis es als Störung gilt. */
    private static final int GEDULD = 100;
    /** Eine Maschine, die auf Zutaten wartet, ist erst spät ein Problem. */
    private static final int GEDULD_FEHLT = 600;
    private static final Set<String> ANLAGEN = Set.of("tunnelbohrer", "schrottschacht", "tiefbrunnen", "schwungrad", "erdwaerme", "dieselblock", "gasturbine", "plasmakraftwerk", "akku", "tank",
            "weltmaschine");
    private static final Map<IGrid, Lagebild> ALLE = new WeakHashMap<>();

    /** Eine Störung, offen solange {@code bis} null ist. Ohne Ort betrifft sie das ganze Werk. */
    public static final class Stoerung {
        final @Nullable GlobalPos ort;
        final Item bild;
        final Component name;
        final String text;
        /** Genauer als {@link #text}, etwa welche Zutat fehlt. Ändert sich, solange die Störung offen ist. */
        Component genau;
        final int farbe;
        final long seit;
        long bis;

        Stoerung(@Nullable GlobalPos ort, Item bild, Component name, String text, int farbe, long seit) {
            this.ort = ort;
            this.bild = bild;
            this.name = name;
            this.text = text;
            this.genau = Component.translatable(text);
            this.farbe = farbe;
            this.seit = seit;
        }

        CompoundTag tag(HolderLookup.Provider p, long jetzt) {
            CompoundTag t = new CompoundTag();
            if (ort != null) {
                t.putString("k", schluessel(ort));
            }
            t.putInt("b", BuiltInRegistries.ITEM.getId(bild));
            t.putString("n", Component.Serializer.toJson(name, p));
            t.putString("t", Component.Serializer.toJson(genau, p));
            t.putInt("c", farbe);
            // Sekunden, damit nicht jeder Tick etwas Neues ist
            t.putInt("seit", (int) ((jetzt - seit) / 20));
            t.putInt("bis", bis == 0 ? -1 : (int) ((jetzt - bis) / 20));
            return t;
        }
    }

    private record Klemmt(Zustand z, long seit) {}

    private long zuletzt = -1000;
    private final long[] erzeugtVerlauf = new long[PUNKTE];
    private final long[] verbrauchtVerlauf = new long[PUNKTE];
    private int proben;
    private long sumErzeugt;
    private long sumVerbraucht;
    public long erzeugt;
    public long verbraucht;
    public long speicher;
    public long fassung;
    public final Map<Zustand, Integer> zahl = new EnumMap<>(Zustand.class);
    private final List<WerksBE> geraete = new ArrayList<>();
    private final Map<GlobalPos, Klemmt> klemmt = new HashMap<>();
    private final Map<GlobalPos, Stoerung> offen = new LinkedHashMap<>();
    @Nullable
    private Stoerung leer;
    private final Deque<Stoerung> verlauf = new ArrayDeque<>();
    private final Map<GlobalPos, Long> gemeldet = new HashMap<>();
    private IGrid netz;

    private Lagebild() {}

    /** Null ohne ME-Netz. */
    @Nullable
    public static Lagebild von(WerksBE be) {
        Werksnetz w = be.verbunden() ? be.werk() : null;
        if (w == null) {
            return null;
        }
        Lagebild l = ALLE.get(be.netz());
        if (l == null) {
            // Jedes Lagebild hält sein Netz fest. Aufgelöste Netze haben keine Knoten mehr und müssen von Hand weg.
            ALLE.keySet().removeIf(g -> g.size() == 0);
            l = new Lagebild();
            ALLE.put(be.netz(), l);
        }
        l.netz = be.netz();
        long jetzt = zeit(be.getLevel().getServer());
        if (jetzt - l.zuletzt >= TAKT || jetzt < l.zuletzt) {
            l.zuletzt = jetzt;
            l.lesen(be, w, jetzt);
        }
        return l;
    }

    /** Beim Ende des Servers. */
    public static void vergessen() {
        ALLE.clear();
    }

    private static long zeit(MinecraftServer s) {
        return s.overworld().getGameTime();
    }

    /** Halle der Maschine, {@code anlagen} für die großen Anlagen, sonst null: Türen, Pulte und Leitungen zählen nicht als Gerät. */
    @Nullable
    public static String gruppe(WerksBE be) {
        if (be instanceof MaschinenBE m) {
            return m.art().halle();
        }
        return ANLAGEN.contains(BuiltInRegistries.BLOCK.getKey(be.getBlockState().getBlock()).getPath()) ? "anlagen" : null;
    }

    public static GlobalPos ort(WerksBE be) {
        return GlobalPos.of(be.getLevel().dimension(), be.getBlockPos());
    }

    public static String schluessel(GlobalPos p) {
        return p.dimension().location() + "|" + p.pos().asLong();
    }

    public List<WerksBE> geraete() {
        return geraete;
    }

    private void lesen(WerksBE frager, Werksnetz w, long jetzt) {
        geraete.clear();
        zahl.clear();
        long plus = 0;
        long minus = 0;
        for (WerksBE be : w.geraete()) {
            if (be.isRemoved() || gruppe(be) == null) {
                continue;
            }
            geraete.add(be);
            zahl.merge(be.zustand(), 1, Integer::sum);
            if (!(be instanceof Werksnetz.Stromlager)) {
                long n = be.leistung();
                plus += Math.max(0, n);
                minus += Math.max(0, -n);
            }
        }
        // Über ein paar Proben geglättet, sonst springt die Zahl bei jeder kurzen Pause einer Maschine
        erzeugt = erzeugt == 0 ? plus : (erzeugt * 3 + plus + 2) / 4;
        verbraucht = verbraucht == 0 ? minus : (verbraucht * 3 + minus + 2) / 4;
        speicher = w.strom();
        fassung = w.fassung();
        sumErzeugt += plus;
        sumVerbraucht += minus;
        if (++proben >= 4) {
            System.arraycopy(erzeugtVerlauf, 1, erzeugtVerlauf, 0, PUNKTE - 1);
            System.arraycopy(verbrauchtVerlauf, 1, verbrauchtVerlauf, 0, PUNKTE - 1);
            erzeugtVerlauf[PUNKTE - 1] = sumErzeugt / proben;
            verbrauchtVerlauf[PUNKTE - 1] = sumVerbraucht / proben;
            proben = 0;
            sumErzeugt = 0;
            sumVerbraucht = 0;
        }
        stoerungen(frager.getLevel().getServer(), w, jetzt);
    }

    // ------------------------------------------------------------ Störungen

    private void stoerungen(MinecraftServer server, Werksnetz w, long jetzt) {
        List<Stoerung> neu = new ArrayList<>();
        Set<GlobalPos> da = new HashSet<>();
        for (WerksBE be : geraete) {
            GlobalPos p = ort(be);
            Zustand z = be.zustand();
            // Strom weg heißt oft: läuft einen Tick, steht einen Tick. Erst Bereit oder Aus beendet die Sache sofort.
            if (!z.stoerung()) {
                continue;
            }
            da.add(p);
            Klemmt k = klemmt.get(p);
            if (k == null || k.z != z) {
                klemmt.put(p, new Klemmt(z, jetzt));
            } else if (jetzt - k.seit >= (z == Zustand.FEHLT ? GEDULD_FEHLT : GEDULD) && (!offen.containsKey(p) || !offen.get(p).text.equals(text(z)))) {
                enden(offen.remove(p), jetzt);
                Stoerung s = new Stoerung(p, be.getBlockState().getBlock().asItem(), be.name(), text(z), z.farbe, k.seit);
                offen.put(p, s);
                merken(s);
                if (jetzt - gemeldet.getOrDefault(p, -100_000L) > 1200) {
                    neu.add(s);
                    gemeldet.put(p, jetzt);
                }
            }
        }
        for (WerksBE be : geraete) {
            Stoerung s = offen.get(ort(be));
            if (s != null && be.zustand() == Zustand.FEHLT) {
                s.genau = be.meldung();
            }
        }
        klemmt.keySet().retainAll(da);
        offen.entrySet().removeIf(e -> {
            boolean vorbei = !da.contains(e.getKey());
            if (vorbei) {
                enden(e.getValue(), jetzt);
            }
            return vorbei;
        });
        boolean knapp = fassung > 0 && speicher * 20 < fassung && verbraucht > erzeugt;
        if (knapp && leer == null) {
            leer = new Stoerung(null, net.minecraft.world.item.Items.REDSTONE, Component.translatable("text.bunkerwerk.pult.speicher"), "text.bunkerwerk.pult.speicher_leer", Zustand.KEIN_STROM.farbe,
                    jetzt);
            merken(leer);
            neu.add(leer);
        } else if (leer != null && speicher * 10 > fassung) {
            enden(leer, jetzt);
            leer = null;
        }
        if (!neu.isEmpty()) {
            melden(server, w, neu);
        }
    }

    private static String text(Zustand z) {
        return "zustand.bunkerwerk." + z.name().toLowerCase(java.util.Locale.ROOT);
    }

    private static void enden(@Nullable Stoerung s, long jetzt) {
        if (s != null) {
            s.bis = jetzt;
        }
    }

    private void merken(Stoerung s) {
        verlauf.addFirst(s);
        while (verlauf.size() > 60) {
            verlauf.removeLast();
        }
    }

    /** Eine Meldung je Spieler, auch wenn mehrere Pulte am Netz stehen oder viele Maschinen auf einmal ausfallen. */
    private static void melden(MinecraftServer server, Werksnetz w, List<Stoerung> neu) {
        Set<UUID> chat = new HashSet<>();
        Set<UUID> ton = new HashSet<>();
        for (WerksBE be : w.geraete()) {
            if (be instanceof KommandopultBE k) {
                chat.addAll(k.meldungImChat);
                ton.addAll(k.meldungMitTon);
            }
        }
        Component text = neu.size() > 3
                ? Component.translatable("text.bunkerwerk.alarm.viele", neu.size(), neu.getFirst().name, Component.translatable(neu.getFirst().text))
                : neu.stream().map(s -> (Component) Component.translatable("text.bunkerwerk.alarm.eine", s.name, Component.translatable(s.text)))
                        .reduce((a, b) -> Component.empty().append(a).append("\n").append(b)).get();
        for (UUID u : chat) {
            ServerPlayer p = server.getPlayerList().getPlayer(u);
            if (p != null) {
                p.sendSystemMessage(Component.empty().append(text).withStyle(ChatFormatting.RED));
            }
        }
        for (UUID u : ton) {
            ServerPlayer p = server.getPlayerList().getPlayer(u);
            if (p != null) {
                p.playNotifySound(SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.BLOCKS, 0.6f, 0.6f);
            }
        }
    }

    // ------------------------------------------------------------ Für Pult und Bildwand

    public int laufend() {
        return zahl.getOrDefault(Zustand.LAEUFT, 0);
    }

    public int gestoert() {
        return zahl.getOrDefault(Zustand.KEIN_STROM, 0) + zahl.getOrDefault(Zustand.VOLL, 0) + zahl.getOrDefault(Zustand.FEHLT, 0);
    }

    /** Strom und Zahl der Maschinen, steht immer dabei. */
    public void kopf(CompoundTag t) {
        t.putBoolean("netz", true);
        t.putLong("erzeugt", erzeugt);
        t.putLong("verbraucht", verbraucht);
        t.putLong("speicher", speicher);
        t.putLong("fassung", fassung);
        t.putIntArray("zahl", new int[] {laufend(), zahl.getOrDefault(Zustand.BEREIT, 0), gestoert(), zahl.getOrDefault(Zustand.AUS, 0)});
        t.putInt("stoerungen", offen.size() + (leer == null ? 0 : 1));
    }

    public void verlauf(CompoundTag t) {
        t.putLongArray("plus", erzeugtVerlauf.clone());
        t.putLongArray("minus", verbrauchtVerlauf.clone());
    }

    public ListTag stoerungen(HolderLookup.Provider p, int hoechstens) {
        ListTag l = new ListTag();
        if (leer != null) {
            l.add(leer.tag(p, zuletzt));
        }
        offen.values().stream().sorted(java.util.Comparator.comparingLong(s -> -s.seit)).limit(hoechstens).forEach(s -> l.add(s.tag(p, zuletzt)));
        return l;
    }

    /** Offene und vergangene, die neueste zuerst. */
    public ListTag protokoll(HolderLookup.Provider p) {
        ListTag l = new ListTag();
        verlauf.forEach(s -> l.add(s.tag(p, zuletzt)));
        return l;
    }

    /** Was die Crafting-CPUs gerade herstellen. */
    public ListTag auftraege(HolderLookup.Provider p, int hoechstens) {
        ListTag l = new ListTag();
        for (ICraftingCPU c : netz.getCraftingService().getCpus()) {
            CraftingJobStatus s = c.getJobStatus();
            if (s != null && s.crafting() != null && l.size() < hoechstens) {
                CompoundTag t = new CompoundTag();
                t.put("w", GenericStack.writeTag(p, s.crafting()));
                t.putInt("f", s.totalItems() <= 0 ? 0 : (int) (s.progress() * 100 / s.totalItems()));
                l.add(t);
            }
        }
        return l;
    }

    /** Die neun Türen und das Tor. Mit {@code genau} auch, was im Lager liegt und ob das Netz es herstellen kann. */
    public ListTag hallen(MinecraftServer s, CompoundTag dazu, boolean genau) {
        Fortschritt f = Fortschritt.von(s);
        ListTag l = new ListTag();
        for (Inhalt.Halle h : Inhalt.HALLEN) {
            CompoundTag t = new CompoundTag();
            t.putString("h", h.id());
            t.putBoolean("offen", f.offen(h.id()));
            t.putBoolean("riegel", f.riegelDa().contains(h.id()));
            t.putBoolean("dran", f.davor(h.id()).isEmpty());
            Map<String, Long> fehlt = f.fehlt(h.id());
            long soll = 0;
            double anteil = 0;
            ListTag waren = new ListTag();
            for (Inhalt.Ware w : h.preis()) {
                long n = fehlt.getOrDefault(w.item(), 0L);
                soll++;
                anteil += 1 - (double) n / w.anzahl();
                if (genau && !f.offen(h.id())) {
                    Item i = BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse(w.item()));
                    var k = appeng.api.stacks.AEItemKey.of(i);
                    CompoundTag x = new CompoundTag();
                    x.putInt("b", BuiltInRegistries.ITEM.getId(i));
                    x.putLong("fehlt", n);
                    x.putLong("soll", w.anzahl());
                    x.putLong("da", k == null ? 0 : netz.getStorageService().getCachedInventory().get(k));
                    x.putBoolean("her", k != null && netz.getCraftingService().isCraftable(k));
                    waren.add(x);
                }
            }
            t.putInt("anteil", f.offen(h.id()) ? 100 : soll == 0 ? 0 : (int) (100 * anteil / soll));
            if (genau) {
                t.put("waren", waren);
            }
            l.add(t);
        }
        dazu.putInt("riegel", f.riegel());
        dazu.putBoolean("tor", f.torOffen());
        return l;
    }

    IGrid netz() {
        return netz;
    }
}
