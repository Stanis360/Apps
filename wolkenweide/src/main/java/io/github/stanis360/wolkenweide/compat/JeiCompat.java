package io.github.stanis360.wolkenweide.compat;

import io.github.stanis360.wolkenweide.ModContent;
import io.github.stanis360.wolkenweide.Wolkenweide;
import io.github.stanis360.wolkenweide.animal.Decor;
import io.github.stanis360.wolkenweide.animal.Product;
import io.github.stanis360.wolkenweide.animal.Species;
import io.github.stanis360.wolkenweide.item.AnimalItem;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.ingredients.subtypes.ISubtypeInterpreter;
import mezz.jei.api.ingredients.subtypes.UidContext;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.ISubtypeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/** Zeigt in JEI, wie jede Art auf die Wolke kommt und was sie liefert. */
@JeiPlugin
public final class JeiCompat implements IModPlugin {
    private static final RecipeType<Species> TYPE = RecipeType.create(Wolkenweide.ID, "animals", Species.class);

    @Override
    public ResourceLocation getPluginUid() {
        return Wolkenweide.id("jei");
    }

    @Override
    public void registerItemSubtypes(ISubtypeRegistration registration) {
        registration.registerSubtypeInterpreter(ModContent.ANIMAL_ITEM.get(), new ISubtypeInterpreter<>() {
            @Override
            public Object getSubtypeData(ItemStack stack, UidContext context) {
                return AnimalItem.species(stack);
            }

            @Override
            public String getLegacyStringSubtypeInfo(ItemStack stack, UidContext context) {
                return AnimalItem.species(stack).id;
            }
        });
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        registration.addRecipeCategories(new Animals(registration.getJeiHelpers().getGuiHelper()));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        registration.addRecipes(TYPE, Arrays.asList(Species.values()));
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(ModContent.ANCHOR_ITEM.toStack(), TYPE);
    }

    private static final class Animals implements IRecipeCategory<Species> {
        private final IDrawable icon;
        private final IDrawable slot;
        private final IDrawable arrow;

        Animals(IGuiHelper gui) {
            icon = gui.createDrawableItemStack(ModContent.ANCHOR_ITEM.toStack());
            slot = gui.getSlotDrawable();
            arrow = gui.getRecipeArrow();
        }

        @Override
        public RecipeType<Species> getRecipeType() {
            return TYPE;
        }

        @Override
        public Component getTitle() {
            return Component.translatable("jei.wolkenweide.animals");
        }

        @Override
        public IDrawable getIcon() {
            return icon;
        }

        @Override
        public int getWidth() {
            return 150;
        }

        @Override
        public int getHeight() {
            return 70;
        }

        @Override
        public void setRecipe(IRecipeLayoutBuilder builder, Species species, IFocusGroup focuses) {
            int x = 5;
            if (species.parent != null) {
                builder.addSlot(RecipeIngredientRole.CATALYST, x, 5).setBackground(slot, -1, -1).addItemStack(ModContent.animal(species.parent).copyWithCount(2));
                x += 20;
            }
            Decor needed = species.needs != null ? species.needs : species.swims() ? Decor.POND : null;
            if (needed != null) {
                builder.addSlot(RecipeIngredientRole.CATALYST, x, 5).setBackground(slot, -1, -1).addItemStack(ModContent.DECOR.get(needed).toStack());
                x += 20;
            }
            for (Species.Cost cost : species.costs()) {
                List<ItemStack> kinds = Arrays.stream(cost.what().getItems()).map(s -> s.copyWithCount(cost.count())).toList();
                builder.addSlot(RecipeIngredientRole.INPUT, x, 5).setBackground(slot, -1, -1).addItemStacks(kinds);
                x += 20;
            }
            builder.addSlot(RecipeIngredientRole.OUTPUT, 126, 5).setBackground(slot, -1, -1).addItemStack(ModContent.animal(species).copyWithCount(2));
            x = 5;
            for (Product product : species.products) {
                var out = builder.addSlot(RecipeIngredientRole.OUTPUT, x, 40).setBackground(slot, -1, -1);
                if (product.isLiquid()) {
                    out.addFluidStack(product.liquid().fluid(), 1000);
                } else {
                    out.addItemStacks(product.items().stream().map(i -> new ItemStack(i.get())).toList());
                }
                x += step(product);
            }
        }

        /** „250 mB“ ist breiter als eine Zahl. */
        private static int step(Product product) {
            return product.isLiquid() ? 46 : 34;
        }

        @Override
        public void draw(Species species, IRecipeSlotsView slots, GuiGraphics g, double mouseX, double mouseY) {
            arrow.draw(g, 97, 5);
            var font = Minecraft.getInstance().font;
            g.drawString(font, Component.translatable("jei.wolkenweide.yield"), 4, 28, 0xFF505050, false);
            int x = 5;
            for (Product product : species.products) {
                String amount = product.isLiquid() ? Math.round(product.perMinute()) + " mB" : String.format(Locale.GERMANY, "%.2f", product.perMinute());
                g.drawString(font, amount, x, 60, 0xFF505050, false);
                x += step(product);
            }
        }
    }
}
