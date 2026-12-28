package io.github.stanis360.leerenwerk.client.leitwarte;

import io.github.stanis360.leerenwerk.client.Farben;
import io.github.stanis360.leerenwerk.leitwarte.Stand;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;

/** Die Karten der Leitwarte. Jede passt sich an ihren Platz an, vom einzelnen Block bis zur ganzen Wand. */
final class Tafelbild {
    private static final int LUECKE = 4;

    private final Leinwand l;
    private final Palette p;
    private final Stand s;

    Tafelbild(Leinwand l, Palette p, Stand s) {
        this.l = l;
        this.p = p;
        this.s = s;
    }

    static MutableComponent t(String schluessel, Object... werte) {
        return Component.translatable("leerenwerk.leitwarte." + schluessel, werte);
    }

    /** @param bloeckeX Größe in Blöcken, danach richtet sich die Aufteilung */
    void malen(float x, float y, float w, float h, int bloeckeX, int bloeckeY) {
        if (bloeckeX == 1) {
            // Ein Turm: oben die Ampel, darunter Strom und Produktion, so weit der Platz reicht.
            float eins = h / bloeckeY;
            ampel(x, y, w, bloeckeY == 1 ? h : eins - LUECKE / 2f);
            if (bloeckeY > 1) {
                float strom = bloeckeY > 3 ? eins * 2 : h - eins;
                strom(x, y + eins + LUECKE / 2f, w, strom - LUECKE);
                if (bloeckeY > 3) {
                    stehend(x, y + eins * 3 + LUECKE / 2f, w, h - eins * 3 - LUECKE / 2f);
                }
            }
            return;
        }
        if (bloeckeY == 1) {
            float eins = w / bloeckeX;
            ampel(x, y, eins - LUECKE / 2f, h);
            float rest = w - eins - LUECKE / 2f;
            float strom = bloeckeX > 3 ? eins * 2 : rest;
            strom(x + eins + LUECKE / 2f, y, strom, h);
            if (bloeckeX > 3) {
                stehend(x + eins * 3 + LUECKE * 1.5f, y, w - eins * 3 - LUECKE * 1.5f, h);
            }
            return;
        }
        if (bloeckeX > 2 && bloeckeY > 2) {
            kopf(x + 1, y + 1, w - 2);
            y += 13;
            h -= 13;
        }
        float oben = bloeckeY == 2 ? 40 : 46;
        if (bloeckeX == 2) {
            zahlen(x, y, w, oben);
            float rest = h - oben - LUECKE;
            float a = bloeckeY == 2 ? 41 : rest * 0.42f;
            strom(x, y + oben + LUECKE, w, a);
            y += oben + a + LUECKE * 2;
            rest -= a + LUECKE;
            if (bloeckeY > 2) {
                stehend(x, y, w, (rest - LUECKE) / 2);
                stoffe(x, y + (rest + LUECKE) / 2, w, (rest - LUECKE) / 2);
            } else {
                stehend(x, y, w, rest);
            }
            return;
        }
        int spalten = bloeckeX > 5 ? 3 : 2;
        float sw = (w - LUECKE * (spalten - 1)) / spalten;
        zahlen(x, y, sw, oben);
        strom(x, y + oben + LUECKE, sw, h - oben - LUECKE);
        float sx = x + sw + LUECKE;
        if (spalten == 3) {
            stehend(sx, y, sw, h);
            stoffe(sx + sw + LUECKE, y, sw, h);
        } else {
            float mitte = (h - LUECKE) / 2;
            stehend(sx, y, sw, mitte);
            stoffe(sx, y + mitte + LUECKE, sw, mitte);
        }
    }

    void karte(float x, float y, float w, float h) {
        l.flaeche(x, y, w, h, p.kante());
        l.hoeher();
        l.flaeche(x + 1, y + 1, w - 2, h - 2, p.karte());
        l.hoeher();
    }

    void karteEnde() {
        l.tiefer();
        l.tiefer();
    }

    private void kopf(float x, float y, float w) {
        String wo = t(s.netz() ? "amnetz" : "umkreis", s.alle()).getString();
        l.rechts(wo, x + w, y, 1, p.leise());
        l.text(Component.translatable("block.leerenwerk.leitwarte"), x, y, 1, p.blau(), w - l.breite(wo, 1) - 6);
    }

    // ------------------------------------------------------------ Maschinen

    /** Drei Lampen mit Zahl. Aus der Ferne zählt nur, welche Farbe unten leuchtet. */
    void ampel(float x, float y, float w, float h) {
        karte(x, y, w, h);
        int[] zahl = {s.stehen(), s.warten(), s.laufen()};
        int[] farbe = {p.rot(), p.orange(), p.gruen()};
        float reihe = (h - 4) / 3;
        float lampe = Math.min(reihe - 3, w * 0.36f);
        for (int i = 0; i < 3; i++) {
            float ly = y + 2 + i * reihe + (reihe - lampe) / 2;
            lampe(x + 5, ly, lampe, zahl[i] > 0 ? farbe[i] : Palette.mischen(p.spur(), farbe[i], 0.18f));
            String n = Farben.kurz(zahl[i]);
            float gross = Math.min(1.5f, (w - lampe - 12) / l.font.width(n));
            l.rechts(n, x + w - 5, y + 2 + i * reihe + (reihe - 7 * gross) / 2, gross, zahl[i] > 0 ? p.text() : p.leise());
        }
        karteEnde();
    }

    private void lampe(float x, float y, float d, int farbe) {
        float k = d / 4;
        l.flaeche(x + k, y, d - 2 * k, d, farbe);
        l.flaeche(x, y + k, k, d - 2 * k, farbe);
        l.flaeche(x + d - k, y + k, k, d - 2 * k, farbe);
    }

    /** Laufen, warten, stehen nebeneinander, darunter ihr Anteil. */
    void zahlen(float x, float y, float w, float h) {
        karte(x, y, w, h);
        int[] zahl = {s.laufen(), s.warten(), s.stehen()};
        int[] farbe = {p.gruen(), p.orange(), p.rot()};
        String[] name = {"laufen", "warten", "stehen"};
        float spalte = (w - 10) / 3;
        for (int i = 0; i < 3; i++) {
            float sx = x + 6 + i * spalte;
            l.text(Farben.kurz(zahl[i]), sx, y + 5, 2, zahl[i] == 0 ? p.leise() : farbe[i]);
            l.text(t(name[i]), sx, y + h - 19, 1, p.leise(), spalte - 2);
        }
        float bx = x + 6;
        float breit = w - 12;
        l.flaeche(bx, y + h - 8, breit, 4, p.spur());
        l.hoeher();
        for (int i = 0; i < 3 && s.alle() > 0; i++) {
            float teil = breit * zahl[i] / s.alle();
            if (teil > 0) {
                l.flaeche(bx, y + h - 8, Math.max(1, teil - 1), 4, farbe[i]);
                bx += teil;
            }
        }
        l.tiefer();
        karteEnde();
    }

    void stehend(float x, float y, float w, float h) {
        karte(x, y, w, h);
        List<Stand.Gruppe> g = s.stehend();
        titel(w < 60 ? Component.empty() : t(w < 125 ? "stehen" : "stehend"), x, y, w, g.isEmpty() ? "" : Farben.kurz(s.stehen()), p.rot());
        float ly = y + 16;
        int platz = (int) ((y + h - 2 - ly) / 18);
        if (w < 60) {
            // Für Worte ist es zu schmal, Bild und Anzahl gehen noch.
            for (int i = 0; i < Math.min(platz, g.size()); i++) {
                l.ding(new ItemStack(g.get(i).block()), x + 5, ly + 1 + i * 18, 14);
                l.rechts(String.valueOf(g.get(i).anzahl()), x + w - 6, ly + 5 + i * 18, 1, p.rot());
            }
            karteEnde();
            return;
        }
        if (g.isEmpty()) {
            l.text(t("nichtssteht"), x + 6, ly + 2, 1, p.gruen(), w - 12);
        }
        for (int i = 0; i < Math.min(platz, g.size()); i++) {
            if (i == platz - 1 && i > 0 && g.size() > platz) {
                int rest = g.subList(i, g.size()).stream().mapToInt(Stand.Gruppe::anzahl).sum();
                l.text(t("weitere", rest), x + 6, ly + 5, 1, p.leise(), w - 12);
                break;
            }
            Stand.Gruppe e = g.get(i);
            l.ding(new ItemStack(e.block()), x + 5, ly + 1, 14);
            MutableComponent name = e.anzahl() > 1 ? Component.literal(e.anzahl() + " × ").append(e.block().getName()) : e.block().getName();
            l.text(name, x + 23, ly, 1, p.text(), w - 28);
            l.text(Component.translatable(e.grund()), x + 23, ly + 9, 0.75f, p.rot(), w - 28);
            ly += 18;
        }
        karteEnde();
    }

    private void titel(Component name, float x, float y, float w, String wert, int farbe) {
        l.rechts(wert, x + w - 6, y + 5, 1, farbe);
        l.text(name, x + 6, y + 5, 1, p.leise(), w - 16 - l.breite(wert, 1));
    }

    // ------------------------------------------------------------ Strom

    void strom(float x, float y, float w, float h) {
        karte(x, y, w, h);
        Stand.Strombild b = s.strom();
        float ix = x + 6;
        float iw = w - 12;
        float ly = y + 5;
        boolean schmal = iw < 90;
        ly = wert(t("erzeugt"), "+", b.erzeugt(), p.blau(), ix, ly, iw);
        ly = wert(t("verbraucht"), "-", b.verbraucht(), p.orange(), ix, ly, iw);
        float unten = y + h - 5;
        if (b.akkus() > 0 && unten - ly >= 8) {
            boolean text = unten - ly >= 19;
            unten -= 5;
            l.flaeche(ix, unten, iw, 5, p.spur());
            l.hoeher();
            float voll = (float) Math.clamp((double) b.speicher() / Math.max(1, b.platz()), 0, 1);
            l.flaeche(ix, unten, iw * voll, 5, p.orange());
            l.tiefer();
            if (text) {
                unten -= 10;
                String wert = iw < 60 ? Math.round(voll * 100) + " %" : Farben.kurz(b.speicher()) + (schmal ? "" : " / " + Farben.kurz(b.platz())) + " FE";
                l.rechts(wert, ix + iw, unten, 1, p.text());
                l.text(iw < 60 ? Component.empty() : t("akkus"), ix, unten, 1, p.leise(), iw - l.breite(wert, 1) - 4);
            }
            unten -= 5;
        }
        if (unten - ly >= 14) {
            kurve(ix, ly + 1, iw, unten - ly - 1);
        }
        karteEnde();
    }

    /** Ist es eng, ersetzt das Vorzeichen das Wort. */
    private float wert(Component name, String zeichen, long fe, int farbe, float x, float y, float w) {
        String zahl = (w < 90 ? zeichen : "") + Farben.kurz(fe) + (w < 60 ? "" : " FE/t");
        l.flaeche(x, y + 1, 5, 5, farbe);
        l.rechts(zahl, x + w, y, Math.min(1, (w - 8) / l.font.width(zahl)), p.text());
        if (w >= 90) {
            l.text(name, x + 9, y, 1, p.leise(), w - 13 - l.breite(zahl, 1));
        }
        return y + 11;
    }

    /** Erzeugung als Fläche, Verbrauch als Linie darüber. Beide auf derselben Skala ab null. */
    void kurve(float x, float y, float w, float h) {
        long[] e = s.strom().erzeugtVorher();
        long[] v = s.strom().verbrauchtVorher();
        l.flaeche(x, y, w, h, p.spur());
        l.hoeher();
        long max = 1;
        for (int i = 0; i < e.length; i++) {
            max = Math.max(max, Math.max(e[i], i < v.length ? v[i] : 0));
        }
        l.flaeche(x, y + h / 2, w, 0.5f, Palette.mischen(p.spur(), p.leise(), 0.35f));
        l.hoeher();
        int punkte = 61;
        float b = w / punkte;
        float raum = h - 3;
        float vorher = -1;
        int flaeche = Palette.mischen(p.spur(), p.blau(), 0.55f);
        for (int i = 0; i < e.length; i++) {
            float px = x + w - (e.length - i) * b;
            float eh = raum * e[i] / max;
            if (e[i] > 0) {
                l.flaeche(px, y + h - eh, b, eh, flaeche);
            }
            l.hoeher();
            if (e[i] > 0) {
                l.flaeche(px, y + h - eh - 0.5f, b, 1, p.blau());
            }
            if (i < v.length) {
                float vy = y + h - raum * v[i] / max - 1;
                l.hoeher();
                l.flaeche(px, vy, b, 1, p.orange());
                if (vorher >= 0 && Math.abs(vy - vorher) > 1) {
                    l.flaeche(px, Math.min(vy, vorher), 1, Math.abs(vy - vorher) + 1, p.orange());
                }
                l.tiefer();
                vorher = vy;
            }
            l.tiefer();
        }
        l.tiefer();
        l.tiefer();
    }

    // ------------------------------------------------------------ Produktion

    void stoffe(float x, float y, float w, float h) {
        karte(x, y, w, h);
        titel(t(w < 130 ? "jeminute.kurz" : "jeminute"), x, y, w, "", p.leise());
        int reihen = (int) ((h - 18) / 15);
        int spalten = w > 230 ? 2 : 1;
        if (s.stoffe().isEmpty()) {
            l.text(t("nichts"), x + 6, y + 18, 1, p.leise(), w - 12);
        }
        float sw = (w - 8 - (spalten - 1) * 4) / spalten;
        for (int i = 0; i < Math.min(reihen * spalten, s.stoffe().size()); i++) {
            stoff(s.stoffe().get(i), x + 4 + i / reihen * (sw + 4), y + 16 + i % reihen * 15, sw);
        }
        karteEnde();
    }

    static Component name(Stand.Stoff s) {
        return s.was() instanceof Fluid f ? f.getFluidType().getDescription() : ((Item) s.was()).getDescription();
    }

    static String menge(Stand.Stoff s) {
        return Farben.kurz(s.menge()) + (s.was() instanceof Fluid ? " mB" : "");
    }

    void stoff(Stand.Stoff e, float x, float y, float w) {
        if (e.was() instanceof Fluid f) {
            l.fluessig(f, x + 1, y, 13);
        } else {
            l.ding(new ItemStack((Item) e.was()), x + 1, y, 13);
        }
        String m = menge(e);
        l.rechts(m, x + w - 2, y + 3, 1, p.text());
        l.text(name(e), x + 18, y + 3, 1, p.text(), w - 24 - l.breite(m, 1));
    }
}
