package io.github.stanis360.atomwerk.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.stanis360.atomwerk.Content;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;

/** Spalten: Ein Gegenstand zerfällt immer in dieselben Atome. */
public record SplitRecipe(Ingredient input, Atoms atoms, int time) implements AtomRecipe {
    public static final MapCodec<SplitRecipe> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Ingredient.CODEC_NONEMPTY.fieldOf("input").forGetter(SplitRecipe::input),
            Atoms.CODEC.fieldOf("atoms").forGetter(SplitRecipe::atoms),
            Codec.intRange(1, 100_000).optionalFieldOf("time", 40).forGetter(SplitRecipe::time)
    ).apply(i, SplitRecipe::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, SplitRecipe> STREAM = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC, SplitRecipe::input, Atoms.STREAM.cast(), SplitRecipe::atoms, ByteBufCodecs.VAR_INT, SplitRecipe::time, SplitRecipe::new);

    @Override
    public ItemStack result() {
        return ItemStack.EMPTY;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return Content.SPLIT_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return Content.SPLIT.get();
    }
}
