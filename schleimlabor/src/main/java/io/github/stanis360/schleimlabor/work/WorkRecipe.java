package io.github.stanis360.schleimlabor.work;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.stanis360.schleimlabor.Content;
import io.github.stanis360.schleimlabor.logic.Species;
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
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;

/** Eine Arbeit aus einem Datenpaket. Wie sie zu den anderen kommt, steht in {@link Works}. */
public record WorkRecipe(Species slime, List<SizedIngredient> items, List<SizedFluidIngredient> fluids, ItemStack result, FluidStack resultFluid,
        int time, Flags flags) implements Recipe<RecipeInput> {
    public record Flags(boolean keepFluids, boolean bonus, boolean manual) {
        static final MapCodec<Flags> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.BOOL.optionalFieldOf("keep_fluids", false).forGetter(Flags::keepFluids),
                Codec.BOOL.optionalFieldOf("bonus", false).forGetter(Flags::bonus),
                Codec.BOOL.optionalFieldOf("manual", false).forGetter(Flags::manual)).apply(i, Flags::new));
        static final StreamCodec<RegistryFriendlyByteBuf, Flags> STREAM = StreamCodec.composite(ByteBufCodecs.BOOL, Flags::keepFluids,
                ByteBufCodecs.BOOL, Flags::bonus, ByteBufCodecs.BOOL, Flags::manual, Flags::new);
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
        return result;
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return Content.WORK_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return Content.WORK.get();
    }

    public static final class Serializer implements RecipeSerializer<WorkRecipe> {
        private static final Codec<Species> SPECIES = Codec.STRING.comapFlatMap(name -> {
            for (Species species : Species.values()) {
                if (species.id().equals(name)) {
                    return DataResult.success(species);
                }
            }
            return DataResult.error(() -> "Keine Schleimart: " + name);
        }, Species::id);
        private static final MapCodec<WorkRecipe> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                SPECIES.fieldOf("slime").forGetter(WorkRecipe::slime),
                SizedIngredient.FLAT_CODEC.listOf(0, 3).optionalFieldOf("items", List.of()).forGetter(WorkRecipe::items),
                SizedFluidIngredient.FLAT_CODEC.listOf(0, 2).optionalFieldOf("fluids", List.of()).forGetter(WorkRecipe::fluids),
                ItemStack.CODEC.optionalFieldOf("result", ItemStack.EMPTY).forGetter(WorkRecipe::result),
                FluidStack.CODEC.optionalFieldOf("result_fluid", FluidStack.EMPTY).forGetter(WorkRecipe::resultFluid),
                Codec.intRange(1, 72000).optionalFieldOf("time", 100).forGetter(WorkRecipe::time),
                Flags.CODEC.forGetter(WorkRecipe::flags)).apply(i, WorkRecipe::new));
        private static final StreamCodec<RegistryFriendlyByteBuf, WorkRecipe> STREAM = StreamCodec.of((buf, r) -> {
            buf.writeEnum(r.slime);
            SizedIngredient.STREAM_CODEC.apply(ByteBufCodecs.list()).encode(buf, r.items);
            SizedFluidIngredient.STREAM_CODEC.apply(ByteBufCodecs.list()).encode(buf, r.fluids);
            ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, r.result);
            FluidStack.OPTIONAL_STREAM_CODEC.encode(buf, r.resultFluid);
            buf.writeVarInt(r.time);
            Flags.STREAM.encode(buf, r.flags);
        }, buf -> new WorkRecipe(buf.readEnum(Species.class),
                SizedIngredient.STREAM_CODEC.apply(ByteBufCodecs.list()).decode(buf),
                SizedFluidIngredient.STREAM_CODEC.apply(ByteBufCodecs.list()).decode(buf),
                ItemStack.OPTIONAL_STREAM_CODEC.decode(buf), FluidStack.OPTIONAL_STREAM_CODEC.decode(buf), buf.readVarInt(), Flags.STREAM.decode(buf)));

        @Override
        public MapCodec<WorkRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, WorkRecipe> streamCodec() {
            return STREAM;
        }
    }
}
