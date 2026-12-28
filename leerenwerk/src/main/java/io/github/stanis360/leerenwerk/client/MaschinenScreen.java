package io.github.stanis360.leerenwerk.client;

import io.github.stanis360.leerenwerk.Inhalt;
import io.github.stanis360.leerenwerk.Register;
import io.github.stanis360.leerenwerk.Stufe;
import io.github.stanis360.leerenwerk.maschine.MaschinenBE;
import io.github.stanis360.leerenwerk.maschine.MaschinenMenu;
import io.github.stanis360.leerenwerk.maschine.Rezept;
import io.github.stanis360.leerenwerk.maschine.Rezepte;
import io.github.stanis360.leerenwerk.maschine.Seite;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.fluids.FluidStack;

/** Arbeit, Rezepte mit ME-Netz und Seiten: das eine Menü für dreißig Maschinen. */
public final class MaschinenScreen extends GrossScreen<MaschinenMenu> {
    private static final int ZEILEN = 5;
    private static final int[] VORRAT = {0, 16, 64, 256, 1024, 4096, 16384, 65536, 262144, 1048576};
    /** Der Pfeil zwischen Zutaten und Ergebnis, ein Klick darauf öffnet in JEI die Rezepte. */
    public static final int PFEIL_X = 110;
    private static int zuletztReiter;

    private final Inhalt.Maschine art;
    private EditBox suche;
    private List<RecipeHolder<Rezept>> liste = List.of();
    private int oben;

    public MaschinenScreen(MaschinenMenu menu, Inventory inv, Component titel) {
        super(menu, inv, titel, 228, 222);
        art = menu.art;
        menu.reiter = zuletztReiter;
    }

    @Override
    protected void init() {
        super.init();
        suche = new EditBox(font, leftPos + 12, topPos + 40, 86, 10, Component.translatable("leerenwerk.suche"));
        suche.setBordered(false);
        suche.setTextColor(0xFFFFFF & Farben.TEXT);
        suche.setTextShadow(false);
        suche.setHint(Component.translatable("leerenwerk.suche").withStyle(ChatFormatting.GRAY));
        suche.setResponder(s -> filtern());
        suche.setMaxLength(40);
        addRenderableWidget(suche);
        filtern();
        reiter(menu.reiter);
    }

    private void reiter(int r) {
        menu.reiter = r;
        zuletztReiter = r;
        suche.visible = r == MaschinenMenu.REZEPTE && art() == 0;
        suche.setFocused(false);
    }

    private int art() {
        return menu.zustand.getInt("musterart");
    }

    private void filtern() {
        String s = suche.getValue().toLowerCase(Locale.ROOT);
        liste = new ArrayList<>(menu.rezepte());
        liste.removeIf(r -> !name(r.value()).getString().toLowerCase(Locale.ROOT).contains(s));
        liste.sort(java.util.Comparator.comparing(r -> name(r.value()).getString()));
        oben = 0;
    }

    static Component name(Rezept r) {
        return r.ausgaben().isEmpty() ? new FluidStack(r.fluessigAus().getFirst().fluid(), 1).getHoverName() : r.symbol().getHoverName();
    }

    static void bild(GuiGraphics g, Rezept r, int x, int y) {
        if (r.ausgaben().isEmpty()) {
            Farben.fluessig(g, new FluidStack(r.fluessigAus().getFirst().fluid(), 1000), x + 1, y + 1, 14, 13);
        } else {
            g.renderItem(r.symbol(), x, y);
        }
    }

    private static void zutat(GuiGraphics g, Rezept r, int x, int y) {
        ItemStack[] s = !r.eingaben().isEmpty() ? r.eingaben().getFirst().zutat().getItems() : r.proben().isEmpty() ? new ItemStack[0] : r.proben().getFirst().getItems();
        if (s.length > 0) {
            g.renderItem(s[0], x, y);
        } else if (!r.fluessigEin().isEmpty()) {
            Farben.fluessig(g, new FluidStack(r.fluessigEin().getFirst().fluid(), 1000), x + 1, y + 1, 14, 13);
        }
    }

    @Override
    protected void hinterReiter(GuiGraphics g) {
        String[] namen = {"leerenwerk.reiter.arbeit", "leerenwerk.reiter.rezepte", "leerenwerk.reiter.seiten"};
        int x = leftPos + 6;
        for (int i = 0; i < 3; i++) {
            String t = Component.translatable(namen[i]).getString();
            int w = font.width(t) + 12;
            boolean an = menu.reiter == i;
            int y = topPos - (an ? 15 : 13);
            Farben.platte(g, x, y, w, 20);
            g.drawString(font, t, x + 6, y + 5, an ? Farben.BLAU : Farben.LEISE, false);
            int j = i;
            flaechen.add(new Flaeche(x, y, w, topPos - y, b -> reiter(j)));
            x += w + 2;
        }
    }

    @Override
    protected void zeichnen(GuiGraphics g, float teil) {
        CompoundTag z = menu.zustand;
        suche.visible = menu.reiter == MaschinenMenu.REZEPTE && art() == 0;
        int stufe = Math.max(1, z.getInt("stufe"));
        for (int i = 0; i < 5; i++) {
            int x = leftPos + imageWidth - 52 + i * 9;
            g.fill(x, topPos + 8, x + 7, topPos + 14, i < stufe ? Farben.BLAU : Farben.FUGE);
        }
        hinweis(leftPos + imageWidth - 52, topPos + 6, 46, 10, Component.translatable("leerenwerk.stufe", stufe, Stufe.gleichzeitig(stufe)), Component.translatable("leerenwerk.stufe.hinweis").withStyle(ChatFormatting.GRAY));
        switch (menu.reiter) {
            case MaschinenMenu.ARBEIT -> arbeit(g, z);
            case MaschinenMenu.REZEPTE -> rezepte(g, z);
            default -> seiten(g, z);
        }
        g.fill(leftPos + 8, topPos + 133, leftPos + imageWidth - 8, topPos + 134, Farben.FUGE);
    }

    private void arbeit(GuiGraphics g, CompoundTag z) {
        strom(g, 9, 22, 11, 80, z.getInt("strom"), z.getInt("stromMax"));
        var reg = minecraft.level.registryAccess();
        int platz = Math.max(1, z.getInt("tank"));
        int einX = MaschinenMenu.einX(art);
        for (int i = 0; i < art.fluessig_ein(); i++) {
            int j = i;
            tank(g, einX + i * MaschinenMenu.TANK - 1, 23, 13, 54, FluidStack.parseOptional(reg, z.getCompound("ein").getCompound("t" + i)), platz, () -> senden("leeren", "", j));
        }
        int ausX = MaschinenMenu.ausX(art) + MaschinenMenu.ausSpalten(art) * 18;
        for (int i = 0; i < art.fluessig_aus(); i++) {
            int j = i + 3;
            tank(g, ausX + i * MaschinenMenu.TANK, 23, 13, 54, FluidStack.parseOptional(reg, z.getCompound("aus").getCompound("t" + i)), platz, () -> senden("leeren", "", j));
        }
        // Fortschritt als Pfeil, darüber was gerade entsteht, darunter wie oft zugleich
        int px = leftPos + PFEIL_X;
        int py = topPos + 45;
        float f = z.getFloat("fortschritt");
        for (int i = 0; i < 24; i++) {
            int h = i < 17 ? 2 : 24 - i;
            g.fill(px + i, py + 6 - h, px + i + 1, py + 6 + h, i < Math.round(24 * f) ? Farben.BLAU : Farben.FUGE);
        }
        RecipeHolder<Rezept> r = rezept(z.getString("laeuft"));
        if (r != null) {
            bild(g, r.value(), px + 4, py - 20);
            String mal = z.getInt("menge") + "×";
            g.drawString(font, mal, px + 12 - font.width(mal) / 2, py + 16, Farben.LEISE, false);
        }
        List<Component> tipp = new ArrayList<>(r == null ? List.of() : List.of(beschreibung(r.value())));
        tipp.add(Component.translatable("leerenwerk.pfeil").withStyle(ChatFormatting.GRAY));
        hinweis(px - 1, py - 20, 26, 34, tipp.toArray(Component[]::new));
        if (art.faecherProben() > 0) {
            text(g, Component.translatable("leerenwerk.probe"), 27, 88, Farben.LEISE, 40);
            hinweis(leftPos + 24, topPos + 84, 44, 16, Component.translatable("leerenwerk.probe"), Component.translatable("leerenwerk.probe.hinweis").withStyle(ChatFormatting.GRAY));
        } else {
            Component m = Component.translatable("leerenwerk.module");
            text(g, m, 143 - font.width(m), 88, Farben.LEISE, 60);
        }
        module(g);
        MaschinenBE.Lage lage = MaschinenBE.Lage.values()[z.getInt("lage")];
        int farbe = switch (lage) {
            case LAEUFT -> Farben.GRUEN;
            case WARTET -> Farben.LEISE;
            default -> Farben.ROT;
        };
        g.fill(leftPos + 9, topPos + 107, leftPos + 14, topPos + 112, farbe);
        MutableComponent t = Component.translatable("leerenwerk.lage." + lage.name().toLowerCase(Locale.ROOT));
        if (lage == MaschinenBE.Lage.LAEUFT) {
            t.append(" · " + z.getInt("menge") + "× · " + Farben.kurz(z.getInt("fe")) + " FE/t");
        }
        text(g, t, 18, 106, Farben.TEXT, 200);
        if (!z.getString("fest").isEmpty()) {
            RecipeHolder<Rezept> fest = rezept(z.getString("fest"));
            knopf(g, 9, 117, 150, 12, Component.translatable("leerenwerk.fest.nur", fest == null ? "?" : name(fest.value())).getString(), false, b -> senden("fest", "", 0), Component.translatable("leerenwerk.fest.loesen"));
        } else {
            boolean netz = z.getBoolean("netz");
            Component fehlt = netz && !z.getString("vorratFehlt").isEmpty() ? Component.Serializer.fromJson(z.getString("vorratFehlt"), minecraft.level.registryAccess()) : null;
            if (fehlt != null) {
                text(g, Component.translatable("leerenwerk.vorrat.fehlt", fehlt), 18, 118, Farben.ORANGE, 200);
                return;
            }
            text(g, Component.translatable(netz ? "leerenwerk.netz.an" : "leerenwerk.netz.aus", z.getInt("angebote"), z.getInt("auftraege")), 18, 118, netz ? Farben.BLAU : Farben.LEISE, 200);
        }
    }

    private void module(GuiGraphics g) {
        for (int i = 0; i < 4; i++) {
            geist(g, 150 + i * 18, 84, new ItemStack(Register.item(i % 2 == 0 ? "modul_tempo" : "modul_spar")), menu.be instanceof MaschinenBE m && m.module.getStackInSlot(i).isEmpty(),
                    Component.translatable("leerenwerk.module"), Component.translatable(art.ertrag() ? "leerenwerk.module.hinweis.ertrag" : "leerenwerk.module.hinweis").withStyle(ChatFormatting.GRAY));
        }
    }

    @Override
    protected void hintergrund(GuiGraphics g) {
        if (menu.reiter == MaschinenMenu.ARBEIT) {
            Farben.karte(g, leftPos + 23, topPos + 19, 84, 62);
            Farben.karte(g, leftPos + 138, topPos + 19, 84, 62);
        }
    }

    private RecipeHolder<Rezept> rezept(String id) {
        return id.isEmpty() ? null : Rezepte.finde(minecraft.level, art.id(), ResourceLocation.tryParse(id));
    }

    private void rezepte(GuiGraphics g, CompoundTag z) {
        String[] arten = {"auto", "eigene", "provider"};
        int[] breiten = {68, 82, 56};
        for (int i = 0; i < 3; i++) {
            int j = i;
            knopf(g, i == 0 ? 9 : i == 1 ? 79 : 163, 21, breiten[i], 13, Component.translatable("leerenwerk.muster." + arten[i]).getString(), art() == i, b -> senden("art", "", j),
                    Component.translatable("leerenwerk.muster." + arten[i]), Component.translatable("leerenwerk.muster." + arten[i] + ".hinweis").withStyle(ChatFormatting.GRAY));
        }
        if (art() != 0) {
            text(g, Component.translatable(art() == 1 ? "leerenwerk.muster.eigene.text" : "leerenwerk.muster.provider.text"), 9, 40, Farben.LEISE, 210);
            if (art() == 1) {
                boolean fehler = z.getInt("unbrauchbar") > 0;
                text(g, fehler ? Component.translatable("leerenwerk.muster.falsch", z.getInt("unbrauchbar")) : Component.translatable("leerenwerk.muster.gut", z.getInt("angebote")), 9, 82, fehler ? Farben.ROT : Farben.GRUEN, 210);
            }
            return;
        }
        Farben.feld(g, leftPos + 9, topPos + 38, 91, 12);
        int buendel = Math.max(1, z.getInt("buendel"));
        knopf(g, 103, 38, 38, 12, "×" + buendel, false, b -> senden("buendel", "", b == 1 ? Math.max(1, buendel / 4) : buendel >= 256 ? 1 : buendel * 4),
                Component.translatable("leerenwerk.buendel"), Component.translatable("leerenwerk.buendel.hinweis").withStyle(ChatFormatting.GRAY));
        knopf(g, 143, 38, 36, 12, Component.translatable("leerenwerk.alle").getString(), false, b -> senden("alle", "", 1), Component.translatable("leerenwerk.alle.hinweis"));
        knopf(g, 181, 38, 38, 12, Component.translatable("leerenwerk.keine").getString(), false, b -> senden("alle", "", 0));
        Set<String> an = new HashSet<>();
        for (Tag t : z.getList("angehakt", Tag.TAG_STRING)) {
            an.add(t.getAsString());
        }
        CompoundTag vorrat = z.getCompound("vorrat");
        oben = Math.clamp(oben, 0, Math.max(0, liste.size() - ZEILEN));
        for (int i = 0; i < ZEILEN && oben + i < liste.size(); i++) {
            RecipeHolder<Rezept> r = liste.get(oben + i);
            String id = r.id().toString();
            int y = 53 + i * 16;
            int sx = leftPos + 9;
            int sy = topPos + y;
            boolean haken = an.contains(id);
            boolean fest = id.equals(z.getString("fest"));
            g.fill(sx, sy, sx + 203, sy + 15, ueber(sx, sy, 203, 15) ? Farben.PLATTE_HELL : i % 2 == 0 ? 0xFFDCE4EA : 0xFFE4EAEF);
            // Links die wichtigste Zutat, damit man gleichnamige Rezepte auseinanderhält
            zutat(g, r.value(), sx + 13, sy);
            g.fill(sx + 30, sy + 7, sx + 34, sy + 8, Farben.LEISE);
            g.fill(sx + 32, sy + 5, sx + 33, sy + 10, Farben.LEISE);
            g.fill(sx + 33, sy + 6, sx + 34, sy + 9, Farben.LEISE);
            bild(g, r.value(), sx + 35, sy);
            g.drawString(font, Farben.kuerzen(font, name(r.value()).getString(), 84), sx + 53, sy + 4, Farben.TEXT, false);
            // Erst die Zeile, dann die Knöpfe: Der Hinweis der Knöpfe überschreibt den der Zeile.
            hinweis(sx + 13, sy, 126, 15, beschreibung(r.value()));
            knopf(g, 11, y + 2, 11, 11, haken ? "✔" : "", haken, b -> senden("haken", id, haken ? 0 : 1), Component.translatable("leerenwerk.haken"), Component.translatable("leerenwerk.haken.hinweis").withStyle(ChatFormatting.GRAY));
            int v = vorrat.getInt(id);
            knopf(g, 149, y + 1, 42, 13, v == 0 ? "–" : Farben.kurz(v), v > 0, b -> senden("vorrat", id, vorratSchritt(v, b == 1)), Component.translatable("leerenwerk.vorrat"), Component.translatable("leerenwerk.vorrat.hinweis").withStyle(ChatFormatting.GRAY));
            knopf(g, 194, y + 1, 16, 13, "◎", fest, b -> senden("fest", fest ? "" : id, 0), Component.translatable("leerenwerk.fest"), Component.translatable("leerenwerk.fest.hinweis").withStyle(ChatFormatting.GRAY));
        }
        // Bildlauf
        int h = ZEILEN * 16;
        Farben.feld(g, leftPos + 214, topPos + 53, 6, h);
        int lang = Math.max(8, h * ZEILEN / Math.max(ZEILEN, liste.size()));
        int wo = liste.size() <= ZEILEN ? 0 : (h - lang) * oben / (liste.size() - ZEILEN);
        g.fill(leftPos + 215, topPos + 54 + wo, leftPos + 219, topPos + 52 + wo + lang, Farben.BLAU);
    }

    private static int vorratSchritt(int jetzt, boolean runter) {
        int i = 0;
        while (i < VORRAT.length - 1 && VORRAT[i] < jetzt) {
            i++;
        }
        return VORRAT[Math.clamp(i + (runter ? -1 : 1), 0, VORRAT.length - 1)];
    }

    private static Component[] beschreibung(Rezept r) {
        List<Component> t = new ArrayList<>();
        t.add(name(r));
        for (Rezept.Zutat z : r.eingaben()) {
            ItemStack[] s = z.zutat().getItems();
            t.add(Component.literal("  " + z.anzahl() + "× ").append(s.length == 0 ? Component.literal("?") : s[0].getHoverName()).withStyle(ChatFormatting.GRAY));
        }
        for (Rezept.Menge m : r.fluessigEin()) {
            t.add(Component.literal("  " + m.menge() + " mB ").append(new FluidStack(m.fluid(), 1).getHoverName()).withStyle(ChatFormatting.GRAY));
        }
        r.proben().forEach(p -> t.add(Component.translatable("leerenwerk.probe.braucht", p.getItems().length == 0 ? "?" : p.getItems()[0].getHoverName()).withStyle(ChatFormatting.GOLD)));
        return t.toArray(Component[]::new);
    }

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
            knopf(g, x, y, 24, 24, "", false, b -> senden("seite", "", j * 4 + (jetzt + (b == 1 ? 3 : 1)) % 4), Component.translatable("leerenwerk.seite." + namen[i]),
                    Component.translatable("leerenwerk.seite.art." + art).withStyle(ChatFormatting.GRAY));
            g.fill(leftPos + x + 1, topPos + y + 18, leftPos + x + 23, topPos + y + 23, farben[jetzt]);
            String n = Component.translatable("leerenwerk.seite.kurz." + namen[i]).getString();
            g.drawString(font, n, leftPos + x + (24 - font.width(n)) / 2, topPos + y + 6, Farben.TEXT, false);
        }
        for (int i = 0; i < 4; i++) {
            int y = 23 + i * 11;
            g.fill(leftPos + 122, topPos + y + 1, leftPos + 128, topPos + y + 7, farben[i]);
            text(g, Component.translatable("leerenwerk.seite.name." + Seite.values()[i].name().toLowerCase(Locale.ROOT)), 132, y, Farben.TEXT, 90);
        }
        text(g, Component.translatable("leerenwerk.module"), 122, 73, Farben.LEISE, 100);
        module(g);
        boolean netz = z.getBoolean("insNetz");
        knopf(g, 9, 104, 210, 13, Component.translatable(netz ? "leerenwerk.insnetz.an" : "leerenwerk.insnetz.aus").getString(), netz, b -> senden("netz", "", netz ? 0 : 1), Component.translatable("leerenwerk.insnetz.hinweis"));
        text(g, Component.translatable("leerenwerk.werte", Math.round(z.getFloat("tempo") * 100), Math.round(z.getFloat("verbrauch") * 100)), 9, 121, Farben.LEISE, 210);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        if (menu.reiter == MaschinenMenu.REZEPTE && art() == 0) {
            oben -= (int) Math.signum(sy) * (hasShiftDown() ? ZEILEN : 1);
            return true;
        }
        return super.mouseScrolled(mx, my, sx, sy);
    }
}
