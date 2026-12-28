package io.github.stanis360.lebendeswerk.compat;

import io.github.stanis360.lebendeswerk.Content;
import io.github.stanis360.lebendeswerk.Lebendeswerk;
import io.github.stanis360.lebendeswerk.client.WorkScreen;
import io.github.stanis360.lebendeswerk.logic.Organ;
import io.github.stanis360.lebendeswerk.work.Juices;
import io.github.stanis360.lebendeswerk.work.Metabolism;
import io.github.stanis360.lebendeswerk.work.Way;
import io.github.stanis360.lebendeswerk.work.Ways;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.handlers.IGuiContainerHandler;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.ingredients.ITypedIngredient;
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
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/** Eine Rezeptseite je Organ. Nachbarn, die es dafür braucht, stehen mit im Bild. */
@JeiPlugin
public final class JeiCompat implements IModPlugin {
    private static final Map<Organ, RecipeType<Way>> TYPES = new EnumMap<>(Organ.class);

    static {
        for (Organ organ : Organ.values()) {
            if (organ.works) {
                TYPES.put(organ, RecipeType.create(Lebendeswerk.ID, organ.id(), Way.class));
            }
        }
    }

    @Override
    public ResourceLocation getPluginUid() {
        return Lebendeswerk.id("jei");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        IGuiHelper gui = registration.getJeiHelpers().getGuiHelper();
        TYPES.forEach((organ, type) -> registration.addRecipeCategories(new Category(gui, organ, type)));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        Ways ways = Ways.of(Minecraft.getInstance().level);
        TYPES.forEach((organ, type) -> {
            List<Way> list = new ArrayList<>();
            for (Ways.Program program : ways.programs(organ)) {
                // Alles aus dem Ofen zeigt JEI schon auf der Seite des Ofens.
                if (!program.id.equals(Ways.SMELT)) {
                    list.addAll(program.ways);
                }
            }
            registration.addRecipes(type, list);
        });
        registration.addIngredientInfo(new ItemStack(Content.NEST_ITEM.get()), VanillaTypes.ITEM_STACK, Component.translatable("jei.lebendeswerk.nest"));
        Content.ORGANS.forEach((organ, item) -> registration.addIngredientInfo(new ItemStack(item.get()), VanillaTypes.ITEM_STACK,
                Component.translatable("organ.lebendeswerk." + organ.id() + ".does"), Component.translatable("organ.lebendeswerk." + organ.id() + ".near")));
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        TYPES.forEach((organ, type) -> registration.addRecipeCatalyst(new ItemStack(Content.ORGANS.get(organ).get()), type));
        registration.addRecipeCatalyst(new ItemStack(Content.ORGANS.get(Organ.EMBER).get()), RecipeTypes.SMELTING);
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        var ingredients = registration.getJeiHelpers().getIngredientManager();
        registration.addGuiContainerHandler(WorkScreen.class, new IGuiContainerHandler<>() {
            @Override
            public Optional<IClickableIngredient<?>> getClickableIngredientUnderMouse(WorkScreen screen, double x, double y) {
                ItemStack stack = screen.stockUnderMouse(x, y);
                return stack == null ? Optional.empty()
                        : ingredients.createTypedIngredient(VanillaTypes.ITEM_STACK, stack.copy()).map(i -> new UnderMouse(i, new Rect2i((int) x - 2, (int) y - 2, 4, 4)));
            }
        });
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

    private static final class Category implements IRecipeCategory<Way> {
        private static final int WIDTH = 156;
        private static final int ARROW = 80;
        private static final int OUT = 110;

        private final Organ organ;
        private final RecipeType<Way> type;
        private final IDrawable icon;
        private final IDrawable arrow;

        Category(IGuiHelper gui, Organ organ, RecipeType<Way> type) {
            this.organ = organ;
            this.type = type;
            this.icon = gui.createDrawableItemStack(new ItemStack(Content.ORGANS.get(organ).get()));
            this.arrow = gui.getRecipeArrow();
        }

        @Override
        public RecipeType<Way> getRecipeType() {
            return type;
        }

        @Override
        public Component getTitle() {
            return Component.translatable("item.lebendeswerk." + organ.id());
        }

        @Override
        public int getWidth() {
            return WIDTH;
        }

        @Override
        public int getHeight() {
            return 52;
        }

        @Override
        public IDrawable getIcon() {
            return icon;
        }

        @Override
        public void setRecipe(IRecipeLayoutBuilder layout, Way way, IFocusGroup focuses) {
            int x = 3;
            for (Way.Need need : way.items()) {
                layout.addInputSlot(x, 4).setStandardSlotBackground()
                        .addItemStacks(Arrays.stream(need.ingredient().getItems()).map(s -> s.copyWithCount(need.count())).toList());
                x += 19;
            }
            x = OUT;
            for (ItemStack made : way.makes()) {
                layout.addOutputSlot(x, 4).setStandardSlotBackground().addItemStack(made);
                x += 19;
            }
            x = 3;
            for (Organ near : way.near()) {
                layout.addSlot(RecipeIngredientRole.CATALYST, x, 33).setStandardSlotBackground().addItemLike(Content.ORGANS.get(near).get());
                x += 19;
            }
        }

        private static void juice(GuiGraphics g, String juice, int amount, int x) {
            g.fill(x - 1, 3, x + 17, 21, 0xFF373737);
            g.fill(x, 4, x + 16, 20, 0xFF000000 | Juices.color(juice));
            g.fill(x + 1, 5, x + 4, 19, 0x50FFFFFF);
            String text = Integer.toString(amount);
            var font = Minecraft.getInstance().font;
            g.pose().pushPose();
            g.pose().translate(x + 16.5f, 21, 0);
            g.pose().scale(0.6f, 0.6f, 1);
            g.drawString(font, text, -font.width(text), -8, 0xFFFFFFFF, true);
            g.pose().popPose();
        }

        @Override
        public void draw(Way way, IRecipeSlotsView slots, GuiGraphics g, double mouseX, double mouseY) {
            arrow.draw(g, ARROW, 4);
            int x = 3 + way.items().size() * 19;
            for (var drink : way.drinks().entrySet()) {
                juice(g, drink.getKey(), drink.getValue(), x);
                x += 19;
            }
            x = OUT + way.makes().size() * 19;
            for (var made : way.juices().entrySet()) {
                juice(g, made.getKey(), made.getValue(), x);
                x += 19;
            }
            var font = Minecraft.getInstance().font;
            Component cost = Component.translatable("jei.lebendeswerk.fe", Math.round(Metabolism.cost(way)));
            g.drawString(font, cost, WIDTH - 3 - font.width(cost), 42, 0xFF8A6A58, false);
            if (!way.near().isEmpty()) {
                g.drawString(font, Component.translatable("jei.lebendeswerk.near"), 3, 23, 0xFF8A4A30, false);
            }
            if (!way.auto()) {
                Component off = Component.translatable("jei.lebendeswerk.off");
                g.drawString(font, off, WIDTH - 3 - font.width(off), 32, 0xFF8A6A58, false);
            }
        }

        @Override
        public void getTooltip(ITooltipBuilder tooltip, Way way, IRecipeSlotsView slots, double mouseX, double mouseY) {
            if (mouseY < 3 || mouseY > 21) {
                return;
            }
            int x = 3 + way.items().size() * 19;
            for (String juice : way.drinks().keySet()) {
                if (mouseX >= x && mouseX < x + 17) {
                    tooltip.add(Juices.name(juice));
                }
                x += 19;
            }
            x = OUT + way.makes().size() * 19;
            for (String juice : way.juices().keySet()) {
                if (mouseX >= x && mouseX < x + 17) {
                    tooltip.add(Juices.name(juice));
                }
                x += 19;
            }
        }
    }
}
