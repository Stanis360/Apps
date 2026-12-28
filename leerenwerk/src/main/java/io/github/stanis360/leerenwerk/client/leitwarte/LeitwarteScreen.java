package io.github.stanis360.leerenwerk.client.leitwarte;

import static io.github.stanis360.leerenwerk.client.leitwarte.Tafelbild.t;

import io.github.stanis360.leerenwerk.client.Farben;
import io.github.stanis360.leerenwerk.client.GrossScreen;
import io.github.stanis360.leerenwerk.leitwarte.LeitwarteBE;
import io.github.stanis360.leerenwerk.leitwarte.LeitwarteMenu;
import io.github.stanis360.leerenwerk.leitwarte.Meldend.Betrieb;
import io.github.stanis360.leerenwerk.leitwarte.Stand;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/** Die Leitwarte zum Bedienen: Übersicht, Maschinen, Produktion und Strom. */
final class LeitwarteScreen extends GrossScreen<LeitwarteMenu> {
    private static final String[] REITER = {"uebersicht", "maschinen", "produktion", "strom"};
    private static final int W = 300;
    private static final int H = 220;
    private static final int ZEILE = 21;
    private static int reiter;
    private static int zuletztFilter;

    private int rollen;
    private int rollenMax;

    LeitwarteScreen(LeitwarteMenu menu, Inventory inv, Component titel) {
        super(menu, inv, titel, W, H);
    }

    @Override
    protected void hinterReiter(GuiGraphics g) {
        int x = leftPos + 6;
        for (int i = 0; i < REITER.length; i++) {
            String s = t("reiter." + REITER[i]).getString();
            int w = font.width(s) + 12;
            boolean an = reiter == i;
            int y = topPos - (an ? 15 : 13);
            Farben.platte(g, x, y, w, 20);
            g.drawString(font, s, x + 6, y + 5, an ? Farben.BLAU : Farben.LEISE, false);
            int j = i;
            flaeche(x, y, w, topPos - y, b -> {
                reiter = j;
                rollen = 0;
            });
            x += w + 2;
        }
    }

    @Override
    protected void zeichnen(GuiGraphics g, float teil) {
        Stand s = menu.stand;
        if (s.zeit() < 0) {
            return;
        }
        String wo = menu.alter > 10 ? t("alt", menu.alter < 120 ? menu.alter + " s" : menu.alter / 60 + " min").getString() : t(s.netz() ? "amnetz" : "umkreis", s.alle()).getString();
        g.drawString(font, wo, leftPos + W - 9 - font.width(wo), topPos + 8, menu.alter > 10 ? Farben.ORANGE : Farben.LEISE, false);
        hinweis(leftPos + W - 9 - font.width(wo), topPos + 6, font.width(wo), 11, t(menu.alter > 10 ? "alt.hinweis" : s.netz() ? "amnetz.hinweis" : "umkreis.hinweis"));
        Tafelbild bild = new Tafelbild(new Leinwand.Menue(g), Palette.HELL, s);
        switch (reiter) {
            case 1 -> maschinen(g, s);
            case 2 -> produktion(g, s, bild);
            case 3 -> strom(g, s, bild);
            default -> uebersicht(g, s, bild);
        }
    }

    // ------------------------------------------------------------ Übersicht

    private void uebersicht(GuiGraphics g, Stand s, Tafelbild bild) {
        int lx = leftPos + 8;
        int ty = topPos + 21;
        bild.zahlen(lx, ty, 140, 46);
        bild.strom(lx, ty + 50, 140, 120);
        bild.stehend(lx + 144, ty, 140, 83);
        bild.stoffe(lx + 144, ty + 87, 140, 83);
        for (int i = 0; i < 3; i++) {
            int f = i + 1;
            flaeche(lx + i * 46, ty, 46, 46, b -> {
                zuletztFilter = f;
                reiter = 1;
                rollen = 0;
            });
        }
        flaeche(lx + 144, ty, 140, 83, b -> {
            zuletztFilter = 3;
            reiter = 1;
            rollen = 0;
        });
        flaeche(lx + 144, ty + 87, 140, 83, b -> reiter = 2);
        flaeche(lx, ty + 50, 140, 120, b -> reiter = 3);
        text(g, t("signal"), 9, 202, Farben.TEXT, 110);
        hinweis(leftPos + 9, topPos + 200, 110, 12, t("signal"), t("signal.hinweis").withStyle(ChatFormatting.GRAY));
        signalknopf(g, s, 122, "signal.strom", LeitwarteBE.SIGNAL_STROM);
        signalknopf(g, s, 208, "signal.voll", LeitwarteBE.SIGNAL_VOLL);
    }

    private void signalknopf(GuiGraphics g, Stand s, int x, String name, int bit) {
        boolean an = (s.signal() & bit) != 0;
        knopf(g, x, 198, 84, 15, t(name).getString(), an, b -> senden("signal", "", s.signal() ^ bit), t(name), t("signal.hinweis").withStyle(ChatFormatting.GRAY));
    }

    // ------------------------------------------------------------ Maschinen

    private double weg(GlobalPos ort) {
        return ort.dimension() != minecraft.level.dimension() ? 1e9 : Math.sqrt(ort.pos().distToCenterSqr(minecraft.player.position()));
    }

    private void maschinen(GuiGraphics g, Stand s) {
        int[] zahl = {s.alle(), s.laufen(), s.warten(), s.stehen()};
        String[] namen = {"alle", "laufen", "warten", "stehen"};
        for (int i = 0; i < 4; i++) {
            int j = i;
            knopf(g, 8 + i * 71, 21, 70, 14, t(namen[i]).getString() + " " + zahl[i], zuletztFilter == i, b -> {
                zuletztFilter = j;
                rollen = 0;
            });
        }
        Betrieb nur = zuletztFilter == 0 ? null : Betrieb.values()[zuletztFilter - 1];
        // Was steht, kommt zuerst, dann das Nächste.
        List<Stand.Eintrag> liste = s.maschinen().stream().filter(e -> nur == null || e.betrieb() == nur)
                .sorted(Comparator.comparingInt((Stand.Eintrag e) -> -e.betrieb().ordinal()).thenComparingDouble(e -> weg(e.ort()))).toList();
        int y = 39;
        int reihen = 8;
        rolle(g, y, reihen * ZEILE + 6, liste.size(), reihen);
        if (liste.isEmpty()) {
            text(g, t(nur == Betrieb.STEHT ? "nichtssteht" : "keine"), 14, y + 7, Farben.LEISE, 260);
        }
        for (int i = 0; i < Math.min(reihen, liste.size() - rollen); i++) {
            Stand.Eintrag e = liste.get(i + rollen);
            int zy = y + 3 + i * ZEILE;
            boolean maus = ueber(leftPos + 10, topPos + zy, 272, ZEILE);
            if (i > 0) {
                g.fill(leftPos + 12, topPos + zy - 1, leftPos + 280, topPos + zy, Farben.PLATTE);
            }
            if (maus) {
                g.fill(leftPos + 10, topPos + zy, leftPos + 282, topPos + zy + ZEILE, 0x3018A5D6);
            }
            g.renderItem(new ItemStack(e.block()), leftPos + 12, topPos + zy + 2);
            Component name = e.block().getName();
            text(g, name, 33, zy + 2, Farben.TEXT, 205);
            int farbe = switch (e.betrieb()) {
                case LAEUFT -> Farben.GRUEN;
                case WARTET -> Farben.ORANGE;
                default -> Farben.ROT;
            };
            g.fill(leftPos + 33, topPos + zy + 13, leftPos + 38, topPos + zy + 18, farbe);
            text(g, Component.translatable(e.grund()), 42, zy + 12, e.betrieb() == Betrieb.STEHT ? Farben.ROT : Farben.LEISE, 200);
            double weg = weg(e.ort());
            Component weit = weg > 1e8 ? Markierung.welt(e.ort()) : Component.literal(Math.round(weg) + " m");
            String w = Farben.kuerzen(font, weit.getString(), 60);
            g.drawString(font, w, leftPos + 280 - font.width(w), topPos + zy + 6, Farben.TEXT, false);
            hinweis(leftPos + 10, topPos + zy, 272, ZEILE, name, Component.translatable("leerenwerk.anlage.stufe", e.stufe()).withStyle(ChatFormatting.GRAY),
                    Component.translatable(e.grund()).withStyle(ChatFormatting.GRAY),
                    Component.literal(e.ort().pos().toShortString()).withStyle(ChatFormatting.GRAY), t("zeigen").withStyle(ChatFormatting.AQUA));
            flaeche(leftPos + 10, topPos + zy, 272, ZEILE, b -> {
                Markierung.setzen(e.ort(), name);
                // Mit der rechten Maustaste bleibt das Menü offen, um mehrere zu markieren.
                if (b == 0) {
                    onClose();
                }
            });
        }
    }

    /** Karte mit Rollbalken. */
    private void rolle(GuiGraphics g, int y, int h, int alle, int sichtbar) {
        rollenMax = Math.max(0, alle - sichtbar);
        rollen = Math.clamp(rollen, 0, rollenMax);
        Farben.karte(g, leftPos + 8, topPos + y, W - 16, h);
        if (rollenMax > 0) {
            int bahn = h - 4;
            int griff = Math.max(10, bahn * sichtbar / alle);
            int gy = topPos + y + 2 + (bahn - griff) * rollen / rollenMax;
            g.fill(leftPos + W - 14, topPos + y + 2, leftPos + W - 10, topPos + y + h - 2, Farben.VERTIEFT);
            g.fill(leftPos + W - 14, gy, leftPos + W - 10, gy + griff, Farben.BLAU);
        }
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        rollen = Math.clamp(rollen - (int) Math.signum(sy) * (reiter == 1 ? 3 : 2), 0, rollenMax);
        return true;
    }

    @Override
    public boolean mouseDragged(double mx, double my, int taste, double dx, double dy) {
        if (rollenMax > 0 && mx > leftPos + W - 18 && (reiter == 1 || reiter == 2)) {
            rollen = (int) Math.round(Math.clamp((my - topPos - 45) / 150, 0, 1) * rollenMax);
            return true;
        }
        return super.mouseDragged(mx, my, taste, dx, dy);
    }

    // ------------------------------------------------------------ Produktion

    private void produktion(GuiGraphics g, Stand s, Tafelbild bild) {
        text(g, t("produktion.hinweis"), 9, 23, Farben.LEISE, 282);
        List<Stand.Stoff> l = s.stoffe();
        int reihen = 10;
        rolle(g, 35, 177, (l.size() + 1) / 2, reihen);
        if (l.isEmpty()) {
            text(g, t("nichts"), 14, 42, Farben.LEISE, 260);
        }
        for (int i = 0; i < Math.min(reihen * 2, l.size() - rollen * 2); i++) {
            Stand.Stoff e = l.get(i + rollen * 2);
            int x = leftPos + 11 + i % 2 * 137;
            int y = topPos + 39 + i / 2 * 17;
            if (i / 2 % 2 == 1) {
                g.fill(x, y - 1, x + 135, y + 16, 0x18000000);
            }
            bild.stoff(e, x, y + 1, 134);
            hinweis(x, y - 1, 135, 17, Tafelbild.name(e), t("jemin", Tafelbild.menge(e)).withStyle(ChatFormatting.GRAY));
        }
    }

    // ------------------------------------------------------------ Strom

    private void strom(GuiGraphics g, Stand s, Tafelbild bild) {
        int lx = leftPos + 8;
        int ty = topPos + 21;
        bild.strom(lx, ty, 284, 96);
        Stand.Strombild b = s.strom();
        long je = b.je();
        if (b.akkus() > 0 && je != 0) {
            long sek = (je > 0 ? b.platz() - b.speicher() : b.speicher()) / Math.abs(je) / 20;
            hinweis(lx, ty + 75, 284, 20, t("akkus.je", (je > 0 ? "+" : "-") + Farben.kurz(Math.abs(je))),
                    Component.translatable(je > 0 ? "leerenwerk.akku.vollin" : "leerenwerk.akku.leerin").append(" " + dauer(sek)).withStyle(ChatFormatting.GRAY));
        }
        hinweis(lx, ty + 28, 284, 44, t("kurve"));
        posten(g, lx, topPos + 121, t("erzeuger"), s.posten().stream().filter(p -> p.erzeugt() > 0).toList(), true, Farben.BLAU);
        posten(g, lx + 144, topPos + 121, t("verbraucher"), s.posten().stream().filter(p -> p.verbraucht() > 0).toList(), false, Farben.ORANGE);
    }

    private static String dauer(long s) {
        return s < 60 ? s + " s" : s < 3600 ? s / 60 + " min" : s < 360000 ? String.format(Locale.GERMAN, "%.1f h", s / 3600.0) : "> 99 h";
    }

    private void posten(GuiGraphics g, int x, int y, Component titel, List<Stand.Posten> l, boolean erzeuger, int farbe) {
        Farben.karte(g, x, y, 140, 91);
        g.drawString(font, titel, x + 6, y + 5, Farben.LEISE, false);
        if (l.isEmpty()) {
            g.drawString(font, t("keiner"), x + 6, y + 19, Farben.LEISE, false);
            return;
        }
        long max = erzeuger ? l.getFirst().erzeugt() : l.getFirst().verbraucht();
        for (int i = 0; i < Math.min(4, l.size()); i++) {
            Stand.Posten p = l.get(i);
            int py = y + 17 + i * 18;
            long fe = erzeuger ? p.erzeugt() : p.verbraucht();
            g.renderItem(new ItemStack(p.block()), x + 4, py);
            String wert = Farben.kurz(fe);
            g.drawString(font, wert, x + 135 - font.width(wert), py + 2, Farben.TEXT, false);
            g.drawString(font, Farben.kuerzen(font, p.anzahl() + " × " + p.block().getName().getString(), 108 - font.width(wert)), x + 23, py + 2, Farben.TEXT, false);
            g.fill(x + 23, py + 13, x + 135, py + 15, Farben.VERTIEFT);
            g.fill(x + 23, py + 13, x + 23 + (int) Math.max(1, 112 * fe / Math.max(1, max)), py + 15, farbe);
            hinweis(x + 4, py, 132, 17, Component.literal(p.anzahl() + " × ").append(p.block().getName()), Component.literal(wert + " FE/t").withStyle(ChatFormatting.GRAY));
        }
        if (l.size() > 4) {
            hinweis(x, y, 140, 16, l.subList(4, l.size()).stream().limit(12).map(p -> Component.literal(p.anzahl() + " × ").append(p.block().getName())
                    .append("  " + Farben.kurz(erzeuger ? p.erzeugt() : p.verbraucht()) + " FE/t")).toArray(Component[]::new));
            String mehr = "+" + (l.size() - 4);
            g.drawString(font, mehr, x + 135 - font.width(mehr), y + 5, Farben.LEISE, false);
        }
    }
}
