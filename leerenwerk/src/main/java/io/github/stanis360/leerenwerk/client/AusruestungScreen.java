package io.github.stanis360.leerenwerk.client;

import io.github.stanis360.leerenwerk.ausruestung.Ausruestung;
import io.github.stanis360.leerenwerk.ausruestung.BohrerItem;
import io.github.stanis360.leerenwerk.ausruestung.Einbau;
import io.github.stanis360.leerenwerk.ausruestung.Geraet;
import io.github.stanis360.leerenwerk.ausruestung.Modul;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

/** Module von Anzug und Bohrer an- und ausschalten. Eine Zeile je Teil, ein Feld je Platz. */
final class AusruestungScreen extends Screen {
    private static final int BREITE = 246;
    private static final int ZEILE = 38;
    private static final int FELD = 26;

    private record Flaeche(int x, int y, int w, int h, Runnable klick) {}

    private final List<Flaeche> flaechen = new ArrayList<>();
    private List<Component> hinweis = List.of();

    AusruestungScreen() {
        super(Component.translatable("leerenwerk.ausruestung.titel"));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float teil) {
        super.render(g, mx, my, teil);
        flaechen.clear();
        hinweis = List.of();
        List<Integer> da = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            if (!Ausruestung.amPlatz(minecraft.player, i).isEmpty()) {
                da.add(i);
            }
        }
        int hoehe = 28 + Math.max(1, da.size()) * ZEILE;
        int x = (width - BREITE) / 2;
        int y = (height - hoehe) / 2;
        Farben.platte(g, x, y, BREITE, hoehe);
        g.drawString(font, title, x + 9, y + 8, Farben.TEXT, false);
        if (da.isEmpty()) {
            int zeile = y + 28;
            for (var t : font.split(Component.translatable("leerenwerk.ausruestung.nichts"), BREITE - 18)) {
                g.drawString(font, t, x + 9, zeile, Farben.LEISE, false);
                zeile += 10;
            }
            return;
        }
        for (int i = 0; i < da.size(); i++) {
            zeile(g, da.get(i), x + 6, y + 22 + i * ZEILE, mx, my);
        }
        if (!hinweis.isEmpty()) {
            g.renderComponentTooltip(font, hinweis, mx, my);
        }
    }

    private void zeile(GuiGraphics g, int platz, int x, int y, int mx, int my) {
        ItemStack s = Ausruestung.amPlatz(minecraft.player, platz);
        Farben.karte(g, x, y, BREITE - 12, ZEILE - 3);
        g.renderItem(s, x + 5, y + 5);
        if (drin(mx, my, x + 4, y + 4, 18, 18)) {
            hinweis = getTooltipFromItem(minecraft, s);
        }
        g.drawString(font, Component.translatable(((Geraet) s.getItem()).teil().text()), x + 26, y + 5, Farben.TEXT, false);
        for (int i = 0; i < 5; i++) {
            g.fill(x + 26 + i * 8, y + 16, x + 32 + i * 8, y + 19, i < Geraet.stufe(s) ? Farben.BLAU : Farben.FUGE);
        }
        // Strom als liegender Balken
        double anteil = (double) Geraet.strom(s) / Geraet.speicher(s);
        Farben.feld(g, x + 5, y + 25, 74, 6);
        g.fill(x + 6, y + 26, x + 6 + (int) Math.round(72 * anteil), y + 30, anteil < 0.2 ? Farben.ROT : Farben.ORANGE);
        if (drin(mx, my, x + 5, y + 24, 74, 8)) {
            hinweis = List.of(Component.translatable("leerenwerk.strom", Farben.kurz(Geraet.strom(s)), Farben.kurz(Geraet.speicher(s))));
        }
        List<Einbau.Platz> l = Geraet.einbau(s).plaetze();
        int fx = x + 88;
        for (int i = 0; i < Geraet.plaetze(s); i++, fx += FELD) {
            if (i >= l.size()) {
                Farben.feld(g, fx, y + 5, 23, 24);
                continue;
            }
            Einbau.Platz p = l.get(i);
            Modul m = Modul.von(p.modul());
            if (m == null) {
                continue;
            }
            boolean fest = m == Modul.ZUSATZAKKU;
            boolean ueber = drin(mx, my, fx, y + 5, 23, 24);
            g.fill(fx, y + 5, fx + 23, y + 29, ueber && !fest ? Farben.BLAU : Farben.RAND);
            g.fill(fx + 1, y + 6, fx + 22, y + 28, p.an() ? Farben.PLATTE_HELL : Farben.VERTIEFT);
            g.renderItem(new ItemStack(io.github.stanis360.leerenwerk.Register.item(m.id())), fx + 4, y + 7);
            if (!p.an()) {
                g.pose().pushPose();
                g.pose().translate(0, 0, 200);
                g.fill(fx + 1, y + 6, fx + 22, y + 25, 0xA0CAD4DC);
                g.pose().popPose();
            }
            g.fill(fx + 2, y + 25, fx + 21, y + 27, p.an() ? Geraet.strom(s) > 0 ? Farben.GRUEN : Farben.ROT : Farben.FUGE);
            if (ueber) {
                Component name = Component.translatable("leerenwerk.modul." + m.wort()).withStyle(ChatFormatting.GRAY);
                Component titel = Component.translatable("item.leerenwerk." + p.modul());
                hinweis = fest ? List.of(titel, name) : List.of(titel, name, Component.translatable(p.an() ? "options.on" : "options.off").withStyle(p.an() ? ChatFormatting.GREEN : ChatFormatting.RED));
            }
            if (!fest) {
                int j = i;
                flaechen.add(new Flaeche(fx, y + 5, 23, 24, () -> PacketDistributor.sendToServer(new Ausruestung.Schalten(platz, j))));
            }
        }
        if (s.getItem() instanceof BohrerItem && BohrerItem.groessteFlaeche(s) > 0) {
            int n = 2 * BohrerItem.flaeche(s) + 1;
            boolean ueber = drin(mx, my, x + 51, y + 4, 28, 12);
            Farben.knopf(g, font, x + 51, y + 3, 28, 12, n + "x" + n, false, ueber);
            flaechen.add(new Flaeche(x + 51, y + 3, 28, 12, () -> PacketDistributor.sendToServer(new Ausruestung.Schalten(Ausruestung.FLAECHE_WEITER, 1))));
            if (ueber) {
                hinweis = List.of(Component.translatable("leerenwerk.bohrer.flaeche", n, n), Component.translatable("leerenwerk.bohrer.hinweis.flaeche").withStyle(ChatFormatting.GRAY));
            }
        }
    }

    private static boolean drin(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && my >= y && mx < x + w && my < y + h;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int taste) {
        for (Flaeche f : List.copyOf(flaechen)) {
            if (drin(mx, my, f.x, f.y, f.w, f.h)) {
                minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
                f.klick.run();
                return true;
            }
        }
        return super.mouseClicked(mx, my, taste);
    }

    @Override
    public boolean keyPressed(int code, int scan, int mod) {
        if (AusruestungClient.TASTE.matches(code, scan) || minecraft.options.keyInventory.matches(code, scan)) {
            onClose();
            return true;
        }
        return super.keyPressed(code, scan, mod);
    }
}
