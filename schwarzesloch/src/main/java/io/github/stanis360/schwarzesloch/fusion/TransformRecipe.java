package io.github.stanis360.schwarzesloch.fusion;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.stanis360.schwarzesloch.ModContent;
import io.github.stanis360.schwarzesloch.logic.HoleMath;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** Was hineinfällt, wird nicht gefressen, sondern kommt verwandelt als Beute zurück. Liegt als Rezept im Datenpaket. */
public record TransformRecipe(Ingredient ingredient, ItemStack result, int stage, long energy) implements Recipe<SingleRecipeInput> {
    private static final MapCodec<TransformRecipe> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Ingredient.CODEC_NONEMPTY.fieldOf("ingredient").forGetter(TransformRecipe::ingredient),
            ItemStack.STRICT_CODEC.fieldOf("result").forGetter(TransformRecipe::result),
            Codec.intRange(1, HoleMath.MAX_STAGE).fieldOf("stage").forGetter(TransformRecipe::stage),
            Codec.LONG.fieldOf("energy").forGetter(TransformRecipe::energy)).apply(i, TransformRecipe::new));
    private static final StreamCodec<RegistryFriendlyByteBuf, TransformRecipe> STREAM_CODEC = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC, TransformRecipe::ingredient,
            ItemStack.STREAM_CODEC, TransformRecipe::result,
            ByteBufCodecs.VAR_INT, TransformRecipe::stage,
            ByteBufCodecs.VAR_LONG, TransformRecipe::energy,
            TransformRecipe::new);

    @Nullable
    public static TransformRecipe find(Level level, ItemStack stack) {
        for (RecipeHolder<TransformRecipe> holder : level.getRecipeManager().getAllRecipesFor(ModContent.TRANSFORM_TYPE.get())) {
            if (holder.value().ingredient.test(stack)) {
                return holder.value();
            }
        }
        return null;
    }

    @Override
    public boolean matches(SingleRecipeInput input, Level level) {
        return ingredient.test(input.item());
    }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        return NonNullList.of(Ingredient.EMPTY, ingredient);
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

    /** Hält die Rezepte aus dem Rezeptbuch heraus. */
    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModContent.TRANSFORM_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ModContent.TRANSFORM_TYPE.get();
    }

    public static final class Serializer implements RecipeSerializer<TransformRecipe> {
        @Override
        public MapCodec<TransformRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, TransformRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
