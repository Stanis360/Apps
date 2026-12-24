package io.github.stanis360.himmelsherz.compat;

import io.github.stanis360.himmelsherz.HeartConfig;
import io.github.stanis360.himmelsherz.Himmelsherz;
import io.github.stanis360.himmelsherz.ModContent;
import io.github.stanis360.himmelsherz.data.Goal;
import io.github.stanis360.himmelsherz.logic.HeartMath;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

final class GoalCategory implements IRecipeCategory<Goal.Active> {
    static final RecipeType<Goal.Active> TYPE = RecipeType.create(Himmelsherz.ID, "goal", Goal.Active.class);
    private static final int COLUMNS = 3;
    private static final int COLUMN_WIDTH = 52;
    private static final int TOP = 13;

    private final IDrawable icon;
    private final IDrawable slot;

    GoalCategory(IGuiHelper gui) {
        icon = gui.createDrawableItemStack(ModContent.HEART.toStack());
        slot = gui.getSlotDrawable();
    }

    @Override
    public RecipeType<Goal.Active> getRecipeType() {
        return TYPE;
    }

    @Override
    public Component getTitle() {
        return ModContent.HEART.get().getDescription();
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public int getWidth() {
        return COLUMNS * COLUMN_WIDTH;
    }

    @Override
    public int getHeight() {
        return TOP + 3 * 20;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, Goal.Active goal, IFocusGroup focuses) {
        for (int i = 0; i < goal.needs().size(); i++) {
            builder.addSlot(RecipeIngredientRole.INPUT, i % COLUMNS * COLUMN_WIDTH + 1, TOP + i / COLUMNS * 20 + 1)
                    .setBackground(slot, -1, -1).addItemLike(goal.needs().get(i).get());
        }
        // Unsichtbar, damit „Rezept anzeigen“ beim Himmelsherz hierher führt.
        builder.addInvisibleIngredients(RecipeIngredientRole.OUTPUT).addItemStack(ModContent.HEART.toStack());
    }

    @Override
    public void draw(Goal.Active goal, IRecipeSlotsView slots, GuiGraphics g, double mouseX, double mouseY) {
        var font = Minecraft.getInstance().font;
        g.drawString(font, goal.title(), 0, 1, 0xFF404040, false);
        for (int i = 0; i < goal.needs().size(); i++) {
            g.drawString(font, HeartMath.brief(HeartConfig.needed(goal.needs().get(i))), i % COLUMNS * COLUMN_WIDTH + 20, TOP + i / COLUMNS * 20 + 5, 0xFF404040, false);
        }
    }
}
