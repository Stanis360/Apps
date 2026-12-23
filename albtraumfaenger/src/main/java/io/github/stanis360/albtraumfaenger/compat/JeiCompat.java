package io.github.stanis360.albtraumfaenger.compat;

import io.github.stanis360.albtraumfaenger.Albtraumfaenger;
import io.github.stanis360.albtraumfaenger.ModContent;
import io.github.stanis360.albtraumfaenger.logic.DreamMath;
import io.github.stanis360.albtraumfaenger.logic.Fear;
import io.github.stanis360.albtraumfaenger.logic.Nightmare;
import java.util.List;
import java.util.stream.Stream;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/** Zeigt in JEI zu jeder Angst, womit man sie weckt, was sie hinterlässt und was man davon hat. */
@JeiPlugin
public final class JeiCompat implements IModPlugin {
    private static final RecipeType<Fear> FEARS = RecipeType.create(Albtraumfaenger.ID, "fears", Fear.class);

    @Override
    public ResourceLocation getPluginUid() {
        return Albtraumfaenger.id("jei");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        registration.addRecipeCategories(new FearCategory(registration.getJeiHelpers().getGuiHelper().createDrawableItemStack(ModContent.CATCHER.toStack())));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        registration.addRecipes(FEARS, Stream.of(Fear.values()).filter(fear -> !items(fear).isEmpty()).toList());
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(ModContent.CATCHER.toStack(), FEARS);
    }

    private static List<ItemStack> items(Fear fear) {
        return BuiltInRegistries.ITEM.getTag(ModContent.fearTag(fear)).map(set -> set.stream().map(ItemStack::new).toList()).orElse(List.of());
    }

    private record FearCategory(IDrawable icon) implements IRecipeCategory<Fear> {
        private static final int WIDTH = 176;
        private static final int TEXT = 0xFF404040;
        private static final int GIFT = 0xFF6A3FA0;

        @Override
        public RecipeType<Fear> getRecipeType() {
            return FEARS;
        }

        @Override
        public Component getTitle() {
            return Component.translatable("jei.albtraumfaenger.fears");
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
            return 84;
        }

        @Override
        public void setRecipe(IRecipeLayoutBuilder builder, Fear fear, IFocusGroup focuses) {
            builder.addSlot(RecipeIngredientRole.INPUT, 1, 1).setStandardSlotBackground().addItemStacks(items(fear));
            builder.addSlot(RecipeIngredientRole.OUTPUT, WIDTH - 37, 1).setStandardSlotBackground().addItemStack(ModContent.SHARDS.get(fear).toStack());
            builder.addSlot(RecipeIngredientRole.OUTPUT, WIDTH - 17, 1).setStandardSlotBackground()
                    .addItemStack(ModContent.tamed(new Nightmare(List.of(fear), DreamMath.GIFT_DEPTH)));
        }

        @Override
        public void draw(Fear fear, IRecipeSlotsView slots, GuiGraphics g, double mouseX, double mouseY) {
            Font font = Minecraft.getInstance().font;
            g.drawString(font, new Nightmare(List.of(fear), 1).title(), 24, 5, 0xFF000000 | fear.color, false);
            Component gift = Component.translatable("jei.albtraumfaenger.gift", Component.translatable("gift.albtraumfaenger." + fear.key()));
            g.drawString(font, gift, 1, 24, GIFT, false);
            int y = lines(g, font, Component.translatable("gift.albtraumfaenger." + fear.key() + ".text"), 34);
            lines(g, font, Component.translatable("job.albtraumfaenger." + fear.key()), y + 3);
        }

        private static int lines(GuiGraphics g, Font font, Component text, int top) {
            int y = top;
            for (var line : font.split(text, WIDTH - 2)) {
                g.drawString(font, line, 1, y, TEXT, false);
                y += 10;
            }
            return y;
        }
    }
}
