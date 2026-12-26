package io.github.stanis360.sternengiesserei.cast;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.stanis360.sternengiesserei.Content;
import io.github.stanis360.sternengiesserei.logic.FoundryMath;
import net.minecraft.core.HolderLookup;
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
import net.neoforged.neoforge.fluids.FluidStack;

/** Schmilzt etwas, das nicht über die Tags für Metalle läuft, etwa Leuchtsteinstaub zu Sternenlicht. {@code ore} heißt: Der Tiegel holt mehr heraus. */
public record MeltRecipe(Ingredient ingredient, FluidStack result, int level, boolean ore) implements Recipe<SingleRecipeInput> {
    @Override
    public boolean matches(SingleRecipeInput input, Level level) {
        return ingredient.test(input.item());
    }

    @Override
    public ItemStack assemble(SingleRecipeInput input, HolderLookup.Provider registries) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return Content.MELTING_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return Content.MELTING.get();
    }

    public static final class Serializer implements RecipeSerializer<MeltRecipe> {
        private static final MapCodec<MeltRecipe> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Ingredient.CODEC_NONEMPTY.fieldOf("ingredient").forGetter(MeltRecipe::ingredient),
                FluidStack.CODEC.fieldOf("result").forGetter(MeltRecipe::result),
                Codec.intRange(1, FoundryMath.MAX_LEVEL).optionalFieldOf("level", 1).forGetter(MeltRecipe::level),
                Codec.BOOL.optionalFieldOf("ore", false).forGetter(MeltRecipe::ore)).apply(i, MeltRecipe::new));
        private static final StreamCodec<RegistryFriendlyByteBuf, MeltRecipe> STREAM = StreamCodec.composite(
                Ingredient.CONTENTS_STREAM_CODEC, MeltRecipe::ingredient,
                FluidStack.STREAM_CODEC, MeltRecipe::result,
                ByteBufCodecs.VAR_INT, MeltRecipe::level,
                ByteBufCodecs.BOOL, MeltRecipe::ore, MeltRecipe::new);

        @Override
        public MapCodec<MeltRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, MeltRecipe> streamCodec() {
            return STREAM;
        }
    }
}
