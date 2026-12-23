package io.github.stanis360.stadtimglas.compat;

import io.github.stanis360.stadtimglas.ModContent;
import io.github.stanis360.stadtimglas.StadtImGlas;
import io.github.stanis360.stadtimglas.craft.CityRecipe;
import java.util.List;
import java.util.Locale;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.common.crafting.SizedIngredient;

/** Die Seite in JEI für alles, was nur die Stadt herstellt. */
final class CityCategory implements IRecipeCategory<RecipeHolder<CityRecipe>> {
    static final RecipeType<RecipeHolder<CityRecipe>> TYPE = RecipeType.createRecipeHolderType(StadtImGlas.id("city"));
    private static final int COLUMNS = 4;
    private static final int ROWS = 3;

    private final IDrawable icon;
    private final IDrawable slot;
    private final IDrawable arrow;

    CityCategory(IGuiHelper gui) {
        icon = gui.createDrawableItemStack(ModContent.CITY.toStack());
        slot = gui.getSlotDrawable();
        arrow = gui.getRecipeArrow();
    }

    @Override
    public RecipeType<RecipeHolder<CityRecipe>> getRecipeType() {
        return TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("gui.stadtimglas.recipe.category");
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public int getWidth() {
        return 134;
    }

    @Override
    public int getHeight() {
        return ROWS * 18 + 24;
    }

    @Override
    public ResourceLocation getRegistryName(RecipeHolder<CityRecipe> recipe) {
        return recipe.id();
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, RecipeHolder<CityRecipe> recipe, IFocusGroup focuses) {
        List<SizedIngredient> needs = recipe.value().ingredients();
        for (int i = 0; i < needs.size(); i++) {
            builder.addInputSlot(1 + i % COLUMNS * 18, 1 + i / COLUMNS * 18).setBackground(slot, -1, -1).addItemStacks(List.of(needs.get(i).getItems()));
        }
        builder.addOutputSlot(113, 19).setBackground(slot, -1, -1).addItemStack(recipe.value().result());
    }

    @Override
    public void draw(RecipeHolder<CityRecipe> recipe, IRecipeSlotsView slots, GuiGraphics g, double mouseX, double mouseY) {
        arrow.draw(g, 80, 19);
        var font = Minecraft.getInstance().font;
        g.drawString(font, Component.translatable("gui.stadtimglas.recipe.tier", Component.translatable("gui.stadtimglas.tier." + recipe.value().tier())),
                1, ROWS * 18 + 4, 0xFF404040, false);
        g.drawString(font, Component.translatable("gui.stadtimglas.recipe.work", String.format(Locale.GERMANY, "%,d", recipe.value().work())),
                1, ROWS * 18 + 14, 0xFF808080, false);
    }
}
