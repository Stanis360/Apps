package io.github.stanis360.lebendeswerk.work;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.stanis360.lebendeswerk.Content;
import io.github.stanis360.lebendeswerk.logic.Organ;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;

/** Ein Weg aus einem Datenpaket. Erze, Staub und alles aus dem Ofen kommen von allein dazu, siehe {@link Ways}. */
public record OrganRecipe(Organ organ, Optional<String> program, boolean auto, List<Organ> near, List<Way.Need> items, Map<String, Integer> drinks,
        List<Made> makes, Map<String, Integer> juices, double work) implements Recipe<SingleRecipeInput> {
    /** Ein Gegenstand oder der bevorzugte Gegenstand aus einem Tag. Gibt es ihn nicht, fällt das Rezept weg. */
    public record Made(Optional<Item> item, Optional<TagKey<Item>> tag, int count) {
        static final Codec<Made> CODEC = RecordCodecBuilder.create(i -> i.group(
                BuiltInRegistries.ITEM.byNameCodec().optionalFieldOf("item").forGetter(Made::item),
                TagKey.codec(Registries.ITEM).optionalFieldOf("tag").forGetter(Made::tag),
                Codec.intRange(1, 64).optionalFieldOf("count", 1).forGetter(Made::count)).apply(i, Made::new));

        ItemStack stack() {
            Item found = item.or(() -> tag.map(Ways::preferred)).orElse(null);
            return found == null ? ItemStack.EMPTY : new ItemStack(found, count);
        }
    }

    private static final Codec<Organ> ORGAN = Codec.STRING.xmap(s -> Organ.valueOf(s.toUpperCase(java.util.Locale.ROOT)), Organ::id);
    private static final Codec<Way.Need> NEED = RecordCodecBuilder.create(i -> i.group(
            Ingredient.CODEC_NONEMPTY.fieldOf("ingredient").forGetter(Way.Need::ingredient),
            Codec.intRange(1, 64).optionalFieldOf("count", 1).forGetter(Way.Need::count)).apply(i, Way.Need::new));
    private static final Codec<Map<String, Integer>> JUICES = Codec.unboundedMap(Codec.STRING, Codec.intRange(1, 100_000));

    /** {@code null}, wenn es das Ergebnis in dieser Zusammenstellung von Mods nicht gibt. */
    Way way(String id) {
        List<ItemStack> stacks = makes.stream().map(Made::stack).toList();
        if (stacks.stream().anyMatch(ItemStack::isEmpty) || items.stream().anyMatch(n -> n.ingredient().hasNoItems())) {
            return null;
        }
        return new Way(id, organ, program.orElse(id), auto, new LinkedHashSet<>(near), near.size(), items, drinks, stacks, juices, work);
    }

    @Override
    public boolean matches(SingleRecipeInput input, Level level) {
        return false;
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
        return Content.ORGAN_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return Content.ORGAN_RECIPE.get();
    }

    public static final class Serializer implements RecipeSerializer<OrganRecipe> {
        private static final MapCodec<OrganRecipe> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                ORGAN.fieldOf("organ").forGetter(OrganRecipe::organ),
                Codec.STRING.optionalFieldOf("program").forGetter(OrganRecipe::program),
                Codec.BOOL.optionalFieldOf("auto", false).forGetter(OrganRecipe::auto),
                ORGAN.listOf().optionalFieldOf("near", List.of()).forGetter(OrganRecipe::near),
                NEED.listOf().optionalFieldOf("items", List.of()).forGetter(OrganRecipe::items),
                JUICES.optionalFieldOf("drinks", Map.of()).forGetter(OrganRecipe::drinks),
                Made.CODEC.listOf().optionalFieldOf("makes", List.of()).forGetter(OrganRecipe::makes),
                JUICES.optionalFieldOf("juices", Map.of()).forGetter(OrganRecipe::juices),
                Codec.doubleRange(0.01, 1000).optionalFieldOf("work", 1.0).forGetter(OrganRecipe::work)).apply(i, OrganRecipe::new));
        private static final StreamCodec<RegistryFriendlyByteBuf, OrganRecipe> STREAM = ByteBufCodecs.fromCodecWithRegistries(CODEC.codec());

        @Override
        public MapCodec<OrganRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, OrganRecipe> streamCodec() {
            return STREAM;
        }
    }
}
