package io.github.stanis360.bunkerwerk.compat;

import io.github.stanis360.bunkerwerk.Register;
import io.github.stanis360.bunkerwerk.client.ScreenStift;
import io.github.stanis360.bunkerwerk.maschine.Rezept;
import java.util.List;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;

/** Die Rezepte einer Maschine: links bis zu acht Zutaten, rechts bis zu sechs Ergebnisse, darunter Zeit und Strom. */
final class JeiKategorie extends AbstractRecipeCategory<RecipeHolder<Rezept>> {
    private static final int BREITE = 144;
    private static final int MITTE = 28;

    JeiKategorie(RecipeType<RecipeHolder<Rezept>> art, String maschine, IGuiHelper g) {
        super(art, Register.MASCHINEN.get(maschine).get().getName(), g.createDrawableItemLike(Register.MASCHINEN.get(maschine).get()), BREITE, 70);
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder b, RecipeHolder<Rezept> h, IFocusGroup f) {
        Rezept r = h.value();
        int n = r.zutaten();
        int spalten = n > 6 || n == 3 || n > 4 ? 3 : Math.min(2, n);
        for (int i = 0; i < n; i++) {
            // Rechtsbündig zum Pfeil, in der Höhe mittig
            int x = 57 - spalten * 18 + i % spalten * 18;
            IRecipeSlotBuilder s = b.addInputSlot(x, oben(n, spalten) + i / spalten * 18).setStandardSlotBackground();
            if (i < r.ein().size()) {
                Rezept.Zutat z = r.ein().get(i);
                s.addItemStacks(java.util.Arrays.stream(z.zutat().getItems()).map(k -> k.copyWithCount(z.anzahl())).toList());
            } else {
                fluid(s, r.fluidEin().get(i - r.ein().size()));
            }
        }
        int m = r.aus().size() + r.fluidAus().size();
        for (int i = 0; i < m; i++) {
            IRecipeSlotBuilder s = b.addOutputSlot(94 + i % 2 * 18, oben(m, 2) + i / 2 * 18).setStandardSlotBackground();
            if (i < r.aus().size()) {
                Rezept.Ausgabe a = r.aus().get(i);
                s.addItemStack(new ItemStack(a.item(), a.anzahl()));
                if (!a.sicher()) {
                    s.setOverlay(new Chance(prozent(a.chance())), 0, 0);
                    s.addRichTooltipCallback((v, t) -> t.add(Component.translatable("text.bunkerwerk.jei.chance", prozent(a.chance())).withStyle(ChatFormatting.GOLD)));
                }
            } else {
                fluid(s, r.fluidAus().get(i - r.aus().size()));
            }
        }
        b.moveRecipeTransferButton(BREITE - 13, 57);
    }

    private static int oben(int n, int spalten) {
        return MITTE - (n + spalten - 1) / spalten * 9 + 1;
    }

    private static void fluid(IRecipeSlotBuilder s, Rezept.Menge m) {
        // Als Kachel gefüllt, die genaue Menge steht im Tooltip und klein darauf
        s.addFluidStack(m.fluid(), m.menge()).setFluidRenderer(m.menge(), false, 16, 16)
                .setOverlay(new Chance(m.menge() < 1000 ? m.menge() + "" : ScreenStift.menge(m.menge() / 1000) + " B"), 0, 0);
    }

    private static String prozent(double c) {
        return c < 0.01 ? "<1%" : Math.round(c * 100) + "%";
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder b, RecipeHolder<Rezept> h, IFocusGroup f) {
        b.addAnimatedRecipeArrow(Math.max(10, h.value().zeit())).setPosition(63, MITTE - 8);
        b.addText(Component.literal(ScreenStift.zeit(h.value().zeit()) + "   " + ScreenStift.genau(h.value().fe()) + " FE/t"), BREITE - 16, 10).setPosition(2, 59);
    }

    @Override
    public void getTooltip(ITooltipBuilder t, RecipeHolder<Rezept> h, IRecipeSlotsView v, double x, double y) {
        if (y >= 57 && x < BREITE - 14) {
            t.addAll(List.of(Component.translatable("text.bunkerwerk.jei.gesamt", ScreenStift.genau((long) h.value().zeit() * h.value().fe()))));
            if (!h.value().netz()) {
                t.add(Component.translatable("text.bunkerwerk.jei.von_hand").withStyle(ChatFormatting.GRAY));
            }
        }
    }

    @Override
    public ResourceLocation getRegistryName(RecipeHolder<Rezept> h) {
        return h.id();
    }

    /** Kleine Schrift unten im Fach. */
    private record Chance(String text) implements IDrawable {
        @Override
        public int getWidth() {
            return 16;
        }

        @Override
        public int getHeight() {
            return 16;
        }

        @Override
        public void draw(GuiGraphics g, int x, int y) {
            var schrift = Minecraft.getInstance().font;
            g.pose().pushPose();
            g.pose().translate(x, y, 220);
            g.pose().scale(0.6f, 0.6f, 1);
            // Oben links, unten rechts steht schon die Anzahl
            g.drawString(schrift, text, 0, 0, 0xFFFFD75E, true);
            g.pose().popPose();
        }
    }
}
