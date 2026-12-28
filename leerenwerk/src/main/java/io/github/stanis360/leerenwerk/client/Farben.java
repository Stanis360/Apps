package io.github.stanis360.leerenwerk.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.Minecraft;
import net.minecraft.world.inventory.InventoryMenu;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.fluids.FluidStack;

/** Farben und Bausteine aller Menüs im Reinraum-Stil: helle Platten, feine Fugen, ein kühles Blau. */
public final class Farben {
    public static final int PLATTE = 0xFFE9EEF2;
    public static final int PLATTE_HELL = 0xFFF8FBFD;
    public static final int FUGE = 0xFFB4C0CA;
    public static final int RAND = 0xFF5C6B78;
    public static final int VERTIEFT = 0xFFCAD4DC;
    public static final int TEXT = 0xFF2B3946;
    public static final int LEISE = 0xFF6B7B89;
    public static final int BLAU = 0xFF18A5D6;
    public static final int GRUEN = 0xFF2FB36B;
    public static final int ORANGE = 0xFFE58A1F;
    public static final int ROT = 0xFFD6453F;

    private Farben() {}

    public static void platte(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x + 1, y, x + w - 1, y + h, RAND);
        g.fill(x, y + 1, x + w, y + h - 1, RAND);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, FUGE);
        g.fill(x + 1, y + 1, x + w - 2, y + h - 2, PLATTE_HELL);
        g.fill(x + 2, y + 2, x + w - 2, y + h - 2, PLATTE);
    }

    /** Helle Karte auf der Platte, fasst zusammen, was zusammengehört. */
    public static void karte(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x + 1, y, x + w - 1, y + h, FUGE);
        g.fill(x, y + 1, x + w, y + h - 1, FUGE);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, PLATTE_HELL);
    }

    public static void fach(GuiGraphics g, int x, int y) {
        g.fill(x - 1, y - 1, x + 17, y + 17, 0xFF8C9AA6);
        g.fill(x, y, x + 17, y + 17, PLATTE_HELL);
        g.fill(x, y, x + 16, y + 16, VERTIEFT);
    }

    public static void feld(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + h, 0xFF8C9AA6);
        g.fill(x + 1, y + 1, x + w, y + h, PLATTE_HELL);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, VERTIEFT);
    }

    public static void knopf(GuiGraphics g, Font f, int x, int y, int w, int h, String text, boolean an, boolean ueber) {
        g.fill(x, y, x + w, y + h, ueber ? BLAU : RAND);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, an ? BLAU : ueber ? PLATTE_HELL : 0xFFDDE5EB);
        String t = kuerzen(f, text, w - 4);
        g.drawString(f, t, x + (w - f.width(t)) / 2, y + (h - 7) / 2, an ? 0xFFFFFFFF : TEXT, false);
    }

    public static String kuerzen(Font f, String text, int breite) {
        return f.width(text) <= breite ? text : f.plainSubstrByWidth(text, breite - f.width("…")) + "…";
    }

    public static void balken(GuiGraphics g, int x, int y, int w, int h, double anteil, int farbe) {
        feld(g, x, y, w, h);
        int voll = (int) Math.round((h - 2) * Math.clamp(anteil, 0, 1));
        g.fill(x + 1, y + h - 1 - voll, x + w - 1, y + h - 1, farbe);
        for (int i = y + 6; i < y + h - 2; i += 6) {
            g.fill(x + 1, i, x + w / 2, i + 1, 0x30000000);
        }
    }

    public static void tank(GuiGraphics g, int x, int y, int w, int h, FluidStack f, long platz) {
        feld(g, x, y, w, h);
        if (!f.isEmpty()) {
            int voll = Math.max(1, (int) ((h - 2) * (double) f.getAmount() / platz));
            fluessig(g, f, x + 1, y + h - 1 - voll, w - 2, voll);
        }
        for (int i = y + 8; i < y + h - 2; i += 8) {
            g.fill(x + 1, i, x + 4, i + 1, 0x50000000);
        }
    }

    public static void fluessig(GuiGraphics g, FluidStack f, int x, int y, int w, int h) {
        IClientFluidTypeExtensions art = IClientFluidTypeExtensions.of(f.getFluid());
        TextureAtlasSprite bild = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(art.getStillTexture(f));
        int c = art.getTintColor(f);
        g.enableScissor(x, y, x + w, y + h);
        for (int j = y + h - 16; j > y - 16; j -= 16) {
            for (int i = x; i < x + w; i += 16) {
                g.blit(i, j, 0, 16, 16, bild, (c >> 16 & 255) / 255f, (c >> 8 & 255) / 255f, (c & 255) / 255f, 1);
            }
        }
        g.disableScissor();
    }

    /** 12345 wird zu 12,3k */
    public static String kurz(long n) {
        if (n < 10_000) {
            return Long.toString(n);
        }
        String[] e = {"k", "M", "G", "T"};
        double d = n;
        int i = -1;
        while (d >= 1000 && i < 3) {
            d /= 1000;
            i++;
        }
        return d >= 100 ? Math.round(d) + e[i] : String.format(java.util.Locale.GERMAN, "%.1f", d) + e[i];
    }
}
