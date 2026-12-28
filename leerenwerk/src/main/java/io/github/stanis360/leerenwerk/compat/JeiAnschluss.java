package io.github.stanis360.leerenwerk.compat;

import io.github.stanis360.leerenwerk.Inhalt;
import io.github.stanis360.leerenwerk.Leerenwerk;
import io.github.stanis360.leerenwerk.Register;
import io.github.stanis360.leerenwerk.anlage.Bohrplan;
import io.github.stanis360.leerenwerk.client.AnlagenScreen;
import io.github.stanis360.leerenwerk.client.MaschinenScreen;
import io.github.stanis360.leerenwerk.maschine.MaschinenMenu;
import io.github.stanis360.leerenwerk.maschine.Rezept;
import io.github.stanis360.leerenwerk.maschine.Rezepte;
import io.github.stanis360.leerenwerk.net.Netz;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.handlers.IGhostIngredientHandler;
import mezz.jei.api.gui.handlers.IGuiClickableArea;
import mezz.jei.api.gui.handlers.IGuiContainerHandler;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.recipe.IFocusFactory;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.recipe.transfer.IRecipeTransferError;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandler;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandlerHelper;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.IRecipeTransferRegistration;
import mezz.jei.api.runtime.IRecipesGui;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/** Zeigt alle Maschinenrezepte, Bohrschichten und Kranfunde in JEI. */
@JeiPlugin
public final class JeiAnschluss implements IModPlugin {
    private static final Map<String, RecipeType<RecipeHolder<Rezept>>> TYPEN = new LinkedHashMap<>();
    private static final RecipeType<Funde> BOHRER = RecipeType.create(Leerenwerk.ID, "bohrer", Funde.class);
    private static final RecipeType<Funde> KRAN = RecipeType.create(Leerenwerk.ID, "kran", Funde.class);

    static {
        for (Inhalt.Maschine m : Inhalt.ALLES.maschinen()) {
            TYPEN.put(m.id(), RecipeType.createRecipeHolderType(Leerenwerk.id(m.id())));
        }
    }

    /** Eine Seite mit Funden, schicht zählt ab 1. */
    public record Funde(int schicht, int tiefe, Map<Item, Double> chancen) {}

    @Override
    public ResourceLocation getPluginUid() {
        return Leerenwerk.id("jei");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration r) {
        IGuiHelper g = r.getJeiHelpers().getGuiHelper();
        for (Inhalt.Maschine m : Inhalt.ALLES.maschinen()) {
            r.addRecipeCategories(new Maschine(m, g));
        }
        r.addRecipeCategories(new Fundseite(BOHRER, "leerenbohrer", g), new Fundseite(KRAN, "magnetkran", g));
    }

    @Override
    public void registerRecipes(IRecipeRegistration r) {
        for (Inhalt.Maschine m : Inhalt.ALLES.maschinen()) {
            // Das Einfachste zuerst, die Weltteile ganz hinten.
            r.addRecipes(TYPEN.get(m.id()), Rezepte.von(Minecraft.getInstance().level, m.id()).stream()
                    .sorted(Comparator.comparingLong(h -> (long) h.value().ticks() * h.value().fe())).toList());
        }
        List<Funde> schichten = new ArrayList<>();
        for (int i = 0; i < Bohrplan.schichten().size(); i++) {
            schichten.add(new Funde(i + 1, Bohrplan.schichten().get(i).tiefe(), Bohrplan.chancen(i, null)));
        }
        r.addRecipes(BOHRER, schichten);
        r.addRecipes(KRAN, List.of(new Funde(0, 0, Bohrplan.kranChancen())));
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration r) {
        TYPEN.forEach((id, typ) -> r.addRecipeCatalyst(Register.item(id), typ));
        r.addRecipeCatalyst(Register.item("leerenbohrer"), BOHRER);
        r.addRecipeCatalyst(Register.item("magnetkran"), KRAN);
    }

    /** Den Hinweis zeigt das Menü selbst, JEI würde seinen eigenen darüberlegen. */
    private record Pfeil(RecipeType<?> typ) implements IGuiClickableArea {
        @Override
        public Rect2i getArea() {
            return new Rect2i(MaschinenScreen.PFEIL_X - 1, 38, 26, 14);
        }

        @Override
        public boolean isTooltipEnabled() {
            return false;
        }

        @Override
        public void onClick(IFocusFactory fokus, IRecipesGui gui) {
            gui.showTypes(List.of(typ));
        }
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration r) {
        r.addGuiContainerHandler(MaschinenScreen.class, new IGuiContainerHandler<>() {
            @Override
            public Collection<IGuiClickableArea> getGuiClickableAreas(MaschinenScreen s, double mx, double my) {
                return s.getMenu().reiter == MaschinenMenu.ARBEIT ? List.of(new Pfeil(TYPEN.get(s.getMenu().art.id()))) : List.of();
            }

            @Override
            public List<Rect2i> getGuiExtraAreas(MaschinenScreen s) {
                return List.of(new Rect2i(s.getGuiLeft(), s.getGuiTop() - 16, s.getXSize(), 16));
            }
        });
        // Stoffe aus der JEI-Liste auf die Filterfelder des Leerenkraftwerks ziehen
        r.addGhostIngredientHandler(AnlagenScreen.class, new IGhostIngredientHandler<>() {
            @Override
            public <I> List<Target<I>> getTargetsTyped(AnlagenScreen s, ITypedIngredient<I> was, boolean start) {
                List<Target<I>> aus = new ArrayList<>();
                List<Rect2i> felder = was.getItemStack().isPresent() ? s.filterFelder() : List.of();
                for (int i = 0; i < felder.size(); i++) {
                    int nr = i;
                    aus.add(new Target<>() {
                        @Override
                        public Rect2i getArea() {
                            return felder.get(nr);
                        }

                        @Override
                        public void accept(I ding) {
                            s.filterSetzen(nr, was.getItemStack().orElse(ItemStack.EMPTY));
                        }
                    });
                }
                return aus;
            }

            @Override
            public void onComplete() {}
        });
    }

    @Override
    public void registerRecipeTransferHandlers(IRecipeTransferRegistration r) {
        IRecipeTransferHandlerHelper hilfe = r.getTransferHelper();
        TYPEN.forEach((id, typ) -> r.addRecipeTransferHandler(new Uebertragung(id, typ, hilfe), typ));
    }

    /** Das Plus in JEI legt die Zutaten aus dem Inventar in die Maschine. */
    private record Uebertragung(String maschine, RecipeType<RecipeHolder<Rezept>> typ, IRecipeTransferHandlerHelper hilfe) implements IRecipeTransferHandler<MaschinenMenu, RecipeHolder<Rezept>> {
        @Override
        public Class<? extends MaschinenMenu> getContainerClass() {
            return MaschinenMenu.class;
        }

        @Override
        public Optional<MenuType<MaschinenMenu>> getMenuType() {
            return Optional.of(Register.MASCHINENMENUE.get());
        }

        @Override
        public RecipeType<RecipeHolder<Rezept>> getRecipeType() {
            return typ;
        }

        @Nullable
        @Override
        public IRecipeTransferError transferRecipe(MaschinenMenu m, RecipeHolder<Rezept> r, IRecipeSlotsView slots, Player p, boolean alles, boolean wirklich) {
            if (!m.art.id().equals(maschine)) {
                return hilfe.createUserErrorWithTooltip(Component.translatable("leerenwerk.jei.falsch"));
            }
            if (wirklich) {
                PacketDistributor.sendToServer(new Netz.Aktion(m.containerId, "fuellen", r.id().toString(), alles ? 1 : 0));
            }
            return null;
        }
    }

    private abstract static class Seite<T> implements IRecipeCategory<T> {
        private final RecipeType<T> typ;
        private final Component titel;
        private final IDrawable bild;

        Seite(RecipeType<T> typ, Component titel, String item, IGuiHelper g) {
            this.typ = typ;
            this.titel = titel;
            bild = g.createDrawableItemStack(new ItemStack(Register.item(item)));
        }

        @Override
        public RecipeType<T> getRecipeType() {
            return typ;
        }

        @Override
        public Component getTitle() {
            return titel;
        }

        @Override
        public IDrawable getIcon() {
            return bild;
        }
    }

    private static final class Maschine extends Seite<RecipeHolder<Rezept>> {
        private final IGuiHelper g;

        Maschine(Inhalt.Maschine m, IGuiHelper g) {
            super(TYPEN.get(m.id()), Component.translatable("block.leerenwerk." + m.id()), m.id(), g);
            this.g = g;
        }

        @Override
        public int getWidth() {
            return 160;
        }

        @Override
        public int getHeight() {
            return 66;
        }

        @Override
        public void setRecipe(IRecipeLayoutBuilder b, RecipeHolder<Rezept> h, IFocusGroup f) {
            Rezept r = h.value();
            int i = 0;
            for (Rezept.Zutat z : r.eingaben()) {
                List<ItemStack> s = new ArrayList<>();
                for (ItemStack v : z.zutat().getItems()) {
                    s.add(v.copyWithCount(z.anzahl()));
                }
                ort(b, RecipeIngredientRole.INPUT, i++, 1).addItemStacks(s);
            }
            for (Rezept.Menge m : r.fluessigEin()) {
                ort(b, RecipeIngredientRole.INPUT, i++, 1).addFluidStack(m.fluid(), m.menge()).setFluidRenderer(m.menge(), false, 16, 16);
            }
            for (var p : r.proben()) {
                ort(b, RecipeIngredientRole.CATALYST, i++, 1).addIngredients(p).addRichTooltipCallback((v, t) -> t.add(Component.translatable("leerenwerk.jei.probe")));
            }
            int o = 0;
            for (Rezept.Ausgabe a : r.ausgaben()) {
                // Zufällige Beigaben sind kein OUTPUT, damit AE2 sie nicht ins Muster schreibt und dann ewig darauf wartet.
                IRecipeSlotBuilder s = ort(b, a.sicher() ? RecipeIngredientRole.OUTPUT : RecipeIngredientRole.RENDER_ONLY, o++, 97).addItemStack(a.stapel());
                if (!a.sicher()) {
                    s.addRichTooltipCallback((v, t) -> t.add(Component.translatable("leerenwerk.jei.chance", prozent(a.chance()))));
                    b.addInvisibleIngredients(RecipeIngredientRole.OUTPUT).addItemStack(a.stapel());
                }
            }
            for (Rezept.Menge m : r.fluessigAus()) {
                ort(b, RecipeIngredientRole.OUTPUT, o++, 97).addFluidStack(m.fluid(), m.menge()).setFluidRenderer(m.menge(), false, 16, 16);
            }
        }

        private IRecipeSlotBuilder ort(IRecipeLayoutBuilder b, RecipeIngredientRole rolle, int i, int x) {
            return b.addSlot(rolle, x + i % 3 * 20, 1 + i / 3 * 24).setStandardSlotBackground();
        }

        @Override
        public void draw(RecipeHolder<Rezept> h, IRecipeSlotsView v, GuiGraphics gg, double mx, double my) {
            Rezept r = h.value();
            g.getRecipeArrow().draw(gg, 67, 10);
            var font = Minecraft.getInstance().font;
            gg.drawString(font, Component.translatable("leerenwerk.jei.zeit", String.format(Locale.GERMAN, "%.1f", r.ticks() / 20f), r.fe()), 1, 57, 0xFF808080, false);
            if (r.mindestStufe() > 1) {
                Component t = Component.translatable("leerenwerk.jei.stufe", r.mindestStufe());
                gg.drawString(font, t, 159 - font.width(t), 57, 0xFFE58A1F, false);
            }
            int o = 0;
            for (Rezept.Ausgabe a : r.ausgaben()) {
                if (!a.sicher()) {
                    String t = prozent(a.chance()) + "%";
                    gg.pose().pushPose();
                    gg.pose().translate(105 + o % 3 * 20, 19 + o / 3 * 24, 0);
                    gg.pose().scale(0.6f, 0.6f, 1);
                    gg.drawString(font, t, -font.width(t) / 2, 0, 0xFF808080, false);
                    gg.pose().popPose();
                }
                o++;
            }
        }
    }

    private static final class Fundseite extends Seite<Funde> {
        Fundseite(RecipeType<Funde> typ, String anlage, IGuiHelper g) {
            super(typ, Component.translatable(anlage.equals("magnetkran") ? "leerenwerk.jei.kran" : "leerenwerk.jei.bohrer"), anlage, g);
        }

        @Override
        public int getWidth() {
            return 162;
        }

        @Override
        public int getHeight() {
            return 90;
        }

        @Override
        public void setRecipe(IRecipeLayoutBuilder b, Funde f, IFocusGroup fokus) {
            int i = 0;
            for (Map.Entry<Item, Double> e : f.chancen().entrySet()) {
                b.addSlot(RecipeIngredientRole.OUTPUT, 1 + i % 8 * 20, 13 + i / 8 * 25).setStandardSlotBackground().addItemStack(new ItemStack(e.getKey()))
                        .addRichTooltipCallback((v, t) -> t.add(Component.translatable("leerenwerk.jei.chance", prozent(e.getValue()))));
                i++;
            }
        }

        @Override
        public void draw(Funde f, IRecipeSlotsView v, GuiGraphics gg, double mx, double my) {
            var font = Minecraft.getInstance().font;
            if (f.schicht() > 0) {
                gg.drawString(font, Component.translatable("leerenwerk.jei.schicht", f.schicht(), f.tiefe()), 1, 1, 0xFF808080, false);
            }
            int i = 0;
            for (double c : f.chancen().values()) {
                String t = prozent(c) + "%";
                gg.pose().pushPose();
                gg.pose().translate(9 + i % 8 * 20, 31 + i / 8 * 25, 0);
                gg.pose().scale(0.6f, 0.6f, 1);
                gg.drawString(font, t, -font.width(t) / 2, 0, 0xFF808080, false);
                gg.pose().popPose();
                i++;
            }
        }
    }

    private static String prozent(double c) {
        return c >= 0.0995 ? Long.toString(Math.round(c * 100)) : String.format(Locale.GERMAN, "%.1f", c * 100).replace(",0", "");
    }
}
