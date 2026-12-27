package io.github.stanis360.spiegelinsel.reverse;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.stanis360.spiegelinsel.ModContent;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

/** Beute wird wieder zu einem Tier. Liegt als Rezept im Datenpaket, damit ein Modpack eigene ergänzen kann. */
public record LifeRecipe(Ingredient ingredient, int count, ItemStack result) implements Recipe<RecipeInput> {
    private static final MapCodec<LifeRecipe> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Ingredient.CODEC_NONEMPTY.fieldOf("ingredient").forGetter(LifeRecipe::ingredient),
            Codec.intRange(1, 64).fieldOf("count").forGetter(LifeRecipe::count),
            ItemStack.STRICT_CODEC.fieldOf("result").forGetter(LifeRecipe::result)).apply(i, LifeRecipe::new));
    private static final StreamCodec<RegistryFriendlyByteBuf, LifeRecipe> STREAM_CODEC = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC, LifeRecipe::ingredient,
            ByteBufCodecs.VAR_INT, LifeRecipe::count,
            ItemStack.STREAM_CODEC, LifeRecipe::result,
            LifeRecipe::new);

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
        return ModContent.LIFE_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ModContent.LIFE_TYPE.get();
    }

    public static final class Serializer implements RecipeSerializer<LifeRecipe> {
        @Override
        public MapCodec<LifeRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, LifeRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
