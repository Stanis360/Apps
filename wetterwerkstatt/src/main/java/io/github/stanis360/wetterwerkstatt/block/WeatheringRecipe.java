package io.github.stanis360.wetterwerkstatt.block;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.stanis360.wetterwerkstatt.ModContent;
import io.github.stanis360.wetterwerkstatt.logic.Weather;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;

/** Was ein Wetter mit einem Gegenstand macht, der offen in der Wetterschale liegt. */
public record WeatheringRecipe(Ingredient ingredient, Weather weather, ItemStack result, int ticks) implements Recipe<SingleRecipeInput> {
    @Override
    public boolean matches(SingleRecipeInput input, Level level) {
        return ingredient.test(input.item());
    }

    @Override
    public ItemStack assemble(SingleRecipeInput input, HolderLookup.Provider registries) {
        return result.copy();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return result;
    }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        return NonNullList.of(Ingredient.EMPTY, ingredient);
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModContent.WEATHERING_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ModContent.WEATHERING.get();
    }

    public static final class Serializer implements RecipeSerializer<WeatheringRecipe> {
        private static final Codec<Weather> WEATHER = Codec.STRING.comapFlatMap(id -> Weather.byId(id) == null
                ? com.mojang.serialization.DataResult.error(() -> "Unbekanntes Wetter: " + id) : com.mojang.serialization.DataResult.success(Weather.byId(id)), Weather::id);
        private static final MapCodec<WeatheringRecipe> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Ingredient.CODEC_NONEMPTY.fieldOf("ingredient").forGetter(WeatheringRecipe::ingredient),
                WEATHER.fieldOf("weather").forGetter(WeatheringRecipe::weather),
                ItemStack.CODEC.fieldOf("result").forGetter(WeatheringRecipe::result),
                Codec.intRange(1, 1_000_000).optionalFieldOf("ticks", 200).forGetter(WeatheringRecipe::ticks)).apply(i, WeatheringRecipe::new));
        private static final StreamCodec<RegistryFriendlyByteBuf, WeatheringRecipe> STREAM_CODEC = StreamCodec.composite(
                Ingredient.CONTENTS_STREAM_CODEC, WeatheringRecipe::ingredient,
                ByteBufCodecs.STRING_UTF8.map(Weather::byId, Weather::id), WeatheringRecipe::weather,
                ItemStack.STREAM_CODEC, WeatheringRecipe::result,
                ByteBufCodecs.VAR_INT, WeatheringRecipe::ticks, WeatheringRecipe::new);

        @Override
        public MapCodec<WeatheringRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, WeatheringRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
