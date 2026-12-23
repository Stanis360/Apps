package io.github.stanis360.stadtimglas.craft;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.stanis360.stadtimglas.ModContent;
import io.github.stanis360.stadtimglas.logic.CityGrid;
import java.util.List;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.crafting.SizedIngredient;

/** Etwas, das nur eine Stadt herstellen kann, und das erst ab einer bestimmten Stufe. Keine Werkbank kennt diese Rezepte. */
public record CityRecipe(List<SizedIngredient> ingredients, ItemStack result, int tier, int work) implements Recipe<RecipeInput> {
    public static final MapCodec<CityRecipe> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            SizedIngredient.FLAT_CODEC.listOf(1, 12).fieldOf("ingredients").forGetter(CityRecipe::ingredients),
            ItemStack.STRICT_CODEC.fieldOf("result").forGetter(CityRecipe::result),
            Codec.intRange(1, CityGrid.MAX_TIER).optionalFieldOf("tier", 1).forGetter(CityRecipe::tier),
            ExtraCodecs.POSITIVE_INT.optionalFieldOf("work", 100).forGetter(CityRecipe::work)).apply(i, CityRecipe::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, CityRecipe> STREAM_CODEC = StreamCodec.composite(
            SizedIngredient.STREAM_CODEC.apply(ByteBufCodecs.list()), CityRecipe::ingredients,
            ItemStack.STREAM_CODEC, CityRecipe::result,
            ByteBufCodecs.VAR_INT, CityRecipe::tier,
            ByteBufCodecs.VAR_INT, CityRecipe::work,
            CityRecipe::new);

    public static final class Serializer implements RecipeSerializer<CityRecipe> {
        @Override
        public MapCodec<CityRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, CityRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }

    @Override
    public boolean matches(RecipeInput input, Level level) {
        return false;
    }

    @Override
    public ItemStack assemble(RecipeInput input, HolderLookup.Provider registries) {
        return result.copy();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return false;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return result;
    }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        NonNullList<Ingredient> list = NonNullList.create();
        ingredients.forEach(sized -> list.add(sized.ingredient()));
        return list;
    }

    /** Hält das Rezept aus dem Rezeptbuch der Werkbank heraus. */
    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public ItemStack getToastSymbol() {
        return ModContent.CITY.toStack();
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModContent.CITY_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ModContent.CITY_RECIPE.get();
    }
}
