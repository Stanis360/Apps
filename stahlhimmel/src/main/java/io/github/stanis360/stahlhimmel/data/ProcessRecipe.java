package io.github.stanis360.stahlhimmel.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.stanis360.stahlhimmel.Kind;
import io.github.stanis360.stahlhimmel.ModContent;
import java.util.List;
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
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;
import net.neoforged.neoforge.items.ItemStackHandler;

/** Ein Arbeitsgang einer Maschine. tool bleibt in der Maschine liegen, zum Beispiel der Bohrkopf. */
public record ProcessRecipe(Kind machine, Ingredient tool, List<SizedIngredient> items, List<SizedFluidIngredient> fluids, List<ItemStack> results,
                            List<FluidStack> fluidResults, int time, int tier) implements Recipe<RecipeInput> {

    /** Wie oft die Zutaten reichen. Bei gleichen Zutaten in mehreren Fächern zählen alle zusammen. */
    public int times(List<ItemStack> stacks, List<FluidStack> tanks) {
        int times = Integer.MAX_VALUE;
        for (SizedIngredient need : items) {
            long there = 0;
            for (ItemStack stack : stacks) {
                if (need.ingredient().test(stack)) {
                    there += stack.getCount();
                }
            }
            times = (int) Math.min(times, there / need.count());
        }
        for (SizedFluidIngredient need : fluids) {
            long there = 0;
            for (FluidStack fluid : tanks) {
                if (need.ingredient().test(fluid)) {
                    there += fluid.getAmount();
                }
            }
            times = (int) Math.min(times, there / need.amount());
        }
        return times == Integer.MAX_VALUE ? 0 : times;
    }

    /** Welche Fächer zu diesem Rezept gehören, als Bits. */
    public int slots(List<ItemStack> stacks) {
        int mask = 0;
        for (int i = 0; i < stacks.size(); i++) {
            ItemStack stack = stacks.get(i);
            if (!stack.isEmpty() && items.stream().anyMatch(need -> need.ingredient().test(stack))) {
                mask |= 1 << i;
            }
        }
        return mask;
    }

    public void consume(ItemStackHandler handler, int slots, List<Tank> tanks, int times) {
        for (SizedIngredient need : items) {
            int left = need.count() * times;
            for (int i = 0; i < slots && left > 0; i++) {
                if (need.ingredient().test(handler.getStackInSlot(i))) {
                    left -= handler.extractItem(i, left, false).getCount();
                }
            }
        }
        for (SizedFluidIngredient need : fluids) {
            int left = need.amount() * times;
            for (Tank tank : tanks) {
                if (left > 0 && need.ingredient().test(tank.fluid())) {
                    left -= tank.take(left);
                }
            }
        }
    }

    @Override
    public boolean matches(RecipeInput input, Level level) {
        return false;
    }

    @Override
    public ItemStack assemble(RecipeInput input, HolderLookup.Provider registries) {
        return getResultItem(registries).copy();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return results.isEmpty() ? ItemStack.EMPTY : results.getFirst();
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModContent.PROCESS_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ModContent.PROCESS.get();
    }

    public static final class Serializer implements RecipeSerializer<ProcessRecipe> {
        private static final MapCodec<ProcessRecipe> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Kind.CODEC.fieldOf("machine").forGetter(ProcessRecipe::machine),
                Ingredient.CODEC.optionalFieldOf("tool", Ingredient.EMPTY).forGetter(ProcessRecipe::tool),
                SizedIngredient.FLAT_CODEC.listOf().optionalFieldOf("items", List.of()).forGetter(ProcessRecipe::items),
                SizedFluidIngredient.FLAT_CODEC.listOf().optionalFieldOf("fluids", List.of()).forGetter(ProcessRecipe::fluids),
                ItemStack.CODEC.listOf().optionalFieldOf("results", List.of()).forGetter(ProcessRecipe::results),
                FluidStack.CODEC.listOf().optionalFieldOf("fluid_results", List.of()).forGetter(ProcessRecipe::fluidResults),
                Codec.intRange(1, 1_000_000).fieldOf("time").forGetter(ProcessRecipe::time),
                Codec.intRange(1, Kind.MAX_TIER).optionalFieldOf("tier", 1).forGetter(ProcessRecipe::tier)
        ).apply(i, ProcessRecipe::new));

        private static final StreamCodec<RegistryFriendlyByteBuf, ProcessRecipe> STREAM_CODEC = StreamCodec.of((buf, r) -> {
            buf.writeEnum(r.machine);
            Ingredient.CONTENTS_STREAM_CODEC.encode(buf, r.tool);
            SizedIngredient.STREAM_CODEC.apply(ByteBufCodecs.list()).encode(buf, r.items);
            SizedFluidIngredient.STREAM_CODEC.apply(ByteBufCodecs.list()).encode(buf, r.fluids);
            ItemStack.LIST_STREAM_CODEC.encode(buf, r.results);
            FluidStack.STREAM_CODEC.apply(ByteBufCodecs.list()).encode(buf, r.fluidResults);
            buf.writeVarInt(r.time);
            buf.writeVarInt(r.tier);
        }, buf -> new ProcessRecipe(buf.readEnum(Kind.class), Ingredient.CONTENTS_STREAM_CODEC.decode(buf),
                SizedIngredient.STREAM_CODEC.apply(ByteBufCodecs.list()).decode(buf), SizedFluidIngredient.STREAM_CODEC.apply(ByteBufCodecs.list()).decode(buf),
                ItemStack.LIST_STREAM_CODEC.decode(buf), FluidStack.STREAM_CODEC.apply(ByteBufCodecs.list()).decode(buf), buf.readVarInt(), buf.readVarInt()));

        @Override
        public MapCodec<ProcessRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, ProcessRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
