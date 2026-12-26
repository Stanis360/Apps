package io.github.stanis360.sternengiesserei.compat;

import io.github.stanis360.sternengiesserei.Content;
import io.github.stanis360.sternengiesserei.Sternengiesserei;
import io.github.stanis360.sternengiesserei.cast.AlloyRecipe;
import io.github.stanis360.sternengiesserei.cast.Casts;
import io.github.stanis360.sternengiesserei.cast.MeltRecipe;
import io.github.stanis360.sternengiesserei.cast.Melting;
import io.github.stanis360.sternengiesserei.client.CrucibleScreen;
import io.github.stanis360.sternengiesserei.logic.FoundryMath;
import io.github.stanis360.sternengiesserei.logic.Metal;
import io.github.stanis360.sternengiesserei.logic.Shape;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.handlers.IGuiContainerHandler;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.neoforge.NeoForgeTypes;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.runtime.IClickableIngredient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.ItemLike;
import net.neoforged.neoforge.fluids.FluidStack;

/** Vier Rezeptseiten: Schmelzen, Mischen, Gießen und die drei Sternenmetalle. */
@JeiPlugin
public final class JeiCompat implements IModPlugin {
    record Melted(List<ItemStack> items, FluidStack result, int level, boolean ore) {}

    record Mixed(AlloyRecipe recipe) {}

    record Cast(Shape shape, FluidStack metal, ItemStack result) {}

    /** Ein Sternenmetall. Entweder {@code metal} oder {@code item} ist die Zutat, {@code place} der Block, bei dem es passiert. */
    record Stellar(FluidStack metal, ItemStack item, List<ItemStack> place, ItemStack result, List<Component> how) {}

    private static final RecipeType<Melted> MELTING = RecipeType.create(Sternengiesserei.ID, "melting", Melted.class);
    private static final RecipeType<Mixed> ALLOYING = RecipeType.create(Sternengiesserei.ID, "alloying", Mixed.class);
    private static final RecipeType<Cast> CASTING = RecipeType.create(Sternengiesserei.ID, "casting", Cast.class);
    private static final RecipeType<Stellar> STELLAR = RecipeType.create(Sternengiesserei.ID, "stellar", Stellar.class);

    @Override
    public ResourceLocation getPluginUid() {
        return Sternengiesserei.id("jei");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        IGuiHelper gui = registration.getJeiHelpers().getGuiHelper();
        registration.addRecipeCategories(new Category<>(gui, MELTING, Content.CRUCIBLE) {
            @Override
            public void setRecipe(IRecipeLayoutBuilder layout, Melted recipe, IFocusGroup focuses) {
                layout.addInputSlot(4, 6).setStandardSlotBackground().addItemStacks(recipe.items);
                fluid(layout, RecipeIngredientRole.OUTPUT, 64, 6, recipe.result);
            }

            @Override
            protected void lines(Melted recipe, List<Component> out) {
                out.add(Component.translatable("gui.sternengiesserei.stage", recipe.level));
                if (recipe.ore) {
                    String most = String.format(Locale.GERMANY, "%.0f", FoundryMath.yield(FoundryMath.MAX_LEVEL, true) / (double) FoundryMath.INGOT);
                    String least = String.format(Locale.GERMANY, "%.1f", FoundryMath.yield(1, false) / (double) FoundryMath.INGOT);
                    out.add(Component.translatable("jei.sternengiesserei.more", least, most));
                }
            }
        }, new Category<>(gui, ALLOYING, Content.BRICKS) {
            @Override
            public void setRecipe(IRecipeLayoutBuilder layout, Mixed recipe, IFocusGroup focuses) {
                List<FluidStack> inputs = recipe.recipe.inputs();
                for (int i = 0; i < inputs.size(); i++) {
                    fluid(layout, RecipeIngredientRole.INPUT, 4 + i * 19, 6, inputs.get(i));
                }
                fluid(layout, RecipeIngredientRole.OUTPUT, 98, 6, recipe.recipe.result());
            }

            @Override
            protected void lines(Mixed recipe, List<Component> out) {
                out.add(Component.translatable("gui.sternengiesserei.stage", recipe.recipe.level()));
                // Die Zutaten in derselben Reihenfolge wie oben, damit man die Mengen ohne Zeigen sieht.
                MutableComponent amounts = Component.empty();
                for (FluidStack input : recipe.recipe.inputs()) {
                    amounts.append(amounts.getSiblings().isEmpty() ? "" : " + ").append(measure(input));
                }
                out.add(amounts.append(" = ").append(measure(recipe.recipe.result())));
            }
        }, new Category<>(gui, CASTING, Content.TABLE) {
            @Override
            public void setRecipe(IRecipeLayoutBuilder layout, Cast recipe, IFocusGroup focuses) {
                fluid(layout, RecipeIngredientRole.INPUT, 4, 6, recipe.metal);
                if (recipe.shape != Shape.BLOCK) {
                    layout.addSlot(RecipeIngredientRole.CATALYST, 26, 6).setStandardSlotBackground().addItemLike(Content.MOLDS.get(recipe.shape));
                } else {
                    layout.addSlot(RecipeIngredientRole.CATALYST, 26, 6).setStandardSlotBackground().addItemLike(Content.BASIN);
                }
                layout.addOutputSlot(98, 6).setStandardSlotBackground().addItemStack(recipe.result);
            }
        }, new Category<>(gui, STELLAR, Content.COIL) {
            @Override
            public void setRecipe(IRecipeLayoutBuilder layout, Stellar recipe, IFocusGroup focuses) {
                if (recipe.item.isEmpty()) {
                    fluid(layout, RecipeIngredientRole.INPUT, 4, 6, recipe.metal);
                } else {
                    layout.addInputSlot(4, 6).setStandardSlotBackground().addItemStack(recipe.item);
                }
                for (int i = 0; i < recipe.place.size(); i++) {
                    layout.addSlot(RecipeIngredientRole.CATALYST, 26 + i * 19, 6).setStandardSlotBackground().addItemStack(recipe.place.get(i));
                }
                layout.addOutputSlot(98, 6).setStandardSlotBackground().addItemStack(recipe.result);
            }

            @Override
            protected void lines(Stellar recipe, List<Component> out) {
                out.addAll(recipe.how);
            }
        });
    }

    private static Component measure(FluidStack fluid) {
        return CrucibleScreen.amount(fluid.getAmount(), fluid.is(Content.molten(Metal.STARLIGHT)));
    }

    private static void fluid(IRecipeLayoutBuilder layout, RecipeIngredientRole role, int x, int y, FluidStack fluid) {
        layout.addSlot(role, x, y).setStandardSlotBackground().setFluidRenderer(fluid.getAmount(), false, 16, 16)
                .addIngredient(NeoForgeTypes.FLUID_STACK, fluid)
                .addRichTooltipCallback((slot, tooltip) -> {
                    if (fluid.getAmount() >= FoundryMath.INGOT && !fluid.is(Content.molten(Metal.STARLIGHT))) {
                        tooltip.add(Component.translatable("gui.sternengiesserei.ingots",
                                String.format(Locale.GERMANY, fluid.getAmount() % FoundryMath.INGOT == 0 ? "%.0f" : "%.1f", fluid.getAmount() / (double) FoundryMath.INGOT)));
                    }
                });
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        var recipes = Minecraft.getInstance().level.getRecipeManager();
        // Alles, was gleich schmilzt, kommt auf eine Seite.
        Map<Melting.Melt, List<ItemStack>> groups = new LinkedHashMap<>();
        Melting.metals().forEach((Item item, Melting.Melt melt) -> groups.computeIfAbsent(melt, m -> new ArrayList<>()).add(new ItemStack(item)));
        List<Melted> melted = new ArrayList<>();
        for (RecipeHolder<MeltRecipe> holder : recipes.getAllRecipesFor(Content.MELTING.get())) {
            MeltRecipe recipe = holder.value();
            melted.add(new Melted(Arrays.asList(recipe.ingredient().getItems()), recipe.result(), recipe.level(), recipe.ore()));
        }
        groups.forEach((melt, items) -> melted.add(new Melted(items, new FluidStack(melt.fluid(), melt.amount()), melt.level(), melt.ore())));
        registration.addRecipes(MELTING, melted);
        registration.addRecipes(ALLOYING, recipes.getAllRecipesFor(Content.ALLOYING.get()).stream().map(RecipeHolder::value).filter(AlloyRecipe::useful).map(Mixed::new).toList());
        List<Cast> casts = new ArrayList<>();
        for (Metal metal : Metal.values()) {
            // Ohne Allthemodium gibt es dessen flüssiges Metall höchstens noch als Rest in alten Tiegeln.
            if (metal.heir() != null && Casts.result(metal, Shape.INGOT).is(Content.INGOTS.get(metal.heir()))) {
                continue;
            }
            for (Shape shape : Shape.values()) {
                ItemStack result = Casts.result(metal, shape);
                if (!result.isEmpty()) {
                    casts.add(new Cast(shape, Content.molten(metal, shape.cost), result.copy()));
                }
            }
        }
        registration.addRecipes(CASTING, casts);
        registration.addRecipes(STELLAR, stellar());
        for (ItemLike block : List.of(Content.CRUCIBLE, Content.TAP, Content.CHANNEL, Content.BELLOWS, Content.MOON_BELLOWS, Content.WHEEL, Content.COIL, Content.CELL)) {
            String name = Content.id(block);
            registration.addIngredientInfo(new ItemStack(block), VanillaTypes.ITEM_STACK, Component.translatable("jei.sternengiesserei." + name));
        }
        registration.addIngredientInfo(Content.molten(Metal.STARLIGHT, 1000), NeoForgeTypes.FLUID_STACK, Component.translatable("jei.sternengiesserei.starlight"));
    }

    private static List<Stellar> stellar() {
        List<Stellar> out = new ArrayList<>();
        for (Shape shape : new Shape[] {Shape.INGOT, Shape.BLOCK}) {
            ItemStack caster = new ItemStack(shape == Shape.BLOCK ? Content.BASIN : Content.TABLE);
            out.add(new Stellar(Content.molten(Metal.NOVA, shape.cost), ItemStack.EMPTY, List.of(caster), Casts.result(Metal.MOON_SILVER, shape).copy(),
                    List.of(how("moon_silver"), how("moon_silver.2"))));
            out.add(new Stellar(Content.molten(Metal.MOON_SILVER, shape.cost), ItemStack.EMPTY, List.of(caster, new ItemStack(Content.COIL)),
                    Casts.result(Metal.LIGHTNING_GOLD, shape).copy(), List.of(how("lightning_gold"), how("lightning_gold.2", FoundryMath.power(FoundryMath.surge(shape.cost))))));
            BuiltInRegistries.ITEM.getOptional(ResourceLocation.fromNamespaceAndPath("schwarzesloch", "hole")).ifPresent(hole -> out.add(new Stellar(FluidStack.EMPTY,
                    Casts.result(Metal.LIGHTNING_GOLD, shape).copy(), List.of(new ItemStack(hole)), Casts.result(Metal.VOID_STEEL, shape).copy(),
                    List.of(how("void_steel", FoundryMath.VOID_STAGE), how("void_steel.2", FoundryMath.power(FoundryMath.VOID_ENERGY * shape.cost / FoundryMath.INGOT))))));
        }
        return out;
    }

    private static Component how(String key, Object... args) {
        return Component.translatable("jei.sternengiesserei.how." + key, args);
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(new ItemStack(Content.CRUCIBLE), MELTING, ALLOYING);
        registration.addRecipeCatalyst(new ItemStack(Content.TABLE), CASTING);
        registration.addRecipeCatalyst(new ItemStack(Content.BASIN), CASTING);
        registration.addRecipeCatalyst(new ItemStack(Content.WHEEL), CASTING);
        registration.addRecipeCatalyst(new ItemStack(Content.COIL), STELLAR);
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        var ingredients = registration.getJeiHelpers().getIngredientManager();
        registration.addGuiContainerHandler(CrucibleScreen.class, new IGuiContainerHandler<>() {
            @Override
            public Optional<IClickableIngredient<?>> getClickableIngredientUnderMouse(CrucibleScreen screen, double x, double y) {
                FluidStack fluid = screen.fluidUnderMouse(x, y);
                return fluid == null ? Optional.empty()
                        : ingredients.createTypedIngredient(NeoForgeTypes.FLUID_STACK, fluid.copy()).map(f -> new UnderMouse(f, new Rect2i((int) x - 2, (int) y - 2, 4, 4)));
            }
        });
    }

    private record UnderMouse(ITypedIngredient<FluidStack> fluid, Rect2i area) implements IClickableIngredient<FluidStack> {
        @Override
        public ITypedIngredient<FluidStack> getTypedIngredient() {
            return fluid;
        }

        @Override
        public Rect2i getArea() {
            return area;
        }
    }

    private abstract static class Category<T> implements IRecipeCategory<T> {
        private final RecipeType<T> type;
        private final IDrawable icon;
        private final IDrawable arrow;

        Category(IGuiHelper gui, RecipeType<T> type, Supplier<? extends ItemLike> icon) {
            this.type = type;
            this.icon = gui.createDrawableItemStack(new ItemStack(icon.get()));
            this.arrow = gui.getRecipeArrow();
        }

        @Override
        public RecipeType<T> getRecipeType() {
            return type;
        }

        @Override
        public Component getTitle() {
            return Component.translatable("jei.sternengiesserei.category." + type.getUid().getPath());
        }

        @Override
        public int getWidth() {
            return 120;
        }

        @Override
        public int getHeight() {
            return type == CASTING ? 28 : 50;
        }

        @Override
        public IDrawable getIcon() {
            return icon;
        }

        protected void lines(T recipe, List<Component> out) {}

        @Override
        public void draw(T recipe, IRecipeSlotsView slots, GuiGraphics g, double mouseX, double mouseY) {
            arrow.draw(g, type == MELTING ? 32 : 69, 6);
            List<Component> lines = new ArrayList<>();
            lines(recipe, lines);
            Font font = Minecraft.getInstance().font;
            for (int i = 0; i < lines.size(); i++) {
                float scale = Math.min(1, (getWidth() - 8) / (float) font.width(lines.get(i)));
                g.pose().pushPose();
                g.pose().translate(4, 28 + i * 11, 0);
                g.pose().scale(scale, scale, 1);
                g.drawString(font, lines.get(i), 0, 0, 0xFF606A88, false);
                g.pose().popPose();
            }
        }
    }
}
