package io.github.stanis360.wetterwerkstatt.compat;

import io.github.stanis360.wetterwerkstatt.ModContent;
import io.github.stanis360.wetterwerkstatt.Wetterwerkstatt;
import io.github.stanis360.wetterwerkstatt.block.WeatheringRecipe;
import io.github.stanis360.wetterwerkstatt.item.BottleItem;
import io.github.stanis360.wetterwerkstatt.logic.Weather;
import io.github.stanis360.wetterwerkstatt.logic.WeatherMath;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.ingredients.subtypes.ISubtypeInterpreter;
import mezz.jei.api.ingredients.subtypes.UidContext;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.ISubtypeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;

/** Zeigt in JEI, wie man jedes Wetter fängt oder mischt und was es in der Schale verwandelt. */
@JeiPlugin
public final class JeiCompat implements IModPlugin {
    /** Eine Zeile: Zutaten links, Ergebnis rechts, darunter ein Hinweis. */
    record Entry(List<Ingredient> inputs, ItemStack output, Component note) {}

    private static final RecipeType<Entry> CATCHING = RecipeType.create(Wetterwerkstatt.ID, "catching", Entry.class);
    private static final RecipeType<Entry> MIXING = RecipeType.create(Wetterwerkstatt.ID, "mixing", Entry.class);
    private static final RecipeType<Entry> WEATHERING = RecipeType.create(Wetterwerkstatt.ID, "weathering", Entry.class);

    @Override
    public ResourceLocation getPluginUid() {
        return Wetterwerkstatt.id("jei");
    }

    @Override
    public void registerItemSubtypes(ISubtypeRegistration registration) {
        ISubtypeInterpreter<ItemStack> grade = new ISubtypeInterpreter<>() {
            @Override
            public Object getSubtypeData(ItemStack stack, UidContext context) {
                return BottleItem.grade(stack);
            }

            @Override
            public String getLegacyStringSubtypeInfo(ItemStack stack, UidContext context) {
                return String.valueOf(BottleItem.grade(stack));
            }
        };
        ModContent.BOTTLES.values().forEach(bottle -> registration.registerSubtypeInterpreter(bottle.get(), grade));
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        var gui = registration.getJeiHelpers().getGuiHelper();
        registration.addRecipeCategories(new RowCategory(gui, CATCHING, ModContent.CATCHER.toStack()),
                new RowCategory(gui, MIXING, ModContent.MIXER.toStack()), new RowCategory(gui, WEATHERING, ModContent.TRAY.toStack()));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        if (Minecraft.getInstance().level == null) {
            return;
        }
        registration.addRecipes(CATCHING, Weather.BASICS.stream().map(w -> new Entry(List.of(Ingredient.of(Items.GLASS_BOTTLE)), BottleItem.stack(w, 1),
                Component.translatable("weather.wetterwerkstatt." + w.id() + ".catch"))).toList());
        registration.addRecipes(MIXING, mixing());
        registration.addRecipes(WEATHERING, Minecraft.getInstance().level.getRecipeManager().getAllRecipesFor(ModContent.WEATHERING.get()).stream()
                .map(r -> weathering(r.value())).toList());
    }

    private static List<Entry> mixing() {
        List<Entry> entries = new ArrayList<>();
        for (Weather weather : Weather.ALL) {
            if (weather.first() != null) {
                entries.add(mix(weather.tier() == 2 ? ModContent.STIR_MIX : ModContent.STIR_MASTER, BottleItem.stack(weather, 1), WeatherMath.mixTicks(weather.tier()),
                        BottleItem.stack(weather.first(), 1), BottleItem.stack(weather.second(), 1)));
            }
        }
        for (int grade = 2; grade <= WeatherMath.MAX_GRADE; grade++) {
            for (Weather weather : Weather.ALL) {
                ItemStack half = BottleItem.stack(weather, grade - 1);
                entries.add(mix(grade == 2 ? ModContent.STIR_GRADE_2 : ModContent.STIR_GRADE_3, BottleItem.stack(weather, grade), WeatherMath.mixTicks(grade), half, half));
            }
        }
        return entries;
    }

    private static Entry mix(TagKey<Item> stir, ItemStack output, int ticks, ItemStack... bottles) {
        List<Ingredient> inputs = new ArrayList<>();
        Arrays.stream(bottles).map(Ingredient::of).forEach(inputs::add);
        inputs.add(Ingredient.of(stir));
        return new Entry(inputs, output, Component.translatable("jei.wetterwerkstatt.seconds", ticks / 20));
    }

    private static Entry weathering(WeatheringRecipe recipe) {
        return new Entry(List.of(recipe.ingredient(), Ingredient.of(BottleItem.stack(recipe.weather(), 1))), recipe.result(),
                Component.translatable("jei.wetterwerkstatt.under", BottleItem.title(recipe.weather(), 1), recipe.ticks() / 20));
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(ModContent.CATCHER.toStack(), CATCHING);
        registration.addRecipeCatalyst(ModContent.MIXER.toStack(), MIXING);
        registration.addRecipeCatalyst(ModContent.TRAY.toStack(), WEATHERING);
    }
}
