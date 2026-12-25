package io.github.stanis360.ameisenstaat.compat;

import io.github.stanis360.ameisenstaat.Ameisenstaat;
import io.github.stanis360.ameisenstaat.ModContent;
import io.github.stanis360.ameisenstaat.block.Cell;
import io.github.stanis360.ameisenstaat.client.NestScreen;
import io.github.stanis360.ameisenstaat.logic.Species;
import io.github.stanis360.ameisenstaat.menu.NestMenu;
import io.github.stanis360.ameisenstaat.net.NestAction;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.handlers.IGhostIngredientHandler;
import mezz.jei.api.gui.handlers.IGuiContainerHandler;
import mezz.jei.api.gui.ingredient.IRecipeSlotView;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.transfer.IRecipeTransferError;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandler;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandlerHelper;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.IRecipeTransferRegistration;
import mezz.jei.api.runtime.IClickableIngredient;
import mezz.jei.api.runtime.IIngredientManager;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/** Rezepte mit dem Plus in eine Werkkammer übernehmen und Gegenstände in Listen ziehen. */
@JeiPlugin
public final class JeiCompat implements IModPlugin {
    @Override
    public ResourceLocation getPluginUid() {
        return Ameisenstaat.id("jei");
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        for (Species species : Species.values()) {
            Component name = Component.translatable("species.ameisenstaat." + species.getSerializedName());
            Component gift = Component.translatable("species.ameisenstaat." + species.getSerializedName() + ".gift");
            for (ItemStack lure : Ingredient.of(ModContent.LURES.get(species)).getItems()) {
                registration.addIngredientInfo(lure, VanillaTypes.ITEM_STACK, Component.translatable("jei.ameisenstaat.lure", name, gift));
            }
        }
        registration.addIngredientInfo(ModContent.QUEEN.toStack(), VanillaTypes.ITEM_STACK, Component.translatable("jei.ameisenstaat.queen"));
        registration.addIngredientInfo(ModContent.NEST_ITEM.toStack(), VanillaTypes.ITEM_STACK, Component.translatable("jei.ameisenstaat.nest"));
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(ModContent.NEST_ITEM.toStack(), RecipeTypes.CRAFTING, RecipeTypes.SMELTING);
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        registration.addGhostIngredientHandler(NestScreen.class, new DragToList());
        IIngredientManager items = registration.getJeiHelpers().getIngredientManager();
        registration.addGuiContainerHandler(NestScreen.class, new IGuiContainerHandler<>() {
            @Override
            public Optional<IClickableIngredient<?>> getClickableIngredientUnderMouse(NestScreen screen, double x, double y) {
                ItemStack stack = screen.itemUnderMouse(x, y);
                return stack == null || stack.isEmpty() ? Optional.empty()
                        : items.createTypedIngredient(VanillaTypes.ITEM_STACK, stack).map(item -> new UnderMouse(item, new Rect2i((int) x - 8, (int) y - 8, 16, 16)));
            }
        });
    }

    @Override
    public void registerRecipeTransferHandlers(IRecipeTransferRegistration registration) {
        registration.addRecipeTransferHandler(new RecipeToChamber(registration.getTransferHelper()), RecipeTypes.CRAFTING);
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

    private static final class DragToList implements IGhostIngredientHandler<NestScreen> {
        @Override
        public <I> List<Target<I>> getTargetsTyped(NestScreen screen, ITypedIngredient<I> ingredient, boolean doStart) {
            List<Target<I>> targets = new ArrayList<>();
            if (ingredient.getItemStack().isPresent()) {
                List<Rect2i> areas = screen.ghostAreas();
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
                                screen.dropOnGhost(slot, stack);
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

    private record RecipeToChamber(IRecipeTransferHandlerHelper helper) implements IRecipeTransferHandler<NestMenu, RecipeHolder<CraftingRecipe>> {
        @Override
        public Class<? extends NestMenu> getContainerClass() {
            return NestMenu.class;
        }

        @Override
        public Optional<MenuType<NestMenu>> getMenuType() {
            return Optional.of(ModContent.NEST_MENU.get());
        }

        @Override
        public RecipeType<RecipeHolder<CraftingRecipe>> getRecipeType() {
            return RecipeTypes.CRAFTING;
        }

        @Nullable
        @Override
        public IRecipeTransferError transferRecipe(NestMenu menu, RecipeHolder<CraftingRecipe> recipe, IRecipeSlotsView slots, Player player,
                boolean maxTransfer, boolean doTransfer) {
            int cell = NestScreen.craftCell(menu);
            if (cell < 0) {
                return helper.createUserErrorWithTooltip(Component.translatable("gui.ameisenstaat.jei.no_chamber"));
            }
            if (doTransfer) {
                ItemStack[] grid = new ItemStack[Cell.LIST];
                Arrays.fill(grid, ItemStack.EMPTY);
                List<IRecipeSlotView> inputs = slots.getSlotViews(RecipeIngredientRole.INPUT);
                for (int i = 0; i < Math.min(grid.length, inputs.size()); i++) {
                    grid[i] = inputs.get(i).getDisplayedItemStack().orElse(ItemStack.EMPTY);
                }
                PacketDistributor.sendToServer(new NestAction(menu.containerId, NestAction.Op.CLEAR_LIST, cell, 0, ItemStack.EMPTY));
                for (int i = 0; i < grid.length; i++) {
                    if (!grid[i].isEmpty()) {
                        PacketDistributor.sendToServer(new NestAction(menu.containerId, NestAction.Op.LIST, cell, i, grid[i].copyWithCount(1)));
                    }
                }
            }
            return null;
        }
    }
}
