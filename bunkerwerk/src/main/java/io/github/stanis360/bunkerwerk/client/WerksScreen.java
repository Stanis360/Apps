package io.github.stanis360.bunkerwerk.client;

import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import io.github.stanis360.bunkerwerk.Bunkerwerk;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntConsumer;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.fluids.FluidStack;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

/**
 * Gemeinsame Grundlage aller Menüs. Gezeichnet wird mit Koordinaten ab der Fensterecke; Knöpfe, Tooltips und Rollbereiche meldet jedes Bild beim Zeichnen neu an,
 * darum gibt es keinen zweiten Zustand, der mit dem Stand vom Server auseinanderlaufen könnte.
 */
public abstract class WerksScreen<M extends AbstractContainerMenu> extends AbstractContainerScreen<M> {
    /** Bilder in textures/gui/zeichen.png, je 12×12 nebeneinander. Reihenfolge wie in tools/aussehen/zentrale.py. */
    public enum Zeichen {
        AN, MENUE, AUGE, LUPE, WEG, PLUS, MINUS, NETZ, GLOCKE, TON, STROM, NADEL, UHR, HAKEN, SCHLOSS, ZURUECK, REZEPTE, WARNUNG, CHAT, WAGEN
    }

    private static final ResourceLocation ZEICHEN = Bunkerwerk.id("textures/gui/zeichen.png");

    private record Feld(int x, int y, int b, int h, @Nullable IntConsumer klick, @Nullable Supplier<List<Component>> hinweis) {}

    /** Ein Bereich zum Rollen. Er merkt sich nur, wie weit gerollt ist. */
    protected static final class Rolle {
        int oben;
        private int x;
        private int y;
        private int b;
        private int h;
        private int schritt = 1;
        private int hoechstens;
        private boolean da;
    }

    private final List<Feld> felder = new ArrayList<>();
    private final List<Rolle> rollen = new ArrayList<>();
    @Nullable
    private Rolle gezogen;
    protected ScreenStift.Menue s;
    protected int mx;
    protected int my;
    private final Map<String, Component> gelesen = new HashMap<>();

    protected WerksScreen(M menu, Inventory inv, Component titel, int breite, int hoehe) {
        super(menu, inv, titel);
        imageWidth = breite;
        imageHeight = hoehe;
    }

    /** Zeichnet alles außer den Fächern. */
    protected abstract void zeichnen();

    protected abstract int akzent();

    protected static net.minecraft.network.chat.MutableComponent t(String schluessel, Object... dazu) {
        return Component.translatable("text.bunkerwerk." + schluessel, dazu);
    }

    /** Text, den der Server als JSON schickt. */
    protected Component lesen(String json) {
        if (json.isEmpty()) {
            return Component.empty();
        }
        if (gelesen.size() > 600) {
            gelesen.clear();
        }
        return gelesen.computeIfAbsent(json, j -> {
            Component c = Component.Serializer.fromJson(j, minecraft.level.registryAccess());
            return c == null ? Component.empty() : c;
        });
    }

    // ------------------------------------------------------------ Ablauf

    @Override
    public void render(GuiGraphics g, int x, int y, float teil) {
        super.render(g, x, y, teil);
        renderTooltip(g, x, y);
        if (menu.getCarried().isEmpty() && (hoveredSlot == null || !hoveredSlot.hasItem())) {
            for (int i = felder.size() - 1; i >= 0; i--) {
                Feld f = felder.get(i);
                if (f.hinweis != null && ueber(f.x, f.y, f.b, f.h)) {
                    g.renderComponentTooltip(font, f.hinweis.get(), x, y);
                    break;
                }
            }
        }
    }

    @Override
    protected void renderBg(GuiGraphics g, float teil, int x, int y) {
        felder.clear();
        rollen.forEach(r -> r.da = false);
        s = new ScreenStift.Menue(g);
        mx = x - leftPos;
        my = y - topPos;
        g.pose().pushPose();
        g.pose().translate(leftPos, topPos, 0);
        zeichnen();
        g.pose().popPose();
        rollen.removeIf(r -> !r.da);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int x, int y) {}

    protected boolean ueber(int x, int y, int b, int h) {
        return mx >= x && my >= y && mx < x + b && my < y + h;
    }

    // ------------------------------------------------------------ Bausteine

    /** Fenster aus dunklem Stahl mit einem Streifen in der Hallenfarbe. */
    protected void fenster(int x, int y, int b, int h) {
        s.rect(x, y, b, h, ScreenStift.SCHWARZ);
        s.rect(x + 1, y + 1, b - 2, h - 2, ScreenStift.KANTE);
        s.rect(x + 2, y + 2, b - 3, h - 3, 0x12151A);
        s.rect(x + 2, y + 2, b - 4, h - 4, ScreenStift.GRUND);
    }

    protected void kopf(int b, Component titel, int platz) {
        s.rect(2, 2, b - 4, 15, ScreenStift.FLAECHE);
        s.rect(2, 17, b - 4, 2, akzent());
        s.rect(2, 19, b - 4, 1, ScreenStift.SCHWARZ);
        s.eingepasst(titel, 8, 6, platz, ScreenStift.TEXT, 1);
    }

    /** Vertiefte Fläche. */
    protected void mulde(int x, int y, int b, int h) {
        s.rect(x, y, b, h, ScreenStift.SCHWARZ);
        s.rect(x + 1, y + 1, b - 1, h - 1, ScreenStift.KANTE);
        s.rect(x + 1, y + 1, b - 2, h - 2, ScreenStift.TIEF);
    }

    protected void faecher() {
        for (Slot f : menu.slots) {
            if (f.isActive()) {
                mulde(f.x - 1, f.y - 1, 18, 18);
            }
        }
    }

    protected void zeichen(Zeichen z, int x, int y, int farbe) {
        s.g.setColor((farbe >> 16 & 255) / 255f, (farbe >> 8 & 255) / 255f, (farbe & 255) / 255f, 1);
        s.g.blit(ZEICHEN, x, y, z.ordinal() * 12, 0, 12, 12, 256, 16);
        s.g.setColor(1, 1, 1, 1);
    }

    protected void feld(int x, int y, int b, int h, @Nullable IntConsumer klick, @Nullable Supplier<List<Component>> hinweis) {
        felder.add(new Feld(x, y, b, h, klick, hinweis));
    }

    protected void hinweis(int x, int y, int b, int h, Component... text) {
        felder.add(new Feld(x, y, b, h, null, () -> List.of(text)));
    }

    /** Knopf mit Text. {@code an} zeichnet ihn in der Akzentfarbe. */
    protected void knopf(int x, int y, int b, int h, Component text, boolean an, boolean geht, @Nullable Component hinweis, Runnable klick) {
        knopfgrund(x, y, b, h, an, geht);
        float g = Math.min(1, Math.max(0.75f, (b - 6f) / Math.max(1, font.width(text))));
        FormattedText p = s.passend(text, (b - 4) / g);
        s.mittig(p, x + b / 2f, y + (h - 8 * g) / 2 + 0.5f, geht ? ScreenStift.TEXT : 0x66717D, g);
        feld(x, y, b, h, geht ? k -> klick.run() : null, hinweis == null ? null : () -> List.of(hinweis));
    }

    protected void knopf(int x, int y, int b, int h, Zeichen z, int farbe, boolean an, boolean geht, @Nullable Component hinweis, Runnable klick) {
        knopfgrund(x, y, b, h, an, geht);
        zeichen(z, x + (b - 12) / 2, y + (h - 12) / 2, geht ? farbe : 0x55606B);
        feld(x, y, b, h, geht ? k -> klick.run() : null, hinweis == null ? null : () -> List.of(hinweis));
    }

    private void knopfgrund(int x, int y, int b, int h, boolean an, boolean geht) {
        boolean heiss = geht && ueber(x, y, b, h);
        int grund = an ? ScreenStift.misch(akzent(), 0x101318, 0.45f) : 0x2D353F;
        grund = heiss ? ScreenStift.misch(grund, 0xFFFFFF, 0.14f) : geht ? grund : 0x20252B;
        s.rect(x, y, b, h, ScreenStift.SCHWARZ);
        s.rect(x + 1, y + 1, b - 2, h - 2, ScreenStift.misch(grund, 0xFFFFFF, geht ? 0.18f : 0.05f));
        s.rect(x + 2, y + 2, b - 3, h - 3, ScreenStift.misch(grund, 0, 0.35f));
        s.rect(x + 2, y + 2, b - 4, h - 4, grund);
    }

    /** Stellt den Rollbereich auf {@code anzahl} Zeilen ein, zeichnet die Leiste rechts daneben und gibt die erste sichtbare Zeile zurück. */
    protected int rollen(Rolle r, int x, int y, int b, int zeile, int sichtbar, int anzahl) {
        r.x = x;
        r.y = y;
        r.b = b;
        r.h = zeile * sichtbar;
        r.hoechstens = Math.max(0, anzahl - sichtbar);
        r.oben = Math.clamp(r.oben, 0, r.hoechstens);
        r.da = true;
        if (!rollen.contains(r)) {
            rollen.add(r);
        }
        if (r.hoechstens > 0) {
            int g = Math.max(8, r.h * sichtbar / anzahl);
            int o = (r.h - g) * r.oben / r.hoechstens;
            s.rect(x + b - 5, y, 5, r.h, ScreenStift.SCHWARZ);
            s.rect(x + b - 4, y + o, 3, g, r == gezogen || ueber(x + b - 5, y, 5, r.h) ? ScreenStift.LEISE : 0x56626F);
        }
        return r.oben;
    }

    /** Eine Ware als Bild, Flüssigkeiten als Kachel. */
    protected void ware(@Nullable AEKey k, int x, int y) {
        if (k instanceof AEItemKey i) {
            s.item(i.getReadOnlyStack(), x, y, 16);
        } else if (k instanceof AEFluidKey f) {
            fluid(f.toStack(1000), x, y, 16, 16);
        } else if (k != null) {
            s.item(k.wrapForDisplayOrFilter(), x, y, 16);
        }
    }

    protected void fluid(FluidStack f, int x, int y, int b, int h) {
        if (f.isEmpty() || h <= 0) {
            return;
        }
        IClientFluidTypeExtensions e = IClientFluidTypeExtensions.of(f.getFluid());
        TextureAtlasSprite bild = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(e.getStillTexture(f));
        int c = e.getTintColor(f);
        s.g.enableScissor(leftPos + x, topPos + y, leftPos + x + b, topPos + y + h);
        for (int i = 0; i < b; i += 16) {
            for (int j = h; j > 0; j -= 16) {
                s.g.blit(x + i, y + j - 16, 0, 16, 16, bild, (c >> 16 & 255) / 255f, (c >> 8 & 255) / 255f, (c & 255) / 255f, 1);
            }
        }
        s.g.disableScissor();
    }

    /** Kleine Zahl unten rechts über einem 16×16-Bild. */
    protected void anzahl(String n, int x, int y, int farbe) {
        // Nur Größen, bei denen ein Schriftpunkt ganze Bildpunkte füllt, sonst verschwimmt die Zahl
        double f = minecraft.getWindow().getGuiScale();
        double teile = Math.max(1, Math.floor(f * Math.min(0.8, 17.0 / font.width(n)) + 0.01));
        float g = f < 2 ? 0.75f : (float) (teile / f);
        s.g.pose().pushPose();
        s.g.pose().translate(0, 0, 200);
        float tx = x + 17 - font.width(n) * g;
        float ty = y + 17 - 8 * g;
        s.text(FormattedText.of(n), tx + g, ty + g, 0x101010, g);
        s.text(FormattedText.of(n), tx, ty, farbe, g);
        s.g.pose().popPose();
    }

    /** Volle Fächer fassen Tausende, die Zahl soll trotzdem ins Fach passen. */
    @Override
    protected void renderSlotContents(GuiGraphics g, ItemStack stapel, Slot f, @Nullable String zahl) {
        if (stapel.getCount() <= 99) {
            super.renderSlotContents(g, stapel, f, zahl);
            return;
        }
        g.renderItem(stapel, f.x, f.y, f.x + f.y * imageWidth);
        g.renderItemDecorations(font, stapel, f.x, f.y, "");
        anzahl(ScreenStift.menge(stapel.getCount()), f.x, f.y, 0xFFFFFF);
    }

    protected EditBox suchfeld(int x, int y, int b, Component hinweis) {
        EditBox e = new EditBox(font, leftPos + x, topPos + y, b, 10, hinweis);
        e.setBordered(false);
        e.setHint(hinweis.copy().withColor(0x66717D));
        e.setTextColor(ScreenStift.TEXT);
        e.setMaxLength(60);
        return addRenderableWidget(e);
    }

    protected static void klicken() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
    }

    // ------------------------------------------------------------ Eingaben

    @Override
    public boolean mouseClicked(double x, double y, int knopf) {
        mx = (int) x - leftPos;
        my = (int) y - topPos;
        if (getFocused() instanceof EditBox e && !e.isMouseOver(x, y)) {
            e.setFocused(false);
            setFocused(null);
        }
        if (menu.getCarried().isEmpty()) {
            for (Rolle r : rollen) {
                if (r.hoechstens > 0 && ueber(r.x + r.b - 6, r.y, 7, r.h)) {
                    gezogen = r;
                    ziehen();
                    return true;
                }
            }
            for (int i = felder.size() - 1; i >= 0; i--) {
                Feld f = felder.get(i);
                if (f.klick != null && ueber(f.x, f.y, f.b, f.h)) {
                    klicken();
                    f.klick.accept(knopf);
                    return true;
                }
            }
        }
        return super.mouseClicked(x, y, knopf);
    }

    private void ziehen() {
        gezogen.oben = Math.clamp(Math.round((my - gezogen.y) * (float) gezogen.hoechstens / Math.max(1, gezogen.h)), 0, gezogen.hoechstens);
    }

    @Override
    public boolean mouseDragged(double x, double y, int knopf, double dx, double dy) {
        if (gezogen != null) {
            my = (int) y - topPos;
            ziehen();
            return true;
        }
        return super.mouseDragged(x, y, knopf, dx, dy);
    }

    @Override
    public boolean mouseReleased(double x, double y, int knopf) {
        if (gezogen != null) {
            gezogen = null;
            return true;
        }
        return super.mouseReleased(x, y, knopf);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double dx, double dy) {
        mx = (int) x - leftPos;
        my = (int) y - topPos;
        for (Rolle r : rollen) {
            if (ueber(r.x, r.y, r.b, r.h)) {
                r.oben = Math.clamp(r.oben - (int) Math.signum(dy) * r.schritt, 0, r.hoechstens);
                return true;
            }
        }
        return super.mouseScrolled(x, y, dx, dy);
    }

    @Override
    public boolean keyPressed(int taste, int code, int dazu) {
        if (getFocused() instanceof EditBox e && e.isFocused() && taste != GLFW.GLFW_KEY_ESCAPE) {
            if (taste == GLFW.GLFW_KEY_ENTER || taste == GLFW.GLFW_KEY_KP_ENTER) {
                eingabe(e);
            }
            return e.keyPressed(taste, code, dazu) || e.canConsumeInput();
        }
        return super.keyPressed(taste, code, dazu);
    }

    /** Eingabetaste in einem Textfeld. */
    protected void eingabe(EditBox e) {}

    /** Bei Umschalt und Strg größere Schritte. */
    protected static int schritt() {
        return Screen.hasShiftDown() ? 64 : Screen.hasControlDown() ? 10 : 1;
    }
}
