package io.github.stanis360.wurmloch.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.stanis360.wurmloch.Kind;
import io.github.stanis360.wurmloch.ModContent;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * Rezept der Raumpresse, der Prozessorfabrik oder der Chemiefabrik. Zutaten dürfen über mehrere Fächer verteilt sein und mehr als einen Stapel brauchen.
 * Bei grows steigt die Ausbeute mit der Größe der Fabrik, auf Stufe 3 das Doppelte, auf Stufe 7 das Sechsfache.
 */
public record PressRecipe(List<SizedIngredient> ingredients, ItemStack result, int energy, int time, int tier, Kind machine, boolean grows) implements Recipe<PressRecipe.Input> {
    public record Input(List<ItemStack> stacks) implements RecipeInput {
        @Override
        public ItemStack getItem(int index) {
            return stacks.get(index);
        }

        @Override
        public int size() {
            return stacks.size();
        }
    }

    /** Alle Rezepte einer Maschine. */
    public static Stream<PressRecipe> of(Level level, Kind machine) {
        return level.getRecipeManager().getAllRecipesFor(ModContent.PRESSING.get()).stream().map(RecipeHolder::value).filter(r -> r.machine == machine);
    }

    @Override
    public boolean matches(Input input, Level level) {
        // Jeder Gegenstand im Fach muss zum Rezept gehören, sonst träfe ein kleines Rezept auch auf fremde Zutaten zu.
        for (ItemStack stack : input.stacks()) {
            if (!stack.isEmpty() && ingredients.stream().noneMatch(i -> i.ingredient().test(stack))) {
                return false;
            }
        }
        return enough(input.stacks());
    }

    /** Reicht der Inhalt für einmal, egal was sonst noch dabeiliegt? */
    public boolean enough(List<ItemStack> stacks) {
        return times(stacks) > 0;
    }

    /** Wie oft der Inhalt reicht. */
    public int times(List<ItemStack> stacks) {
        return ingredients.stream().mapToInt(i -> stacks.stream().filter(s -> i.ingredient().test(s)).mapToInt(ItemStack::getCount).sum() / i.count()).min().orElse(0);
    }

    /** Die Fächer, die zu diesem Rezept passen, als Bits. 0, wenn eine Zutat ganz fehlt. */
    public int slots(List<ItemStack> stacks) {
        int all = 0;
        for (SizedIngredient ingredient : ingredients) {
            int found = 0;
            for (int slot = 0; slot < stacks.size(); slot++) {
                found |= ingredient.ingredient().test(stacks.get(slot)) ? 1 << slot : 0;
            }
            if (found == 0) {
                return 0;
            }
            all |= found;
        }
        return all;
    }

    /** Ergebnis eines Durchgangs in einer Fabrik dieser Stufe. */
    public int yield(int size) {
        return result.getCount() * (grows ? size - 1 : 1);
    }

    public void consume(ItemStackHandler items, int slots, int times) {
        for (SizedIngredient ingredient : ingredients) {
            int left = ingredient.count() * times;
            for (int slot = 0; slot < slots && left > 0; slot++) {
                if (ingredient.ingredient().test(items.getStackInSlot(slot))) {
                    left -= items.extractItem(slot, left, false).getCount();
                }
            }
        }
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
        return ingredients.stream().map(SizedIngredient::ingredient).collect(java.util.stream.Collectors.toCollection(NonNullList::create));
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModContent.PRESSING_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ModContent.PRESSING.get();
    }

    public static final class Serializer implements RecipeSerializer<PressRecipe> {
        private static final MapCodec<PressRecipe> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                SizedIngredient.FLAT_CODEC.listOf(1, 9).fieldOf("ingredients").forGetter(PressRecipe::ingredients),
                ItemStack.STRICT_CODEC.fieldOf("result").forGetter(PressRecipe::result),
                Codec.INT.optionalFieldOf("energy", 2000).forGetter(PressRecipe::energy),
                Codec.INT.optionalFieldOf("time", 100).forGetter(PressRecipe::time),
                Codec.INT.optionalFieldOf("tier", 1).forGetter(PressRecipe::tier),
                StringRepresentable.fromEnum(Kind::values).optionalFieldOf("machine", Kind.SPACE_PRESS).forGetter(PressRecipe::machine),
                Codec.BOOL.optionalFieldOf("grows", false).forGetter(PressRecipe::grows)).apply(i, PressRecipe::new));
        private static final StreamCodec<RegistryFriendlyByteBuf, PressRecipe> STREAM_CODEC = StreamCodec.composite(
                SizedIngredient.STREAM_CODEC.apply(ByteBufCodecs.list()), PressRecipe::ingredients, ItemStack.STREAM_CODEC, PressRecipe::result,
                ByteBufCodecs.VAR_INT, PressRecipe::energy, ByteBufCodecs.VAR_INT, PressRecipe::time, ByteBufCodecs.VAR_INT, PressRecipe::tier,
                // Mehr als sechs Felder nimmt composite nicht, deshalb Maschine und Ausbeute in einer Zahl.
                ByteBufCodecs.VAR_INT, r -> r.machine.ordinal() * 2 + (r.grows ? 1 : 0),
                (ingredients, result, energy, time, tier, both) -> new PressRecipe(ingredients, result, energy, time, tier, Kind.values()[both / 2], both % 2 == 1));

        @Override
        public MapCodec<PressRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, PressRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
