package io.github.stanis360.himmelsherz.compat;

import io.github.stanis360.himmelsherz.Himmelsherz;
import io.github.stanis360.himmelsherz.ModContent;
import io.github.stanis360.himmelsherz.block.PedestalBlockEntity;
import io.github.stanis360.himmelsherz.client.PedestalScreen;
import io.github.stanis360.himmelsherz.data.Goal;
import java.util.ArrayList;
import java.util.List;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.handlers.IGhostIngredientHandler;
import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/** Zeigt in JEI, was das Himmelsherz braucht, und lässt Rohstoffe aus JEI auf die endlosen Felder ziehen. */
@JeiPlugin
public final class JeiCompat implements IModPlugin {
    @Override
    public ResourceLocation getPluginUid() {
        return Himmelsherz.id("jei");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        registration.addRecipeCategories(new GoalCategory(registration.getJeiHelpers().getGuiHelper()));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        if (Minecraft.getInstance().level != null) {
            registration.addRecipes(GoalCategory.TYPE, Goal.active(Minecraft.getInstance().level.registryAccess()));
        }
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(ModContent.PEDESTAL.toStack(), GoalCategory.TYPE);
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        registration.addGhostIngredientHandler(PedestalScreen.class, new IGhostIngredientHandler<>() {
            @Override
            public <I> List<Target<I>> getTargetsTyped(PedestalScreen screen, ITypedIngredient<I> ingredient, boolean doStart) {
                List<Target<I>> targets = new ArrayList<>();
                if (ingredient.getItemStack().filter(PedestalBlockEntity::canBeEndless).isEmpty()) {
                    return targets;
                }
                List<Rect2i> areas = screen.endlessAreas();
                for (int i = 0; i < areas.size(); i++) {
                    int slot = i;
                    targets.add(new Target<>() {
                        @Override
                        public Rect2i getArea() {
                            return areas.get(slot);
                        }

                        @Override
                        public void accept(I dropped) {
                            if (dropped instanceof ItemStack stack) {
                                screen.setEndless(slot, stack);
                            }
                        }
                    });
                }
                return targets;
            }

            @Override
            public void onComplete() {}
        });
    }
}
