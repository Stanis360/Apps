package io.github.stanis360.sternengiesserei.cast;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.stanis360.sternengiesserei.Content;
import io.github.stanis360.sternengiesserei.logic.FoundryMath;
import io.github.stanis360.sternengiesserei.logic.Metal;
import io.github.stanis360.sternengiesserei.logic.Shape;
import java.util.List;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.fluids.FluidStack;

/** Mischt im Tiegel mehrere Flüssigkeiten zu einer Legierung. */
public record AlloyRecipe(List<FluidStack> inputs, FluidStack result, int level) implements Recipe<RecipeInput> {
    /** Ob es die Legierung in dieser Welt überhaupt gibt. */
    public boolean useful() {
        return known(result) && inputs.stream().allMatch(AlloyRecipe::known);
    }

    private static boolean known(FluidStack fluid) {
        Metal metal = Content.metal(fluid.getFluid());
        return metal == null || metal == Metal.STARLIGHT || !Casts.result(metal, Shape.INGOT).isEmpty();
    }

    /** Die kleinste Menge, in der sich mischen lässt, als Teiler des Rezepts. */
    public int divisor() {
        int divisor = result.getAmount();
        for (FluidStack input : inputs) {
            for (int rest = input.getAmount(); rest != 0; ) {
                int next = divisor % rest;
                divisor = rest;
                rest = next;
            }
        }
        return divisor;
    }

    @Override
    public boolean matches(RecipeInput input, Level level) {
        return false;
    }

    @Override
    public ItemStack assemble(RecipeInput input, HolderLookup.Provider registries) {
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
        return Content.ALLOYING_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return Content.ALLOYING.get();
    }

    public static final class Serializer implements RecipeSerializer<AlloyRecipe> {
        private static final MapCodec<AlloyRecipe> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                FluidStack.CODEC.listOf(1, 6).fieldOf("inputs").forGetter(AlloyRecipe::inputs),
                FluidStack.CODEC.fieldOf("result").forGetter(AlloyRecipe::result),
                Codec.intRange(1, FoundryMath.MAX_LEVEL).optionalFieldOf("level", 1).forGetter(AlloyRecipe::level)).apply(i, AlloyRecipe::new));
        private static final StreamCodec<RegistryFriendlyByteBuf, AlloyRecipe> STREAM = StreamCodec.composite(
                FluidStack.STREAM_CODEC.apply(ByteBufCodecs.list()), AlloyRecipe::inputs,
                FluidStack.STREAM_CODEC, AlloyRecipe::result,
                ByteBufCodecs.VAR_INT, AlloyRecipe::level, AlloyRecipe::new);

        @Override
        public MapCodec<AlloyRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, AlloyRecipe> streamCodec() {
            return STREAM;
        }
    }
}
