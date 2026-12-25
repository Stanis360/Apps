package io.github.stanis360.traumaquarium.compat;

import io.github.stanis360.traumaquarium.ModContent;
import io.github.stanis360.traumaquarium.Traumaquarium;
import io.github.stanis360.traumaquarium.logic.ReefMath;
import io.github.stanis360.traumaquarium.logic.Species;
import java.util.Arrays;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** Zeigt in JEI, welche zwei Fische welche neue Art ergeben. */
@JeiPlugin
public final class JeiCompat implements IModPlugin {
    private static final RecipeType<Species> TYPE = RecipeType.create(Traumaquarium.ID, "breeding", Species.class);

    @Override
    public ResourceLocation getPluginUid() {
        return Traumaquarium.id("jei");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        registration.addRecipeCategories(new Breeding(registration.getJeiHelpers().getGuiHelper()));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        registration.addRecipes(TYPE, Arrays.stream(Species.values()).filter(s -> s.mother != null).toList());
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(ModContent.HEART_ITEM.toStack(), TYPE);
    }

    private static final class Breeding implements IRecipeCategory<Species> {
        private final IDrawable icon;
        private final IDrawable slot;
        private final IDrawable arrow;

        Breeding(IGuiHelper gui) {
            icon = gui.createDrawableItemStack(ModContent.HEART_ITEM.toStack());
            slot = gui.getSlotDrawable();
            arrow = gui.getRecipeArrow();
        }

        @Override
        public RecipeType<Species> getRecipeType() {
            return TYPE;
        }

        @Override
        public Component getTitle() {
            return Component.translatable("jei.traumaquarium.breeding");
        }

        @Override
        public IDrawable getIcon() {
            return icon;
        }

        @Override
        public int getWidth() {
            return 130;
        }

        @Override
        public int getHeight() {
            return 42;
        }

        @Override
        public void setRecipe(IRecipeLayoutBuilder builder, Species child, IFocusGroup focuses) {
            int quality = ReefMath.neededQuality(child);
            builder.addSlot(RecipeIngredientRole.INPUT, 6, 5).setBackground(slot, -1, -1).addItemStack(ModContent.fish(child.mother, quality));
            builder.addSlot(RecipeIngredientRole.INPUT, 28, 5).setBackground(slot, -1, -1).addItemStack(ModContent.fish(child.father, quality));
            builder.addSlot(RecipeIngredientRole.CATALYST, 50, 5).setBackground(slot, -1, -1).addItemStack(ModContent.FOOD.toStack(ReefMath.breedFood(child)));
            builder.addSlot(RecipeIngredientRole.OUTPUT, 106, 5).setBackground(slot, -1, -1).addItemStack(ModContent.fish(child, 1));
        }

        @Override
        public void draw(Species child, IRecipeSlotsView slots, GuiGraphics g, double mouseX, double mouseY) {
            arrow.draw(g, 74, 5);
            g.drawString(Minecraft.getInstance().font, Component.translatable("jei.traumaquarium.quality", ReefMath.neededQuality(child)), 5, 29, 0xFF505050, false);
        }
    }
}
