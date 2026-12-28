package io.github.stanis360.wurmloch.compat;

import io.github.stanis360.wurmloch.Kind;
import io.github.stanis360.wurmloch.ModContent;
import io.github.stanis360.wurmloch.Wurmloch;
import io.github.stanis360.wurmloch.block.EternalWormhole;
import io.github.stanis360.wurmloch.client.MachineScreen;
import io.github.stanis360.wurmloch.client.Numbers;
import io.github.stanis360.wurmloch.data.Goods;
import io.github.stanis360.wurmloch.data.PressRecipe;
import io.github.stanis360.wurmloch.data.Temperature;
import io.github.stanis360.wurmloch.data.Trade;
import io.github.stanis360.wurmloch.data.Worlds;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.handlers.IGhostIngredientHandler;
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
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Zeigt Presse und Fundorte in JEI. Beim Ewigen Wurmloch lassen sich Wünsche aus JEI hineinziehen. */
@JeiPlugin
public final class JeiSupport implements IModPlugin {
    private static final RecipeType<PressRecipe> PRESSING = RecipeType.create(Wurmloch.ID, "pressing", PressRecipe.class);
    private static final RecipeType<PressRecipe> PROCESSING = RecipeType.create(Wurmloch.ID, "processing", PressRecipe.class);
    private static final RecipeType<PressRecipe> CHEMISTRY = RecipeType.create(Wurmloch.ID, "chemistry", PressRecipe.class);
    private static final RecipeType<Source> SOURCE = RecipeType.create(Wurmloch.ID, "source", Source.class);

    /** Eine Quelle: diese Maschine macht aus in (darf leer sein) das hier. */
    public record Source(Kind kind, ItemStack in, ItemStack out, Component note) {}

    @Override
    public ResourceLocation getPluginUid() {
        return Wurmloch.id("jei");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        IGuiHelper gui = registration.getJeiHelpers().getGuiHelper();
        registration.addRecipeCategories(new Pressing(gui, PRESSING, "jei.wurmloch.pressing", Kind.SPACE_PRESS), new Pressing(gui, PROCESSING, "jei.wurmloch.processing", Kind.PROCESSOR_FACTORY),
                new Pressing(gui, CHEMISTRY, "jei.wurmloch.chemistry", Kind.CHEMISTRY_FACTORY), new Sources(gui));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        registration.addRecipes(PRESSING, PressRecipe.of(Minecraft.getInstance().level, Kind.SPACE_PRESS).toList());
        registration.addRecipes(PROCESSING, PressRecipe.of(Minecraft.getInstance().level, Kind.PROCESSOR_FACTORY).toList());
        registration.addRecipes(CHEMISTRY, PressRecipe.of(Minecraft.getInstance().level, Kind.CHEMISTRY_FACTORY).toList());
        registration.addRecipes(SOURCE, sources());
    }

    private static List<Source> sources() {
        List<Source> list = new ArrayList<>();
        for (Worlds.Tiny shelf : Worlds.Tiny.values()) {
            int total = shelf.finds.stream().mapToInt(Worlds.Find::weight).sum();
            Component name = Component.translatable("option.wurmloch.tiny." + shelf.name().toLowerCase(java.util.Locale.ROOT));
            shelf.finds.forEach(f -> list.add(new Source(Kind.TINY_HOLE, ItemStack.EMPTY, f.goods().stack(),
                    name.copy().append(": ").append(Component.translatable("jei.wurmloch.chance", percent((float) f.weight() / total))))));
        }
        for (var item : ModContent.LENSES) {
            Worlds.Lens lens = item.get().lens;
            lens.available().forEach(f -> list.add(new Source(Kind.EXCAVATOR, item.toStack(), f.goods().stack(),
                    Component.translatable("jei.wurmloch.depth", percent(lens.chance(f, 0)), percent(lens.chance(f, 3))))));
        }
        list.add(new Source(Kind.ETERNAL_WORMHOLE, ItemStack.EMPTY, ModContent.ETERNITY.toStack(), Component.translatable("jei.wurmloch.eternity")));
        List<Goods> fall = Worlds.fall();
        for (int i = 0; i < fall.size(); i++) {
            list.add(new Source(Kind.ENDLESS_FALL, new ItemStack(Items.COBBLESTONE), fall.get(i).stack(), Component.translatable("option.wurmloch.rounds", i + 1)
                    .append(", ").append(Component.translatable("jei.wurmloch.tier", Worlds.fallTier(i + 1)))));
        }
        Trade.offers().forEach(o -> list.add(new Source(Kind.TRADE_GATE, ItemStack.EMPTY, o.goods().stack(), Component.translatable("option.wurmloch.price", o.price())
                .append(", ").append(Component.translatable("jei.wurmloch.tier", o.tier())))));
        Temperature.HOT.forEach((item, t) -> list.add(new Source(Kind.GRADIENT_TURBINE, new ItemStack(item), ItemStack.EMPTY, Component.translatable("jei.wurmloch.heat", t.strength()))));
        Temperature.COLD.forEach((item, t) -> list.add(new Source(Kind.GRADIENT_TURBINE, new ItemStack(item), ItemStack.EMPTY, Component.translatable("jei.wurmloch.cold", t.strength()))));
        return list;
    }

    private static String percent(float share) {
        return String.format(share < 0.01f ? "%.2f" : "%.0f", share * 100);
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(ModContent.MACHINES.get(Kind.SPACE_PRESS), PRESSING);
        registration.addRecipeCatalyst(ModContent.MACHINES.get(Kind.PROCESSOR_FACTORY), PROCESSING);
        registration.addRecipeCatalyst(ModContent.MACHINES.get(Kind.CHEMISTRY_FACTORY), CHEMISTRY);
        registration.addRecipeCatalyst(ModContent.MACHINES.get(Kind.GIANT_SMELTER), RecipeTypes.SMELTING);
        registration.addRecipeCatalyst(ModContent.MACHINES.get(Kind.WORLD_EXCAVATOR), SOURCE);
        for (Kind kind : List.of(Kind.TINY_HOLE, Kind.EXCAVATOR, Kind.ENDLESS_FALL, Kind.TRADE_GATE, Kind.GRADIENT_TURBINE)) {
            registration.addRecipeCatalyst(ModContent.MACHINES.get(kind), SOURCE);
        }
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        registration.addGhostIngredientHandler(MachineScreen.class, new IGhostIngredientHandler<>() {
            @Override
            public <I> List<Target<I>> getTargetsTyped(MachineScreen screen, ITypedIngredient<I> ingredient, boolean start) {
                if (!(screen.machine() instanceof EternalWormhole hole) || !hole.isOpen() || ingredient.getItemStack().isEmpty()) {
                    return List.of();
                }
                return List.of(new Target<>() {
                    @Override
                    public Rect2i getArea() {
                        return screen.wishOnScreen();
                    }

                    @Override
                    public void accept(I dropped) {
                        screen.wish((ItemStack) dropped);
                    }
                });
            }

            @Override
            public void onComplete() {}
        });
    }

    private abstract static class Category<T> implements IRecipeCategory<T> {
        private final RecipeType<T> type;
        private final Component title;
        private final IDrawable icon;
        private final int height;

        Category(RecipeType<T> type, String title, IDrawable icon, int height) {
            this.type = type;
            this.title = Component.translatable(title);
            this.icon = icon;
            this.height = height;
        }

        @Override
        public RecipeType<T> getRecipeType() {
            return type;
        }

        @Override
        public Component getTitle() {
            return title;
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
            return height;
        }

        @Override
        public void getTooltip(ITooltipBuilder tooltip, T recipe, IRecipeSlotsView slots, double mouseX, double mouseY) {}

        static void text(GuiGraphics g, Component text, int x, int y, int width) {
            var font = Minecraft.getInstance().font;
            float scale = Math.min(1, (float) width / Math.max(1, font.width(text)));
            g.pose().pushPose();
            g.pose().translate(x, y, 0);
            g.pose().scale(scale, scale, 1);
            g.drawString(font, text, 0, 0, 0xFF404040, false);
            g.pose().popPose();
        }
    }

    private static final class Pressing extends Category<PressRecipe> {
        Pressing(IGuiHelper gui, RecipeType<PressRecipe> type, String title, Kind machine) {
            super(type, title, gui.createDrawableItemLike(ModContent.MACHINES.get(machine)), 68);
        }

        @Override
        public void setRecipe(IRecipeLayoutBuilder builder, PressRecipe recipe, IFocusGroup focuses) {
            for (int i = 0; i < recipe.ingredients().size(); i++) {
                builder.addSlot(RecipeIngredientRole.INPUT, 1 + i % 3 * 18, 1 + i / 3 * 18).setStandardSlotBackground()
                        .addItemStacks(Arrays.asList(recipe.ingredients().get(i).getItems()));
            }
            builder.addSlot(RecipeIngredientRole.OUTPUT, 120, 19).setOutputSlotBackground().addItemStack(recipe.result().copyWithCount(recipe.yield(recipe.tier())));
        }

        @Override
        public void draw(PressRecipe recipe, IRecipeSlotsView slots, GuiGraphics g, double mouseX, double mouseY) {
            text(g, Component.literal(">"), 84, 23, 20);
            Component tier = Component.translatable("jei.wurmloch.tier", recipe.tier());
            text(g, recipe.grows() ? Component.translatable("jei.wurmloch.grows", recipe.yield(recipe.tier()), recipe.yield(Kind.MAX_TIER)) : recipe.machine().isFactory() ? tier : tier.copy().append(", " + Numbers.format(recipe.energy()) + " FE"), 1, 58, 148);
        }
    }

    private static final class Sources extends Category<Source> {
        Sources(IGuiHelper gui) {
            super(SOURCE, "jei.wurmloch.source", gui.createDrawableItemLike(ModContent.SHARD), 34);
        }

        @Override
        public void setRecipe(IRecipeLayoutBuilder builder, Source source, IFocusGroup focuses) {
            builder.addSlot(RecipeIngredientRole.CATALYST, 30, 1).addItemStack(ModContent.MACHINES.get(source.kind).toStack());
            if (!source.in.isEmpty()) {
                builder.addSlot(RecipeIngredientRole.INPUT, 1, 1).setStandardSlotBackground().addItemStack(source.in);
            }
            if (!source.out.isEmpty()) {
                builder.addSlot(RecipeIngredientRole.OUTPUT, 70, 1).setStandardSlotBackground().addItemStack(source.out);
            }
        }

        @Override
        public void draw(Source source, IRecipeSlotsView slots, GuiGraphics g, double mouseX, double mouseY) {
            text(g, Component.literal(">"), 54, 5, 20);
            text(g, source.note, 1, 24, 148);
        }
    }
}
