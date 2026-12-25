package io.github.stanis360.wetterwerkstatt.compat;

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
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

final class RowCategory implements IRecipeCategory<JeiCompat.Entry> {
    private static final int WIDTH = 150;
    private static final int OUTPUT_X = 124;

    private final RecipeType<JeiCompat.Entry> type;
    private final IDrawable icon;
    private final IDrawable slot;
    private final IDrawable arrow;

    RowCategory(IGuiHelper gui, RecipeType<JeiCompat.Entry> type, ItemStack icon) {
        this.type = type;
        this.icon = gui.createDrawableItemStack(icon);
        slot = gui.getSlotDrawable();
        arrow = gui.getRecipeArrow();
    }

    @Override
    public RecipeType<JeiCompat.Entry> getRecipeType() {
        return type;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("jei." + type.getUid().toLanguageKey());
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public int getWidth() {
        return WIDTH;
    }

    @Override
    public int getHeight() {
        // Beim Fangen braucht der Hinweis bis zu vier Zeilen.
        return type.getUid().getPath().equals("catching") ? 66 : 46;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, JeiCompat.Entry entry, IFocusGroup focuses) {
        for (int i = 0; i < entry.inputs().size(); i++) {
            // In der Schale steht die Flasche nur für das Wetter und wird nicht verbraucht.
            RecipeIngredientRole role = i == 1 && type.getUid().getPath().equals("weathering") ? RecipeIngredientRole.CATALYST : RecipeIngredientRole.INPUT;
            builder.addSlot(role, 5 + i * 22, 3).setBackground(slot, -1, -1).addIngredients(entry.inputs().get(i));
        }
        builder.addSlot(RecipeIngredientRole.OUTPUT, OUTPUT_X, 3).setBackground(slot, -1, -1).addItemStack(entry.output());
    }

    @Override
    public void draw(JeiCompat.Entry entry, IRecipeSlotsView slots, GuiGraphics g, double mouseX, double mouseY) {
        arrow.draw(g, 90, 3);
        var font = Minecraft.getInstance().font;
        int y = 24;
        for (FormattedCharSequence line : font.split(entry.note(), WIDTH - 4)) {
            g.drawString(font, line, 3, y, 0xFF505050, false);
            y += 10;
        }
    }
}
