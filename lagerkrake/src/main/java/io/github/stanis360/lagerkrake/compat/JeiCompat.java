package io.github.stanis360.lagerkrake.compat;

import io.github.stanis360.lagerkrake.KrakenContent;
import io.github.stanis360.lagerkrake.Lagerkrake;
import io.github.stanis360.lagerkrake.client.KrakenScreen;
import io.github.stanis360.lagerkrake.menu.KrakenMenu;
import io.github.stanis360.lagerkrake.net.PatternPacket;
import io.github.stanis360.lagerkrake.store.ItemKey;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.handlers.IGuiContainerHandler;
import mezz.jei.api.gui.ingredient.IRecipeSlotView;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.transfer.IRecipeTransferError;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandler;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.IRecipeTransferRegistration;
import mezz.jei.api.runtime.IClickableIngredient;
import mezz.jei.api.runtime.IIngredientManager;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/** Rezepte mit dem Plus auf die Werkbank der Krake legen, auch wenn noch Zutaten fehlen. */
@JeiPlugin
public final class JeiCompat implements IModPlugin {
    @Override
    public ResourceLocation getPluginUid() {
        return Lagerkrake.id("jei");
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        registration.addIngredientInfo(KrakenContent.KRAKEN_ITEM.toStack(), VanillaTypes.ITEM_STACK, Component.translatable("jei.lagerkrake.kraken_barrel"));
        registration.addIngredientInfo(KrakenContent.POINTER.toStack(), VanillaTypes.ITEM_STACK, Component.translatable("jei.lagerkrake.pointer"));
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(KrakenContent.KRAKEN_ITEM.toStack(), RecipeTypes.CRAFTING);
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        IIngredientManager items = registration.getJeiHelpers().getIngredientManager();
        registration.addGuiContainerHandler(KrakenScreen.class, new IGuiContainerHandler<>() {
            @Override
            public Optional<IClickableIngredient<?>> getClickableIngredientUnderMouse(KrakenScreen screen, double x, double y) {
                ItemStack stack = screen.itemUnderMouse(x, y);
                return stack == null || stack.isEmpty() ? Optional.empty()
                        : items.createTypedIngredient(VanillaTypes.ITEM_STACK, stack).map(item -> new UnderMouse(item, new Rect2i((int) x - 8, (int) y - 8, 16, 16)));
            }
        });
    }

    @Override
    public void registerRecipeTransferHandlers(IRecipeTransferRegistration registration) {
        registration.addRecipeTransferHandler(new ToWorkbench(), RecipeTypes.CRAFTING);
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

    private static final class ToWorkbench implements IRecipeTransferHandler<KrakenMenu, RecipeHolder<CraftingRecipe>> {
        @Override
        public Class<? extends KrakenMenu> getContainerClass() {
            return KrakenMenu.class;
        }

        @Override
        public Optional<MenuType<KrakenMenu>> getMenuType() {
            return Optional.of(KrakenContent.KRAKEN_MENU.get());
        }

        @Override
        public RecipeType<RecipeHolder<CraftingRecipe>> getRecipeType() {
            return RecipeTypes.CRAFTING;
        }

        @Nullable
        @Override
        public IRecipeTransferError transferRecipe(KrakenMenu menu, RecipeHolder<CraftingRecipe> recipe, IRecipeSlotsView slots, Player player,
                boolean maxTransfer, boolean doTransfer) {
            Map<ItemKey, Long> free = new HashMap<>(menu.stock);
            // Was noch auf der Werkbank liegt, kommt vorher zurück und zählt mit.
            for (int i = 1; i < menu.slots.size(); i++) {
                ItemStack stack = menu.slots.get(i).getItem();
                if (!stack.isEmpty()) {
                    free.merge(ItemKey.of(stack), (long) stack.getCount(), Long::sum);
                }
            }
            List<ItemStack> pattern = new ArrayList<>();
            List<IRecipeSlotView> missing = new ArrayList<>();
            for (IRecipeSlotView slot : slots.getSlotViews(RecipeIngredientRole.INPUT)) {
                if (pattern.size() == 9) {
                    break;
                }
                List<ItemStack> options = slot.getItemStacks().toList();
                ItemStack best = options.stream().filter(s -> free.getOrDefault(ItemKey.of(s), 0L) > 0).findFirst().orElse(ItemStack.EMPTY);
                if (!best.isEmpty()) {
                    free.merge(ItemKey.of(best), -1L, Long::sum);
                } else if (!options.isEmpty()) {
                    missing.add(slot);
                    best = slot.getDisplayedItemStack().orElse(options.getFirst());
                }
                pattern.add(best.isEmpty() ? ItemStack.EMPTY : best.copyWithCount(1));
            }
            while (pattern.size() < 9) {
                pattern.add(ItemStack.EMPTY);
            }
            if (doTransfer) {
                PacketDistributor.sendToServer(new PatternPacket(menu.containerId, pattern, maxTransfer));
                return null;
            }
            return missing.isEmpty() ? null : new Missing(missing);
        }
    }

    /** Nur ein Hinweis: Das Rezept darf trotzdem auf die Werkbank, damit die Krake es lernen kann. */
    private record Missing(List<IRecipeSlotView> slots) implements IRecipeTransferError {
        @Override
        public Type getType() {
            return Type.COSMETIC;
        }

        @Override
        public void showError(GuiGraphics g, int mouseX, int mouseY, IRecipeSlotsView view, int recipeX, int recipeY) {
            g.pose().pushPose();
            g.pose().translate(recipeX, recipeY, 0);
            slots.forEach(slot -> slot.drawHighlight(g, 0x66FF4030));
            g.pose().popPose();
            g.renderComponentTooltip(Minecraft.getInstance().font, List.of(Component.translatable("gui.lagerkrake.jei.lay"),
                    Component.translatable("gui.lagerkrake.jei.missing").withStyle(ChatFormatting.RED)), mouseX, mouseY);
        }
    }
}
