package io.github.stanis360.bunkerwerk.client;

import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.GenericStack;
import io.github.stanis360.bunkerwerk.Inhalt;
import io.github.stanis360.bunkerwerk.Stufe;
import io.github.stanis360.bunkerwerk.me.Zustand;
import io.github.stanis360.bunkerwerk.zentrale.PultMenu;
import io.github.stanis360.bunkerwerk.zentrale.PultNetz;
import io.github.stanis360.bunkerwerk.zentrale.Vorrat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidUtil;
import org.jetbrains.annotations.Nullable;

/** Das Kommandopult: Übersicht, Maschinen, Vorrat, Hallen und Alarm auf fünf Reitern. */
public final class PultScreen extends WerksScreen<PultMenu> {
    private static final int B = PultMenu.BREITE;
    private static final String[] REITER = {"uebersicht", "maschinen", "vorrat", "hallen", "alarm"};
    /** Zuletzt offener Reiter, damit man nach „Menü öffnen“ dort weitermacht, wo man war. */
    private static int zuletzt;
    private static String halle = "";
    private static int filter;
    private static String geraetSuche = "";
    private static String lagerSuche = "";

    private EditBox suche;
    private EditBox menge;
    @Nullable
    private AEKey gewaehlt;
    private final Rolle rolleGeraete = new Rolle();
    private final Rolle rolleStoerung = new Rolle();
    private final Rolle rolleVorrat = new Rolle();
    private final Rolle rolleLager = new Rolle();
    private final Rolle rolleAlarm = new Rolle();
    private int gelesen = -1;
    private String gelesenMit = "";
    private List<Geraet> geraete = List.of();
    private List<Lagerware> lager = List.of();
    private CompoundTag vorratVon = new CompoundTag();
    private List<Posten> vorrat = List.of();

    private record Geraet(String k, ItemStack bild, String halle, int stufe, Zustand z, int f, String meldung, boolean ein, long leistung) {}

    private record Lagerware(AEKey was, long n, boolean her, String name) {}

    private record Posten(AEKey was, long soll, boolean einmal, Vorrat.Stand stand, long da, long unterwegs, List<GenericStack> fehlt) {}

    public PultScreen(PultMenu m, Inventory inv, Component titel) {
        super(m, inv, titel, B, PultMenu.HOEHE);
        m.reiter = zuletzt;
        melden();
    }

    @Override
    protected int akzent() {
        return 0x2F9BD8;
    }

    private void druecken(String was, CompoundTag t) {
        PultNetz.druecken(menu, was, t);
    }

    private void melden() {
        CompoundTag t = new CompoundTag();
        t.putInt("n", menu.reiter);
        druecken("reiter", t);
    }

    private void reiter(int n) {
        menu.reiter = n;
        zuletzt = n;
        gewaehlt = null;
        melden();
        rebuildWidgets();
    }

    @Override
    protected void init() {
        super.init();
        suche = null;
        menge = null;
        if (menu.reiter == PultMenu.MASCHINEN) {
            suche = suchfeld(120, 45, 118, t("menue.suche"));
            suche.setValue(geraetSuche);
            suche.setResponder(x -> {
                geraetSuche = x;
                rolleGeraete.oben = 0;
            });
        } else if (menu.reiter == PultMenu.VORRAT) {
            suche = suchfeld(252, 45, 112, t("pult.lager_suche"));
            suche.setValue(lagerSuche);
            suche.setResponder(x -> {
                lagerSuche = x;
                rolleLager.oben = 0;
            });
            menge = suchfeld(236, 181, 68, Component.empty());
            menge.setFilter(x -> x.matches("[0-9]{0,9}"));
            menge.setVisible(gewaehlt != null);
        }
    }

    // ------------------------------------------------------------ Rahmen

    @Override
    protected void zeichnen() {
        CompoundTag d = menu.daten;
        boolean netz = d.getBoolean("netz");
        fenster(0, 0, B, imageHeight);
        kopf(B, title, 110);
        int x = B - 8;
        if (netz) {
            long bilanz = d.getLong("erzeugt") - d.getLong("verbraucht");
            String t = (bilanz > 0 ? "+" : "") + ScreenStift.menge(bilanz) + " FE/t";
            s.rechtsbuendig(FormattedText.of(t), x, 6, bilanz < 0 ? ScreenStift.ORANGE : ScreenStift.GRUEN, 1);
            x -= font.width(t) + 14;
            zeichen(Zeichen.STROM, x, 3, ScreenStift.GELB);
            hinweis(x, 2, B - x, 14, t("pult.bilanz"));
        }
        x -= 14;
        zeichen(Zeichen.NETZ, x, 3, netz ? ScreenStift.GRUEN : ScreenStift.ROT);
        hinweis(x, 2, 12, 14, t(netz ? "menue.netz" : "menue.kein_netz"));
        for (int i = 0; i < REITER.length; i++) {
            reiterknopf(i, 6 + i * 74, d);
        }
        s.rect(2, 38, B - 4, 1, ScreenStift.SCHWARZ);
        faecher();
        if (!netz) {
            s.mittig(t(d.isEmpty() ? "pult.laedt" : "pult.kein_netz"), B / 2f, 84, ScreenStift.ROT, d.isEmpty() ? 1 : 1.5f);
            if (!d.isEmpty()) {
                s.mittig(t("pult.kein_netz.hilfe"), B / 2f, 104, ScreenStift.LEISE, 1);
            }
            return;
        }
        if (d.getInt("reiter") != menu.reiter) {
            return; // Der Stand gehört noch zum vorigen Reiter
        }
        switch (menu.reiter) {
            case PultMenu.UEBERSICHT -> uebersicht(d);
            case PultMenu.MASCHINEN -> maschinen();
            case PultMenu.VORRAT -> vorrat(d);
            case PultMenu.HALLEN -> hallen(d);
            default -> alarm(d);
        }
    }

    private void reiterknopf(int i, int x, CompoundTag d) {
        boolean an = i == menu.reiter;
        boolean heiss = ueber(x, 22, 72, 16);
        s.rect(x, 22, 72, 16, ScreenStift.SCHWARZ);
        s.rect(x + 1, 23, 70, 15, an ? ScreenStift.misch(akzent(), 0x101318, 0.45f) : heiss ? 0x323B46 : ScreenStift.FLAECHE);
        if (an) {
            s.rect(x + 1, 23, 70, 2, akzent());
        }
        int n = i == PultMenu.ALARM ? d.getInt("stoerungen") : 0;
        Component name = t("pult." + REITER[i]);
        s.mittig(s.passend(name, n > 0 ? 50 : 66), x + 36 - (n > 0 ? 7 : 0), 27, an ? 0xFFFFFF : ScreenStift.LEISE, 1);
        if (n > 0) {
            s.rect(x + 54, 26, 15, 9, ScreenStift.ROT);
            s.mittig(FormattedText.of(n > 99 ? "99" : String.valueOf(n)), x + 62, 27, 0xFFFFFF, 0.85f);
        }
        feld(x, 22, 72, 16, k -> reiter(i), null);
    }

    private void ueberschrift(Component t, int x, int y, int b) {
        s.eingepasst(t, x, y, b, ScreenStift.LEISE, 1);
    }

    private static ItemStack bild(int id) {
        return new ItemStack(Item.byId(id));
    }

    // ------------------------------------------------------------ Übersicht

    private void uebersicht(CompoundTag d) {
        ueberschrift(t("pult.strom"), 8, 43, 60);
        legende(238, 43, "pult.verbrauch", d.getLong("verbraucht"), ScreenStift.ORANGE);
        legende(238 - 100, 43, "pult.erzeugung", d.getLong("erzeugt"), ScreenStift.GRUEN);
        mulde(6, 54, 236, 76);
        s.kurve(7, 55, 234, 74, d.getLongArray("plus"), d.getLongArray("minus"), 1, 0.75f);
        // Speicher
        long max = d.getLong("fassung");
        ueberschrift(t("pult.speicher"), 250, 43, 60);
        s.rechtsbuendig(max == 0 ? t("pult.kein_akku") : FormattedText.of(ScreenStift.menge(d.getLong("speicher")) + " / " + ScreenStift.menge(max)), 372, 43, max == 0 ? ScreenStift.GELB : ScreenStift.TEXT, 1);
        mulde(250, 54, 122, 12);
        if (max > 0) {
            double a = (double) d.getLong("speicher") / max;
            s.rect(251, 55, (float) (120 * a), 10, a < 0.1 ? 0x9A3328 : 0x2B6FA3);
            s.rect(251, 55, (float) (120 * a), 1, a < 0.1 ? ScreenStift.ROT : ScreenStift.BLAU);
            s.mittig(reichweite(d), 311, 56, ScreenStift.TEXT, 1);
        }
        int[] zahl = d.getIntArray("zahl");
        String[] name = {"laufen", "bereit", "stoerung", "aus"};
        int[] farbe = {ScreenStift.GRUEN, ScreenStift.LEISE, ScreenStift.GELB, 0x66717D};
        for (int i = 0; i < 4 && zahl.length == 4; i++) {
            int x = 250 + i % 2 * 62;
            int y = 70 + i / 2 * 31;
            int f = i + 1;
            boolean heiss = ueber(x, y, 60, 29);
            mulde(x, y, 60, 29);
            if (heiss) {
                s.rect(x + 1, y + 1, 58, 27, 0x20262D);
            }
            s.rect(x + 1, y + 1, 3, 27, farbe[i]);
            s.text(FormattedText.of(String.valueOf(zahl[i])), x + 9, y + 4, zahl[i] > 0 ? farbe[i] : 0x66717D, 1.5f);
            s.eingepasst(t("pult.zahl." + name[i]), x + 9, y + 18, 49, ScreenStift.LEISE, 0.85f);
            feld(x, y, 60, 29, k -> {
                filter = f;
                halle = "";
                reiter(PultMenu.MASCHINEN);
            }, () -> List.of(t("pult.zahl.hilfe")));
        }
        stoerungen(d.getList("liste", Tag.TAG_COMPOUND));
        auftraege(d.getList("auftraege", Tag.TAG_COMPOUND));
    }

    private Component reichweite(CompoundTag d) {
        long b = d.getLong("erzeugt") - d.getLong("verbraucht");
        long da = d.getLong("speicher");
        long max = d.getLong("fassung");
        if (b < 0 && da > 0) {
            return t("pult.leer_in", ScreenStift.dauer(da / -b / 20));
        }
        if (b > 0 && da < max) {
            return t("pult.voll_in", ScreenStift.dauer((max - da) / b / 20));
        }
        return Component.literal(ScreenStift.prozent((double) da / max));
    }

    private void legende(int rechts, int y, String was, long n, int farbe) {
        Component c = t(was).append(" " + ScreenStift.menge(n));
        FormattedText p = s.passend(c, 90);
        s.rechtsbuendig(p, rechts, y, ScreenStift.TEXT, 1);
        s.rect(rechts - font.width(p) - 7, y + 2, 5, 4, farbe);
    }

    private void stoerungen(ListTag l) {
        ueberschrift(t("pult.stoerungen"), 8, 137, 160);
        mulde(6, 148, 236, 84);
        if (l.isEmpty()) {
            int wartet = menu.daten.getIntArray("zahl").length > 2 ? menu.daten.getIntArray("zahl")[2] : 0;
            zeichen(wartet > 0 ? Zeichen.UHR : Zeichen.HAKEN, 118, 170, wartet > 0 ? ScreenStift.GELB : ScreenStift.GRUEN);
            s.mittig(wartet > 0 ? t("pult.wartet", wartet) : t("pult.alles_gut"), 124, 186, ScreenStift.LEISE, 1);
            return;
        }
        int oben = rollen(rolleStoerung, 7, 149, 234, 20, 4, l.size());
        int b = l.size() > 4 ? 228 : 234;
        for (int i = 0; i < 4 && oben + i < l.size(); i++) {
            stoerung(l.getCompound(oben + i), 7, 149 + i * 20, b, false);
        }
    }

    /** Eine Zeile Störung. Klick zeigt die Maschine in der Welt, der Knopf öffnet ihr Menü. */
    private void stoerung(CompoundTag t, int x, int y, int b, boolean mitEnde) {
        String k = t.getString("k");
        boolean vorbei = t.getInt("bis") >= 0;
        if (!k.isEmpty() && ueber(x, y, b - 40, 20)) {
            s.rect(x, y, b, 20, 0x20262D);
        }
        s.rect(x, y + 2, 2, 16, vorbei ? 0x3B444F : t.getInt("c"));
        s.item(bild(t.getInt("b")), x + 5, y + 2, 16);
        int platz = b - (k.isEmpty() ? 60 : 98);
        s.eingepasst(lesen(t.getString("n")), x + 25, y + 2, platz, vorbei ? ScreenStift.LEISE : ScreenStift.TEXT, 1);
        s.eingepasst(lesen(t.getString("t")), x + 25, y + 11, platz, vorbei ? 0x66717D : ScreenStift.lesbar(t.getInt("c")), 0.85f);
        int rechts = x + b - (k.isEmpty() ? 4 : 42);
        Component seit = vorbei ? t("pult.dauerte", ScreenStift.dauer(t.getInt("seit") - t.getInt("bis"))) : t("pult.seit", ScreenStift.dauer(t.getInt("seit")));
        s.rechtsbuendig(seit, rechts, y + 3, ScreenStift.LEISE, 0.75f);
        if (vorbei && mitEnde) {
            s.rechtsbuendig(t("pult.vor", ScreenStift.dauer(t.getInt("bis"))), rechts, y + 11, 0x66717D, 0.75f);
        }
        if (!k.isEmpty()) {
            Component name = lesen(t.getString("n"));
            knopf(x + b - 38, y + 1, 18, 18, Zeichen.AUGE, ScreenStift.BLAU, false, true, t("pult.zeigen"), () -> zeigen(k, name));
            knopf(x + b - 19, y + 1, 18, 18, Zeichen.MENUE, ScreenStift.TEXT, false, true, t("pult.oeffnen"), () -> oeffnen(k));
        }
    }

    private void zeigen(String k, Component name) {
        ZentralenClient.zeigen(k, name);
        onClose();
    }

    private void oeffnen(String k) {
        ZentralenClient.rueckweg = menu.pos;
        CompoundTag t = new CompoundTag();
        t.putString("k", k);
        druecken("oeffnen", t);
    }

    private void auftraege(ListTag l) {
        ueberschrift(t("pult.auftraege"), 250, 137, 120);
        mulde(250, 148, 122, 84);
        if (l.isEmpty()) {
            s.mittig(t("pult.keine_auftraege"), 311, 186, ScreenStift.LEISE, 0.85f);
        }
        for (int i = 0; i < 4 && i < l.size(); i++) {
            CompoundTag a = l.getCompound(i);
            GenericStack w = GenericStack.readTag(minecraft.level.registryAccess(), a.getCompound("w"));
            if (w == null) {
                continue;
            }
            int y = 149 + i * 21;
            ware(w.what(), 253, y + 2);
            String n = mengeVon(w.what(), w.amount());
            s.rechtsbuendig(FormattedText.of(n), 369, y + 3, ScreenStift.LEISE, 0.85f);
            s.eingepasst(w.what().getDisplayName(), 272, y + 3, 95 - font.width(n), ScreenStift.TEXT, 0.85f);
            s.balken(272, y + 13, 97, 4, a.getInt("f") / 100.0, ScreenStift.BLAU);
            hinweis(251, y, 120, 20, w.what().getDisplayName(), Component.literal(n + "  ·  " + a.getInt("f") + " %").withStyle(ChatFormatting.GRAY));
        }
    }

    /** Stück, bei Flüssigkeiten Eimer. */
    static String mengeVon(AEKey k, long n) {
        return k instanceof AEFluidKey ? (n < 1000 ? n + " mB" : ScreenStift.menge(n / 1000) + " B") : ScreenStift.menge(n);
    }

    // ------------------------------------------------------------ Maschinen

    private void geraeteLesen() {
        String mit = geraetSuche + "|" + filter + "|" + halle;
        if (gelesen == menu.stand && gelesenMit.equals(mit)) {
            return;
        }
        gelesen = menu.stand;
        gelesenMit = mit;
        List<Geraet> l = new ArrayList<>();
        menu.listen.getOrDefault("geraete", java.util.Map.of()).forEach((k, t) -> l.add(new Geraet(k, bild(t.getInt("b")), t.getString("h"), t.getInt("s"), Zustand.values()[t.getInt("z")],
                t.getInt("f"), t.getString("m"), t.getBoolean("e"), t.getLong("l"))));
        l.sort(Comparator.<Geraet>comparingInt(g -> reihenfolge(g.halle)).thenComparing(g -> g.bild.getHoverName().getString()).thenComparing(Geraet::k));
        geraete = l;
    }

    private static int reihenfolge(String halle) {
        for (int i = 0; i < Inhalt.HALLEN.size(); i++) {
            if (Inhalt.HALLEN.get(i).id().equals(halle)) {
                return i;
            }
        }
        return Inhalt.HALLEN.size();
    }

    static int hallenfarbe(String h) {
        Inhalt.Halle x = Inhalt.halle(h);
        return x == null ? 0x8FA3B5 : x.farbe();
    }

    static Component hallenname(String h) {
        return h.equals("anlagen") ? t("pult.anlagen") : Component.translatable("halle.bunkerwerk." + h);
    }

    private boolean passt(Geraet g) {
        boolean z = switch (filter) {
            case 1 -> g.z == Zustand.LAEUFT;
            case 2 -> g.z == Zustand.BEREIT;
            case 3 -> g.z.stoerung();
            case 4 -> g.z == Zustand.AUS;
            default -> true;
        };
        String q = geraetSuche.toLowerCase(Locale.ROOT).trim();
        return z && (halle.isEmpty() || halle.equals(g.halle)) && (q.isEmpty() || g.bild.getHoverName().getString().toLowerCase(Locale.ROOT).contains(q)
                || lesen(g.meldung).getString().toLowerCase(Locale.ROOT).contains(q));
    }

    private void maschinen() {
        geraeteLesen();
        // Hallen links
        List<String> hallen = new ArrayList<>(List.of(""));
        Inhalt.HALLEN.forEach(h -> hallen.add(h.id()));
        hallen.add("anlagen");
        for (int i = 0; i < hallen.size(); i++) {
            String h = hallen.get(i);
            int y = 42 + i * 14;
            long n = geraete.stream().filter(g -> h.isEmpty() || g.halle.equals(h)).count();
            boolean an = halle.equals(h);
            s.rect(6, y, 94, 13, an ? ScreenStift.misch(akzent(), 0x101318, 0.5f) : ueber(6, y, 94, 13) ? 0x323B46 : ScreenStift.FLAECHE);
            s.rect(6, y, 3, 13, h.isEmpty() ? ScreenStift.TEXT : hallenfarbe(h));
            s.eingepasst(h.isEmpty() ? t("pult.alle") : hallenname(h), 13, y + 3, 68, n > 0 ? ScreenStift.TEXT : 0x66717D, 0.9f);
            s.rechtsbuendig(FormattedText.of(String.valueOf(n)), 97, y + 3, ScreenStift.LEISE, 0.9f);
            feld(6, y, 94, 13, k -> {
                halle = h;
                rolleGeraete.oben = 0;
            }, null);
        }
        // Ganze Halle schalten
        boolean geht = !halle.isEmpty() && geraete.stream().anyMatch(g -> g.halle.equals(halle));
        s.eingepasst(geht ? hallenname(halle) : t("pult.halle_schalten"), 7, 198, 92, ScreenStift.LEISE, 0.85f);
        for (int i = 0; i < 2; i++) {
            boolean an = i == 0;
            knopf(6 + i * 48, 208, 46, 16, t(an ? "pult.alle_an" : "pult.alle_aus"), false, geht, geht ? null : t("pult.halle_waehlen"), () -> {
                CompoundTag t = new CompoundTag();
                t.putString("h", halle);
                t.putBoolean("an", an);
                druecken("halle", t);
            });
        }
        // Suche und Zustand
        mulde(104, 42, 138, 14);
        zeichen(Zeichen.LUPE, 106, 43, ScreenStift.LEISE);
        String[] name = {"alle", "zahl.laufen", "zahl.bereit", "zahl.stoerung", "zahl.aus"};
        int[] farbe = {ScreenStift.TEXT, ScreenStift.GRUEN, ScreenStift.LEISE, ScreenStift.GELB, 0x66717D};
        for (int i = 0; i < 5; i++) {
            int f = i;
            int x = 246 + i * 26;
            knopf(x, 42, 24, 14, Component.empty(), filter == i, true, t("pult." + name[i]), () -> {
                filter = f;
                rolleGeraete.oben = 0;
            });
            if (i == 0) {
                s.mittig(t("pult.filter_alle"), x + 12, 46, ScreenStift.TEXT, 0.75f);
            } else {
                s.rect(x + 9, 46, 6, 6, farbe[i]);
            }
        }
        List<Geraet> l = geraete.stream().filter(this::passt).toList();
        mulde(104, 59, 270, 173);
        int oben = rollen(rolleGeraete, 105, 60, 268, 19, 9, l.size());
        int b = l.size() > 9 ? 262 : 268;
        for (int i = 0; i < 9 && oben + i < l.size(); i++) {
            geraet(l.get(oben + i), 105, 60 + i * 19, b);
        }
        if (l.isEmpty()) {
            s.mittig(t(geraete.isEmpty() ? "pult.keine_maschinen" : "menue.nichts"), 239, 140, ScreenStift.LEISE, 1);
        }
    }

    private void geraet(Geraet g, int x, int y, int b) {
        boolean heiss = ueber(x, y, b, 19);
        if (heiss) {
            s.rect(x, y, b, 19, 0x20262D);
        }
        s.rect(x, y + 18, b, 1, 0x1D2228);
        s.rect(x, y, 2, 18, hallenfarbe(g.halle));
        s.item(g.bild, x + 4, y + 1, 16);
        Component name = g.bild.getHoverName();
        s.eingepasst(name, x + 23, y + 1.5f, 92, g.ein ? ScreenStift.TEXT : 0x66717D, 1);
        if (g.stufe > 0) {
            for (int i = 0; i < 5; i++) {
                s.rect(x + 23 + i * 5, y + 12, 4, 3, i < g.stufe ? Stufe.farbe(g.stufe) : 0x2B323A);
            }
        }
        int f = ScreenStift.farbe(g.z);
        Component m = lesen(g.meldung);
        s.eingepasst(m.getString().isEmpty() ? g.z.text() : m, x + 119, y + 2, b - 119 - 60, g.z == Zustand.LAEUFT ? ScreenStift.TEXT : ScreenStift.lesbar(f), 0.85f);
        s.balken(x + 119, y + 12, b - 119 - 62, 3, g.z == Zustand.LAEUFT ? g.f / 20.0 : 0, f);
        if (g.z != Zustand.LAEUFT) {
            s.rect(x + 119, y + 12, 6, 3, f);
        }
        feld(x, y, b - 58, 18, null, () -> {
            List<Component> h = new ArrayList<>(List.of(name, hallenname(g.halle).copy().withColor(ScreenStift.lesbar(hallenfarbe(g.halle))), Component.empty().append(g.z.text()).withColor(ScreenStift.lesbar(f))));
            if (!m.getString().isEmpty() && !m.getString().equals(g.z.text().getString())) {
                h.add(Component.empty().append(m).withStyle(ChatFormatting.GRAY));
            }
            if (g.stufe > 0) {
                h.add(Component.translatable("text.bunkerwerk.stufe", g.stufe, Stufe.gleichzeitig(g.stufe)).withStyle(ChatFormatting.GRAY));
            }
            if (g.leistung != 0) {
                h.add(Component.literal((g.leistung > 0 ? "+" : "") + ScreenStift.genau(g.leistung) + " FE/t").withStyle(ChatFormatting.GOLD));
            }
            return h;
        });
        int kx = x + b - 57;
        knopf(kx, y, 18, 18, Zeichen.AN, g.ein ? ScreenStift.GRUEN : ScreenStift.ROT, false, true, t(g.ein ? "menue.ausschalten" : "menue.einschalten"), () -> {
            CompoundTag t = new CompoundTag();
            t.putString("k", g.k);
            druecken("ein", t);
        });
        knopf(kx + 19, y, 18, 18, Zeichen.AUGE, ScreenStift.BLAU, false, true, t("pult.zeigen"), () -> zeigen(g.k, name));
        knopf(kx + 38, y, 18, 18, Zeichen.MENUE, ScreenStift.TEXT, false, true, t("pult.oeffnen"), () -> oeffnen(g.k));
    }

    // ------------------------------------------------------------ Vorrat

    private void vorratLesen() {
        if (vorratVon == menu.daten) {
            return;
        }
        vorratVon = menu.daten;
        var r = minecraft.level.registryAccess();
        List<Posten> l = new ArrayList<>();
        for (Tag e : menu.daten.getList("vorrat", Tag.TAG_COMPOUND)) {
            CompoundTag t = (CompoundTag) e;
            AEKey k = AEKey.fromTagGeneric(r, t.getCompound("was"));
            if (k != null) {
                List<GenericStack> f = new ArrayList<>();
                t.getList("fehlt", Tag.TAG_COMPOUND).forEach(x -> f.add(GenericStack.readTag(r, (CompoundTag) x)));
                l.add(new Posten(k, t.getLong("soll"), t.getBoolean("einmal"), Vorrat.Stand.values()[t.getInt("stand")], t.getLong("da"), t.getLong("unterwegs"), f));
            }
        }
        vorrat = l;
    }

    private void lagerLesen() {
        if (gelesen == menu.stand && gelesenMit.equals("lager|" + lagerSuche)) {
            return;
        }
        gelesen = menu.stand;
        gelesenMit = "lager|" + lagerSuche;
        String q = lagerSuche.toLowerCase(Locale.ROOT).trim();
        List<Lagerware> l = new ArrayList<>();
        for (CompoundTag t : menu.listen.getOrDefault("lager", java.util.Map.of()).values()) {
            AEKey k = AEKey.fromTagGeneric(minecraft.level.registryAccess(), t.getCompound("w"));
            if (k != null && (q.isEmpty() || k.getDisplayName().getString().toLowerCase(Locale.ROOT).contains(q))) {
                l.add(new Lagerware(k, t.getLong("n"), t.getBoolean("her"), k.getDisplayName().getString()));
            }
        }
        l.sort(Comparator.<Lagerware>comparingLong(w -> -w.n / w.was.getAmountPerUnit()).thenComparing(w -> w.name, String.CASE_INSENSITIVE_ORDER));
        lager = l;
    }

    /** Wählt eine Ware aus. Ist sie neu, steht ein Vorschlag im Feld, gespeichert wird erst mit dem Knopf. */
    public void waehlen(@Nullable AEKey k) {
        if (k == null || menu.reiter != PultMenu.VORRAT) {
            return;
        }
        gewaehlt = k;
        vorratLesen();
        Posten p = posten(k);
        long soll = p != null ? p.soll / k.getAmountPerUnit() : k instanceof AEItemKey i ? i.getMaxStackSize() : 16;
        menge.setVisible(true);
        menge.setValue(String.valueOf(soll));
        setFocused(menge);
        menge.setFocused(true);
    }

    @Nullable
    private Posten posten(AEKey k) {
        return vorrat.stream().filter(p -> p.was.equals(k)).findFirst().orElse(null);
    }

    private long eingabe() {
        return menge.getValue().isEmpty() ? 0 : Long.parseLong(menge.getValue());
    }

    private void speichern(long stueck) {
        CompoundTag t = new CompoundTag();
        t.put("was", gewaehlt.toTagGeneric(minecraft.level.registryAccess()));
        t.putLong("soll", stueck * gewaehlt.getAmountPerUnit());
        druecken("vorrat", t);
        gewaehlt = null;
        menge.setVisible(false);
        menge.setFocused(false);
        setFocused(null);
    }

    @Override
    protected void eingabe(EditBox e) {
        if (e == menge && gewaehlt != null) {
            klicken();
            speichern(eingabe());
        }
    }

    /** Fläche, auf die man aus JEI ziehen kann. */
    public List<Rect2i> ziele() {
        return menu.reiter == PultMenu.VORRAT && menu.daten.getBoolean("netz") ? List.of(new Rect2i(leftPos + 6, topPos + 54, 226, 98), new Rect2i(leftPos + 178, topPos + 158, 194, 74)) : List.of();
    }

    private void vorrat(CompoundTag d) {
        vorratLesen();
        lagerLesen();
        ueberschrift(t("pult.immer"), 8, 43, 140);
        if (d.getInt("cpus") == 0) {
            s.rechtsbuendig(t("pult.keine_cpu"), 230, 43, ScreenStift.ROT, 0.85f);
        }
        mulde(6, 54, 226, 98);
        int oben = rollen(rolleVorrat, 7, 55, 224, 24, 4, vorrat.size());
        int b = vorrat.size() > 4 ? 218 : 224;
        for (int i = 0; i < 4 && oben + i < vorrat.size(); i++) {
            postenzeile(vorrat.get(oben + i), 7, 55 + i * 24, b);
        }
        if (vorrat.isEmpty()) {
            s.mittig(t("pult.vorrat_leer"), 119, 90, ScreenStift.TEXT, 1);
            s.mittig(t("pult.vorrat_leer.hilfe"), 119, 103, ScreenStift.LEISE, 0.75f);
        }
        // Netzbestand
        mulde(236, 42, 138, 14);
        zeichen(Zeichen.LUPE, 238, 43, ScreenStift.LEISE);
        mulde(236, 59, 138, 93);
        int spalten = 7;
        int zeilen = (lager.size() + spalten - 1) / spalten;
        int o = rollen(rolleLager, 237, 60, 136, 18, 5, zeilen);
        for (int i = 0; i < 5 * spalten && o * spalten + i < lager.size(); i++) {
            Lagerware w = lager.get(o * spalten + i);
            int x = 239 + i % spalten * 18;
            int y = 61 + i / spalten * 18;
            if (w.was.equals(gewaehlt)) {
                s.rect(x - 1, y - 1, 18, 18, akzent());
            } else if (ueber(x - 1, y - 1, 18, 18)) {
                s.rect(x - 1, y - 1, 18, 18, 0x3A4450);
            }
            ware(w.was, x, y);
            if (w.n > 0) {
                anzahl(w.was instanceof AEFluidKey ? ScreenStift.menge(w.n / 1000) : ScreenStift.menge(w.n), x, y, 0xFFFFFF);
            } else {
                anzahl("+", x, y, ScreenStift.BLAU);
            }
            feld(x - 1, y - 1, 18, 18, k -> waehlen(w.was), () -> List.of(w.was.getDisplayName(), t("pult.im_lager", mengeVon(w.was, w.n)).withStyle(ChatFormatting.GRAY),
                    t(w.her ? "pult.herstellbar" : "pult.nicht_herstellbar").withStyle(w.her ? ChatFormatting.GREEN : ChatFormatting.DARK_GRAY)));
        }
        if (lager.isEmpty()) {
            s.mittig(t("menue.nichts"), 305, 100, ScreenStift.LEISE, 1);
        }
        bearbeiten();
    }

    private void postenzeile(Posten p, int x, int y, int b) {
        boolean heiss = ueber(x, y, b - 20, 24);
        s.rect(x, y, b, 23, p.was.equals(gewaehlt) ? ScreenStift.misch(akzent(), 0x101318, 0.6f) : heiss ? 0x20262D : ScreenStift.TIEF);
        s.rect(x, y + 23, b, 1, 0x232930);
        ware(p.was, x + 3, y + 3);
        Component name = p.was.getDisplayName();
        String zahl = mengeVon(p.was, p.da) + " / " + mengeVon(p.was, p.soll);
        s.rechtsbuendig(FormattedText.of(zahl), x + b - 23, y + 3, ScreenStift.TEXT, 1);
        s.eingepasst(name, x + 23, y + 3, b - 50 - font.width(zahl), ScreenStift.TEXT, 1);
        Component stand = t("vorrat." + p.stand.name().toLowerCase(Locale.ROOT), p.fehlt.isEmpty() ? "" : fehlt(p.fehlt.getFirst()), mengeVon(p.was, p.unterwegs));
        if (p.einmal) {
            stand = t("pult.einmal").append(stand);
        }
        s.eingepasst(stand, x + 23, y + 12.5f, 120, ScreenStift.lesbar(p.stand.farbe), 0.85f);
        s.balken(x + b - 73, y + 14, 50, 4, (double) p.da / p.soll, p.da >= p.soll ? ScreenStift.GRUEN : ScreenStift.GELB);
        Component standFertig = stand;
        feld(x, y, b - 20, 23, k -> waehlen(p.was), () -> {
            List<Component> l = new ArrayList<>(List.of(name, standFertig.copy().withColor(ScreenStift.lesbar(p.stand.farbe))));
            if (p.fehlt.size() > 1) {
                p.fehlt.forEach(f -> l.add(Component.literal(" ").append(fehlt(f)).withStyle(ChatFormatting.GRAY)));
            }
            l.add(t("pult.aendern").withStyle(ChatFormatting.DARK_GRAY));
            return l;
        });
        knopf(x + b - 19, y + 2, 18, 19, Zeichen.WEG, ScreenStift.ROT, false, true, t("pult.loeschen"), () -> {
            gewaehlt = p.was;
            speichern(0);
        });
    }

    private static Component fehlt(GenericStack f) {
        return Component.literal(f.what() instanceof AEFluidKey ? mengeVon(f.what(), f.amount()) + " " : ScreenStift.menge(f.amount()) + "× ").append(f.what().getDisplayName());
    }

    private void bearbeiten() {
        mulde(178, 158, 194, 74);
        if (gewaehlt == null) {
            for (int i = 0; i < 3; i++) {
                s.eingepasst(t("pult.anleitung." + (i + 1)), 186, 166 + i * 13, 180, ScreenStift.LEISE, 0.9f);
            }
            s.eingepasst(t("pult.anleitung.4"), 186, 211, 180, 0x66717D, 0.75f);
            return;
        }
        ware(gewaehlt, 184, 162);
        s.eingepasst(gewaehlt.getDisplayName(), 204, 166, 162, ScreenStift.TEXT, 1);
        s.eingepasst(t("pult.halte"), 184, 182, 46, ScreenStift.LEISE, 1);
        mulde(232, 178, 76, 14);
        s.text(t(gewaehlt instanceof AEFluidKey ? "pult.eimer" : "pult.stueck"), 312, 182, ScreenStift.LEISE, 0.9f);
        int[] plus = {-64, -10, -1, 1, 10, 64};
        for (int i = 0; i < 6; i++) {
            int n = plus[i];
            knopf(184 + i * 31, 195, 29, 14, Component.literal((n > 0 ? "+" : "") + n), false, true, null, () -> menge.setValue(String.valueOf(Math.max(0, eingabe() + (eingabe() == 1 && n > 1 ? n - 1 : n)))));
        }
        boolean da = posten(gewaehlt) != null;
        knopf(184, 213, 91, 15, t(da ? "pult.speichern" : "pult.hinzufuegen"), eingabe() > 0, eingabe() > 0, null, () -> speichern(eingabe()));
        knopf(278, 213, 91, 15, t("pult.abbrechen"), false, true, null, () -> {
            gewaehlt = null;
            menge.setVisible(false);
        });
    }

    /** Im Inventar wählt ein Klick nur aus, mit rechts den Inhalt eines Behälters. */
    @Override
    protected void slotClicked(@Nullable Slot f, int nr, int knopf, ClickType art) {
        if (f == null || !f.hasItem() || art != ClickType.PICKUP && art != ClickType.QUICK_MOVE) {
            return;
        }
        ItemStack i = f.getItem();
        klicken();
        var inhalt = FluidUtil.getFluidContained(i);
        waehlen(knopf == 1 && inhalt.isPresent() ? AEFluidKey.of(inhalt.get()) : AEItemKey.of(i));
    }

    // ------------------------------------------------------------ Hallen

    private void hallen(CompoundTag d) {
        vorratLesen();
        ListTag l = d.getList("hallen", Tag.TAG_COMPOUND);
        for (int i = 0; i < l.size() && i < 9; i++) {
            halle(l.getCompound(i), i, 6 + i % 3 * 123, 42 + i / 3 * 51);
        }
        // Das Tor
        mulde(6, 196, 367, 37);
        boolean offen = d.getBoolean("tor");
        zeichen(offen ? Zeichen.HAKEN : Zeichen.SCHLOSS, 12, 202, offen ? ScreenStift.GRUEN : ScreenStift.GELB);
        s.text(t("pult.tor"), 28, 204, ScreenStift.TEXT);
        s.rechtsbuendig(offen ? t("pult.offen") : t("pult.riegel", d.getInt("riegel"), 9), 366, 204, offen ? ScreenStift.GRUEN : ScreenStift.LEISE, 1);
        for (int i = 0; i < l.size() && i < 9; i++) {
            CompoundTag h = l.getCompound(i);
            boolean da = h.getBoolean("riegel");
            int x = 12 + i * 39 + i / 3;
            s.rect(x, 217, 37, 10, ScreenStift.SCHWARZ);
            s.rect(x + 1, 218, 35, 8, da ? hallenfarbe(h.getString("h")) : 0x232930);
            if (da) {
                s.rect(x + 1, 218, 35, 1, ScreenStift.misch(hallenfarbe(h.getString("h")), 0xFFFFFF, 0.4f));
            }
            hinweis(x, 217, 37, 10, Component.translatable("item.bunkerwerk.meister_" + h.getString("h")), t(da ? "pult.riegel_da" : "pult.riegel_fehlt").withStyle(ChatFormatting.GRAY));
        }
    }

    private void halle(CompoundTag t, int nr, int x, int y) {
        String h = t.getString("h");
        int f = hallenfarbe(h);
        boolean offen = t.getBoolean("offen");
        boolean dran = t.getBoolean("dran");
        s.rect(x, y, 121, 48, ScreenStift.SCHWARZ);
        s.rect(x + 1, y + 1, 119, 46, offen ? ScreenStift.misch(f, 0x14181D, 0.82f) : ScreenStift.TIEF);
        s.rect(x + 1, y + 1, 3, 46, dran || offen ? f : ScreenStift.misch(f, 0x14181D, 0.6f));
        s.eingepasst(Component.literal(nr + 1 + "  ").append(hallenname(h)), x + 9, y + 5, 92, dran || offen ? ScreenStift.TEXT : ScreenStift.LEISE, 1);
        zeichen(offen ? Zeichen.HAKEN : Zeichen.SCHLOSS, x + 106, y + 3, offen ? ScreenStift.GRUEN : dran ? ScreenStift.GELB : 0x66717D);
        if (offen) {
            s.text(t("pult.halle_offen"), x + 9, y + 20, ScreenStift.GRUEN, 0.9f);
            s.eingepasst(t(t.getBoolean("riegel") ? "pult.riegel_da" : "pult.riegel_fehlt"), x + 9, y + 32, 108, ScreenStift.LEISE, 0.85f);
            return;
        }
        ListTag w = t.getList("waren", Tag.TAG_COMPOUND);
        boolean herstellbar = false;
        boolean unterwegs = false;
        for (int i = 0; i < w.size() && i < 4; i++) {
            CompoundTag v = w.getCompound(i);
            ItemStack stapel = bild(v.getInt("b"));
            long fehlt = v.getLong("fehlt");
            long da = v.getLong("da");
            int vx = x + 8 + i * 19;
            s.item(stapel, vx, y + 17, 16);
            if (fehlt == 0) {
                zeichen(Zeichen.HAKEN, vx + 5, y + 23, ScreenStift.GRUEN);
            } else {
                anzahl(ScreenStift.menge(fehlt), vx, y + 17, da >= fehlt ? ScreenStift.GRUEN : 0xFFFFFF);
            }
            s.balken(vx, y + 36, 16, 3, 1 - (double) fehlt / v.getLong("soll"), ScreenStift.lesbar(f));
            Posten p = posten(AEItemKey.of(stapel));
            unterwegs |= p != null;
            herstellbar |= v.getBoolean("her") && fehlt > da;
            feld(vx, y + 17, 17, 23, null, () -> {
                List<Component> hin = new ArrayList<>(List.of(stapel.getHoverName(), t("pult.ware_fehlt", ScreenStift.genau(fehlt), ScreenStift.genau(v.getLong("soll"))).withStyle(ChatFormatting.GRAY),
                        t("pult.im_lager", ScreenStift.genau(da)).withStyle(da >= fehlt ? ChatFormatting.GREEN : ChatFormatting.GRAY)));
                if (fehlt > da) {
                    hin.add(p != null ? t("vorrat." + p.stand.name().toLowerCase(Locale.ROOT), p.fehlt.isEmpty() ? "" : fehlt(p.fehlt.getFirst()), mengeVon(p.was, p.unterwegs)).withColor(ScreenStift.lesbar(p.stand.farbe))
                            : t(v.getBoolean("her") ? "pult.herstellbar" : "pult.nicht_herstellbar").withStyle(v.getBoolean("her") ? ChatFormatting.GREEN : ChatFormatting.DARK_GRAY));
                }
                return hin;
            });
        }
        boolean geht = herstellbar && !unterwegs;
        knopf(x + 99, y + 18, 19, 20, Zeichen.WAGEN, unterwegs ? ScreenStift.BLAU : ScreenStift.TEXT, false, geht, t(unterwegs ? "pult.schon_bestellt" : geht ? "pult.bestellen" : "pult.nichts_zu_bestellen"), () -> {
            CompoundTag c = new CompoundTag();
            c.putString("h", h);
            druecken("bestellen", c);
        });
        if (!dran) {
            s.eingepasst(t("pult.noch_nicht"), x + 8, y + 40.5f, 110, 0x66717D, 0.65f);
        }
    }

    // ------------------------------------------------------------ Alarm

    private void alarm(CompoundTag d) {
        schalter(6, "chat", Zeichen.CHAT, d.getBoolean("chat"));
        schalter(191, "ton", Zeichen.TON, d.getBoolean("ton"));
        ueberschrift(t("pult.protokoll"), 8, 66, 200);
        ListTag l = d.getList("protokoll", Tag.TAG_COMPOUND);
        mulde(6, 77, 367, 155);
        int oben = rollen(rolleAlarm, 7, 78, 365, 19, 8, l.size());
        for (int i = 0; i < 8 && oben + i < l.size(); i++) {
            stoerung(l.getCompound(oben + i), 7, 78 + i * 19, l.size() > 8 ? 359 : 365, true);
        }
        if (l.isEmpty()) {
            zeichen(Zeichen.HAKEN, 184, 140, ScreenStift.GRUEN);
            s.mittig(t("pult.nie_etwas"), 190, 156, ScreenStift.LEISE, 1);
        }
    }

    private void schalter(int x, String was, Zeichen z, boolean an) {
        knopf(x, 43, 182, 18, Component.empty(), an, true, t("pult." + was + ".hilfe"), () -> {
            CompoundTag t = new CompoundTag();
            t.putBoolean("an", !an);
            druecken(was, t);
        });
        zeichen(z, x + 6, 46, an ? ScreenStift.GRUEN : ScreenStift.LEISE);
        s.eingepasst(t("pult." + was), x + 22, 48, 112, ScreenStift.TEXT, 1);
        s.rechtsbuendig(t(an ? "menue.ein" : "menue.aus"), x + 176, 48, an ? ScreenStift.GRUEN : ScreenStift.LEISE, 1);
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (menge != null) {
            menge.setVisible(gewaehlt != null);
        }
    }

    @Override
    public boolean keyPressed(int taste, int code, int dazu) {
        // Mit Strg+Tab durch die Reiter
        if (taste == org.lwjgl.glfw.GLFW.GLFW_KEY_TAB && Screen.hasControlDown()) {
            reiter(Math.floorMod(menu.reiter + (Screen.hasShiftDown() ? -1 : 1), REITER.length));
            return true;
        }
        return super.keyPressed(taste, code, dazu);
    }
}
