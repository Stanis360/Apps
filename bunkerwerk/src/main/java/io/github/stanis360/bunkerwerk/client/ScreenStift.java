package io.github.stanis360.bunkerwerk.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.stanis360.bunkerwerk.me.Zustand;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;

/** Zeichnet Flächen, Text und Kurven, gleich ob in ein Menü oder auf die Bildwand in der Welt. Farben sind RGB, mit Deckkraft in den oberen acht Bit. */
public abstract class ScreenStift {
    public static final int GRUND = 0x1A1E24;
    public static final int TIEF = 0x0F1216;
    public static final int FLAECHE = 0x232930;
    public static final int KANTE = 0x3B444F;
    public static final int SCHWARZ = 0x07090B;
    public static final int TEXT = 0xE6EBF0;
    public static final int LEISE = 0x93A0AD;
    public static final int GRUEN = 0x58D868;
    public static final int GELB = 0xF2BC35;
    public static final int ROT = 0xF05548;
    public static final int BLAU = 0x4FB4FF;
    public static final int ORANGE = 0xFF9A3D;

    public final Font schrift = Minecraft.getInstance().font;

    static int deckend(int farbe) {
        return (farbe & 0xFF000000) == 0 ? farbe | 0xFF000000 : farbe;
    }

    static int mitDeckkraft(int farbe, int a) {
        return farbe & 0xFFFFFF | a << 24;
    }

    public static int misch(int a, int b, float t) {
        int r = 0;
        for (int s = 0; s <= 16; s += 8) {
            int x = a >> s & 255;
            int y = b >> s & 255;
            r |= Math.round(x + (y - x) * t) << s;
        }
        return r;
    }

    /** Aufhellen, bis man die Farbe auf dunklem Grund gut lesen kann. */
    public static int lesbar(int farbe) {
        int hell = ((farbe >> 16 & 255) * 3 + (farbe >> 8 & 255) * 6 + (farbe & 255)) / 10;
        return hell >= 130 ? farbe : misch(farbe, 0xFFFFFF, (130 - hell) / 200f);
    }

    public abstract void rect(float x, float y, float b, float h, int farbe);

    public abstract void text(FormattedText t, float x, float y, int farbe, float groesse);

    public abstract void item(ItemStack s, float x, float y, float groesse);

    /** Auf der Bildwand liegt Höheres weiter vorn. Im Menü gilt die Reihenfolge. */
    public void ebene(int n) {}

    public void text(String t, float x, float y, int farbe) {
        text(FormattedText.of(t), x, y, farbe, 1);
    }

    public void text(FormattedText t, float x, float y, int farbe) {
        text(t, x, y, farbe, 1);
    }

    public void rechtsbuendig(FormattedText t, float x, float y, int farbe, float groesse) {
        text(t, x - schrift.width(t) * groesse, y, farbe, groesse);
    }

    public void mittig(FormattedText t, float x, float y, int farbe, float groesse) {
        text(t, x - schrift.width(t) * groesse / 2, y, farbe, groesse);
    }

    /** Kürzt mit „…“, wenn es nicht passt. */
    public FormattedText passend(FormattedText t, float platz) {
        if (schrift.width(t) <= platz) {
            return t;
        }
        return FormattedText.composite(schrift.substrByWidth(t, Math.max(0, (int) platz - schrift.width("…"))), FormattedText.of("…"));
    }

    /** Passt der Text nicht, wird er erst etwas kleiner und dann abgeschnitten. */
    public void eingepasst(FormattedText t, float x, float y, float platz, int farbe, float groesse) {
        float g = Math.max(groesse * 0.75f, Math.min(groesse, platz / Math.max(1, schrift.width(t))));
        text(passend(t, platz / g), x, y + (groesse - g) * 4, farbe, g);
    }

    public void rahmen(float x, float y, float b, float h, float dick, int farbe) {
        rect(x, y, b, dick, farbe);
        rect(x, y + h - dick, b, dick, farbe);
        rect(x, y + dick, dick, h - 2 * dick, farbe);
        rect(x + b - dick, y + dick, dick, h - 2 * dick, farbe);
    }

    public void balken(float x, float y, float b, float h, double anteil, int farbe) {
        rect(x, y, b, h, TIEF);
        ebene(3);
        rect(x, y, (float) (b * Math.clamp(anteil, 0, 1)), h, farbe);
        ebene(2);
    }

    /** Erzeugung als gefüllte Fläche, Verbrauch als Linie, gemeinsame Skala mit runden Zahlen. */
    public void kurve(float x, float y, float b, float h, long[] plus, long[] minus, float strich, float schriftgroesse) {
        long max = 10;
        for (int i = 0; i < plus.length; i++) {
            max = Math.max(max, Math.max(plus[i], minus[i]));
        }
        max = rund(max);
        ebene(1);
        rect(x, y, b, h, TIEF);
        ebene(2);
        for (int i = 1; i <= 3; i++) {
            rect(x, y + h * i / 4, b, strich / 2, KANTE);
        }
        if (plus.length > 1) {
            float vorP = -1;
            float vorM = -1;
            int spalten = (int) (b / strich);
            for (int i = 0; i < spalten; i++) {
                float p = h * (float) (wert(plus, (double) i / (spalten - 1)) / max);
                float m = h * (float) (wert(minus, (double) i / (spalten - 1)) / max);
                float px = x + i * strich;
                ebene(3);
                rect(px, y + h - p, strich, p, mitDeckkraft(GRUEN, 70));
                ebene(4);
                linie(px, y + h, p, vorP, strich, h, GRUEN);
                ebene(5);
                linie(px, y + h, m, vorM, strich, h, ORANGE);
                vorP = p;
                vorM = m;
            }
        }
        ebene(6);
        text(FormattedText.of(menge(max) + " FE/t"), x + 2 * strich, y + 2 * strich, LEISE, schriftgroesse);
        text(FormattedText.of(menge(max / 2)), x + 2 * strich, y + h / 2 + 2 * strich, LEISE, schriftgroesse);
        ebene(2);
    }

    private void linie(float x, float unten, float jetzt, float vorher, float strich, float h, int farbe) {
        float a = vorher < 0 ? jetzt : vorher;
        float oben = Math.min(h, Math.max(a, jetzt) + strich / 2);
        float tief = Math.max(0, Math.min(a, jetzt) - strich / 2);
        rect(x, unten - oben, strich, Math.max(strich, oben - tief), farbe);
    }

    private static double wert(long[] a, double t) {
        double i = t * (a.length - 1);
        int k = Math.min((int) i, a.length - 2);
        return a[k] + (a[k + 1] - a[k]) * (i - k);
    }

    private static long rund(long n) {
        long z = 1;
        while (z * 10 < n) {
            z *= 10;
        }
        for (long f : new long[] {1, 2, 4, 6, 8, 10}) {
            if (z * f >= n) {
                return z * f;
            }
        }
        return n;
    }

    // ------------------------------------------------------------ Zahlen

    /** 999, 1,2k, 12k, 3,4M. */
    public static String menge(long n) {
        if (n < 0) {
            return "-" + menge(-n);
        }
        if (n < 1000) {
            return Long.toString(n);
        }
        String[] einheit = {"k", "M", "G", "T", "P", "E"};
        double d = n;
        int i = -1;
        while (d >= 999.5 && i < 5) {
            d /= 1000;
            i++;
        }
        // Abrunden, damit nie mehr dasteht, als da ist
        d = Math.floor(d * 10) / 10;
        String s = d < 10 && d != Math.floor(d) ? String.format(sprache(), "%.1f", d) : Long.toString((long) d);
        return s + einheit[i];
    }

    static Locale sprache() {
        return Minecraft.getInstance().getLanguageManager().getSelected().startsWith("de") ? Locale.GERMAN : Locale.ENGLISH;
    }

    public static String genau(long n) {
        return String.format(sprache(), "%,d", n);
    }

    public static String prozent(double anteil) {
        return Math.round(anteil * 100) + " %";
    }

    /** 45 s, 3 min, 2 h. */
    public static String dauer(long sekunden) {
        return sekunden < 100 ? sekunden + " s" : sekunden < 6000 ? sekunden / 60 + " min" : sekunden / 3600 + " h";
    }

    /** Mit einer Stelle, solange es kurz ist: 1,6 s. */
    public static String zeit(int ticks) {
        return ticks < 200 && ticks % 20 != 0 ? String.format(sprache(), "%.1f s", ticks / 20.0) : dauer((ticks + 10) / 20);
    }

    public static int farbe(Zustand z) {
        return switch (z) {
            case LAEUFT -> GRUEN;
            case BEREIT -> LEISE;
            case KEIN_STROM -> ROT;
            case VOLL, FEHLT -> GELB;
            case AUS -> 0x66717D;
        };
    }

    // ------------------------------------------------------------ Die beiden Zeichenflächen

    /** Im Menü. */
    public static final class Menue extends ScreenStift {
        public final GuiGraphics g;

        public Menue(GuiGraphics g) {
            this.g = g;
        }

        @Override
        public void rect(float x, float y, float b, float h, int farbe) {
            g.fill(Math.round(x), Math.round(y), Math.round(x + b), Math.round(y + h), deckend(farbe));
        }

        @Override
        public void text(FormattedText t, float x, float y, int farbe, float groesse) {
            var zeile = net.minecraft.locale.Language.getInstance().getVisualOrder(t);
            if (groesse == 1) {
                g.drawString(schrift, zeile, Math.round(x), Math.round(y), deckend(farbe), false);
                return;
            }
            g.pose().pushPose();
            g.pose().translate(x, y, 0);
            g.pose().scale(groesse, groesse, 1);
            g.drawString(schrift, zeile, 0, 0, deckend(farbe), false);
            g.pose().popPose();
        }

        @Override
        public void item(ItemStack s, float x, float y, float groesse) {
            g.pose().pushPose();
            g.pose().translate(x, y, 0);
            g.pose().scale(groesse / 16, groesse / 16, groesse / 16);
            g.renderItem(s, 0, 0);
            g.pose().popPose();
        }
    }

    /** Auf einer Wand in der Welt. Einheit und Richtung hat der Zeichner schon eingestellt: x nach rechts, y nach unten, z zum Betrachter. */
    public static final class Wand extends ScreenStift {
        private final PoseStack ps;
        private final MultiBufferSource puffer;
        private final float schritt;
        private float z;

        /** @param schritt Abstand der Ebenen, groß genug, dass sie aus der Ferne nicht flimmern */
        public Wand(PoseStack ps, MultiBufferSource puffer, float schritt) {
            this.ps = ps;
            this.puffer = puffer;
            this.schritt = schritt;
        }

        @Override
        public void ebene(int n) {
            z = n * schritt;
        }

        @Override
        public void rect(float x, float y, float b, float h, int farbe) {
            if (b <= 0 || h <= 0) {
                return;
            }
            int f = deckend(farbe);
            Matrix4f m = ps.last().pose();
            VertexConsumer v = puffer.getBuffer(RenderType.textBackground());
            v.addVertex(m, x, y, z).setColor(f).setLight(LightTexture.FULL_BRIGHT);
            v.addVertex(m, x, y + h, z).setColor(f).setLight(LightTexture.FULL_BRIGHT);
            v.addVertex(m, x + b, y + h, z).setColor(f).setLight(LightTexture.FULL_BRIGHT);
            v.addVertex(m, x + b, y, z).setColor(f).setLight(LightTexture.FULL_BRIGHT);
        }

        @Override
        public void text(FormattedText t, float x, float y, int farbe, float groesse) {
            ps.pushPose();
            ps.translate(x, y, 7 * schritt);
            ps.scale(groesse, groesse, 1);
            schrift.drawInBatch(net.minecraft.locale.Language.getInstance().getVisualOrder(t), 0, 0, deckend(farbe), false, ps.last().pose(), puffer, Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT);
            ps.popPose();
        }

        @Override
        public void item(ItemStack s, float x, float y, float groesse) {
            Minecraft mc = Minecraft.getInstance();
            ps.pushPose();
            ps.translate(x + groesse / 2, y + groesse / 2, 5 * schritt);
            // Flach gedrückt, damit nichts aus der Wand steht
            ps.scale(groesse, -groesse, schritt);
            var modell = mc.getItemRenderer().getModel(s, mc.level, null, 0);
            mc.getItemRenderer().render(s, ItemDisplayContext.GUI, false, ps, puffer, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, modell);
            ps.popPose();
        }
    }
}
