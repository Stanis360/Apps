package io.github.stanis360.leerenwerk.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.stanis360.leerenwerk.maschine.GrossMenu;
import io.github.stanis360.leerenwerk.net.Netz;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/** Grundlage aller Menüs der Mod: selbst gezeichnete Platte, Knöpfe als Flächen, Zahlen auch für große Mengen. */
public abstract class GrossScreen<M extends GrossMenu> extends AbstractContainerScreen<M> {
    /** Eine anklickbare Fläche. Sie entsteht bei jedem Zeichnen neu, darum passt sie immer zum Zustand. */
    protected record Flaeche(int x, int y, int w, int h, java.util.function.IntConsumer klick) {
        boolean drin(double mx, double my) {
            return mx >= x && my >= y && mx < x + w && my < y + h;
        }
    }

    protected final List<Flaeche> flaechen = new ArrayList<>();
    protected List<Component> hinweis = List.of();
    private int mausX;
    private int mausY;

    protected GrossScreen(M menu, Inventory inv, Component titel, int breite, int hoehe) {
        super(menu, inv, titel);
        imageWidth = breite;
        imageHeight = hoehe;
    }

    @Override
    protected void init() {
        super.init();
        // Auch im kleinsten Fenster bleiben die Reiter über dem Menü sichtbar.
        topPos = Math.max(topPos, 16);
    }

    protected void senden(String was, String text, int wert) {
        PacketDistributor.sendToServer(new Netz.Aktion(menu.containerId, was, text, wert));
    }

    protected boolean ueber(int x, int y, int w, int h) {
        return mausX >= x && mausY >= y && mausX < x + w && mausY < y + h;
    }

    protected void hinweis(int x, int y, int w, int h, Component... zeilen) {
        if (ueber(x, y, w, h)) {
            hinweis = List.of(zeilen);
        }
    }

    /** Knopf in Koordinaten des Menüs. klick bekommt die Maustaste. */
    protected void knopf(GuiGraphics g, int x, int y, int w, int h, String text, boolean an, java.util.function.IntConsumer klick, Component... erklaerung) {
        x += leftPos;
        y += topPos;
        Farben.knopf(g, font, x, y, w, h, text, an, ueber(x, y, w, h));
        flaechen.add(new Flaeche(x, y, w, h, klick));
        if (erklaerung.length > 0) {
            hinweis(x, y, w, h, erklaerung);
        }
    }

    /** Anklickbare Fläche ohne eigenes Bild, in Koordinaten des Fensters. Menüs aus anderen Paketen können den Record nicht selbst anlegen. */
    protected void flaeche(int x, int y, int w, int h, java.util.function.IntConsumer klick) {
        flaechen.add(new Flaeche(x, y, w, h, klick));
    }

    protected void text(GuiGraphics g, Component t, int x, int y, int farbe, int breite) {
        g.drawString(font, Farben.kuerzen(font, t.getString(), breite), leftPos + x, topPos + y, farbe, false);
    }

    /** Zeigt in einem leeren Fach blass, was hineingehört. */
    protected void geist(GuiGraphics g, int x, int y, ItemStack was, boolean leer, Component... erklaerung) {
        if (leer) {
            g.renderFakeItem(was, leftPos + x, topPos + y);
            g.pose().pushPose();
            g.pose().translate(0, 0, 200);
            g.fill(leftPos + x, topPos + y, leftPos + x + 16, topPos + y + 16, 0xB0CAD4DC);
            g.pose().popPose();
            hinweis(leftPos + x, topPos + y, 16, 16, erklaerung);
        }
    }

    protected void strom(GuiGraphics g, int x, int y, int w, int h, long da, long max) {
        Farben.balken(g, leftPos + x, topPos + y, w, h, max == 0 ? 0 : (double) da / max, Farben.ORANGE);
        hinweis(leftPos + x, topPos + y, w, h, Component.translatable("leerenwerk.strom", Farben.kurz(da), Farben.kurz(max)));
    }

    protected void tank(GuiGraphics g, int x, int y, int w, int h, FluidStack f, long platz, @Nullable Runnable leeren) {
        x += leftPos;
        y += topPos;
        Farben.tank(g, x, y, w, h, f, platz);
        if (ueber(x, y, w, h)) {
            hinweis = f.isEmpty() ? List.of(Component.translatable("leerenwerk.tank.leer"))
                    : leeren == null ? List.of(f.getHoverName(), Component.literal(Farben.kurz(f.getAmount()) + " / " + Farben.kurz(platz) + " mB"))
                    : List.of(f.getHoverName(), Component.literal(Farben.kurz(f.getAmount()) + " / " + Farben.kurz(platz) + " mB"), Component.translatable("leerenwerk.tank.leeren").withStyle(net.minecraft.ChatFormatting.GRAY));
        }
        if (leeren != null) {
            flaechen.add(new Flaeche(x, y, w, h, b -> {
                if (b == 1 && hasShiftDown()) {
                    leeren.run();
                }
            }));
        }
    }

    @Override
    protected final void renderBg(GuiGraphics g, float teil, int mx, int my) {
        mausX = mx;
        mausY = my;
        flaechen.clear();
        hinweis = List.of();
        hinterReiter(g);
        Farben.platte(g, leftPos, topPos, imageWidth, imageHeight);
        hintergrund(g);
        for (Slot s : menu.slots) {
            if (s.isActive()) {
                Farben.fach(g, leftPos + s.x, topPos + s.y);
            }
        }
        zeichnen(g, teil);
    }

    /** Karten unter den Fächern. */
    protected void hintergrund(GuiGraphics g) {}

    protected void hinterReiter(GuiGraphics g) {}

    protected abstract void zeichnen(GuiGraphics g, float teil);

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {
        g.drawString(font, Farben.kuerzen(font, title.getString(), imageWidth - 60), 9, 8, Farben.TEXT, false);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float teil) {
        super.render(g, mx, my, teil);
        if (!hinweis.isEmpty()) {
            g.renderTooltip(font, hinweis, java.util.Optional.empty(), mx, my);
        }
        renderTooltip(g, mx, my);
    }

    @Override
    protected void renderSlotContents(GuiGraphics g, ItemStack stack, Slot slot, @Nullable String zahl) {
        if (stack.getCount() <= 99 || zahl != null) {
            super.renderSlotContents(g, stack, slot, zahl);
            return;
        }
        g.renderItem(stack, slot.x, slot.y, slot.x + slot.y * imageWidth);
        klein(g, Farben.kurz(stack.getCount()), slot.x + 16, slot.y + 16);
    }

    /** Kleine Zahl rechts unten, damit auch 16384 in ein Fach passt. */
    protected void klein(GuiGraphics g, String t, int rechts, int unten) {
        PoseStack p = g.pose();
        p.pushPose();
        p.translate(rechts, unten, 200);
        p.scale(0.66f, 0.66f, 1);
        g.drawString(font, t, -font.width(t), -8, 0xFFFFFFFF, true);
        p.popPose();
    }

    @Override
    public boolean mouseClicked(double mx, double my, int taste) {
        if (getFocused() instanceof EditBox e && !e.isMouseOver(mx, my)) {
            e.setFocused(false);
            setFocused(null);
        }
        for (Flaeche f : List.copyOf(flaechen)) {
            if (f.drin(mx, my)) {
                minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
                f.klick.accept(taste);
                return true;
            }
        }
        return super.mouseClicked(mx, my, taste);
    }

    @Override
    public boolean keyPressed(int code, int scan, int mod) {
        // Beim Tippen soll E das Menü nicht schließen.
        if (code != 256 && getFocused() instanceof EditBox e && e.isFocused()) {
            return e.keyPressed(code, scan, mod) || e.canConsumeInput();
        }
        return super.keyPressed(code, scan, mod);
    }
}
