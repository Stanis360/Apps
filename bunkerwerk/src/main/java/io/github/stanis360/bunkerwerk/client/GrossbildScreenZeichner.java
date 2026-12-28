package io.github.stanis360.bunkerwerk.client;

import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.GenericStack;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.stanis360.bunkerwerk.Inhalt;
import io.github.stanis360.bunkerwerk.zentrale.GrossbildschirmBE;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Zeichnet das Bild einer ganzen Bildwand vom Block oben links aus. Große Wände zeigen das volle Bild, kleine nur die wichtigsten Zahlen, damit man sie aus ein paar
 * Metern noch lesen kann.
 */
public final class GrossbildScreenZeichner implements BlockEntityRenderer<GrossbildschirmBE> {
    /** Abstand der Bildfläche von der Blockmitte nach vorn, passend zum Modell. */
    private static final float VORN = -0.5f + 3.2f / 16;
    private static final int GRUND = 0x0B1016;
    private static final int KACHEL = 0x151D26;

    private ScreenStift.Wand s;
    private float w;
    private float h;
    private float rand;

    public GrossbildScreenZeichner(BlockEntityRendererProvider.Context c) {}

    @Override
    public void render(GrossbildschirmBE be, float teil, PoseStack ps, MultiBufferSource puffer, int licht, int overlay) {
        if (!be.fuehrt()) {
            return;
        }
        // Pixel je Block: große Wand grob und weithin lesbar, kleine Wand feiner
        float dichte = Math.clamp(Math.max(180f / be.breite(), 100f / be.hoehe()), 32, 64);
        rand = dichte * 1.1f / 16;
        w = be.breite() * dichte - 2 * rand;
        h = be.hoehe() * dichte - 2 * rand;
        ps.pushPose();
        ps.translate(0.5, 0.5, 0.5);
        ps.mulPose(Axis.YP.rotationDegrees(-be.seite().toYRot()));
        ps.translate(-0.5, 0.5, VORN);
        ps.scale(1 / dichte, -1 / dichte, 1 / dichte);
        ps.translate(rand, rand, 0);
        s = new ScreenStift.Wand(ps, puffer, 0.0025f * dichte);
        s.ebene(0);
        s.rect(0, 0, w, h, GRUND);
        long jetzt = be.getLevel().getGameTime();
        CompoundTag d = be.bild;
        if (!d.getBoolean("netz") || jetzt - be.bildUm > 100) {
            rauschen(jetzt, be.getBlockPos());
        } else {
            boolean gross = w >= 165 && h >= 85;
            GrossbildschirmBE.Ansicht a = GrossbildschirmBE.Ansicht.values()[d.getInt("ansicht")];
            if (gross) {
                gross(be, d, a);
            } else {
                klein(be, d, a);
            }
            hochfahren(jetzt - be.hochgefahren + teil);
        }
        ps.popPose();
    }

    private static net.minecraft.network.chat.MutableComponent t(String k, Object... dazu) {
        return Component.translatable("text.bunkerwerk." + k, dazu);
    }

    private static FormattedText f(String x) {
        return FormattedText.of(x);
    }

    // ------------------------------------------------------------ Ohne Signal und beim Einschalten

    private void rauschen(long jetzt, BlockPos pos) {
        s.ebene(1);
        // Grobe Körner, vier Bilder in der Sekunde neu
        java.util.Random z = new java.util.Random(jetzt / 3 * 31 + pos.asLong());
        int n = (int) Math.min(500, w * h / 90);
        for (int i = 0; i < n; i++) {
            float b = 2 + z.nextInt(7);
            float x = z.nextInt((int) (w - b));
            int hell = 0x18 + z.nextInt(0x50);
            s.rect(x, z.nextInt((int) h - 1), b, 1.5f, hell << 16 | hell << 8 | hell + 8);
        }
        s.ebene(2);
        s.rect(0, (jetzt * 3) % (long) h, w, Math.min(6, h - (jetzt * 3) % (long) h), 0x30FFFFFF);
        Component k = t("wand.kein_signal");
        float g = Math.min(3, (w - 12) / (s.schrift.width(k) + 8));
        float b = (s.schrift.width(k) + 8) * g;
        s.ebene(3);
        s.rect((w - b) / 2, h / 2 - 7 * g, b, 14 * g, 0xE0080B0F);
        s.rect((w - b) / 2, h / 2 - 7 * g, b, g, ScreenStift.ROT);
        s.mittig(k, w / 2, h / 2 - 3.5f * g, ScreenStift.ROT, g);
    }

    /** Nach dem Einschalten deckt eine Kante das Bild von oben nach unten auf. */
    private void hochfahren(float seit) {
        if (seit < 0 || seit > 40) {
            return;
        }
        float y = h * Math.min(1, seit / 34);
        s.ebene(9);
        s.rect(0, y, w, h - y, GRUND);
        s.ebene(10);
        s.rect(0, Math.min(y, h - 2), w, 2, ScreenStift.BLAU);
    }

    // ------------------------------------------------------------ Große Wand

    private void gross(GrossbildschirmBE be, CompoundTag d, GrossbildschirmBE.Ansicht a) {
        kopf(be, d, a);
        float y = 17;
        float hoch = h - y - 4;
        switch (a) {
            case UEBERSICHT -> uebersicht(d, y, hoch);
            case STROM -> strom(d, 4, y, w - 8, hoch, true);
            case MASCHINEN -> maschinen(d, y, hoch);
            case HALLEN -> hallen(d, y, hoch);
            case STOERUNGEN -> stoerungen(d, 4, y, w - 8, hoch, 2);
            case WARE -> ware(d, y, hoch);
        }
    }

    /** Etwas klemmt, aber noch nicht lang genug für eine Störung. */
    private static boolean wartet(CompoundTag d) {
        int[] zahl = d.getIntArray("zahl");
        return zahl.length > 2 && zahl[2] > 0;
    }

    private void kopf(GrossbildschirmBE be, CompoundTag d, GrossbildschirmBE.Ansicht a) {
        s.ebene(1);
        s.rect(0, 0, w, 13, 0x17212C);
        s.rect(0, 13, w, 1, ScreenStift.BLAU);
        s.text(a.text(), 5, 3, ScreenStift.TEXT, 1);
        long uhr = (be.getLevel().getDayTime() + 6000) % 24000;
        s.rechtsbuendig(f(String.format("%02d:%02d", uhr / 1000, uhr % 1000 * 60 / 1000)), w - 5, 3, ScreenStift.TEXT, 1);
        int n = d.getInt("stoerungen");
        boolean wartet = wartet(d);
        Component lage = n == 0 ? t(wartet ? "wand.wartet" : "wand.alles_gut") : t("wand.zahl_stoerungen", n);
        float x = w - 40;
        boolean blink = n > 0 && be.getLevel().getGameTime() / 10 % 2 == 0;
        s.rechtsbuendig(lage, x, 3, n == 0 && !wartet ? ScreenStift.GRUEN : ScreenStift.GELB, 1);
        s.ebene(2);
        s.rect(x - s.schrift.width(lage) - 9, 4, 5, 5, n == 0 ? wartet ? ScreenStift.GELB : ScreenStift.GRUEN : blink ? ScreenStift.ROT : 0x5A2A28);
        // Welche Ansicht das ist, als kleine Punkte
        float px = s.schrift.width(a.text()) + 14;
        for (int i = 0; i < GrossbildschirmBE.Ansicht.values().length; i++) {
            s.rect(px + i * 5, 6, 3, 2, i == a.ordinal() ? ScreenStift.BLAU : 0x33414F);
        }
    }

    private void kachel(float x, float y, float b, float hoch) {
        s.ebene(1);
        s.rect(x, y, b, hoch, KACHEL);
        s.ebene(2);
    }

    private void uebersicht(CompoundTag d, float y, float hoch) {
        float links = (w - 12) * 0.6f;
        float rechts = w - 12 - links;
        float hallenHoch = 21;
        float oben = (hoch - hallenHoch - 8) * (h > 130 ? 0.6f : 1);
        strom(d, 4, y, links, oben, false);
        zahlen(d, 8 + links, y, rechts, oben);
        if (h > 130) {
            float unten = hoch - hallenHoch - 8 - oben;
            stoerungen(d, 4, y + oben + 4, links, unten, 1);
            auftraege(d, 8 + links, y + oben + 4, rechts, unten);
        }
        hallenstreifen(d, 4, h - 4 - hallenHoch, w - 8, hallenHoch);
    }

    private void strom(CompoundTag d, float x, float y, float b, float hoch, boolean ganz) {
        kachel(x, y, b, hoch);
        long plus = d.getLong("erzeugt");
        long minus = d.getLong("verbraucht");
        long da = d.getLong("speicher");
        long max = d.getLong("fassung");
        float g = ganz && h > 130 ? 1.5f : 1;
        float zeile = 10 * g;
        s.ebene(3);
        s.rect(x + 4, y + 4 + g, 4 * g, 4 * g, ScreenStift.GRUEN);
        // Beide lang oder beide kurz
        Component hin = t("wand.erzeugt", ScreenStift.menge(plus));
        Component weg = t("wand.verbraucht", ScreenStift.menge(minus));
        if (Math.max(s.schrift.width(hin), s.schrift.width(weg)) * 0.75f > (b / 2 - 12) / g) {
            hin = Component.literal("+" + ScreenStift.menge(plus));
            weg = Component.literal("-" + ScreenStift.menge(minus));
        }
        s.eingepasst(hin, x + 6 + 5 * g, y + 4, b / 2 - 12, ScreenStift.TEXT, g);
        s.rect(x + b / 2 + 2, y + 4 + g, 4 * g, 4 * g, ScreenStift.ORANGE);
        s.eingepasst(weg, x + b / 2 + 4 + 5 * g, y + 4, b / 2 - 12, ScreenStift.TEXT, g);
        float unten = zeile + 4;
        s.kurve(x + 4, y + zeile + 6, b - 8, hoch - zeile - unten - 10, d.getLongArray("plus"), d.getLongArray("minus"), w > 230 ? 2 : 1.5f, ganz ? 1 : 0.75f);
        float by = y + hoch - unten;
        s.ebene(2);
        s.rect(x + 4, by, b - 8, zeile, ScreenStift.TIEF);
        double a = max == 0 ? 0 : (double) da / max;
        s.ebene(3);
        s.rect(x + 4, by, (float) ((b - 8) * a), zeile, a < 0.1 ? 0x9A3328 : 0x245F8C);
        s.mittig(s.passend(max == 0 ? t("pult.kein_akku") : kurz(t("wand.speicher", ScreenStift.menge(da), ScreenStift.menge(max), ScreenStift.prozent(a)), ScreenStift.menge(da) + ", " + ScreenStift.prozent(a), (b - 10) / g), (b - 10) / g), x + b / 2, by + g, ScreenStift.TEXT, g);
    }

    /** Auf kleinen Wänden nur die Zahl. */
    private Component kurz(Component lang, String kurz, float platz) {
        return s.schrift.width(lang) * 0.75f <= platz ? lang : Component.literal(kurz);
    }

    private void zahlen(CompoundTag d, float x, float y, float b, float hoch) {
        int[] z = d.getIntArray("zahl");
        String[] name = {"laufen", "bereit", "stoerung", "aus"};
        int[] farbe = {ScreenStift.GRUEN, ScreenStift.LEISE, ScreenStift.GELB, 0x7A8590};
        float kh = (hoch - 9) / 4;
        for (int i = 0; i < 4 && z.length == 4; i++) {
            float ky = y + i * (kh + 3);
            kachel(x, ky, b, kh);
            s.rect(x, ky, 2, kh, farbe[i]);
            float g = Math.clamp((kh - 3) / 9, 1, 2);
            FormattedText n = f(String.valueOf(z[i]));
            float nb = Math.max(s.schrift.width(n), 14) * g;
            s.text(n, x + 7, ky + (kh - 7 * g) / 2, z[i] > 0 ? farbe[i] : 0x55616D, g);
            s.eingepasst(t("pult.zahl." + name[i]), x + 11 + nb, ky + (kh - 7) / 2, b - nb - 13, ScreenStift.TEXT, 1);
        }
    }

    private void stoerungen(CompoundTag d, float x, float y, float b, float hoch, int spalten) {
        ListTag l = d.getList("liste", Tag.TAG_COMPOUND);
        kachel(x, y, b, hoch);
        if (l.isEmpty()) {
            s.mittig(t(wartet(d) ? "wand.wartet" : "wand.keine_stoerung"), x + b / 2, y + hoch / 2 - 4, wartet(d) ? ScreenStift.GELB : ScreenStift.GRUEN, spalten > 1 ? 1.5f : 1);
            return;
        }
        int reihen = Math.max(1, (int) ((hoch - 2) / 12));
        if (b / spalten < 130 || l.size() <= reihen) {
            spalten = 1;
        }
        float sb = b / spalten;
        for (int i = 0; i < reihen * spalten && i < l.size(); i++) {
            CompoundTag e = l.getCompound(i);
            float ex = x + i / reihen * sb;
            float ey = y + 2 + i % reihen * 12;
            s.item(bild(e.getInt("b")), ex + 4, ey, 10);
            Component text = Component.Serializer.fromJson(e.getString("t"), net.minecraft.client.Minecraft.getInstance().level.registryAccess());
            text = text == null ? Component.empty() : text;
            Component name = Component.Serializer.fromJson(e.getString("n"), net.minecraft.client.Minecraft.getInstance().level.registryAccess());
            float nb = name == null ? 0 : Math.min(s.schrift.width(name), sb * 0.42f);
            float tb = Math.min(s.schrift.width(text), sb - nb - 27);
            s.eingepasst(name == null ? Component.empty() : name, ex + 17, ey + 1, sb - tb - 27, ScreenStift.TEXT, 1);
            float g = Math.max(0.7f, Math.min(1, tb / s.schrift.width(text)));
            s.rechtsbuendig(s.passend(text, tb / g), ex + sb - 5, ey + 1, ScreenStift.lesbar(e.getInt("c")), g);
        }
    }

    private void auftraege(CompoundTag d, float x, float y, float b, float hoch) {
        kachel(x, y, b, hoch);
        ListTag l = d.getList("auftraege", Tag.TAG_COMPOUND);
        if (l.isEmpty()) {
            s.mittig(s.passend(t("pult.keine_auftraege"), b - 6), x + b / 2, y + hoch / 2 - 4, ScreenStift.LEISE, 1);
            return;
        }
        for (int i = 0; i < (int) ((hoch - 1) / 13) && i < l.size(); i++) {
            CompoundTag e = l.getCompound(i);
            GenericStack g = GenericStack.readTag(net.minecraft.client.Minecraft.getInstance().level.registryAccess(), e.getCompound("w"));
            if (g == null) {
                continue;
            }
            float ey = y + 2 + i * 13;
            s.item(bild(g.what()), x + 3, ey, 11);
            String n = PultScreen.mengeVon(g.what(), g.amount());
            s.rechtsbuendig(f(n), x + b - 3, ey, ScreenStift.LEISE, 1);
            s.eingepasst(g.what().getDisplayName(), x + 17, ey, b - 24 - s.schrift.width(n), ScreenStift.TEXT, 1);
            s.ebene(2);
            s.balken(x + 17, ey + 9, b - 20, 2, e.getInt("f") / 100.0, ScreenStift.BLAU);
        }
    }

    /** Neun Felder für die Hallen, rechts daneben die Riegel des Tors. */
    private void hallenstreifen(CompoundTag d, float x, float y, float b, float hoch) {
        ListTag l = d.getList("hallen", Tag.TAG_COMPOUND);
        float fb = (b - 8 * 3) / 9;
        for (int i = 0; i < l.size() && i < 9; i++) {
            CompoundTag e = l.getCompound(i);
            int farbe = PultScreen.hallenfarbe(e.getString("h"));
            float fx = x + i * (fb + 3);
            boolean offen = e.getBoolean("offen");
            kachel(fx, y, fb, hoch);
            s.ebene(2);
            s.rect(fx, y, fb * e.getInt("anteil") / 100f, hoch, ScreenStift.misch(farbe, 0x0B1016, offen ? 0.35f : 0.7f));
            s.ebene(3);
            s.rect(fx, y, fb, 2, farbe);
            s.mittig(f(String.valueOf(i + 1)), fx + fb / 2, y + 4, offen ? 0xFFFFFF : ScreenStift.LEISE, 1);
            s.mittig(offen ? t("wand.offen") : f(e.getInt("anteil") + "%"), fx + fb / 2, y + 13, offen ? ScreenStift.GRUEN : ScreenStift.LEISE, Math.min(0.75f, (fb - 2) / s.schrift.width(t("wand.offen"))));
            if (e.getBoolean("riegel")) {
                s.rect(fx + fb - 4, y + 4, 2, 5, ScreenStift.GELB);
            }
        }
    }

    private void maschinen(CompoundTag d, float y, float hoch) {
        CompoundTag m = d.getCompound("maschinen");
        List<String> l = new ArrayList<>();
        Inhalt.HALLEN.forEach(x -> l.add(x.id()));
        l.add("anlagen");
        int[] farbe = {ScreenStift.GRUEN, 0x5F7080, ScreenStift.GELB, 0x3A444E};
        float zh = (hoch - 13) / l.size();
        int groesste = 1;
        for (String x : l) {
            groesste = Math.max(groesste, java.util.Arrays.stream(m.getIntArray(x)).sum());
        }
        float nb = Math.min(110, w * 0.36f);
        for (int i = 0; i < l.size(); i++) {
            int[] n = m.contains(l.get(i)) ? m.getIntArray(l.get(i)) : new int[4];
            float zy = y + i * zh;
            kachel(4, zy, w - 8, zh - 1.5f);
            s.rect(4, zy, 2, zh - 1.5f, PultScreen.hallenfarbe(l.get(i)));
            int summe = java.util.Arrays.stream(n).sum();
            float ty = zy + (zh - 1.5f - 7) / 2;
            s.eingepasst(PultScreen.hallenname(l.get(i)), 10, ty, nb - 10, summe > 0 ? ScreenStift.TEXT : 0x66717D, 1);
            float platz = w - 8 - nb - 28;
            float bx = nb + 4;
            for (int k = 0; k < 4; k++) {
                float b = platz * n[k] / groesste;
                s.ebene(3);
                s.rect(bx, zy + 2, Math.max(0, b - 0.8f), zh - 5.5f, farbe[k]);
                bx += b;
            }
            s.rechtsbuendig(f(n[0] + "/" + summe), w - 7, ty, summe > 0 ? ScreenStift.TEXT : 0x66717D, 1);
        }
        String[] name = {"laufen", "bereit", "stoerung", "aus"};
        for (int k = 0; k < 4; k++) {
            float lx = 6 + k * (w - 8) / 4;
            s.ebene(3);
            s.rect(lx, h - 11, 6, 6, farbe[k]);
            s.eingepasst(t("pult.zahl." + name[k]), lx + 9, h - 12, (w - 8) / 4 - 12, ScreenStift.LEISE, 1);
        }
    }

    private void hallen(CompoundTag d, float y, float hoch) {
        ListTag l = d.getList("hallen", Tag.TAG_COMPOUND);
        float kb = (w - 14) / 3;
        float kh = (hoch - 6 - 14) / 3;
        for (int i = 0; i < l.size() && i < 9; i++) {
            CompoundTag e = l.getCompound(i);
            String id = e.getString("h");
            int farbe = PultScreen.hallenfarbe(id);
            boolean offen = e.getBoolean("offen");
            float x = 4 + i % 3 * (kb + 3);
            float ky = y + i / 3 * (kh + 3);
            kachel(x, ky, kb, kh);
            if (offen) {
                s.rect(x, ky, kb, kh, ScreenStift.misch(farbe, 0x0B1016, 0.72f));
            }
            s.ebene(3);
            s.rect(x, ky, 3, kh, farbe);
            s.eingepasst(Component.literal(i + 1 + " ").append(PultScreen.hallenname(id)), x + 7, ky + 3, kb - 10, offen ? ScreenStift.TEXT : ScreenStift.LEISE, 1);
            if (offen) {
                s.eingepasst(t(e.getBoolean("riegel") ? "pult.riegel_da" : "pult.halle_offen"), x + 7, ky + kh - 11, kb - 10, e.getBoolean("riegel") ? ScreenStift.GELB : ScreenStift.GRUEN, 1);
                continue;
            }
            ListTag waren = e.getList("waren", Tag.TAG_COMPOUND);
            float sb = (kb - 10) / Math.max(1, Math.min(4, waren.size()));
            // Bei vier Waren bleibt neben dem Bild kein Platz, dann kleinere Bilder und Zahlen
            float ig = Math.min(sb < 34 ? 9 : 14, kh - 15);
            float zg = sb < 34 ? 0.7f : 1;
            for (int k = 0; k < waren.size() && k < 4; k++) {
                CompoundTag v = waren.getCompound(k);
                float ix = x + 7 + k * sb;
                long fehlt = v.getLong("fehlt");
                s.item(bild(v.getInt("b")), ix, ky + 12, ig);
                s.eingepasst(fehlt == 0 ? f("✔") : f(ScreenStift.menge(fehlt)), ix + ig + 1, ky + 12 + (ig - 7) / 2, sb - ig - 1, fehlt == 0 ? ScreenStift.GRUEN : ScreenStift.TEXT, zg);
            }
            s.ebene(3);
            s.rect(x + 3, ky + kh - 2, kb - 3, 2, ScreenStift.TIEF);
            s.ebene(4);
            s.rect(x + 3, ky + kh - 2, (kb - 3) * e.getInt("anteil") / 100f, 2, ScreenStift.lesbar(farbe));
        }
        kachel(4, h - 17, w - 8, 13);
        Component tor = d.getBoolean("tor") ? t("wand.tor_offen") : t("wand.tor", d.getInt("riegel"), 9);
        s.text(tor, 9, h - 14, d.getBoolean("tor") ? ScreenStift.GRUEN : ScreenStift.TEXT, 1);
        float rx = 16 + s.schrift.width(tor);
        float rb = (w - 8 - rx) / 9;
        for (int i = 0; i < l.size() && i < 9; i++) {
            CompoundTag e = l.getCompound(i);
            s.ebene(3);
            s.rect(rx + i * rb, h - 13, rb - 2, 5, e.getBoolean("riegel") ? PultScreen.hallenfarbe(e.getString("h")) : 0x2A3540);
        }
    }

    private void ware(CompoundTag d, float y, float hoch) {
        GenericStack g = GenericStack.readTag(net.minecraft.client.Minecraft.getInstance().level.registryAccess(), d.getCompound("ware"));
        if (g == null) {
            s.mittig(s.passend(t("wand.keine_ware"), w - 10), w / 2, y + hoch / 2 - 4, ScreenStift.LEISE, 1);
            return;
        }
        kachel(4, y, w - 8, hoch);
        float ig = Math.min(hoch - 20, w * 0.34f);
        s.item(bild(g.what()), 12, y + (hoch - ig) / 2, ig);
        float x = 20 + ig;
        float platz = w - x - 10;
        FormattedText n = f(PultScreen.mengeVon(g.what(), d.getLong("menge")));
        float gr = Math.min(6, Math.min(platz / Math.max(1, s.schrift.width(n)), (hoch - 34) / 8));
        s.eingepasst(g.what().getDisplayName(), x, y + hoch / 2 - 4 * gr - 13, platz, ScreenStift.TEXT, 1.4f);
        s.text(n, x, y + hoch / 2 - 4 * gr + 3, d.getLong("menge") > 0 ? ScreenStift.BLAU : ScreenStift.ROT, gr);
        long b = d.getLong("bestellt");
        s.eingepasst(b > 0 ? t("wand.unterwegs", PultScreen.mengeVon(g.what(), b)) : t("wand.im_lager"), x, y + hoch / 2 + 4 * gr + 5, platz, b > 0 ? ScreenStift.GELB : ScreenStift.LEISE, 1);
    }

    // ------------------------------------------------------------ Kleine Wand

    private record Zahl(Component was, String wert, int farbe) {}

    private void klein(GrossbildschirmBE be, CompoundTag d, GrossbildschirmBE.Ansicht a) {
        s.ebene(1);
        s.rect(0, 0, w, 11, 0x17212C);
        s.rect(0, 11, w, 1, ScreenStift.BLAU);
        s.eingepasst(a.text(), 3, 2, w - 6, ScreenStift.TEXT, 1);
        List<Zahl> l = new ArrayList<>();
        int[] z = d.getIntArray("zahl");
        long max = d.getLong("fassung");
        Zahl speicher = new Zahl(t("pult.speicher"), max == 0 ? "–" : ScreenStift.prozent((double) d.getLong("speicher") / max), ScreenStift.BLAU);
        Zahl plus = new Zahl(t("pult.erzeugung"), ScreenStift.menge(d.getLong("erzeugt")), ScreenStift.GRUEN);
        Zahl minus = new Zahl(t("pult.verbrauch"), ScreenStift.menge(d.getLong("verbraucht")), ScreenStift.ORANGE);
        switch (a) {
            case UEBERSICHT -> {
                l.add(new Zahl(t("pult.zahl.laufen"), String.valueOf(z.length > 0 ? z[0] : 0), ScreenStift.GRUEN));
                l.add(new Zahl(t("pult.zahl.stoerung"), String.valueOf(z.length > 2 ? z[2] : 0), z.length > 2 && z[2] > 0 ? ScreenStift.GELB : ScreenStift.LEISE));
                l.add(speicher);
                l.add(plus);
                l.add(minus);
            }
            case STROM -> l.addAll(List.of(plus, minus, speicher));
            case MASCHINEN -> {
                String[] name = {"laufen", "bereit", "stoerung", "aus"};
                int[] farbe = {ScreenStift.GRUEN, ScreenStift.LEISE, ScreenStift.GELB, 0x7A8590};
                for (int i = 0; i < z.length; i++) {
                    l.add(new Zahl(t("pult.zahl." + name[i]), String.valueOf(z[i]), farbe[i]));
                }
            }
            case HALLEN -> {
                ListTag hallen = d.getList("hallen", Tag.TAG_COMPOUND);
                l.add(new Zahl(t("wand.hallen_offen"), hallen.stream().filter(e -> ((CompoundTag) e).getBoolean("offen")).count() + "/9", ScreenStift.GRUEN));
                l.add(new Zahl(t("wand.riegel"), d.getInt("riegel") + "/9", ScreenStift.GELB));
            }
            case STOERUNGEN -> {
                for (Tag e : d.getList("liste", Tag.TAG_COMPOUND)) {
                    Component n = Component.Serializer.fromJson(((CompoundTag) e).getString("n"), net.minecraft.client.Minecraft.getInstance().level.registryAccess());
                    l.add(new Zahl(n == null ? Component.empty() : n, "!", ((CompoundTag) e).getInt("c")));
                }
                if (l.isEmpty()) {
                    l.add(new Zahl(t("wand.alles_gut"), "", ScreenStift.GRUEN));
                }
            }
            case WARE -> {
                GenericStack g = GenericStack.readTag(net.minecraft.client.Minecraft.getInstance().level.registryAccess(), d.getCompound("ware"));
                if (g != null) {
                    float ig = Math.min(h - 26, w - 8);
                    s.item(bild(g.what()), (w - ig) / 2, 13, ig);
                    FormattedText n = f(PultScreen.mengeVon(g.what(), d.getLong("menge")));
                    float gr = Math.min(1.5f, (w - 4) / Math.max(1, s.schrift.width(n)));
                    s.mittig(n, w / 2, h - 11, d.getLong("menge") > 0 ? ScreenStift.BLAU : ScreenStift.ROT, gr);
                }
                return;
            }
        }
        int spalten = Math.max(1, (int) (w / 90));
        float zh = Math.clamp((h - 14) / Math.max(1, Math.min(l.size(), 5) / (float) spalten), 11, 22);
        int reihen = Math.max(1, (int) ((h - 13) / zh));
        for (int i = 0; i < l.size() && i < reihen * spalten; i++) {
            Zahl e = l.get(i);
            float sb = w / spalten;
            float x = i % spalten * sb;
            float y = 14 + i / spalten * zh;
            float g = zh >= 20 ? 1.5f : 1;
            float nb = s.schrift.width(e.wert) * g;
            s.rechtsbuendig(f(e.wert), x + sb - 4, y + (zh - 8 * g) / 2, e.farbe, g);
            s.eingepasst(e.was, x + 4, y + (zh - 8) / 2, sb - nb - 11, ScreenStift.TEXT, 1);
        }
    }

    private static ItemStack bild(int id) {
        return new ItemStack(Item.byId(id));
    }

    private static ItemStack bild(AEKey k) {
        return k instanceof AEItemKey i ? i.getReadOnlyStack() : k instanceof AEFluidKey f ? new ItemStack(f.getFluid().getBucket()) : k.wrapForDisplayOrFilter();
    }

    // ------------------------------------------------------------ Sichtbarkeit

    @Override
    public AABB getRenderBoundingBox(GrossbildschirmBE be) {
        Direction r = GrossbildschirmBE.rechts(be.seite());
        return AABB.encapsulatingFullBlocks(be.getBlockPos(), be.getBlockPos().relative(r, be.breite() - 1).below(be.hoehe() - 1));
    }

    @Override
    public int getViewDistance() {
        return GrossbildschirmBE.WEITE;
    }

    /** Von hinten sieht man nur das Gehäuse. */
    @Override
    public boolean shouldRender(GrossbildschirmBE be, Vec3 kamera) {
        Vec3 v = kamera.subtract(Vec3.atCenterOf(be.getBlockPos()));
        return v.x * be.seite().getStepX() + v.z * be.seite().getStepZ() > -0.4 && Vec3.atCenterOf(be.getBlockPos()).closerThan(kamera, getViewDistance());
    }
}
