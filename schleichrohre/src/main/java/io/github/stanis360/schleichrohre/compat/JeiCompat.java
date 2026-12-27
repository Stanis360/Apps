package io.github.stanis360.schleichrohre.compat;

import io.github.stanis360.schleichrohre.Content;
import io.github.stanis360.schleichrohre.Schleichrohre;
import io.github.stanis360.schleichrohre.client.PipeScreen;
import io.github.stanis360.schleichrohre.pipe.PipeFilter;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.handlers.IGhostIngredientHandler;
import mezz.jei.api.gui.handlers.IGuiContainerHandler;
import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.neoforge.NeoForgeTypes;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.runtime.IClickableIngredient;
import mezz.jei.api.runtime.IIngredientManager;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidUtil;

/** Gegenstände und Flüssigkeiten aus JEI in den Filter ziehen, R und U auf den Mustern. */
@JeiPlugin
public final class JeiCompat implements IModPlugin {
    @Override
    public ResourceLocation getPluginUid() {
        return Schleichrohre.id("jei");
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        for (var item : List.of(Content.PIPE_ITEM.toStack(), Content.WRENCH.toStack(), Content.FUNNEL.toStack(), Content.RELAY.toStack())) {
            registration.addIngredientInfo(item, VanillaTypes.ITEM_STACK, Component.translatable("jei." + item.getItem().builtInRegistryHolder().key().location().toLanguageKey()));
        }
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        IIngredientManager items = registration.getJeiHelpers().getIngredientManager();
        registration.addGuiContainerHandler(PipeScreen.class, new IGuiContainerHandler<>() {
            @Override
            public Optional<IClickableIngredient<?>> getClickableIngredientUnderMouse(PipeScreen screen, double x, double y) {
                ItemStack stack = screen.itemUnderMouse(x, y);
                return stack.isEmpty() ? Optional.empty()
                        : items.createTypedIngredient(VanillaTypes.ITEM_STACK, stack).map(item -> new UnderMouse(item, new Rect2i((int) x - 8, (int) y - 8, 16, 16)));
            }
        });
        registration.addGhostIngredientHandler(PipeScreen.class, new Drag());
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

    private static final class Drag implements IGhostIngredientHandler<PipeScreen> {
        @Override
        public <I> List<Target<I>> getTargetsTyped(PipeScreen screen, ITypedIngredient<I> ingredient, boolean start) {
            // Flüssigkeiten merkt sich der Filter als vollen Eimer.
            ItemStack stack = ingredient.getIngredient(VanillaTypes.ITEM_STACK)
                    .or(() -> ingredient.getIngredient(NeoForgeTypes.FLUID_STACK).map(FluidUtil::getFilledBucket)).orElse(ItemStack.EMPTY);
            List<Target<I>> targets = new ArrayList<>();
            for (int i = 0; i < PipeFilter.SIZE && !stack.isEmpty(); i++) {
                int slot = i;
                targets.add(new Target<>() {
                    @Override
                    public Rect2i getArea() {
                        return screen.patternArea(slot);
                    }

                    @Override
                    public void accept(I dropped) {
                        screen.setPattern(slot, stack);
                    }
                });
            }
            return targets;
        }

        @Override
        public void onComplete() {}
    }
}
