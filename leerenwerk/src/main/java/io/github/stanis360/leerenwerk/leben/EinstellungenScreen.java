package io.github.stanis360.leerenwerk.leben;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/** Das kleine Menü hinter dem Knopf in der Mod-Liste. */
final class EinstellungenScreen extends Screen {
    private static final int BREIT = 260;
    private final Screen vorher;

    EinstellungenScreen(Screen vorher) {
        super(Component.translatable("leerenwerk.configuration.title"));
        this.vorher = vorher;
    }

    @Override
    protected void init() {
        int x = (width - BREIT) / 2;
        int y = height / 2 - 50;
        AbstractSliderButton laut = new AbstractSliderButton(x, y, BREIT, 20, lautText(Einstellungen.LAUTSTAERKE.get()), Einstellungen.LAUTSTAERKE.get()) {
            @Override
            protected void updateMessage() {
                setMessage(lautText(value));
            }

            @Override
            protected void applyValue() {
                Einstellungen.LAUTSTAERKE.set(Math.round(value * 100) / 100.0);
            }
        };
        laut.setTooltip(hinweis("lautstaerke"));
        addRenderableWidget(laut);
        addRenderableWidget(Button.builder(partikelText(), b -> {
            Einstellungen.Partikel[] alle = Einstellungen.Partikel.values();
            Einstellungen.PARTIKEL.set(alle[(Einstellungen.PARTIKEL.get().ordinal() + 1) % alle.length]);
            b.setMessage(partikelText());
        }).bounds(x, y + 26, BREIT, 20).tooltip(hinweis("partikel")).build());
        addRenderableWidget(Button.builder(fertigText(), b -> {
            Einstellungen.FERTIGTON.set(!Einstellungen.FERTIGTON.get());
            b.setMessage(fertigText());
        }).bounds(x, y + 52, BREIT, 20).tooltip(hinweis("fertigton")).build());
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> onClose()).bounds(x, y + 90, BREIT, 20).build());
    }

    private static Tooltip hinweis(String was) {
        return Tooltip.create(Component.translatable("leerenwerk.configuration." + was + ".tooltip"));
    }

    private static Component lautText(double wert) {
        return Component.translatable("leerenwerk.configuration.lautstaerke", Math.round(wert * 100));
    }

    private static Component partikelText() {
        return Component.translatable("leerenwerk.configuration.partikel", Einstellungen.PARTIKEL.get().text());
    }

    private static Component fertigText() {
        return Component.translatable("leerenwerk.configuration.fertigton", Einstellungen.FERTIGTON.get() ? CommonComponents.OPTION_ON : CommonComponents.OPTION_OFF);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float teil) {
        super.render(g, mx, my, teil);
        g.drawCenteredString(font, title, width / 2, height / 2 - 76, 0xFFFFFF);
    }

    @Override
    public void onClose() {
        Einstellungen.PLAN.save();
        minecraft.setScreen(vorher);
    }
}
