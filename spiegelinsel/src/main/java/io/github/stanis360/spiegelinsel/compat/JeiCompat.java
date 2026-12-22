package io.github.stanis360.spiegelinsel.compat;

import io.github.stanis360.spiegelinsel.ModContent;
import io.github.stanis360.spiegelinsel.Spiegelinsel;
import io.github.stanis360.spiegelinsel.reverse.Kind;
import io.github.stanis360.spiegelinsel.reverse.Reversal;
import io.github.stanis360.spiegelinsel.reverse.ReverseIndex;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/** Zeigt in JEI, was aus einem Gegenstand im Spiegel wird. */
@JeiPlugin
public final class JeiCompat implements IModPlugin {
    private static final RecipeType<Entry> TYPE = RecipeType.create(Spiegelinsel.ID, "umkehren", Entry.class);
    private static final List<Kind> SHOWN = List.of(Kind.TAKE_APART, Kind.UNFORGE, Kind.UNBURN, Kind.BIRTH, Kind.COPY);

    record Entry(Kind kind, ItemStack input, Reversal reversal) {}

    @Override
    public ResourceLocation getPluginUid() {
        return Spiegelinsel.id("jei");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        registration.addRecipeCategories(new Category(registration.getJeiHelpers().getGuiHelper()));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        var level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }
        ReverseIndex index = ReverseIndex.of(level);
        List<Entry> entries = new ArrayList<>();
        for (Kind kind : SHOWN) {
            index.known(kind).stream().sorted(Comparator.comparingInt(BuiltInRegistries.ITEM::getId)).forEach(item -> {
                Reversal reversal = index.find(new ItemStack(item), kind);
                if (reversal != null) {
                    entries.add(new Entry(kind, new ItemStack(item, Math.max(1, reversal.consumed())), reversal));
                }
            });
        }
        registration.addRecipes(TYPE, entries);
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(ModContent.MIRROR.toStack(), TYPE);
    }

    private static final class Category implements IRecipeCategory<Entry> {
        private static final int WIDTH = 160;
        private static final int HEIGHT = 58;
        private static final int COLUMNS = 5;
        private static final int TEXT = 0xFF404040;
        private static final int NOTE = 0xFF6A5A8C;

        private final IDrawable icon;
        private final IDrawable arrow;

        Category(IGuiHelper helper) {
            icon = helper.createDrawableItemStack(ModContent.MIRROR.toStack());
            arrow = helper.getRecipeArrow();
        }

        @Override
        public RecipeType<Entry> getRecipeType() {
            return TYPE;
        }

        @Override
        public Component getTitle() {
            return Component.translatable("jei.spiegelinsel.title");
        }

        @Override
        public IDrawable getIcon() {
            return icon;
        }

        @Override
        public int getWidth() {
            return WIDTH;
        }

        @Override
        public int getHeight() {
            return HEIGHT;
        }

        @Override
        public void setRecipe(IRecipeLayoutBuilder builder, Entry entry, IFocusGroup focuses) {
            builder.addSlot(RecipeIngredientRole.INPUT, 1, 14).setStandardSlotBackground().addItemStack(entry.input);
            builder.addSlot(RecipeIngredientRole.RENDER_ONLY, 1, 38).addItemStack(entry.kind.icon())
                    .addRichTooltipCallback((slot, tooltip) -> tooltip.add(Component.translatable("gui.spiegelinsel.kind.missing", entry.kind.icon().getHoverName())));
            int index = 0;
            for (ItemStack kept : entry.reversal.kept()) {
                output(builder, index++).addItemStack(kept);
            }
            for (Reversal.Part part : entry.reversal.parts()) {
                ItemStack shown = part.item().copyWithCount((int) Math.max(1, Math.round(part.amount())));
                output(builder, index++).addItemStack(shown).addRichTooltipCallback((slot, tooltip) -> tooltip.add(
                        Component.translatable("jei.spiegelinsel.share", number(part.amount())).withStyle(style -> style.withColor(0xB9A6E8))));
            }
        }

        private static IRecipeSlotBuilder output(IRecipeLayoutBuilder builder, int index) {
            return builder.addSlot(RecipeIngredientRole.OUTPUT, 55 + index % COLUMNS * 20, 14 + index / COLUMNS * 20).setStandardSlotBackground();
        }

        @Override
        public void draw(Entry entry, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY) {
            var font = Minecraft.getInstance().font;
            graphics.drawString(font, Component.translatable("gui.spiegelinsel.kind." + entry.kind.key()), 0, 1, TEXT, false);
            arrow.draw(graphics, 25, 14);
            if (entry.reversal.cost() > 0) {
                Component cost = Component.translatable("jei.spiegelinsel.cost", number(entry.reversal.cost()));
                graphics.drawString(font, cost, WIDTH - font.width(cost), 43, NOTE, false);
            }
        }

        private static String number(double value) {
            NumberFormat format = NumberFormat.getInstance(Minecraft.getInstance().getLanguageManager().getJavaLocale());
            format.setMaximumFractionDigits(2);
            return format.format(value);
        }
    }
}
