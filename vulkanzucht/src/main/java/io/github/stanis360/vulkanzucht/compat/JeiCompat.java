package io.github.stanis360.vulkanzucht.compat;

import io.github.stanis360.vulkanzucht.ModContent;
import io.github.stanis360.vulkanzucht.Vulkanzucht;
import io.github.stanis360.vulkanzucht.logic.Layer;
import java.util.ArrayList;
import java.util.List;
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
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Zeigt in JEI, welches Material welche Schicht ergibt und was der Vulkan frisst. */
@JeiPlugin
public final class JeiCompat implements IModPlugin {
    private static final RecipeType<LayerEntry> LAYERS = RecipeType.create(Vulkanzucht.ID, "layers", LayerEntry.class);
    private static final RecipeType<FoodEntry> FOOD = RecipeType.create(Vulkanzucht.ID, "food", FoodEntry.class);

    record LayerEntry(Layer layer, List<ItemStack> items) {}

    record FoodEntry(int value, List<ItemStack> items) {}

    @Override
    public ResourceLocation getPluginUid() {
        return Vulkanzucht.id("jei");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        IGuiHelper helper = registration.getJeiHelpers().getGuiHelper();
        registration.addRecipeCategories(new LayerCategory(helper), new FoodCategory(helper));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        List<LayerEntry> layers = new ArrayList<>();
        for (Layer layer : Layer.values()) {
            List<ItemStack> items = items(ModContent.layerTag(layer));
            if (!items.isEmpty()) {
                layers.add(new LayerEntry(layer, items));
            }
        }
        registration.addRecipes(LAYERS, layers);
        List<FoodEntry> food = new ArrayList<>();
        for (int i = 0; i < ModContent.foodTiers(); i++) {
            List<ItemStack> items = items(ModContent.foodTag(i));
            if (!items.isEmpty()) {
                food.add(new FoodEntry(ModContent.foodValue(items.getFirst()), items));
            }
        }
        registration.addRecipes(FOOD, food);
    }

    private static List<ItemStack> items(TagKey<Item> tag) {
        return BuiltInRegistries.ITEM.getTag(tag).map(set -> set.stream().map(ItemStack::new).toList()).orElse(List.of());
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(ModContent.CORE.toStack(), LAYERS, FOOD);
    }

    private abstract static class Category<T> implements IRecipeCategory<T> {
        static final int TEXT = 0xFF404040;
        private final RecipeType<T> type;
        private final String title;
        private final IDrawable icon;

        Category(IGuiHelper helper, RecipeType<T> type, String title) {
            this.type = type;
            this.title = title;
            icon = helper.createDrawableItemStack(ModContent.CORE.toStack());
        }

        @Override
        public RecipeType<T> getRecipeType() {
            return type;
        }

        @Override
        public Component getTitle() {
            return Component.translatable(title);
        }

        @Override
        public IDrawable getIcon() {
            return icon;
        }

        @Override
        public int getWidth() {
            return 160;
        }

        @Override
        public int getHeight() {
            return 34;
        }

        static void text(GuiGraphics graphics, Component text, int y, int color) {
            graphics.drawString(Minecraft.getInstance().font, text, 26, y, color, false);
        }
    }

    private static final class LayerCategory extends Category<LayerEntry> {
        LayerCategory(IGuiHelper helper) {
            super(helper, LAYERS, "jei.vulkanzucht.layers");
        }

        @Override
        public void setRecipe(IRecipeLayoutBuilder builder, LayerEntry entry, IFocusGroup focuses) {
            builder.addSlot(RecipeIngredientRole.INPUT, 1, 9).setStandardSlotBackground().addItemStacks(entry.items);
        }

        @Override
        public void draw(LayerEntry entry, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY) {
            Layer layer = entry.layer;
            text(graphics, Component.translatable("layer.vulkanzucht." + layer.key()), 1, TEXT);
            int y = 12;
            if (layer.heat > 0) {
                text(graphics, effect("heat", layer.heat), y, 0xFFB3400E);
                y += 10;
            }
            if (layer.steam > 0 || layer.force > 0 || layer.saving > 0) {
                Component line = layer.steam > 0 ? effect("steam", layer.steam) : layer.force > 0 ? effect("force", layer.force) : effect("saving", layer.saving);
                if (layer.steam > 0 && layer.force > 0) {
                    line = Component.empty().append(line).append(", ").append(effect("force", layer.force));
                }
                text(graphics, line, y, 0xFF35606F);
            }
        }

        private static Component effect(String key, int percent) {
            return Component.translatable("layer.vulkanzucht.effect." + key, percent);
        }
    }

    private static final class FoodCategory extends Category<FoodEntry> {
        FoodCategory(IGuiHelper helper) {
            super(helper, FOOD, "jei.vulkanzucht.food");
        }

        @Override
        public void setRecipe(IRecipeLayoutBuilder builder, FoodEntry entry, IFocusGroup focuses) {
            builder.addSlot(RecipeIngredientRole.INPUT, 1, 9).setStandardSlotBackground().addItemStacks(entry.items);
        }

        @Override
        public void draw(FoodEntry entry, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY) {
            graphics.drawWordWrap(Minecraft.getInstance().font, Component.translatable("gui.vulkanzucht.food_value", entry.value), 26, 8, 132, TEXT);
        }
    }
}
