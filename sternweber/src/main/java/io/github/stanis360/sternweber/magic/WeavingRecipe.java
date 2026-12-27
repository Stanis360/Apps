package io.github.stanis360.sternweber.magic;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.stanis360.sternweber.ModContent;
import io.github.stanis360.sternweber.logic.StarColor;
import java.util.Arrays;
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

/**
 * Eine Verwandlung im Ring der passenden Farbe.
 *
 * @param effort so viele Arbeitsschritte kostet einmal Verwandeln, damit Wertvolles auch bei hohem Tempo langsam entsteht
 */
public record WeavingRecipe(StarColor color, Ingredient ingredient, int count, ItemStack result, int level, int effort)
        implements Recipe<WeavingRecipe.Input> {
    public record Input(ItemStack stack, StarColor color, int level) implements RecipeInput {
        @Override
        public ItemStack getItem(int slot) {
            return stack;
        }

        @Override
        public int size() {
            return 1;
        }
    }

    /** Die Menge prüft der Webstuhl selbst, damit ein halbvoller Stapel warten kann. */
    @Override
    public boolean matches(Input input, Level world) {
        return input.color == color && input.level >= level && ingredient.test(input.stack);
    }

    @Override
    public ItemStack assemble(Input input, HolderLookup.Provider registries) {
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
        return ModContent.WEAVING_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ModContent.WEAVING.get();
    }

    public static final class Serializer implements RecipeSerializer<WeavingRecipe> {
        private static final Codec<StarColor> COLOR = Codec.STRING.comapFlatMap(
                name -> Arrays.stream(StarColor.values()).filter(c -> c.id().equals(name)).findAny().map(DataResult::success)
                        .orElseGet(() -> DataResult.error(() -> "Unbekannte Sternfarbe: " + name)),
                StarColor::id);
        private static final MapCodec<WeavingRecipe> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                COLOR.fieldOf("color").forGetter(WeavingRecipe::color),
                Ingredient.CODEC_NONEMPTY.fieldOf("ingredient").forGetter(WeavingRecipe::ingredient),
                ExtraCodecs.intRange(1, 64).optionalFieldOf("count", 1).forGetter(WeavingRecipe::count),
                ItemStack.STRICT_CODEC.fieldOf("result").forGetter(WeavingRecipe::result),
                ExtraCodecs.POSITIVE_INT.optionalFieldOf("level", 1).forGetter(WeavingRecipe::level),
                ExtraCodecs.POSITIVE_INT.optionalFieldOf("effort", 1).forGetter(WeavingRecipe::effort)).apply(i, WeavingRecipe::new));
        private static final StreamCodec<RegistryFriendlyByteBuf, WeavingRecipe> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT.map(StarColor::byIndex, StarColor::ordinal), WeavingRecipe::color,
                Ingredient.CONTENTS_STREAM_CODEC, WeavingRecipe::ingredient,
                ByteBufCodecs.VAR_INT, WeavingRecipe::count,
                ItemStack.STREAM_CODEC, WeavingRecipe::result,
                ByteBufCodecs.VAR_INT, WeavingRecipe::level,
                ByteBufCodecs.VAR_INT, WeavingRecipe::effort,
                WeavingRecipe::new);

        @Override
        public MapCodec<WeavingRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, WeavingRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
