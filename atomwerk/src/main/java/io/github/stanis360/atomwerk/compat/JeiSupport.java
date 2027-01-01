package io.github.stanis360.atomwerk.compat;

import io.github.stanis360.atomwerk.Atomwerk;
import io.github.stanis360.atomwerk.Content;
import io.github.stanis360.atomwerk.Element;
import io.github.stanis360.atomwerk.client.Look;
import io.github.stanis360.atomwerk.machine.Collector;
import io.github.stanis360.atomwerk.machine.Kind;
import io.github.stanis360.atomwerk.recipe.Atoms;
import io.github.stanis360.atomwerk.recipe.Book;
import io.github.stanis360.atomwerk.recipe.CatchRecipe;
import io.github.stanis360.atomwerk.recipe.FuseRecipe;
import io.github.stanis360.atomwerk.recipe.SplitRecipe;
import java.util.ArrayList;
import java.util.List;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.ingredients.IIngredientHelper;
import mezz.jei.api.ingredients.IIngredientRenderer;
import mezz.jei.api.ingredients.IIngredientType;
import mezz.jei.api.ingredients.subtypes.UidContext;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.IModIngredientRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.ItemLike;

/** Elemente sind in JEI eigene Zutaten: Ein Klick auf Fe zeigt, woraus Eisenatome kommen und was man damit macht. */
@JeiPlugin
public final class JeiSupport implements IModPlugin {
    private static final IIngredientType<Element> ELEMENT = () -> Element.class;

    /** Woher Atome kommen: aus Gestein, oder bei leerer Zutat aus Luft und Wasser. */
    private record Source(Ingredient input, Atoms atoms, ItemStack machine) {}

    private static final RecipeType<Source> SPLIT = RecipeType.create(Atomwerk.ID, "spalten", Source.class);
    private static final RecipeType<CatchRecipe> CATCH = RecipeType.create(Atomwerk.ID, "fangen", CatchRecipe.class);
    private static final RecipeType<FuseRecipe> FUSE = RecipeType.create(Atomwerk.ID, "fuegen", FuseRecipe.class);
    private static final RecipeType<FuseRecipe> CORE = RecipeType.create(Atomwerk.ID, "schmieden", FuseRecipe.class);

    private static ItemLike machine(Kind kind) {
        return Content.MACHINES.get(kind);
    }

    @Override
    public ResourceLocation getPluginUid() {
        return Atomwerk.id("jei");
    }

    @Override
    public void registerIngredients(IModIngredientRegistration registration) {
        registration.register(ELEMENT, List.of(Element.ALL), new Helper(), new Renderer(), Element.CODEC);
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        IGuiHelper gui = registration.getJeiHelpers().getGuiHelper();
        registration.addRecipeCategories(new SplitCategory(gui), new CatchCategory(gui), new FuseCategory(gui, FUSE, Kind.FUEGEKAMMER), new FuseCategory(gui, CORE, Kind.KERNSCHMIEDE));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        var level = Minecraft.getInstance().level;
        List<Source> sources = new ArrayList<>();
        level.getRecipeManager().getAllRecipesFor(Content.SPLIT.get()).stream().map(RecipeHolder::value).sorted(java.util.Comparator.comparingInt(r -> r.atoms().total))
                .forEach((SplitRecipe r) -> sources.add(new Source(r.input(), r.atoms(), new ItemStack(machine(Kind.SPALTER)))));
        sources.add(new Source(Ingredient.EMPTY, Collector.AIR, new ItemStack(machine(Kind.LUFTSAMMLER))));
        sources.add(new Source(Ingredient.EMPTY, Collector.BRINE, new ItemStack(machine(Kind.SOLEPUMPE))));
        registration.addRecipes(SPLIT, sources);
        registration.addRecipes(CATCH, level.getRecipeManager().getAllRecipesFor(Content.CATCH.get()).stream().map(RecipeHolder::value).sorted(java.util.Comparator.comparing(CatchRecipe::element)).toList());
        registration.addRecipes(FUSE, Book.fusing(level, false).stream().map(RecipeHolder::value).toList());
        registration.addRecipes(CORE, Book.fusing(level, true).stream().map(RecipeHolder::value).toList());
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(machine(Kind.SPALTER), SPLIT);
        registration.addRecipeCatalyst(machine(Kind.LUFTSAMMLER), SPLIT);
        registration.addRecipeCatalyst(machine(Kind.SOLEPUMPE), SPLIT);
        registration.addRecipeCatalyst(machine(Kind.FAENGER), CATCH);
        registration.addRecipeCatalyst(machine(Kind.HANDSPALTER), CATCH);
        registration.addRecipeCatalyst(machine(Kind.FUEGEKAMMER), FUSE);
        registration.addRecipeCatalyst(machine(Kind.KERNSCHMIEDE), CORE);
    }

    private abstract static class Category<T> implements IRecipeCategory<T> {
        final IDrawable slot;
        final IDrawable arrow;
        private final IDrawable icon;
        private final RecipeType<T> type;
        private final int height;

        Category(IGuiHelper gui, RecipeType<T> type, Kind kind, int height) {
            this.type = type;
            this.height = height;
            slot = gui.getSlotDrawable();
            arrow = gui.getRecipeArrow();
            icon = gui.createDrawableItemStack(new ItemStack(machine(kind)));
        }

        @Override
        public RecipeType<T> getRecipeType() {
            return type;
        }

        @Override
        public Component getTitle() {
            return Component.translatable("jei.atomwerk." + type.getUid().getPath());
        }

        @Override
        public int getWidth() {
            return 168;
        }

        @Override
        public int getHeight() {
            return height;
        }

        @Override
        public IDrawable getIcon() {
            return icon;
        }

        void atoms(IRecipeLayoutBuilder layout, RecipeIngredientRole role, Atoms atoms, int x, int columns) {
            int i = 0;
            for (Element e : atoms.map().keySet()) {
                layout.addSlot(role, x + i % columns * 18, 3 + i / columns * 26).addIngredient(ELEMENT, e);
                i++;
            }
        }

        static void amounts(GuiGraphics g, Atoms atoms, int x, int columns) {
            var font = Minecraft.getInstance().font;
            int i = 0;
            for (int n : atoms.map().values()) {
                String text = Integer.toString(n);
                g.pose().pushPose();
                g.pose().translate(x + i % columns * 18 + 8 - font.width(text) * 0.35, 20 + i / columns * 26, 0);
                g.pose().scale(0.7F, 0.7F, 1);
                g.drawString(font, text, 0, 0, 0xFFC8D4DA, true);
                g.pose().popPose();
                i++;
            }
        }
    }

    private static final class SplitCategory extends Category<Source> {
        SplitCategory(IGuiHelper gui) {
            super(gui, SPLIT, Kind.SPALTER, 80);
        }

        @Override
        public void setRecipe(IRecipeLayoutBuilder layout, Source recipe, IFocusGroup focuses) {
            if (recipe.input.isEmpty()) {
                layout.addSlot(RecipeIngredientRole.CATALYST, 3, 3).setBackground(slot, -1, -1).addItemStack(recipe.machine);
            } else {
                layout.addSlot(RecipeIngredientRole.INPUT, 3, 3).setBackground(slot, -1, -1).addIngredients(recipe.input);
            }
            atoms(layout, RecipeIngredientRole.OUTPUT, recipe.atoms, 50, 6);
        }

        @Override
        public void draw(Source recipe, IRecipeSlotsView slots, GuiGraphics g, double mouseX, double mouseY) {
            arrow.draw(g, 23, 3);
            amounts(g, recipe.atoms, 50, 6);
        }
    }

    private static final class CatchCategory extends Category<CatchRecipe> {
        CatchCategory(IGuiHelper gui) {
            super(gui, CATCH, Kind.FAENGER, 40);
        }

        @Override
        public void setRecipe(IRecipeLayoutBuilder layout, CatchRecipe recipe, IFocusGroup focuses) {
            layout.addSlot(RecipeIngredientRole.INPUT, 40, 3).addIngredient(ELEMENT, recipe.element());
            layout.addSlot(RecipeIngredientRole.OUTPUT, 100, 3).setBackground(slot, -1, -1).addItemStack(recipe.result());
        }

        @Override
        public void draw(CatchRecipe recipe, IRecipeSlotsView slots, GuiGraphics g, double mouseX, double mouseY) {
            var font = Minecraft.getInstance().font;
            arrow.draw(g, 66, 3);
            if (recipe.amount() > 0) {
                g.drawString(font, Integer.toString(recipe.amount()), 48 - font.width(Integer.toString(recipe.amount())) / 2, 20, 0xFFC8D4DA, true);
            }
            if (recipe.hand() > 0) {
                g.drawString(font, Component.translatable("jei.atomwerk.hand", recipe.hand()), 2, 31, 0xFFC8D4DA, true);
            }
        }
    }

    private static final class FuseCategory extends Category<FuseRecipe> {
        FuseCategory(IGuiHelper gui, RecipeType<FuseRecipe> type, Kind kind) {
            super(gui, type, kind, 32);
        }

        @Override
        public void setRecipe(IRecipeLayoutBuilder layout, FuseRecipe recipe, IFocusGroup focuses) {
            atoms(layout, RecipeIngredientRole.INPUT, recipe.atoms(), 2, 6);
            layout.addSlot(RecipeIngredientRole.OUTPUT, 148, 3).setBackground(slot, -1, -1).addItemStack(recipe.result());
        }

        @Override
        public void draw(FuseRecipe recipe, IRecipeSlotsView slots, GuiGraphics g, double mouseX, double mouseY) {
            arrow.draw(g, 116, 3);
            amounts(g, recipe.atoms(), 2, 6);
        }
    }

    private static final class Helper implements IIngredientHelper<Element> {
        @Override
        public IIngredientType<Element> getIngredientType() {
            return ELEMENT;
        }

        @Override
        public String getDisplayName(Element e) {
            return e.label().getString();
        }

        @Override
        @SuppressWarnings("removal")
        public String getUniqueId(Element e, UidContext context) {
            return "atomwerk:" + e.getSerializedName();
        }

        @Override
        public ResourceLocation getResourceLocation(Element e) {
            return Atomwerk.id(e.getSerializedName());
        }

        @Override
        public Element copyIngredient(Element e) {
            return e;
        }

        @Override
        public String getErrorInfo(Element e) {
            return e == null ? "null" : e.symbol;
        }
    }

    private static final class Renderer implements IIngredientRenderer<Element> {
        @Override
        public void render(GuiGraphics g, Element e) {
            Look.chip(g, e, 0, 0, true);
        }

        @Override
        @SuppressWarnings("removal")
        public List<Component> getTooltip(Element e, TooltipFlag flag) {
            return List.of(e.label(), Component.translatable("jei.atomwerk.element", e.symbol, e.number).withColor(0x9FB4C0));
        }

        @Override
        public void getTooltip(ITooltipBuilder tooltip, Element e, TooltipFlag flag) {
            tooltip.addAll(getTooltip(e, flag));
        }
    }
}
