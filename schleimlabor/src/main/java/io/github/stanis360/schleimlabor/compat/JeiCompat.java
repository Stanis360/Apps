package io.github.stanis360.schleimlabor.compat;

import io.github.stanis360.schleimlabor.Content;
import io.github.stanis360.schleimlabor.Schleimlabor;
import io.github.stanis360.schleimlabor.client.LabScreen;
import io.github.stanis360.schleimlabor.logic.Genes;
import io.github.stanis360.schleimlabor.logic.SlimeMath;
import io.github.stanis360.schleimlabor.logic.Species;
import io.github.stanis360.schleimlabor.work.Work;
import io.github.stanis360.schleimlabor.work.Works;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.handlers.IGuiContainerHandler;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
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
import mezz.jei.api.runtime.IIngredientManager;
import mezz.jei.api.ingredients.ITypedIngredient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

/** Zeigt in JEI, was jede Art kann, wie man sie kreuzt und woher die Proben kommen. */
@JeiPlugin
public final class JeiCompat implements IModPlugin {
    private static final Map<Species, RecipeType<Work>> WORK = new EnumMap<>(Species.class);
    private static final RecipeType<Species> CROSS = RecipeType.create(Schleimlabor.ID, "crossing", Species.class);

    static {
        for (Species species : Species.values()) {
            WORK.put(species, RecipeType.create(Schleimlabor.ID, "work_" + species.id(), Work.class));
        }
    }

    @Override
    public ResourceLocation getPluginUid() {
        return Schleimlabor.id("jei");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        IGuiHelper gui = registration.getJeiHelpers().getGuiHelper();
        registration.addRecipeCategories(new CrossCategory(gui));
        for (Species species : Species.values()) {
            if (species != Species.KING) {
                registration.addRecipeCategories(new WorkCategory(species, gui));
            }
        }
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        registration.addRecipes(CROSS, Arrays.stream(Species.values()).filter(species -> !species.wild()).toList());
        for (Species species : Species.values()) {
            Component job = Component.translatable("species.schleimlabor." + species.id() + ".job");
            if (species != Species.KING) {
                registration.addRecipes(WORK.get(species), Works.of(Minecraft.getInstance().level, species).all.stream().filter(Work::listed).toList());
            }
            Component how = species.wild() ? Component.translatable("jei.schleimlabor.wild", Component.translatable("sample.schleimlabor." + species.id()))
                    : Component.translatable("jei.schleimlabor.crossed", Component.translatable("item.schleimlabor.slime_" + species.mother.id()),
                            Component.translatable("item.schleimlabor.slime_" + species.father.id()), SlimeMath.NEW_SPECIES);
            registration.addIngredientInfo(Content.slime(species, Genes.START), VanillaTypes.ITEM_STACK, job, how);
            if (species.wild()) {
                registration.addIngredientInfo(Content.SAMPLES.get(species).toStack(), VanillaTypes.ITEM_STACK, how);
            }
        }
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(Content.BREEDER.toStack(), CROSS);
        for (Species species : Species.values()) {
            if (species != Species.KING) {
                registration.addRecipeCatalyst(Content.SLIMES.get(species).toStack(), WORK.get(species));
                registration.addRecipeCatalyst(Content.SLIMES.get(Species.KING).toStack(), WORK.get(species));
                registration.addRecipeCatalyst(Content.JAR.toStack(), WORK.get(species));
            }
        }
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        IIngredientManager manager = registration.getJeiHelpers().getIngredientManager();
        registration.addGenericGuiContainerHandler(LabScreen.class, new IGuiContainerHandler<LabScreen<?>>() {
            @Override
            public Optional<IClickableIngredient<?>> getClickableIngredientUnderMouse(LabScreen<?> screen, double x, double y) {
                LabScreen.Spot spot = screen.spotAt(x, y);
                if (spot == null) {
                    return Optional.empty();
                }
                Rect2i area = new Rect2i(spot.x(), spot.y(), spot.w(), spot.h());
                return spot.item().isEmpty() ? manager.createTypedIngredient(NeoForgeTypes.FLUID_STACK, spot.fluid()).map(i -> new UnderMouse<>(i, area))
                        : manager.createTypedIngredient(VanillaTypes.ITEM_STACK, spot.item()).map(i -> new UnderMouse<>(i, area));
            }
        });
    }

    private record UnderMouse<T>(ITypedIngredient<T> item, Rect2i area) implements IClickableIngredient<T> {
        @Override
        public ITypedIngredient<T> getTypedIngredient() {
            return item;
        }

        @Override
        public Rect2i getArea() {
            return area;
        }
    }

    private static void small(GuiGraphics g, Component text, float x, float y, int width) {
        var font = Minecraft.getInstance().font;
        float scale = Math.min(0.8f, width / (float) font.width(text));
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(scale, scale, 1);
        g.drawString(font, text, 0, 0, 0xFF505050, false);
        g.pose().popPose();
    }

    private static final class WorkCategory implements IRecipeCategory<Work> {
        private final Species species;
        private final IDrawable icon;
        private final IDrawable slot;
        private final IDrawable arrow;

        WorkCategory(Species species, IGuiHelper gui) {
            this.species = species;
            icon = gui.createDrawableItemStack(Content.SLIMES.get(species).toStack());
            slot = gui.getSlotDrawable();
            arrow = gui.getRecipeArrow();
        }

        @Override
        public RecipeType<Work> getRecipeType() {
            return WORK.get(species);
        }

        @Override
        public Component getTitle() {
            return Component.translatable("item.schleimlabor.slime_" + species.id());
        }

        @Override
        public int getWidth() {
            return 150;
        }

        @Override
        public int getHeight() {
            return 36;
        }

        @Override
        public IDrawable getIcon() {
            return icon;
        }

        @Override
        public void setRecipe(IRecipeLayoutBuilder builder, Work work, IFocusGroup focuses) {
            int inputs = work.items().size() + work.fluids().size();
            int x = 84 - Math.max(1, inputs) * 19;
            for (var ingredient : work.items()) {
                builder.addSlot(RecipeIngredientRole.INPUT, x, 3).setBackground(slot, -1, -1).addItemStacks(List.of(ingredient.getItems()));
                x += 19;
            }
            for (var fluid : work.fluids()) {
                builder.addSlot(RecipeIngredientRole.INPUT, x, 3).setBackground(slot, -1, -1).addIngredients(NeoForgeTypes.FLUID_STACK, List.of(fluid.getFluids()))
                        .setFluidRenderer(Math.max(1, fluid.amount()), false, 16, 16);
                x += 19;
            }
            var out = builder.addSlot(RecipeIngredientRole.OUTPUT, 118, 3).setBackground(slot, -1, -1);
            if (!work.result().isEmpty()) {
                out.addItemStack(work.result());
            } else if (!work.resultFluid().isEmpty()) {
                out.addIngredient(NeoForgeTypes.FLUID_STACK, work.resultFluid()).setFluidRenderer(work.resultFluid().getAmount(), false, 16, 16);
            } else {
                out.addItemStack(new ItemStack(Items.WHEAT));
            }
        }

        @Override
        public void draw(Work work, IRecipeSlotsView slots, GuiGraphics g, double mouseX, double mouseY) {
            arrow.draw(g, 88, 3);
            icon.draw(g, 0, 3);
            String key = work.spreads() ? "garden" : work.manual() ? "manual" : work.keepFluids() ? "kept" : work.bonus() ? "bonus" : "time";
            small(g, Component.translatable("jei.schleimlabor." + key, String.format("%.0f", work.time() / 20.0)), 2, 25, 146);
        }
    }

    private static final class CrossCategory implements IRecipeCategory<Species> {
        private final IDrawable icon;
        private final IDrawable slot;
        private final IDrawable arrow;
        private final IDrawable plus;

        CrossCategory(IGuiHelper gui) {
            icon = gui.createDrawableItemStack(Content.BREEDER.toStack());
            slot = gui.getSlotDrawable();
            arrow = gui.getRecipeArrow();
            plus = gui.getRecipePlusSign();
        }

        @Override
        public RecipeType<Species> getRecipeType() {
            return CROSS;
        }

        @Override
        public Component getTitle() {
            return Component.translatable("jei.schleimlabor.crossing");
        }

        @Override
        public int getWidth() {
            return 150;
        }

        @Override
        public int getHeight() {
            return 36;
        }

        @Nullable
        @Override
        public IDrawable getIcon() {
            return icon;
        }

        @Override
        public void setRecipe(IRecipeLayoutBuilder builder, Species species, IFocusGroup focuses) {
            builder.addSlot(RecipeIngredientRole.INPUT, 3, 3).setBackground(slot, -1, -1).addItemStack(Content.slime(species.mother, Genes.START));
            builder.addSlot(RecipeIngredientRole.INPUT, 40, 3).setBackground(slot, -1, -1).addItemStack(Content.slime(species.father, Genes.START));
            builder.addSlot(RecipeIngredientRole.INPUT, 66, 3).setBackground(slot, -1, -1).addItemStack(Content.GEL.toStack(SlimeMath.CROSS_GEL));
            builder.addSlot(RecipeIngredientRole.OUTPUT, 118, 3).setBackground(slot, -1, -1).addItemStack(Content.slime(species, Genes.START));
        }

        @Override
        public void draw(Species species, IRecipeSlotsView slots, GuiGraphics g, double mouseX, double mouseY) {
            plus.draw(g, 23, 5);
            arrow.draw(g, 88, 3);
            small(g, Component.translatable("jei.schleimlabor.chance", SlimeMath.NEW_SPECIES), 2, 25, 146);
        }
    }
}
