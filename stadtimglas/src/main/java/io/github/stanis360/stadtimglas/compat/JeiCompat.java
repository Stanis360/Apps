package io.github.stanis360.stadtimglas.compat;

import io.github.stanis360.stadtimglas.ModContent;
import io.github.stanis360.stadtimglas.StadtImGlas;
import io.github.stanis360.stadtimglas.client.CityScreen;
import io.github.stanis360.stadtimglas.logic.CityMath;
import io.github.stanis360.stadtimglas.menu.CityMenu;
import io.github.stanis360.stadtimglas.net.OrderPayload;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.handlers.IGhostIngredientHandler;
import mezz.jei.api.gui.handlers.IGuiContainerHandler;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.transfer.IRecipeTransferError;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandler;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandlerHelper;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.IRecipeTransferRegistration;
import mezz.jei.api.runtime.IClickableIngredient;
import mezz.jei.api.runtime.IIngredientManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/** Aufträge direkt aus JEI: Gegenstand auf ein Auftragsfeld ziehen, oder beim Rezept auf das Plus drücken. */
@JeiPlugin
public final class JeiCompat implements IModPlugin {
    @Override
    public ResourceLocation getPluginUid() {
        return StadtImGlas.id("jei");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        registration.addRecipeCategories(new CityCategory(registration.getJeiHelpers().getGuiHelper()));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        if (Minecraft.getInstance().level != null) {
            registration.addRecipes(CityCategory.TYPE, Minecraft.getInstance().level.getRecipeManager().getAllRecipesFor(ModContent.CITY_RECIPE.get()));
        }
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(ModContent.CITY.toStack(), CityCategory.TYPE, RecipeTypes.CRAFTING, RecipeTypes.SMELTING);
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        registration.addGhostIngredientHandler(CityScreen.class, new DragToOrder());
        IIngredientManager items = registration.getJeiHelpers().getIngredientManager();
        registration.addGuiContainerHandler(CityScreen.class, new IGuiContainerHandler<>() {
            @Override
            public Optional<IClickableIngredient<?>> getClickableIngredientUnderMouse(CityScreen screen, double x, double y) {
                ItemStack stack = screen.itemUnderMouse(x, y);
                return stack == null || stack.isEmpty() ? Optional.empty()
                        : items.createTypedIngredient(VanillaTypes.ITEM_STACK, stack).map(item -> new UnderMouse(item, new Rect2i((int) x - 8, (int) y - 8, 16, 16)));
            }
        });
    }

    @Override
    public void registerRecipeTransferHandlers(IRecipeTransferRegistration registration) {
        registration.addRecipeTransferHandler(new RecipeToOrder<>(RecipeTypes.CRAFTING, registration.getTransferHelper()), RecipeTypes.CRAFTING);
        registration.addRecipeTransferHandler(new RecipeToOrder<>(RecipeTypes.SMELTING, registration.getTransferHelper()), RecipeTypes.SMELTING);
        registration.addRecipeTransferHandler(new RecipeToOrder<>(CityCategory.TYPE, registration.getTransferHelper()), CityCategory.TYPE);
    }

    private record UnderMouse(ITypedIngredient<ItemStack> item, Rect2i area) implements IClickableIngredient<ItemStack> {
        @Override
        public ITypedIngredient<ItemStack> getTypedIngredient() {
            return item;
        }

        @Override
        public Rect2i getArea() {
            return area;
        }
    }

    private static final class DragToOrder implements IGhostIngredientHandler<CityScreen> {
        @Override
        public <I> List<Target<I>> getTargetsTyped(CityScreen screen, ITypedIngredient<I> ingredient, boolean doStart) {
            List<Target<I>> targets = new ArrayList<>();
            if (ingredient.getItemStack().isPresent()) {
                List<Rect2i> areas = screen.orderAreas();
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
                                screen.orderFromJei(slot, stack);
                            }
                        }
                    });
                }
            }
            return targets;
        }

        @Override
        public void onComplete() {}
    }

    private record RecipeToOrder<R extends Recipe<?>>(RecipeType<RecipeHolder<R>> type, IRecipeTransferHandlerHelper helper)
            implements IRecipeTransferHandler<CityMenu, RecipeHolder<R>> {
        @Override
        public Class<? extends CityMenu> getContainerClass() {
            return CityMenu.class;
        }

        @Override
        public Optional<MenuType<CityMenu>> getMenuType() {
            return Optional.of(ModContent.CITY_MENU.get());
        }

        @Override
        public RecipeType<RecipeHolder<R>> getRecipeType() {
            return type;
        }

        @Nullable
        @Override
        public IRecipeTransferError transferRecipe(CityMenu menu, RecipeHolder<R> recipe, IRecipeSlotsView slots, Player player,
                boolean maxTransfer, boolean doTransfer) {
            ItemStack result = recipe.value().getResultItem(player.level().registryAccess());
            if (result.isEmpty()) {
                return helper.createInternalError();
            }
            boolean ordered = menu.city.orders().stream().anyMatch(order -> ItemStack.isSameItemSameComponents(order.target, result));
            if (!ordered && menu.city.orders().size() >= CityMath.orderSlots(menu.city.tier())) {
                return helper.createUserErrorWithTooltip(Component.translatable("gui.stadtimglas.orders_full"));
            }
            if (doTransfer) {
                PacketDistributor.sendToServer(new OrderPayload(menu.containerId, -1, result.copyWithCount(1), Optional.of(recipe.id())));
            }
            return null;
        }
    }
}
