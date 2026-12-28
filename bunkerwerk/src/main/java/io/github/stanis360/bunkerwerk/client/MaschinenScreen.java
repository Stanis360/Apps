package io.github.stanis360.bunkerwerk.client;

import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import io.github.stanis360.bunkerwerk.Inhalt;
import io.github.stanis360.bunkerwerk.Stufe;
import io.github.stanis360.bunkerwerk.maschine.MaschinenBE;
import io.github.stanis360.bunkerwerk.maschine.Rezept;
import io.github.stanis360.bunkerwerk.maschine.Rezepte;
import io.github.stanis360.bunkerwerk.me.Angebot;
import io.github.stanis360.bunkerwerk.me.Zustand;
import io.github.stanis360.bunkerwerk.net.Netz;
import io.github.stanis360.bunkerwerk.net.WerksMenu;
import java.util.ArrayList;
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
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.fluids.FluidStack;
import org.jetbrains.annotations.Nullable;

/** Das Menü der 72 Maschinen: links hinein, rechts heraus, darunter Strom und ein Satz, was los ist. Die Rezeptliste klappt rechts auf. */
public final class MaschinenScreen extends WerksScreen<WerksMenu> {
    private static final int LISTE_B = 150;
    private static final int ZEILE = 20;
    private static final int SICHTBAR = 9;
    /** Ob die Liste offen ist, gilt für alle Maschinen, bis man sie zuklappt. */
    private static boolean liste;

    private final MaschinenBE be;
    private final Inhalt.Halle halle;
    private EditBox suche;
    private String gesucht = "";
    private final Rolle rolle = new Rolle();

    public MaschinenScreen(WerksMenu m, Inventory inv, Component titel) {
        super(m, inv, titel, WerksMenu.BREITE, WerksMenu.HOEHE);
        be = (MaschinenBE) m.be;
        halle = Inhalt.halle(be.art().halle());
    }

    @Override
    protected int akzent() {
        return halle.farbe();
    }

    public String maschine() {
        return be.art().id();
    }

    /** Was über das Fenster hinausragt, dort soll JEI nichts hinlegen. */
    public List<Rect2i> extra() {
        return liste ? List.of(new Rect2i(leftPos + imageWidth, topPos, LISTE_B + 4, imageHeight)) : List.of();
    }

    @Override
    protected void init() {
        super.init();
        if (liste) {
            leftPos = Math.max(2, (width - imageWidth - LISTE_B - 2) / 2);
            suche = suchfeld(imageWidth + 24, 25, LISTE_B - 32, t("menue.suche"));
            suche.setValue(gesucht);
            suche.setResponder(x -> {
                gesucht = x;
                rolle.oben = 0;
            });
        }
    }

    private void aktion(String was, CompoundTag t) {
        Netz.druecken(menu, was, t);
    }

    private void rezeptAktion(String was, RecipeHolder<Rezept> h) {
        CompoundTag t = new CompoundTag();
        t.putString("rezept", h.id().toString());
        aktion(was, t);
    }

    @Override
    protected void zeichnen() {
        CompoundTag d = menu.daten;
        fenster(0, 0, imageWidth, imageHeight);
        kopf(imageWidth, title, 150);
        boolean netz = d.getBoolean("netz");
        kopfrechts(netz);

        faecher();
        ListTag tanks = d.getList("tanks", Tag.TAG_COMPOUND);
        int fassung = d.getInt("tankFassung");
        for (int i = 0; i < 4; i++) {
            tank(i, i < 2 ? 6 + i * 9 : 179 + (i - 2) * 9, 33, i < tanks.size() ? FluidStack.parseOptional(minecraft.level.registryAccess(), tanks.getCompound(i)) : FluidStack.EMPTY, fassung);
        }
        mitte(d);
        // Schalter und Rezepte
        boolean ein = d.getBoolean("ein");
        knopf(202, 33, 48, 17, t(ein ? "menue.ein" : "menue.aus"), ein, true, t(ein ? "menue.ausschalten" : "menue.einschalten"), () -> aktion("ein", new CompoundTag()));
        knopf(202, 53, 48, 17, t("menue.rezepte"), liste, true, t("menue.rezepte.hilfe"), () -> {
            liste = !liste;
            rebuildWidgets();
        });
        strom(d);
        zustand(d);
        seiten(d, netz);
        if (liste) {
            liste(d);
        }
    }

    private void kopfrechts(boolean netz) {
        int x = imageWidth - 7;
        if (menu.fern && ZentralenClient.rueckweg != null) {
            x -= 14;
            knopf(x, 2, 15, 15, Zeichen.ZURUECK, ScreenStift.TEXT, false, true, t("menue.zurueck"), ZentralenClient::zurueck);
            x -= 4;
        }
        Component n = t(netz ? "menue.netz" : "menue.kein_netz");
        x -= font.width(n);
        s.text(n, x, 6, netz ? ScreenStift.GRUEN : ScreenStift.LEISE);
        zeichen(Zeichen.NETZ, x - 14, 3, netz ? ScreenStift.GRUEN : 0x66717D);
        hinweis(x - 14, 2, font.width(n) + 14, 14, n, t(netz ? "menue.netz.hilfe" : "menue.kein_netz.hilfe").withStyle(ChatFormatting.GRAY));
    }

    private void tank(int i, int x, int y, FluidStack f, int fassung) {
        mulde(x, y, 9, 36);
        if (!f.isEmpty()) {
            int h = Math.clamp((long) f.getAmount() * 34 / Math.max(1, fassung), 1, 34);
            fluid(f, x + 1, y + 35 - h, 7, h);
        }
        for (int k = 1; k < 4; k++) {
            s.rect(x + 1, y + k * 9, 3, 1, 0x80000000);
        }
        feld(x, y, 9, 36, f.isEmpty() ? null : k -> {
            if (Screen.hasShiftDown()) {
                CompoundTag t = new CompoundTag();
                t.putInt("tank", i);
                aktion("leeren", t);
            }
        }, () -> f.isEmpty() ? List.of(t(i < 2 ? "menue.tank.ein" : "menue.tank.aus"), t("menue.leer").withStyle(ChatFormatting.GRAY))
                : List.of(f.getHoverName(), Component.literal(ScreenStift.genau(f.getAmount()) + " / " + ScreenStift.genau(fassung) + " mB").withStyle(ChatFormatting.GRAY),
                        t("menue.tank.leeren").withStyle(ChatFormatting.DARK_GRAY)));
    }

    /** Was gerade entsteht, darunter der Fortschritt. */
    private void mitte(CompoundTag d) {
        RecipeHolder<Rezept> h = Rezepte.finde(minecraft.level, ResourceLocation.tryParse(d.getString("laeuft").isEmpty() ? "x:x" : d.getString("laeuft")));
        double f = d.getDouble("fortschritt");
        RecipeHolder<Rezept> zeigen = h != null ? h : gewaehlt(d);
        int x = 110;
        if (zeigen != null) {
            ware(ergebnis(zeigen.value()), x - 8, 33);
            if (h == null) {
                s.g.pose().pushPose();
                s.g.pose().translate(0, 0, 200);
                s.rect(x - 8, 33, 16, 16, 0xB0000000 | ScreenStift.GRUND);
                s.g.pose().popPose();
                zeichen(Zeichen.NADEL, x + 6, 28, ScreenStift.lesbar(akzent()));
            } else if (d.getInt("laeuftAnzahl") > 1) {
                anzahl(ScreenStift.menge(d.getInt("laeuftAnzahl")) + "×", x - 8, 33, 0xFFFFFF);
            }
            feld(x - 8, 33, 16, 16, null, () -> rezeptText(zeigen, d, false));
        }
        pfeil(84, 52, 52, h == null ? 0 : f);
        String unten = h == null ? "" : ScreenStift.zeit((int) Math.ceil(h.value().zeit() * (1 - f)));
        s.mittig(net.minecraft.network.chat.FormattedText.of(unten), x, 64, ScreenStift.LEISE, 1);
    }

    private void pfeil(int x, int y, int b, double f) {
        int voll = (int) Math.round(b * f);
        for (int i = 0; i < b; i++) {
            int spitze = b - i;
            int h = spitze <= 5 ? spitze * 2 - 1 : 5;
            s.rect(x + i, y + 4.5f - h / 2f, 1, h, i < voll ? ScreenStift.lesbar(akzent()) : 0x38424D);
        }
    }

    private void strom(CompoundTag d) {
        long da = d.getLong("strom");
        long max = Math.max(1, d.getLong("fassung"));
        long l = d.getLong("leistung");
        zeichen(Zeichen.STROM, 6, 78, ScreenStift.GELB);
        mulde(20, 79, 230, 11);
        s.rect(21, 80, 228 * Math.min(1f, (float) da / max), 9, 0x8A6A12);
        s.rect(21, 80, 228 * Math.min(1f, (float) da / max), 1, 0xC79A25);
        s.text(net.minecraft.network.chat.FormattedText.of(ScreenStift.menge(da) + " / " + ScreenStift.menge(max) + " FE"), 25, 81, ScreenStift.TEXT);
        if (l != 0) {
            s.rechtsbuendig(net.minecraft.network.chat.FormattedText.of(ScreenStift.genau(l) + " FE/t"), 246, 81, ScreenStift.TEXT, 1);
        }
        hinweis(6, 78, 244, 13, t("menue.strom"), Component.literal(ScreenStift.genau(da) + " / " + ScreenStift.genau(max) + " FE").withStyle(ChatFormatting.GRAY),
                t("menue.strom.hilfe").withStyle(ChatFormatting.DARK_GRAY));
    }

    /** Der eine Satz, der alles sagt. */
    private void zustand(CompoundTag d) {
        Zustand z = Zustand.values()[d.getInt("zustand")];
        Component m = lesen(d.getString("meldung"));
        Component satz = switch (z) {
            case LAEUFT -> t("satz.laeuft", m);
            case FEHLT -> m;
            default -> t("satz." + z.name().toLowerCase(Locale.ROOT));
        };
        mulde(6, 94, 244, 16);
        s.rect(7, 95, 3, 14, ScreenStift.farbe(z));
        s.eingepasst(satz, 15, 98, 232, z == Zustand.BEREIT || z == Zustand.AUS ? ScreenStift.LEISE : ScreenStift.lesbar(ScreenStift.farbe(z)), 1);
        // Eine Zeile Hilfe, was zu tun ist
        String rat = switch (z) {
            case KEIN_STROM -> "rat.kein_strom";
            case VOLL -> "rat.voll";
            case FEHLT -> "rat.fehlt";
            case BEREIT -> d.getBoolean("netz") ? "rat.bereit_netz" : "rat.bereit";
            case AUS -> "rat.aus";
            case LAEUFT -> d.getInt("bestellt") > 0 ? "rat.bestellt" : null;
        };
        if (rat != null) {
            s.eingepasst(t(rat, d.getInt("bestellt")), 8, 115, 240, ScreenStift.LEISE, 1);
        }
    }

    /** Links vom Inventar die Stufe, rechts die offenen Bestellungen. */
    private void seiten(CompoundTag d, boolean netz) {
        int st = Math.max(1, d.getInt("stufe"));
        int f = Stufe.farbe(st);
        mulde(6, 139, 36, 77);
        s.mittig(t("menue.stufe"), 24, 144, ScreenStift.LEISE, 0.75f);
        s.mittig(net.minecraft.network.chat.FormattedText.of(String.valueOf(st)), 24.5f, 154, f, 2);
        for (int i = 0; i < 5; i++) {
            s.rect(11 + i * 5.4f, 174, 4, 4, i < st ? f : 0x2B323A);
        }
        s.mittig(net.minecraft.network.chat.FormattedText.of(Stufe.gleichzeitig(st) + "×"), 24, 186, ScreenStift.TEXT, 1);
        s.mittig(t("menue.zugleich"), 24, 198, ScreenStift.LEISE, 0.65f);
        hinweis(6, 139, 36, 77, Component.translatable("text.bunkerwerk.stufe", st, Stufe.gleichzeitig(st)).withColor(f),
                (st < 5 ? t("menue.stufe.hilfe", st + 1) : t("menue.stufe.hoechste")).withStyle(ChatFormatting.GRAY));
        // Darüber sitzt der Sortierknopf mancher Mods
        mulde(214, 158, 36, 58);
        s.mittig(t("menue.bestellt"), 232, 162, ScreenStift.LEISE, 0.65f);
        s.mittig(net.minecraft.network.chat.FormattedText.of(netz ? ScreenStift.menge(d.getInt("bestellt")) : "–"), 232, 170, netz ? ScreenStift.TEXT : 0x66717D, 1.5f);
        long an = angebotene(d);
        s.mittig(t("menue.angebote"), 232, 189, ScreenStift.LEISE, 0.65f);
        s.mittig(net.minecraft.network.chat.FormattedText.of(String.valueOf(an)), 232, 197, ScreenStift.TEXT, 1.5f);
        hinweis(214, 158, 36, 58, t("menue.bestellt.hilfe"), t("menue.angebote.hilfe").withStyle(ChatFormatting.GRAY));
    }

    private long angebotene(CompoundTag d) {
        var um = umgeschaltet(d);
        return Rezepte.von(minecraft.level, maschine()).stream().filter(h -> h.value().netz() != um.contains(h.id().toString())).count();
    }

    private static java.util.Set<String> umgeschaltet(CompoundTag d) {
        java.util.Set<String> um = new java.util.HashSet<>();
        d.getList("umgeschaltet", Tag.TAG_STRING).forEach(x -> um.add(x.getAsString()));
        return um;
    }

    @Nullable
    private RecipeHolder<Rezept> gewaehlt(CompoundTag d) {
        return d.getString("gewaehlt").isEmpty() ? null : Rezepte.finde(minecraft.level, ResourceLocation.tryParse(d.getString("gewaehlt")));
    }

    // ------------------------------------------------------------ Rezeptliste

    static AEKey ergebnis(Rezept r) {
        return r.aus().isEmpty() ? AEFluidKey.of(r.fluidAus().getFirst().fluid()) : AEItemKey.of(r.aus().getFirst().item());
    }

    private void liste(CompoundTag d) {
        int x = imageWidth + 2;
        fenster(x, 0, LISTE_B, imageHeight);
        s.rect(x + 2, 2, LISTE_B - 4, 15, ScreenStift.FLAECHE);
        s.rect(x + 2, 17, LISTE_B - 4, 2, akzent());
        List<RecipeHolder<Rezept>> alle = passende();
        s.text(t("menue.rezepte"), x + 7, 6, ScreenStift.TEXT);
        s.rechtsbuendig(net.minecraft.network.chat.FormattedText.of(String.valueOf(alle.size())), x + LISTE_B - 7, 6, ScreenStift.LEISE, 1);
        mulde(x + 5, 22, LISTE_B - 10, 14);
        zeichen(Zeichen.LUPE, x + 7, 23, ScreenStift.LEISE);
        var um = umgeschaltet(d);
        int oben = rollen(rolle, x + 5, 39, LISTE_B - 10, ZEILE, SICHTBAR, alle.size());
        int b = LISTE_B - 10 - (alle.size() > SICHTBAR ? 6 : 0);
        for (int i = 0; i < SICHTBAR && oben + i < alle.size(); i++) {
            RecipeHolder<Rezept> h = alle.get(oben + i);
            int y = 39 + i * ZEILE;
            boolean fest = h.id().toString().equals(d.getString("gewaehlt"));
            boolean heiss = ueber(x + 5, y, b - 20, ZEILE - 1);
            s.rect(x + 5, y, b, ZEILE - 1, fest ? ScreenStift.misch(akzent(), 0x101318, 0.55f) : heiss ? 0x323B46 : ScreenStift.FLAECHE);
            if (fest) {
                s.rect(x + 5, y, 2, ZEILE - 1, ScreenStift.lesbar(akzent()));
            }
            AEKey k = ergebnis(h.value());
            ware(k, x + 8, y + 1);
            int n = h.value().aus().isEmpty() ? 0 : h.value().aus().getFirst().anzahl();
            if (n > 1) {
                anzahl(String.valueOf(n), x + 8, y + 1, 0xFFFFFF);
            }
            s.eingepasst(k.getDisplayName(), x + 27, y + 2, b - 46, ScreenStift.TEXT, 1);
            s.eingepasst(zutatenKurz(h.value()), x + 27, y + 11.5f, b - 46, ScreenStift.LEISE, 0.75f);
            feld(x + 5, y, b - 20, ZEILE - 1, kn -> rezeptAktion("waehlen", h), () -> rezeptText(h, d, true));
            boolean an = h.value().netz() != um.contains(h.id().toString());
            knopf(x + 5 + b - 18, y + 2, 16, 15, Zeichen.NETZ, an ? ScreenStift.GRUEN : 0x66717D, false, true, t(an ? "menue.anbieten.an" : "menue.anbieten.aus"), () -> rezeptAktion("anbieten", h));
        }
        if (alle.isEmpty()) {
            s.mittig(t("menue.nichts"), x + LISTE_B / 2f, 60, ScreenStift.LEISE, 1);
        }
    }

    private List<RecipeHolder<Rezept>> passende() {
        String q = gesucht.toLowerCase(Locale.ROOT).trim();
        List<RecipeHolder<Rezept>> l = new ArrayList<>(Rezepte.von(minecraft.level, maschine()));
        l.removeIf(h -> !q.isEmpty() && !ergebnis(h.value()).getDisplayName().getString().toLowerCase(Locale.ROOT).contains(q)
                && !zutatenKurz(h.value()).getString().toLowerCase(Locale.ROOT).contains(q));
        // Was so heißt wie gesucht, steht vor dem, was es nur als Zutat braucht
        l.sort(java.util.Comparator.<RecipeHolder<Rezept>, Boolean>comparing(h -> !ergebnis(h.value()).getDisplayName().getString().toLowerCase(Locale.ROOT).contains(q))
                .thenComparing(h -> ergebnis(h.value()).getDisplayName().getString(), String.CASE_INSENSITIVE_ORDER));
        return l;
    }

    private static MutableComponent zutatenKurz(Rezept r) {
        MutableComponent c = Component.empty();
        for (Rezept.Zutat z : r.ein()) {
            c.append(c.getSiblings().isEmpty() ? "" : ", ").append(Angebot.vertreter(z.zutat()).getHoverName());
        }
        r.fluidEin().forEach(m -> c.append(c.getSiblings().isEmpty() ? "" : ", ").append(m.stapel(1).getHoverName()));
        return c;
    }

    private static List<Component> rezeptText(RecipeHolder<Rezept> h, CompoundTag d, boolean waehlbar) {
        Rezept r = h.value();
        List<Component> l = new ArrayList<>();
        r.aus().forEach(a -> l.add(Component.literal(a.anzahl() + "× ").append(a.item().getDescription()).append(a.sicher() ? "" : " (" + ScreenStift.prozent(a.chance()) + ")")));
        r.fluidAus().forEach(m -> l.add(Component.literal(ScreenStift.genau(m.menge()) + " mB ").append(m.stapel(1).getHoverName())));
        l.add(t("menue.aus_zutaten").withStyle(ChatFormatting.DARK_GRAY));
        r.ein().forEach(z -> l.add(Component.literal(" " + z.anzahl() + "× ").append(Angebot.vertreter(z.zutat()).getHoverName()).withStyle(ChatFormatting.GRAY)));
        r.fluidEin().forEach(m -> l.add(Component.literal(" " + ScreenStift.genau(m.menge()) + " mB ").append(m.stapel(1).getHoverName()).withStyle(ChatFormatting.GRAY)));
        l.add(Component.literal(ScreenStift.zeit(r.zeit()) + "  ·  " + ScreenStift.genau(r.fe()) + " FE/t").withStyle(ChatFormatting.GOLD));
        if (waehlbar) {
            l.add(t(h.id().toString().equals(d.getString("gewaehlt")) ? "menue.abwaehlen" : "menue.waehlen").withStyle(ChatFormatting.YELLOW));
        }
        return l;
    }

    @Override
    protected boolean hasClickedOutside(double x, double y, int links, int oben, int knopf) {
        return super.hasClickedOutside(x, y, links, oben, knopf) && !(liste && x >= links + imageWidth && x < links + imageWidth + LISTE_B + 2 && y >= oben && y < oben + imageHeight);
    }
}
