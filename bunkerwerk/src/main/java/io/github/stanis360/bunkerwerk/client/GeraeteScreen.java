package io.github.stanis360.bunkerwerk.client;

import io.github.stanis360.bunkerwerk.Inhalt;
import io.github.stanis360.bunkerwerk.Stufe;
import io.github.stanis360.bunkerwerk.me.Zustand;
import io.github.stanis360.bunkerwerk.net.Netz;
import io.github.stanis360.bunkerwerk.net.WerksMenu;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/** Das Menü aller Geräte, die keine Maschine sind. Was darin steht, bestimmt das Gerät: Balken, Zeilen, Waren und Knöpfe aus seinen Daten. */
public final class GeraeteScreen extends WerksScreen<WerksMenu> {
    private final Rolle rolle = new Rolle();

    public GeraeteScreen(WerksMenu m, Inventory inv, Component titel) {
        super(m, inv, titel, WerksMenu.BREITE, WerksMenu.HOEHE + m.mehr);
    }

    @Override
    protected int akzent() {
        Inhalt.Halle h = Inhalt.halle(menu.daten.getString("halle"));
        return h != null ? h.farbe() : 0xC98A2B;
    }

    private void aktion(String was) {
        Netz.druecken(menu, was, new CompoundTag());
    }

    @Override
    protected void zeichnen() {
        CompoundTag d = menu.daten;
        fenster(0, 0, imageWidth, imageHeight);
        kopf(imageWidth, title, 118);
        kopfrechts(d);
        faecher();
        int unten = 134 + menu.mehr;
        for (int i = 0; i < menu.slots.size() - 36; i++) {
            unten = Math.min(unten, menu.slots.get(i).y - 4);
        }
        ListTag knoepfe = d.getList("knoepfe", Tag.TAG_COMPOUND);
        int oben = 23;
        if (!knoepfe.isEmpty()) {
            oben = knoepfe(knoepfe, oben);
        }
        inhalt(d, oben, unten);
        stufe(d);
    }

    private void kopfrechts(CompoundTag d) {
        int x = imageWidth - 7;
        if (menu.fern && ZentralenClient.rueckweg != null) {
            x -= 14;
            knopf(x, 2, 15, 15, Zeichen.ZURUECK, ScreenStift.TEXT, false, true, t("menue.zurueck"), ZentralenClient::zurueck);
            x -= 4;
        }
        boolean netz = d.getBoolean("netz");
        zeichen(Zeichen.NETZ, x - 12, 3, netz ? ScreenStift.GRUEN : 0x66717D);
        hinweis(x - 12, 2, 12, 14, t(netz ? "menue.netz" : "menue.kein_netz"), t(netz ? "menue.netz.hilfe" : "menue.kein_netz.hilfe").withStyle(ChatFormatting.GRAY));
        x -= 16;
        Zustand z = Zustand.values()[d.getInt("zustand")];
        FormattedText p = s.passend(z.text(), x - 134);
        s.rechtsbuendig(p, x, 6, ScreenStift.lesbar(ScreenStift.farbe(z)), 1);
        s.rect(x - font.width(p) - 8, 7, 5, 5, ScreenStift.farbe(z));
    }

    /** Nebeneinander, so breit wie nötig, bei Platzmangel in der nächsten Reihe. */
    private int knoepfe(ListTag l, int y) {
        int x = 6;
        for (Tag e : l) {
            CompoundTag k = (CompoundTag) e;
            Component text = lesen(k.getString("text"));
            int b = Math.clamp(font.width(text) + 12, 24, 244);
            if (x + b > 250) {
                x = 6;
                y += 18;
            }
            String was = k.getString("was");
            boolean geht = !k.contains("geht") || k.getBoolean("geht");
            knopf(x, y, b, 16, text, k.getBoolean("an"), geht, k.contains("hilfe") ? lesen(k.getString("hilfe")) : null, () -> aktion(was));
            x += b + 3;
        }
        return y + 20;
    }

    private void inhalt(CompoundTag d, int oben, int unten) {
        ListTag balken = d.getList("balken", Tag.TAG_COMPOUND);
        ListTag zeilen = d.getList("zeilen", Tag.TAG_STRING);
        ListTag waren = d.getList("waren", Tag.TAG_COMPOUND);
        Component meldung = lesen(d.getString("meldung"));
        boolean mitMeldung = !meldung.getString().isEmpty() && !meldung.getString().equals(Zustand.values()[d.getInt("zustand")].text().getString());
        // Manche Geräte melden dasselbe, was schon im Balken steht
        for (Tag e : balken) {
            mitMeldung &= !lesen(((CompoundTag) e).getString("text")).getString().equals(meldung.getString());
        }
        int spalten = waren.size() > 1 ? 2 : 1;
        int hoehe = balken.size() * 14 + zeilen.size() * 11 + (waren.size() + spalten - 1) / spalten * 21 + (mitMeldung ? 12 : 0);
        int platz = unten - oben;
        int weg = rollen(rolle, 6, oben, 244, 1, platz, Math.max(platz, hoehe));
        int b = hoehe > platz ? 236 : 244;
        s.g.enableScissor(leftPos + 4, topPos + oben, leftPos + 252, topPos + unten);
        int y = oben - weg;
        if (mitMeldung) {
            s.eingepasst(meldung, 8, y + 1, b - 4, ScreenStift.TEXT, 1);
            y += 12;
        }
        for (Tag e : balken) {
            CompoundTag t = (CompoundTag) e;
            balken(t, y, b);
            y += 14;
        }
        for (int i = 0; i < waren.size(); i++) {
            int breit = (b - 4 * (spalten - 1)) / spalten;
            ware(waren.getCompound(i), 6 + i % spalten * (breit + 4), y + i / spalten * 21, breit, oben, unten);
        }
        y += (waren.size() + spalten - 1) / spalten * 21;
        for (Tag e : zeilen) {
            s.eingepasst(lesen(e.getAsString()), 8, y + 1, b - 4, ScreenStift.LEISE, 1);
            y += 11;
        }
        s.g.disableScissor();
    }

    private void balken(CompoundTag t, int y, int b) {
        long wert = t.getLong("wert");
        long max = Math.max(1, t.getLong("max"));
        Component text = lesen(t.getString("text"));
        mulde(6, y, b, 12);
        float w = (b - 2) * (float) Math.clamp((double) wert / max, 0, 1);
        int f = t.getInt("farbe");
        s.rect(7, y + 1, w, 10, ScreenStift.misch(f, 0x101318, 0.45f));
        s.rect(7, y + 1, w, 1, f);
        // Manche Geräte schreiben die Zahlen selbst in den Text
        String zahl = text.getString().contains("/") ? "" : ScreenStift.menge(wert) + " / " + ScreenStift.menge(max);
        s.rechtsbuendig(FormattedText.of(zahl), 6 + b - 4, y + 2, ScreenStift.TEXT, 1);
        s.eingepasst(text, 10, y + 2, b - 14 - font.width(zahl), ScreenStift.TEXT, 1);
        hinweis(6, y, b, 12, text, Component.literal(ScreenStift.genau(wert) + " / " + ScreenStift.genau(max)).withStyle(ChatFormatting.GRAY));
    }

    private void ware(CompoundTag t, int x, int y, int b, int oben, int unten) {
        ItemStack i = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(t.getString("item"))));
        long da = t.getLong("da");
        long soll = Math.max(1, t.getLong("soll"));
        boolean fertig = da >= soll;
        mulde(x, y, b, 20);
        s.item(i, x + 2, y + 2, 16);
        s.eingepasst(i.getHoverName(), x + 21, y + 2, b - 24, fertig ? ScreenStift.GRUEN : ScreenStift.TEXT, 0.85f);
        s.text(FormattedText.of(ScreenStift.menge(da) + " / " + ScreenStift.menge(soll)), x + 21, y + 11, ScreenStift.LEISE, 0.75f);
        int bx = x + 68;
        s.rect(bx, y + 12, b - 72, 4, 0x2B323A);
        s.rect(bx, y + 12, (b - 72) * (float) Math.min(1, (double) da / soll), 4, fertig ? ScreenStift.GRUEN : ScreenStift.lesbar(akzent()));
        int y0 = Math.max(y, oben);
        int y1 = Math.min(y + 20, unten);
        if (y1 > y0) {
            hinweis(x, y0, b, y1 - y0, i.getHoverName(), Component.literal(ScreenStift.genau(da) + " / " + ScreenStift.genau(soll)).withStyle(ChatFormatting.GRAY));
        }
    }

    private void stufe(CompoundTag d) {
        int st = d.getInt("stufe");
        if (st <= 0) {
            return;
        }
        int f = Stufe.farbe(st);
        int y = menu.mehr;
        mulde(6, y + 139, 36, 77);
        s.mittig(t("menue.stufe"), 24, y + 150, ScreenStift.LEISE, 0.75f);
        s.mittig(FormattedText.of(String.valueOf(st)), 24.5f, y + 164, f, 2);
        for (int i = 0; i < 5; i++) {
            s.rect(11 + i * 5.4f, y + 188, 4, 4, i < st ? f : 0x2B323A);
        }
        hinweis(6, y + 139, 36, 77, t("menue.stufe").append(" " + st).withColor(f), (st < 5 ? t("menue.stufe.hilfe", st + 1) : t("menue.stufe.hoechste")).withStyle(ChatFormatting.GRAY));
    }
}
