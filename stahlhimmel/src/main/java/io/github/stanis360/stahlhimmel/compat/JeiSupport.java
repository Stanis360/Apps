package io.github.stanis360.stahlhimmel.compat;

import io.github.stanis360.stahlhimmel.Kind;
import io.github.stanis360.stahlhimmel.ModContent;
import io.github.stanis360.stahlhimmel.Stahlhimmel;
import io.github.stanis360.stahlhimmel.client.MachineScreen;
import io.github.stanis360.stahlhimmel.data.ProcessRecipe;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.handlers.IGuiClickableArea;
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
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.fluids.FluidStack;

/** Eine Seite in JEI je Maschine. Ein Klick auf den Fortschritt im Menü öffnet sie. */
@JeiPlugin
public final class JeiSupport implements IModPlugin {
    private static final Map<Kind, RecipeType<ProcessRecipe>> TYPES = new EnumMap<>(Kind.class);

    static {
        for (Kind kind : Kind.values()) {
            if (kind.power == Kind.Power.USES && kind != Kind.WORLD_MACHINE) {
                TYPES.put(kind, RecipeType.create(Stahlhimmel.ID, kind.id(), ProcessRecipe.class));
            }
        }
    }

    @Override
    public ResourceLocation getPluginUid() {
        return Stahlhimmel.id("jei");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        IGuiHelper gui = registration.getJeiHelpers().getGuiHelper();
        TYPES.forEach((kind, type) -> registration.addRecipeCategories(new Category(gui, kind, type)));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        List<ProcessRecipe> all = Minecraft.getInstance().level.getRecipeManager().getAllRecipesFor(ModContent.PROCESS.get()).stream().map(RecipeHolder::value).toList();
        TYPES.forEach((kind, type) -> registration.addRecipes(type, all.stream().filter(r -> r.machine() == kind).toList()));
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        for (Kind kind : Kind.values()) {
            TYPES.forEach((other, type) -> {
                if (kind.handles(other)) {
                    registration.addRecipeCatalyst(ModContent.MACHINES.get(kind), type);
                }
            });
        }
        registration.addRecipeCatalyst(ModContent.MACHINES.get(Kind.FURNACE), RecipeTypes.SMELTING);
        registration.addRecipeCatalyst(ModContent.MACHINES.get(Kind.ARC_FURNACE), RecipeTypes.SMELTING);
        registration.addRecipeCatalyst(ModContent.MACHINES.get(Kind.STEAM_TURBINE), RecipeTypes.FUELING);
        registration.addRecipeCatalyst(ModContent.MACHINES.get(Kind.GAS_ENGINE), RecipeTypes.COMPOSTING);
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        registration.addGuiContainerHandler(MachineScreen.class, new IGuiContainerHandler<>() {
            @Override
            public java.util.Collection<IGuiClickableArea> getGuiClickableAreas(MachineScreen screen, double mouseX, double mouseY) {
                Rect2i r = screen.arrowArea();
                RecipeType<?>[] types = Arrays.stream(Kind.values()).filter(k -> screen.machine().kind.handles(k) && TYPES.containsKey(k)).map(TYPES::get).toArray(RecipeType<?>[]::new);
                return r == null || types.length == 0 ? List.of() : List.of(IGuiClickableArea.createBasic(r.getX(), r.getY() - 4, r.getWidth(), r.getHeight() + 8, types));
            }
        });
    }

    private static final class Category implements IRecipeCategory<ProcessRecipe> {
        private static final int WIDTH = 168;
        private final Kind kind;
        private final RecipeType<ProcessRecipe> type;
        private final IDrawable icon;
        private final IDrawable slot;
        private final IDrawable arrow;

        Category(IGuiHelper gui, Kind kind, RecipeType<ProcessRecipe> type) {
            this.kind = kind;
            this.type = type;
            icon = gui.createDrawableItemStack(ModContent.MACHINES.get(kind).toStack());
            slot = gui.getSlotDrawable();
            arrow = gui.getRecipeArrow();
        }

        @Override
        public RecipeType<ProcessRecipe> getRecipeType() {
            return type;
        }

        @Override
        public Component getTitle() {
            return ModContent.MACHINES.get(kind).get().getName();
        }

        @Override
        public int getWidth() {
            return WIDTH;
        }

        @Override
        public int getHeight() {
            return 68;
        }

        @Override
        public IDrawable getIcon() {
            return icon;
        }

        @Override
        public void setRecipe(IRecipeLayoutBuilder layout, ProcessRecipe recipe, IFocusGroup focuses) {
            int n = 0;
            if (!recipe.tool().isEmpty()) {
                layout.addSlot(RecipeIngredientRole.CATALYST, x(n), y(n++)).setBackground(slot, -1, -1).addIngredients(recipe.tool());
            }
            for (var item : recipe.items()) {
                layout.addSlot(RecipeIngredientRole.INPUT, x(n), y(n++)).setBackground(slot, -1, -1).addItemStacks(List.of(item.getItems()));
            }
            for (var fluid : recipe.fluids()) {
                layout.addSlot(RecipeIngredientRole.INPUT, x(n), y(n++)).setBackground(slot, -1, -1).setFluidRenderer(fluid.amount(), false, 16, 16)
                        .addIngredients(NeoForgeTypes.FLUID_STACK, List.of(fluid.getFluids()));
            }
            int out = 0;
            for (ItemStack stack : recipe.results()) {
                layout.addSlot(RecipeIngredientRole.OUTPUT, 95 + x(out), y(out++)).setBackground(slot, -1, -1).addIngredient(VanillaTypes.ITEM_STACK, stack);
            }
            for (FluidStack fluid : recipe.fluidResults()) {
                layout.addSlot(RecipeIngredientRole.OUTPUT, 95 + x(out), y(out++)).setBackground(slot, -1, -1).setFluidRenderer(fluid.getAmount(), false, 16, 16)
                        .addIngredient(NeoForgeTypes.FLUID_STACK, fluid);
            }
        }

        private static int x(int i) {
            return 3 + i % 4 * 18;
        }

        private static int y(int i) {
            return 3 + i / 4 * 18;
        }

        @Override
        public void draw(ProcessRecipe recipe, IRecipeSlotsView slots, GuiGraphics g, double mouseX, double mouseY) {
            arrow.draw(g, 74, 12);
            var font = Minecraft.getInstance().font;
            if (kind == Kind.FURNACE && recipe.items().size() > 1) {
                g.drawString(font, Component.translatable("jei.stahlhimmel.pick"), 2, 47, 0xFFE8E0D0, true);
            }
            g.drawString(font, Component.translatable("jei.stahlhimmel.needs", Component.translatable("tier.stahlhimmel." + recipe.tier())), 2, 59, 0xFFE0B44C, true);
            Component time = Component.translatable("jei.stahlhimmel.time", String.format("%.1f", Kind.time(recipe.time(), recipe.tier(), recipe.tier()) / 20.0));
            g.drawString(font, time, WIDTH - 2 - font.width(time), 59, 0xFFC8C8C8, true);
        }
    }
}
