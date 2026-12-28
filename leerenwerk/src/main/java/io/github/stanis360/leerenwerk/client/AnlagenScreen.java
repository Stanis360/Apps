package io.github.stanis360.leerenwerk.client;

import io.github.stanis360.leerenwerk.Register;
import io.github.stanis360.leerenwerk.anlage.AkkuBE;
import io.github.stanis360.leerenwerk.anlage.AnlagenBE;
import io.github.stanis360.leerenwerk.anlage.AnlagenMenu;
import io.github.stanis360.leerenwerk.anlage.Bohrplan;
import io.github.stanis360.leerenwerk.anlage.LeerenbohrerBE;
import io.github.stanis360.leerenwerk.anlage.MagnetkranBE;
import io.github.stanis360.leerenwerk.anlage.NebelfaengerBE;
import io.github.stanis360.leerenwerk.anlage.SchwungradBE;
import io.github.stanis360.leerenwerk.anlage.SpiegelturmBE;
import io.github.stanis360.leerenwerk.anlage.TankBE;
import io.github.stanis360.leerenwerk.anlage.VerbrennerBE;
import io.github.stanis360.leerenwerk.anlage.WeltmaschineBE;
import io.github.stanis360.leerenwerk.kraftwerk.ErdwaermeBE;
import io.github.stanis360.leerenwerk.kraftwerk.LeerenkraftwerkBE;
import io.github.stanis360.leerenwerk.kraftwerk.Leerenwert;
import io.github.stanis360.leerenwerk.maschine.Seite;
import io.github.stanis360.leerenwerk.versand.Auftragsliste;
import io.github.stanis360.leerenwerk.versand.SternenherzBE;
import io.github.stanis360.leerenwerk.versand.VersandrampeBE;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.fluids.FluidStack;

/** Arbeit und Seiten: das Menü aller Anlagen. Was unter Arbeit steht, hängt von der Anlage ab. */
public final class AnlagenScreen extends GrossScreen<AnlagenMenu> {
    private static final int[] ERDE = {0xFF9A8F86, 0xFF6F7F96, 0xFF4F6A78, 0xFF3C4A63, 0xFF3A2A5C};
    private static final int[] VORRAT = {0, 1, 64, 1024, 16384, 262144, WeltmaschineBE.OHNE_ENDE};
    private static int zuletztReiter;

    private final AnlagenBE be;

    public AnlagenScreen(AnlagenMenu menu, Inventory inv, Component titel) {
        super(menu, inv, titel, 228, 222);
        be = menu.anlage();
        menu.reiter = zuletztReiter < reiter().length ? zuletztReiter : AnlagenMenu.ARBEIT;
    }

    private static MutableComponent t(String schluessel, Object... werte) {
        return Component.translatable("leerenwerk." + schluessel, werte);
    }

    private static Component grau(String schluessel, Object... werte) {
        return t(schluessel, werte).withStyle(ChatFormatting.GRAY);
    }

    private String[] reiter() {
        return be instanceof LeerenkraftwerkBE ? new String[] {"reiter.arbeit", "reiter.seiten", "reiter.filter"} : new String[] {"reiter.arbeit", "reiter.seiten"};
    }

    @Override
    protected void hinterReiter(GuiGraphics g) {
        String[] namen = reiter();
        int x = leftPos + 6;
        for (int i = 0; i < namen.length; i++) {
            String s = t(namen[i]).getString();
            int w = font.width(s) + 12;
            boolean an = menu.reiter == i;
            int y = topPos - (an ? 15 : 13);
            Farben.platte(g, x, y, w, 20);
            g.drawString(font, s, x + 6, y + 5, an ? Farben.BLAU : Farben.LEISE, false);
            int j = i;
            flaechen.add(new Flaeche(x, y, w, topPos - y, b -> {
                menu.reiter = j;
                zuletztReiter = j;
            }));
            x += w + 2;
        }
    }

    @Override
    protected void zeichnen(GuiGraphics g, float teil) {
        CompoundTag z = menu.zustand;
        int stufe = Math.max(1, z.getInt("stufe"));
        for (int i = 0; i < 5; i++) {
            int x = leftPos + imageWidth - 52 + i * 9;
            g.fill(x, topPos + 8, x + 7, topPos + 14, i < stufe ? Farben.BLAU : Farben.FUGE);
        }
        hinweis(leftPos + imageWidth - 52, topPos + 6, 46, 10, t("anlage.stufe", stufe), grau("stufe.hinweis"));
        g.fill(leftPos + 8, topPos + 133, leftPos + imageWidth - 8, topPos + 134, Farben.FUGE);
        if (!z.contains("lage")) {
            return;
        }
        if (menu.reiter == AnlagenMenu.SEITEN) {
            seiten(g, z);
            return;
        }
        if (menu.reiter == AnlagenMenu.FILTER) {
            filter(g, z);
            return;
        }
        HolderLookup.Provider reg = minecraft.level.registryAccess();
        switch (be) {
            case LeerenbohrerBE b -> bohrer(g, z);
            case MagnetkranBE b -> kran(g, z, teil);
            case NebelfaengerBE b -> nebel(g, z, reg);
            case SchwungradBE b -> schwungrad(g, z);
            case SpiegelturmBE b -> turm(g, z);
            case VerbrennerBE b -> verbrenner(g, z, reg);
            case AkkuBE b -> akku(g, z);
            case TankBE b -> tank(g, z, reg);
            case WeltmaschineBE b -> welt(g, z);
            case ErdwaermeBE b -> erdwaerme(g, z, reg);
            case LeerenkraftwerkBE b -> leere(g, z, reg);
            case VersandrampeBE b -> versand(g, z);
            case SternenherzBE b -> {
                text(g, t("herz.text"), 60, 40, Farben.ORANGE, 150);
                text(g, t("herz.hinweis"), 9, 56, Farben.LEISE, 210);
            }
            default -> { }
        }
        lage(g, z);
    }

    private void lage(GuiGraphics g, CompoundTag z) {
        String l = z.getString("lage");
        int farbe = switch (l) {
            case "laeuft", "bereit" -> Farben.GRUEN;
            case "auswahl", "ware", "anwaermen", "wenigwasser", "futter", "schluckt", "auslauf", "ohnestrom", "restwaerme", "stromvoll", "wartet", "leer", "nacht" -> Farben.ORANGE;
            default -> Farben.ROT;
        };
        g.fill(leftPos + 9, topPos + 107, leftPos + 14, topPos + 112, farbe);
        Component text = t("anlage.lage." + l);
        text(g, text, 18, 106, Farben.TEXT, 202);
        hinweis(leftPos + 9, topPos + 104, 210, 11, text);
    }

    private void unten(GuiGraphics g, Component text, int farbe) {
        text(g, text, 18, 119, farbe, 202);
        hinweis(leftPos + 9, topPos + 117, 210, 11, text);
    }

    private void netz(GuiGraphics g, CompoundTag z) {
        boolean an = z.getBoolean("netz");
        unten(g, t(an ? z.getBoolean("insNetz") ? "anlage.netz.an" : "anlage.netz.zu" : "anlage.netz.aus"), an ? Farben.BLAU : Farben.LEISE);
    }

    private void strom(GuiGraphics g, CompoundTag z) {
        strom(g, 8, 23, 11, 78, z.getLong("strom"), z.getLong("stromMax"));
    }

    /** Beschriftete Zeile: links leise, rechts der Wert. */
    private void zeile(GuiGraphics g, int x, int y, int w, Component name, String wert, int farbe) {
        int breit = font.width(wert);
        text(g, name, x, y, Farben.LEISE, w - breit - 4);
        g.drawString(font, wert, leftPos + x + w - breit, topPos + y, farbe, false);
    }

    private void liegend(GuiGraphics g, int x, int y, int w, int h, double anteil, int farbe) {
        x += leftPos;
        y += topPos;
        Farben.feld(g, x, y, w, h);
        g.fill(x + 1, y + 1, x + 1 + (int) Math.round((w - 2) * Math.clamp(anteil, 0, 1)), y + h - 1, farbe);
    }

    private static List<Component> chancenText(Map<Item, Double> chancen, int hoechstens) {
        List<Component> aus = new ArrayList<>();
        chancen.entrySet().stream().sorted(Map.Entry.<Item, Double>comparingByValue().reversed()).limit(hoechstens).forEach(e -> aus.add(
                Component.literal(String.format(Locale.GERMAN, "%5.1f %%  ", e.getValue() * 100)).withStyle(ChatFormatting.AQUA).append(e.getKey().getDescription().copy().withStyle(ChatFormatting.WHITE))));
        return aus;
    }

    // ------------------------------------------------------------ Versandrampe

    private void versand(GuiGraphics g, CompoundTag z) {
        int erledigt = z.getInt("erledigt");
        int rang = Auftragsliste.rang(erledigt);
        passend(g, t("versand.rang", rang, t("versand.rang." + rang)), 9, 20, 108);
        liegend(g, 9, 30, 108, 5, rang == Auftragsliste.RAENGE ? 1 : (erledigt % Auftragsliste.JE_RANG) / (double) Auftragsliste.JE_RANG, 0xFFE7B33A);
        hinweis(leftPos + 9, topPos + 19, 108, 17, t("versand.rang.hinweis", erledigt));
        knopf(g, 120, 20, 60, 14, t("versand.inventar").getString(), false, b -> senden("inventar", "", 0), t("versand.inventar"), grau("versand.inventar.hinweis"));
        var liste = z.getList("plaetze", net.minecraft.nbt.Tag.TAG_COMPOUND);
        for (int i = 0; i < liste.size(); i++) {
            CompoundTag c = liste.getCompound(i);
            Auftragsliste.Auftrag a = Auftragsliste.von(c.getString("id"));
            if (a != null) {
                auftrag(g, c, a, i, 38 + i * 22);
            }
        }
        unten(g, t(z.getBoolean("netz") ? "anlage.netz.an" : "anlage.netz.aus"), z.getBoolean("netz") ? Farben.BLAU : Farben.LEISE);
        strom(g, 214, 106, 6, 24, z.getLong("strom"), z.getLong("stromMax"));
    }

    private void auftrag(GuiGraphics g, CompoundTag c, Auftragsliste.Auftrag a, int i, int y) {
        int rang = c.getInt("rang");
        boolean an = c.getBoolean("an");
        Farben.feld(g, leftPos + 8, topPos + y, 212, 21);
        g.fill(leftPos + 9, topPos + y + 1, leftPos + 11, topPos + y + 20, an ? Farben.GRUEN : Farben.FUGE);
        Component name = t("auftrag." + a.id());
        int siegel = Auftragsliste.siegel(a, rang);
        passend(g, name, 14, y + 2, 103);
        g.drawString(font, "\u2605 " + siegel, leftPos + 14, topPos + y + 11, 0xFFB07A10, false);
        hinweis(leftPos + 12, topPos + y, 104, 21, name, t("versand.siegel", siegel).withStyle(ChatFormatting.GOLD));
        int[] da = c.getIntArray("da");
        for (int k = 0; k < a.posten().size(); k++) {
            int soll = Auftragsliste.menge(a.posten().get(k), rang);
            int ist = k < da.length ? da[k] : 0;
            int x = 120 + k * 20;
            ItemStack s = new ItemStack(a.posten().get(k).item());
            g.renderFakeItem(s, leftPos + x, topPos + y + 1);
            klein(g, ist >= soll ? "\u2714" : Farben.kurz(soll - ist), leftPos + x + 17, topPos + y + 17);
            g.fill(leftPos + x, topPos + y + 18, leftPos + x + 16, topPos + y + 20, Farben.RAND);
            g.fill(leftPos + x, topPos + y + 18, leftPos + x + (int) (16L * ist / soll), topPos + y + 20, Farben.GRUEN);
            hinweis(leftPos + x, topPos + y, 17, 21, s.getHoverName(), grau("versand.stand", zahl(ist), zahl(soll)), grau("versand.fehlt", zahl(soll - ist)));
        }
        knopf(g, 182, y + 1, 22, 19, t(an ? "versand.an" : "versand.aus").getString(), an, b -> senden("liefern", "", i), t("versand.liefern"), grau("versand.liefern.hinweis"));
        int pause = c.getInt("pause");
        knopf(g, 205, y + 1, 14, 19, pause > 0 ? "-" : "\u21bb", false, b -> senden("tauschen", "", i), t("versand.tauschen"), pause > 0 ? grau("versand.pause", (pause + 19) / 20) : grau("versand.tauschen.hinweis"));
    }

    /** Eine Zeile, die lieber kleiner wird, als abgeschnitten zu werden. */
    private void passend(GuiGraphics g, Component c, int x, int y, int breite) {
        float s = Math.max(0.6f, Math.min(1, breite / (float) font.width(c)));
        g.pose().pushPose();
        g.pose().translate(leftPos + x, topPos + y + 4 * (1 - s), 0);
        g.pose().scale(s, s, 1);
        g.drawString(font, c, 0, 0, Farben.TEXT, false);
        g.pose().popPose();
    }

    private static String zahl(int n) {
        return String.format(Locale.GERMAN, "%,d", n);
    }

    // ------------------------------------------------------------ Leerenbohrer und Magnetkran

    private void bohrer(GuiGraphics g, CompoundTag z) {
        strom(g, z);
        LeerenbohrerBE b = (LeerenbohrerBE) be;
        List<Bohrplan.Schicht> schichten = Bohrplan.schichten();
        int gestaenge = z.getInt("gestaenge");
        int hoechstens = z.getInt("hoechstens");
        float tiefe = z.getFloat("tiefe");
        int jetzt = Bohrplan.schicht(tiefe);
        int x = leftPos + 24;
        int y = topPos + 23;
        Farben.feld(g, x - 1, y - 1, 84, 79);
        List<Component> tipp = null;
        for (int i = 0; i < 5; i++) {
            int sy = y + i * 15 + (i > 0 ? 2 : 0);
            int h = i == 0 ? 17 : 15;
            boolean geht = schichten.get(i).tiefe() <= gestaenge;
            boolean gewaehlt = z.getInt("ziel") == i;
            boolean maus = ueber(x, sy, 82, h);
            g.fill(x, sy, x + 82, sy + h, geht ? ERDE[i] : mischen(ERDE[i], 0xFFB4BEC6));
            if (maus) {
                g.fill(x, sy, x + 82, sy + h, 0x30FFFFFF);
            }
            g.fill(x, sy + h - 1, x + 82, sy + h, 0x40000000);
            g.drawString(font, Farben.kuerzen(font, t("schicht." + (i + 1)).getString(), 66), x + 14, sy + 4, geht ? 0xFFFFFFFF : 0xFFE4E9ED, false);
            if (gewaehlt) {
                g.renderOutline(x, sy, 82, h, 0xFF62D8F0);
            }
            if (maus) {
                tipp = new ArrayList<>();
                tipp.add(t("schicht." + (i + 1)));
                tipp.add(grau("bohrer.ab", schichten.get(i).tiefe()));
                Item f = b.filter.getStackInSlot(0).getItem();
                tipp.addAll(chancenText(Bohrplan.chancen(i, f), 12));
                tipp.add(geht ? grau(gewaehlt ? "bohrer.gewaehlt" : "bohrer.waehlen") : t(schichten.get(i).tiefe() > hoechstens ? "bohrer.ausbau" : "bohrer.fehlt", schichten.get(i).tiefe() - gestaenge).withStyle(ChatFormatting.GOLD));
            }
            int j = i;
            flaechen.add(new Flaeche(x, sy, 82, h, k -> senden("schicht", "", j)));
        }
        // Bohrgestänge und Kopf, innerhalb der Schicht nach der echten Tiefe
        int von = schichten.get(jetzt).tiefe();
        int bis = jetzt < 4 ? schichten.get(jetzt + 1).tiefe() : 256;
        int kopf = (int) (jetzt * 15 + (jetzt > 0 ? 2 : 0) + 3 + 9 * Math.clamp((tiefe - von) / (bis - von), 0, 1));
        g.fill(x + 4, y, x + 8, y + kopf, 0xFFD5DDE3);
        for (int i = (int) (System.currentTimeMillis() / 120 % 4); i < kopf; i += 4) {
            g.fill(x + 4, y + i, x + 8, y + i + 1, z.getString("lage").equals("laeuft") ? 0xFF7C8B97 : 0xFFB4C0CA);
        }
        g.fill(x + 2, y + kopf, x + 10, y + kopf + 2, Farben.ORANGE);
        g.fill(x + 4, y + kopf + 2, x + 8, y + kopf + 4, Farben.ORANGE);
        if (tipp != null) {
            hinweis = tipp;
        }
        // Mehr Sorten als auf ein Blatt passen
        boolean mehr = false;
        for (int i = 18; i < b.raus.getSlots(); i++) {
            mehr |= !b.raus.getStackInSlot(i).isEmpty();
        }
        if (mehr || menu.blatt > 0) {
            knopf(g, 188, 104, 34, 12, (menu.blatt + 1) + " / 2", menu.blatt > 0, k -> menu.blatt = 1 - menu.blatt, t("bohrer.blatt"));
        }
        geist(g, 114, 84, new ItemStack(Register.item("bohrgestaenge")), b.rein.getStackInSlot(0).isEmpty(), t("bohrer.gestaenge"), grau("bohrer.gestaenge.hinweis", gestaenge, hoechstens));
        geist(g, 132, 84, new ItemStack(Items.RAW_IRON), b.filter.getStackInSlot(0).isEmpty(), t("bohrer.filter"), grau("bohrer.filter.hinweis"));
        unten(g, t("bohrer.werte", gestaenge, hoechstens, Farben.kurz(Math.round(z.getFloat("jeMinute"))), Farben.kurz(z.getLong("fe"))), Farben.LEISE);
    }

    private static int mischen(int a, int b) {
        int c = 0xFF000000;
        for (int i = 0; i < 24; i += 8) {
            c |= ((a >> i & 255) + 2 * (b >> i & 255)) / 3 << i;
        }
        return c;
    }

    private void kran(GuiGraphics g, CompoundTag z, float teil) {
        strom(g, z);
        int x = leftPos + 24;
        int y = topPos + 23;
        Farben.feld(g, x - 1, y - 1, 84, 79);
        g.fillGradient(x, y, x + 82, y + 77, 0xFF1C2140, 0xFF0A0714);
        for (int i = 0; i < 26; i++) {
            g.fill(x + i * 37 % 81, y + i * 23 % 76, x + i * 37 % 81 + 1, y + i * 23 % 76 + 1, 0x90FFFFFF);
        }
        boolean an = z.getString("lage").equals("laeuft");
        float zeit = (minecraft.level.getGameTime() % 100000 + teil) / 20;
        ItemStack[] treibt = {new ItemStack(Register.item("schrott")), new ItemStack(Register.item("wrackteil")), new ItemStack(Register.item("altelektronik"))};
        for (int i = 0; i < 3; i++) {
            g.renderFakeItem(treibt[i], x + 4 + (int) ((zeit * (3 + i) + i * 27) % 62), y + 34 + i * 13);
        }
        int seil = an ? (int) (20 + 14 * Math.sin(zeit * 1.5)) : 8;
        g.fill(x + 40, y, x + 42, y + seil, 0xFFB4C0CA);
        g.fill(x + 34, y + seil, x + 48, y + seil + 5, Farben.ROT);
        g.fill(x + 34, y + seil + 5, x + 38, y + seil + 9, 0xFFE9EEF2);
        g.fill(x + 44, y + seil + 5, x + 48, y + seil + 9, 0xFFE9EEF2);
        if (ueber(x, y, 82, 77)) {
            List<Component> tipp = new ArrayList<>(List.of(t("kran.funde")));
            tipp.addAll(chancenText(Bohrplan.kranChancen(), 20));
            hinweis = tipp;
        }
        liegend(g, 114, 88, 30, 7, z.getFloat("fortschritt"), Farben.BLAU);
        unten(g, t("kran.werte", Farben.kurz(Math.round(z.getFloat("jeMinute"))), Farben.kurz(z.getLong("fe"))), Farben.LEISE);
    }

    // ------------------------------------------------------------ Nebelfänger, Tank, Akku

    private void nebel(GuiGraphics g, CompoundTag z, HolderLookup.Provider reg) {
        strom(g, z);
        for (int i = 0; i < 2; i++) {
            int j = i + 3;
            tank(g, 26 + i * 24, 23, 20, 78, FluidStack.parseOptional(reg, z.getCompound("aus").getCompound("t" + i)), Math.max(1, z.getInt("tank")), () -> senden("leeren", "", j));
        }
        int anteil = z.getInt("anteil");
        text(g, t("nebel.anteil"), 80, 24, Farben.TEXT, 140);
        for (int i = 0; i < 5; i++) {
            int wert = i * 25;
            knopf(g, 79 + i * 28, 36, 28, 13, wert + "%", anteil == wert, b -> senden("anteil", "", wert), t("nebel.anteil"), grau("nebel.anteil.hinweis"));
        }
        long fang = z.getInt("fang");
        boolean strom = z.getString("lage").equals("laeuft");
        long mit = strom ? Math.round(2 * fang * z.getFloat("tempo")) : 0;
        zeile(g, 80, 56, 138, t("nebel.wasser"), Farben.kurz(strom ? mit * (100 - anteil) / 100 : fang) + " mB/s", Farben.BLAU);
        zeile(g, 80, 67, 138, t("nebel.nebel"), Farben.kurz(mit * anteil / 100) + " mB/s", 0xFF6E55C8);
        text(g, t("module"), 104, 88, Farben.LEISE, 44);
        netz(g, z);
    }

    private void tank(GuiGraphics g, CompoundTag z, HolderLookup.Provider reg) {
        FluidStack f = FluidStack.parseOptional(reg, z.getCompound("ein").getCompound("t0"));
        int platz = Math.max(1, z.getInt("tank"));
        tank(g, 9, 23, 74, 78, f, platz, () -> senden("leeren", "", 0));
        text(g, f.isEmpty() ? t("tank.leer") : f.getHoverName(), 92, 26, Farben.TEXT, 126);
        zeile(g, 92, 42, 126, t("anlage.inhalt"), Farben.kurz(f.getAmount()) + " mB", Farben.TEXT);
        zeile(g, 92, 53, 126, t("anlage.platz"), Farben.kurz(platz) + " mB", Farben.TEXT);
        zeile(g, 92, 64, 126, t("anlage.fuellung"), prozent((double) f.getAmount() / platz), Farben.BLAU);
        netz(g, z);
    }

    private static String prozent(double d) {
        return String.format(Locale.GERMAN, d < 0.1 && d > 0 ? "%.2f %%" : "%.0f %%", d * 100);
    }

    private void akku(GuiGraphics g, CompoundTag z) {
        long da = z.getLong("strom");
        long platz = Math.max(1, z.getLong("stromMax"));
        // Zehn Zellen, die sich nacheinander füllen
        double voll = 10.0 * da / platz;
        for (int i = 0; i < 10; i++) {
            int x = 9 + i % 2 * 37;
            int y = 87 - i / 2 * 16;
            liegend(g, x, y, 35, 14, voll - i, Farben.ORANGE);
        }
        hinweis(leftPos + 9, topPos + 23, 72, 78, t("strom", Farben.kurz(da), Farben.kurz(platz)));
        zeile(g, 92, 26, 126, t("anlage.inhalt"), Farben.kurz(da) + " FE", Farben.TEXT);
        zeile(g, 92, 37, 126, t("anlage.platz"), Farben.kurz(platz) + " FE", Farben.TEXT);
        zeile(g, 92, 48, 126, t("anlage.fuellung"), prozent((double) da / platz), Farben.ORANGE);
        long zu = z.getLong("zu");
        long ab = z.getLong("ab");
        zeile(g, 92, 66, 126, t("akku.zu"), "+" + Farben.kurz(zu) + " FE/t", Farben.GRUEN);
        zeile(g, 92, 77, 126, t("akku.ab"), "-" + Farben.kurz(ab) + " FE/t", Farben.ROT);
        if (zu != ab) {
            long ticks = zu > ab ? (platz - da) / (zu - ab) : da / (ab - zu);
            if (ticks > 0) {
                zeile(g, 92, 92, 126, t(zu > ab ? "akku.vollin" : "akku.leerin"), dauer(ticks / 20), Farben.TEXT);
            }
        }
        unten(g, t("akku.hinweis"), Farben.LEISE);
    }

    private static String dauer(long s) {
        return s < 60 ? s + " s" : s < 3600 ? s / 60 + " min " + s % 60 + " s" : s < 360000 ? s / 3600 + " h " + s / 60 % 60 + " min" : "> 99 h";
    }

    // ------------------------------------------------------------ Kraftwerke

    private void schwungrad(GuiGraphics g, CompoundTag z) {
        strom(g, z);
        SchwungradBE b = (SchwungradBE) be;
        geist(g, 30, 44, new ItemStack(Items.COAL), b.rein.getStackInSlot(0).isEmpty(), t("schwungrad.brennstoff"), grau("schwungrad.brennstoff.hinweis", z.getInt("sekunden")));
        geist(g, 30, 80, new ItemStack(Items.BUCKET), b.raus.getStackInSlot(0).isEmpty(), t("schwungrad.rest"));
        // Flamme
        float glut = z.getFloat("glut");
        for (int i = 0; i < 10; i++) {
            int breit = i < 3 ? 2 + i * 2 : 8 - (i - 3) / 2;
            boolean an = 10 - i <= Math.ceil(glut * 10);
            g.fill(leftPos + 38 - breit / 2, topPos + 30 + i, leftPos + 38 + (breit + 1) / 2, topPos + 31 + i, an ? i < 5 ? Farben.ORANGE : Farben.ROT : Farben.FUGE);
        }
        rad(g, leftPos + 88, topPos + 62, 34, z.getFloat("drehzahl"));
        zeile(g, 130, 26, 88, t("schwungrad.dreht"), Math.round(z.getFloat("drehzahl") * 100) + " %", Farben.BLAU);
        leistung(g, z, 37);
        knopf(g, 130, 78, 88, 16, t("schwungrad.stoss").getString(), false, k -> senden("stoss", "", 0), t("schwungrad.stoss"), grau("schwungrad.stoss.hinweis"));
        unten(g, t("schwungrad.verbrauch", z.getInt("sekunden") >= 1 ? z.getInt("sekunden") + " s" : "< 1 s"), Farben.LEISE);
    }

    private void leistung(GuiGraphics g, CompoundTag z, int y) {
        zeile(g, 130, y, 88, t("anlage.leistung"), "", Farben.TEXT);
        text(g, Component.literal(Farben.kurz(z.getLong("fe")) + " FE/t"), 130, y + 10, Farben.ORANGE, 88);
        liegend(g, 130, y + 21, 88, 7, (double) z.getLong("fe") / Math.max(1, z.getLong("feMax")), Farben.ORANGE);
        hinweis(leftPos + 130, topPos + y, 88, 29, t("anlage.leistung.von", Farben.kurz(z.getLong("fe")), Farben.kurz(z.getLong("feMax"))));
    }

    private float radWinkel;
    private long radZeit;

    /** Ein Rad mit Speichen, das sich mit der Drehzahl dreht. */
    private void rad(GuiGraphics g, int mx, int my, int r, float drehzahl) {
        long jetzt = System.currentTimeMillis();
        radWinkel += Math.min(100, jetzt - radZeit) * drehzahl * 0.72f;
        radZeit = jetzt;
        var p = g.pose();
        p.pushPose();
        p.translate(mx, my, 0);
        p.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(radWinkel % 360));
        for (int i = 0; i < 24; i++) {
            p.pushPose();
            p.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(i * 15));
            if (i % 4 == 0) {
                g.fill(-1, 0, 2, r - 4, Farben.LEISE);
            }
            g.fill(-5, r - 6, 5, r, i % 2 == 0 ? 0xFFE07C50 : 0xFFC96A40);
            p.popPose();
        }
        g.fill(-5, -5, 5, 5, Farben.RAND);
        g.fill(-2, -2, 2, 2, Farben.BLAU);
        p.popPose();
    }

    private void turm(GuiGraphics g, CompoundTag z) {
        strom(g, z);
        // Lageplan von oben, Norden oben
        int x = leftPos + 25;
        int y = topPos + 24;
        Farben.feld(g, x - 1, y - 1, 78, 78);
        for (int i = 0; i < 25; i++) {
            for (int j = 0; j < 25; j++) {
                if ((i - 12) * (i - 12) + (j - 12) * (j - 12) <= 144) {
                    g.fill(x + i * 3, y + j * 3, x + i * 3 + 3, y + j * 3 + 3, (i + j) % 2 == 0 ? 0xFFDCE6EC : 0xFFE4ECF1);
                }
            }
        }
        for (int p : z.getIntArray("karte")) {
            int px = x + (p & 31) * 3;
            int py = y + (p >> 5 & 31) * 3;
            g.fill(px, py, px + 3, py + 3, p >> 10 == 0 ? Farben.BLAU : p >> 10 == 1 ? Farben.LEISE : Farben.ROT);
        }
        g.fill(x + 35, y + 35, x + 40, y + 40, Farben.ORANGE);
        hinweis(x, y, 76, 76, t("turm.karte"), Component.literal("■ ").withColor(Farben.BLAU & 0xFFFFFF).append(grau("turm.karte.gut")),
                Component.literal("■ ").withColor(Farben.LEISE & 0xFFFFFF).append(grau("turm.karte.zuviel")), Component.literal("■ ").withColor(Farben.ROT & 0xFFFFFF).append(grau("turm.karte.schatten")));
        zeile(g, 112, 26, 106, t("turm.spiegel"), z.getInt("spiegel") + " / " + z.getInt("spiegelMax"), Farben.BLAU);
        zeile(g, 112, 37, 106, t("turm.je"), Farben.kurz(z.getInt("jeSpiegel")) + " FE/t", Farben.TEXT);
        zeile(g, 112, 48, 106, t("turm.sonne"), z.getInt("sonne") + " %", Farben.TEXT);
        liegend(g, 112, 58, 106, 6, z.getInt("sonne") / 100.0, 0xFFF2C230);
        zeile(g, 112, 68, 106, t("turm.waerme"), z.getInt("waerme") + " %", Farben.TEXT);
        liegend(g, 112, 78, 106, 6, z.getInt("waerme") / 100.0, Farben.ROT);
        zeile(g, 112, 90, 106, t("anlage.leistung"), Farben.kurz(z.getLong("fe")) + " FE/t", Farben.ORANGE);
        unten(g, t("turm.hinweis"), Farben.LEISE);
    }

    private void verbrenner(GuiGraphics g, CompoundTag z, HolderLookup.Provider reg) {
        strom(g, z);
        int tanks = be.tankRein.getTanks();
        for (int i = 0; i < tanks; i++) {
            int j = i;
            tank(g, 26 + i * 18, 23, tanks == 1 ? 32 : 16, 78, FluidStack.parseOptional(reg, z.getCompound("ein").getCompound("t" + i)), Math.max(1, z.getInt("tank")), () -> senden("leeren", "", j));
        }
        rad(g, leftPos + 94, topPos + 62, 28, z.getFloat("drehzahl"));
        leistung(g, z, 26);
        zeile(g, 130, 62, 88, t("verbrenner.verbrauch"), String.format(Locale.GERMAN, z.getFloat("mb") < 100 ? "%.1f mB/t" : "%.0f mB/t", z.getFloat("mb")), Farben.TEXT);
        if (z.contains("jeMb")) {
            zeile(g, 130, 74, 88, t("verbrenner.jemb"), Farben.kurz(z.getInt("jeMb")) + " FE", Farben.TEXT);
        }
        unten(g, t(be instanceof VerbrennerBE.Plasma ? "plasma.hinweis" : "turbine.hinweis"), Farben.LEISE);
    }

    // ------------------------------------------------------------ Tiefenwärme und Leerenkraftwerk

    private void erdwaerme(GuiGraphics g, CompoundTag z, HolderLookup.Provider reg) {
        strom(g, z);
        int platz = Math.max(1, z.getInt("tank"));
        tank(g, 26, 23, 14, 78, FluidStack.parseOptional(reg, z.getCompound("ein").getCompound("t0")), platz, () -> senden("leeren", "", 0));
        tank(g, 110, 23, 14, 78, FluidStack.parseOptional(reg, z.getCompound("aus").getCompound("t0")), platz, () -> senden("leeren", "", 3));
        // Schnitt durch die Leere: oben kühl, unten glühend, daneben die Sonde in echter Tiefe
        int hoechstens = Math.max(1, z.getInt("hoechstens"));
        float tiefe = z.getFloat("tiefe");
        float warm = z.getFloat("waerme");
        int x = leftPos + 46;
        int y = topPos + 23;
        Farben.feld(g, x - 1, y - 1, 42, 80);
        g.fillGradient(x, y, x + 40, y + 40, 0xFF2A2F4C, 0xFF4A2A4E);
        g.fillGradient(x, y + 40, x + 40, y + 78, 0xFF4A2A4E, 0xFFC2502A);
        int kopf = (int) (6 + 62 * Math.min(1, tiefe / hoechstens));
        int takt = (int) (minecraft.level.getGameTime() % 1000);
        boolean an = z.getLong("fe") > 0;
        g.fill(x + 15, y, x + 18, y + kopf, Farben.BLAU);
        g.fill(x + 22, y, x + 25, y + kopf, Farben.ORANGE);
        for (int i = 0; an && i < kopf; i += 6) {
            int a = (i + takt) % kopf;
            g.fill(x + 15, y + a, x + 18, y + a + 2, 0xFFBDEBFF);
            g.fill(x + 22, y + kopf - a - 2, x + 25, y + kopf - a, 0xFFFFE0B0);
        }
        g.fill(x + 12, y + kopf, x + 28, y + kopf + 5, warm > 0.02 ? Farben.ROT : Farben.LEISE);
        g.fill(x + 14, y + kopf + 5, x + 26, y + kopf + 7, warm > 0.02 ? Farben.ORANGE : Farben.LEISE);
        int gestaenge = z.getInt("gestaenge");
        hinweis(x, y, 40, 78, t("erd.sonde"), grau("erd.gestaenge.hinweis", gestaenge, hoechstens));
        geist(g, 92, 23, new ItemStack(Register.item("bohrgestaenge")), be.rein.getStackInSlot(0).isEmpty(), t("bohrer.gestaenge"), grau("erd.gestaenge.hinweis", gestaenge, hoechstens));
        leistung(g, z, 24);
        zeile(g, 130, 58, 88, t("erd.tiefe"), Math.round(tiefe) + " / " + hoechstens, Farben.TEXT);
        zeile(g, 130, 69, 88, t("erd.grad"), Math.round(warm * 100) + " %", Farben.ROT);
        String mb = String.format(Locale.GERMAN, z.getFloat("mb") < 10 ? "%.1f mB/t" : "%.0f mB/t", z.getFloat("mb"));
        zeile(g, 130, 80, 88, t("erd.wasser"), mb, Farben.BLAU);
        zeile(g, 130, 91, 88, t("erd.dampf"), mb, Farben.LEISE);
        unten(g, t(z.getBoolean("netz") ? "erd.netz" : "erd.hinweis"), z.getBoolean("netz") ? Farben.BLAU : Farben.LEISE);
    }

    private void leere(GuiGraphics g, CompoundTag z, HolderLookup.Provider reg) {
        strom(g, z);
        tank(g, 25, 23, 14, 78, FluidStack.parseOptional(reg, z.getCompound("ein").getCompound("t0")), Math.max(1, z.getInt("tank")), () -> senden("leeren", "", 0));
        text(g, t("leere.fach"), 45, 22, Farben.LEISE, 44);
        hinweis(leftPos + 44, topPos + 21, 40, 10, t("leere.fach"), grau("leere.fach.hinweis"));
        leistung(g, z, 24);
        // Wirbel, dreht mit der Leistung
        float dreht = z.getFloat("stueck") > 0 ? Math.max(0.25f, (float) z.getLong("fe") / Math.max(1, z.getLong("feMax"))) : 0;
        wirbel(g, leftPos + 106, topPos + 56, 20, dreht);
        zeile(g, 130, 58, 88, t("leere.menge"), String.format(Locale.GERMAN, z.getFloat("stueck") < 100 ? "%.1f/t" : "%.0f/t", z.getFloat("stueck")), Farben.TEXT);
        zeile(g, 130, 69, 88, t("leere.nebel"), t(z.getBoolean("nebel") ? "leere.nebel.an" : "leere.nebel.aus").getString(), z.getBoolean("nebel") ? 0xFF6E55C8 : Farben.LEISE);
        boolean immer = z.getBoolean("immer");
        knopf(g, 88, 87, 130, 14, t("leere.immer").getString(), immer, b -> senden("immer", "", immer ? 0 : 1), t("leere.immer"), grau("leere.immer.hinweis"));
        unten(g, t("leere.hinweis"), Farben.LEISE);
    }

    private void wirbel(GuiGraphics g, int mx, int my, int r, float dreht) {
        long jetzt = System.currentTimeMillis();
        radWinkel += Math.min(100, jetzt - radZeit) * dreht * 0.4f;
        radZeit = jetzt;
        g.fill(mx - r - 1, my - r - 1, mx + r + 1, my + r + 1, 0xFF8C9AA6);
        g.fill(mx - r, my - r, mx + r, my + r, 0xFF1A1230);
        for (int arm = 0; arm < 3; arm++) {
            for (int i = 2; i < 40; i++) {
                double w = Math.toRadians(-radWinkel + arm * 120 + i * 9);
                double a = i * (r - 2) / 40.0;
                int px = mx + (int) Math.round(Math.cos(w) * a);
                int py = my + (int) Math.round(Math.sin(w) * a);
                g.fill(px - 1, py - 1, px + 1, py + 1, i < 12 ? 0xFFDCC8FF : i < 26 ? 0xFFA97BFF : 0xFF5A35C8);
            }
        }
        g.fill(mx - 2, my - 2, mx + 2, my + 2, 0xFFF6EFFF);
    }

    /** Welche Stoffe aus dem Netz verschwinden dürfen und wie viel davon bleibt. */
    private void filter(GuiGraphics g, CompoundTag z) {
        var liste = z.getList("filter", net.minecraft.nbt.Tag.TAG_COMPOUND);
        for (int i = 0; i < liste.size(); i++) {
            CompoundTag f = liste.getCompound(i);
            int x = 9 + i % 2 * 106;
            int y = 22 + i / 2 * 18;
            int nr = i;
            String id = f.getString("id");
            Farben.fach(g, leftPos + x, topPos + y);
            boolean maus = ueber(leftPos + x, topPos + y, 16, 16);
            if (maus) {
                g.fill(leftPos + x, topPos + y, leftPos + x + 16, topPos + y + 16, 0x60FFFFFF);
            }
            flaechen.add(new Flaeche(leftPos + x, topPos + y, 16, 16, b -> filterSetzen(nr, menu.getCarried())));
            if (id.isEmpty()) {
                text(g, t("leere.filter.frei"), x + 21, y + 4, Farben.FUGE, 80);
                hinweis(leftPos + x, topPos + y, 100, 16, t("leere.filter"), grau("leere.filter.leer"));
                continue;
            }
            Item item = BuiltInRegistries.ITEM.get(ResourceLocation.parse(id));
            g.renderFakeItem(new ItemStack(item), leftPos + x, topPos + y);
            int behalten = f.getInt("behalten");
            long bestand = f.getLong("bestand");
            hinweis(leftPos + x, topPos + y, 16, 16, item.getDescription(), grau("leere.bestand", Farben.kurz(bestand)), grau("leere.wert", zahl(f.getFloat("wert"))), grau("leere.filter.weg"));
            int stufe = 0;
            while (stufe < LeerenkraftwerkBE.SCHRITTE.length - 1 && LeerenkraftwerkBE.SCHRITTE[stufe] < behalten) {
                stufe++;
            }
            int s = stufe;
            knopf(g, x + 20, y + 1, 80, 14, t("leere.behalten", Farben.kurz(behalten)).getString(), bestand > behalten, b -> {
                int schritt = hasShiftDown() ? 3 : 1;
                senden("behalten", "", nr * 16 + Math.clamp(s + (b == 1 ? -schritt : schritt), 0, LeerenkraftwerkBE.SCHRITTE.length - 1));
            }, t("leere.behalten", Farben.kurz(behalten)), grau("leere.behalten.hinweis"), grau("leere.behalten.klick"));
        }
        netzFilter(g, z);
    }

    private void netzFilter(GuiGraphics g, CompoundTag z) {
        boolean an = z.getBoolean("netz");
        unten(g, t(an ? "leere.netz.an" : "anlage.netz.aus"), an ? Farben.BLAU : Farben.ROT);
    }

    /** Auch JEI legt hier Gegenstände ab. */
    public void filterSetzen(int nr, ItemStack s) {
        senden("filter", s.isEmpty() ? "" : BuiltInRegistries.ITEM.getKey(s.getItem()).toString(), nr);
    }

    /** Die Felder der Filterliste in Bildschirmkoordinaten, leer auf den anderen Reitern */
    public List<net.minecraft.client.renderer.Rect2i> filterFelder() {
        List<net.minecraft.client.renderer.Rect2i> aus = new ArrayList<>();
        for (int i = 0; menu.reiter == AnlagenMenu.FILTER && i < LeerenkraftwerkBE.FILTER; i++) {
            aus.add(new net.minecraft.client.renderer.Rect2i(leftPos + 9 + i % 2 * 106, topPos + 22 + i / 2 * 18, 16, 16));
        }
        return aus;
    }

    private static String zahl(double d) {
        return d < 100 ? String.format(Locale.GERMAN, "%.1f", d).replace(",0", "") : Farben.kurz(Math.round(d));
    }

    /** Im Leerenkraftwerk steht an jedem Gegenstand, was er bringt. */
    @Override
    protected List<Component> getTooltipFromContainerItem(ItemStack s) {
        List<Component> text = super.getTooltipFromContainerItem(s);
        if (be instanceof LeerenkraftwerkBE) {
            text = new ArrayList<>(text);
            if (Leerenwert.erlaubt(s)) {
                double w = Leerenwert.steckt(minecraft.level, s.getItem()) * LeerenkraftwerkBE.anteil(Math.max(1, menu.zustand.getInt("stufe")));
                text.add(1, t("leere.wert.nebel", zahl(w), zahl(w * LeerenkraftwerkBE.MIT_NEBEL)).withStyle(ChatFormatting.LIGHT_PURPLE));
            } else {
                text.add(1, t("leere.nicht").withStyle(ChatFormatting.RED));
            }
        }
        return text;
    }

    // ------------------------------------------------------------ Weltmaschine

    private void welt(GuiGraphics g, CompoundTag z) {
        strom(g, z);
        text(g, t("welt.vorlagen"), 24, 23, Farben.LEISE, 54);
        text(g, t("welt.fertig"), 166, 23, Farben.LEISE, 54);
        if (!z.getBoolean("gebildet")) {
            text(g, t("welt.unfertig"), 84, 24, Farben.ROT, 78);
            zeile(g, 84, 38, 76, t("welt.gehaeuse"), "" + z.getInt("fehltGehaeuse"), Farben.TEXT);
            zeile(g, 84, 49, 76, t("welt.flaeche"), "" + z.getInt("fehltGlas"), Farben.TEXT);
            zeile(g, 84, 60, 76, t("welt.stoert"), "" + z.getInt("stoert"), z.getInt("stoert") > 0 ? Farben.ROT : Farben.TEXT);
            knopf(g, 84, 73, 76, 15, t("welt.bauen").getString(), true, b -> senden("bauen", "", 0), t("welt.bauen"), grau("welt.bauen.hinweis"), grau("welt.bauen.hinweis2"));
            int[] f = z.getIntArray("falsch");
            unten(g, f.length == 3 ? t("welt.falsch", f[0], f[1], f[2]) : Component.empty(), Farben.LEISE);
            return;
        }
        String id = z.getString("ding");
        Farben.feld(g, leftPos + 84, topPos + 24, 76, 26);
        if (!id.isEmpty()) {
            Item i = BuiltInRegistries.ITEM.get(ResourceLocation.parse(id));
            g.renderFakeItem(new ItemStack(i), leftPos + 88, topPos + 29);
            text(g, Component.literal(Farben.kurz(z.getLong("soll")) + "×"), 107, 28, Farben.TEXT, 50);
            text(g, Component.literal(Farben.kurz(WeltmaschineBE.preis(minecraft.level, i)) + " FE"), 107, 38, Farben.LEISE, 52);
            hinweis(leftPos + 84, topPos + 24, 76, 26, i.getDescription(), grau("welt.preis", Farben.kurz(WeltmaschineBE.preis(minecraft.level, i))));
        }
        liegend(g, 84, 52, 76, 5, z.getFloat("fortschritt"), Farben.BLAU);
        int v = z.getInt("vorrat");
        knopf(g, 84, 60, 76, 13, t("welt.vorrat", v == 0 ? "0" : v == WeltmaschineBE.OHNE_ENDE ? "∞" : Farben.kurz(v)).getString(), v > 0, b -> senden("vorrat", "", schritt(v, b == 1)),
                t(v == 0 ? "welt.vorrat.null" : "welt.vorrat.halten"), grau("welt.vorrat.hinweis"));
        int n = Math.max(1, z.getInt("buendel"));
        knopf(g, 84, 75, 76, 13, t("welt.buendel", n).getString(), false, b -> senden("buendel", "", b == 1 ? Math.max(1, n / 4) : n >= 1024 ? 1 : n * 4), t("welt.buendel", n), grau("welt.buendel.hinweis"));
        text(g, Component.literal(Farben.kurz(z.getLong("fe")) + " / " + Farben.kurz(z.getLong("feMax")) + " FE/t"), 24, 93, Farben.ORANGE, 136);
        zeile(g, 24, 119, 194, t(z.getBoolean("netz") ? "welt.offen" : "anlage.netz.aus"), z.getBoolean("netz") ? Farben.kurz(z.getLong("offen")) : "", z.getBoolean("netz") ? Farben.BLAU : Farben.LEISE);
        ItemStack da = minecraft.player.containerMenu.getCarried();
        if (!da.isEmpty() && ueber(leftPos + 24, topPos + 34, 54, 54)) {
            hinweis = List.of(WeltmaschineBE.erlaubt(da) ? grau("welt.preis", Farben.kurz(WeltmaschineBE.preis(minecraft.level, da.getItem()))) : t("welt.verboten").withStyle(ChatFormatting.RED));
        } else {
            hinweis(leftPos + 24, topPos + 22, 54, 10, t("welt.vorlagen"), grau("welt.vorlagen.hinweis"));
        }
    }

    private static int schritt(int jetzt, boolean runter) {
        int i = 0;
        while (i < VORRAT.length - 1 && VORRAT[i] < jetzt) {
            i++;
        }
        return VORRAT[Math.floorMod(i + (runter ? -1 : 1), VORRAT.length)];
    }

    // ------------------------------------------------------------ Seiten

    private void seiten(GuiGraphics g, CompoundTag z) {
        byte[] s = z.getByteArray("seiten");
        // Aufgeklappter Würfel aus Sicht von vorn: oben, links, vorne, rechts, unten, hinten
        int[][] wo = {{2, 2}, {2, 0}, {2, 1}, {0, 1}, {1, 1}, {3, 1}};
        String[] namen = {"unten", "oben", "vorne", "hinten", "links", "rechts"};
        int[] farben = {Farben.LEISE, Farben.BLAU, Farben.ORANGE, Farben.ROT};
        for (int i = 0; i < 6 && s.length == 6; i++) {
            int x = 9 + wo[i][0] * 26;
            int y = 23 + wo[i][1] * 26;
            int j = i;
            int jetzt = s[i];
            String art = Seite.values()[jetzt].name().toLowerCase(Locale.ROOT);
            knopf(g, x, y, 24, 24, "", false, b -> senden("seite", "", j * 4 + (jetzt + (b == 1 ? 3 : 1)) % 4), t("seite." + namen[i]), grau("seite.art." + art));
            g.fill(leftPos + x + 1, topPos + y + 18, leftPos + x + 23, topPos + y + 23, farben[jetzt]);
            String n = t("seite.kurz." + namen[i]).getString();
            g.drawString(font, n, leftPos + x + (24 - font.width(n)) / 2, topPos + y + 6, Farben.TEXT, false);
        }
        for (int i = 0; i < 4; i++) {
            int y = 23 + i * 11;
            g.fill(leftPos + 122, topPos + y + 1, leftPos + 128, topPos + y + 7, farben[i]);
            text(g, t("seite.name." + Seite.values()[i].name().toLowerCase(Locale.ROOT)), 132, y, Farben.TEXT, 90);
        }
        boolean netz = z.getBoolean("insNetz");
        boolean kraftwerk = be instanceof SchwungradBE || be instanceof SpiegelturmBE || be instanceof VerbrennerBE || be instanceof LeerenkraftwerkBE;
        if (!kraftwerk && !(be instanceof AkkuBE)) {
            knopf(g, 9, 104, 210, 13, t(netz ? "insnetz.an" : "insnetz.aus").getString(), netz, b -> senden("netz", "", netz ? 0 : 1), t("insnetz.hinweis"));
        } else {
            text(g, t(kraftwerk ? "anlage.seiten.kraftwerk" : "akku.hinweis"), 9, 107, Farben.LEISE, 210);
            hinweis(leftPos + 9, topPos + 105, 210, 11, t(kraftwerk ? "anlage.seiten.kraftwerk" : "akku.hinweis"));
        }
        if (be.module.getSlots() > 0) {
            text(g, t("module"), 122, 73, Farben.LEISE, 100);
            text(g, t("werte", Math.round(z.getFloat("tempo") * 100), Math.round(z.getFloat("verbrauch") * 100)), 9, 121, Farben.LEISE, 210);
        }
    }
}
