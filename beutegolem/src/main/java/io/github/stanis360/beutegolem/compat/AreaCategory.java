package io.github.stanis360.beutegolem.compat;

import io.github.stanis360.beutegolem.Beutegolem;
import io.github.stanis360.beutegolem.ModContent;
import io.github.stanis360.beutegolem.data.Area;
import java.util.Locale;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

final class AreaCategory implements IRecipeCategory<Area.Active> {
    static final RecipeType<Area.Active> TYPE = RecipeType.create(Beutegolem.ID, "area", Area.Active.class);
    private static final int WIDTH = 150;
    private static final int COLUMNS = 8;

    private final IDrawable icon;
    private final IDrawable slot;

    AreaCategory(IGuiHelper gui) {
        icon = gui.createDrawableItemStack(ModContent.CORE.toStack());
        slot = gui.getSlotDrawable();
    }

    @Override
    public RecipeType<Area.Active> getRecipeType() {
        return TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("jei.beutegolem.area");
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
        return 52;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, Area.Active area, IFocusGroup focuses) {
        for (int i = 0; i < area.finds().size(); i++) {
            Area.Find find = area.finds().get(i);
            builder.addSlot(RecipeIngredientRole.OUTPUT, i % COLUMNS * 18 + 4, 14 + i / COLUMNS * 18).setBackground(slot, -1, -1).addItemStack(find.stack())
                    .addRichTooltipCallback((view, tooltip) -> tooltip.add(Component.translatable("gui.beutegolem.find.chance",
                            String.format(Locale.GERMANY, "%.1f", find.chance() * 100)).withStyle(ChatFormatting.GOLD)));
        }
    }

    @Override
    public void draw(Area.Active area, IRecipeSlotsView slots, GuiGraphics g, double mouseX, double mouseY) {
        var font = Minecraft.getInstance().font;
        g.drawString(font, area.title(), 3, 1, 0xFF404040, false);
        g.drawString(font, Component.translatable("gui.beutegolem.area.leader", area.area().leader().type().orElseThrow().getDescription()), 3, 36, 0xFF606060, false);
    }
}
