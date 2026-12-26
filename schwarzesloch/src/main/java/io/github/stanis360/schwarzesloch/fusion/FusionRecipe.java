package io.github.stanis360.schwarzesloch.fusion;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.stanis360.schwarzesloch.ModContent;
import io.github.stanis360.schwarzesloch.item.ShadowItem;
import io.github.stanis360.schwarzesloch.logic.HoleMath;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

/** Zwei Schatten ergeben einen neuen. Liegt als Rezept im Datenpaket, damit ein Modpack eigene ergänzen kann. */
public record FusionRecipe(ResourceLocation first, ResourceLocation second, ResourceLocation result, int level, int stage, long energy)
        implements Recipe<RecipeInput> {
    private static final MapCodec<FusionRecipe> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            ResourceLocation.CODEC.fieldOf("first").forGetter(FusionRecipe::first),
            ResourceLocation.CODEC.fieldOf("second").forGetter(FusionRecipe::second),
            ResourceLocation.CODEC.fieldOf("result").forGetter(FusionRecipe::result),
            Codec.intRange(1, HoleMath.MAX_LEVEL).fieldOf("level").forGetter(FusionRecipe::level),
            Codec.intRange(1, HoleMath.MAX_STAGE).fieldOf("stage").forGetter(FusionRecipe::stage),
            Codec.LONG.fieldOf("energy").forGetter(FusionRecipe::energy)).apply(i, FusionRecipe::new));
    private static final StreamCodec<RegistryFriendlyByteBuf, FusionRecipe> STREAM_CODEC = StreamCodec.composite(
            ResourceLocation.STREAM_CODEC, FusionRecipe::first,
            ResourceLocation.STREAM_CODEC, FusionRecipe::second,
            ResourceLocation.STREAM_CODEC, FusionRecipe::result,
            ByteBufCodecs.VAR_INT, FusionRecipe::level,
            ByteBufCodecs.VAR_INT, FusionRecipe::stage,
            ByteBufCodecs.VAR_LONG, FusionRecipe::energy,
            FusionRecipe::new);

    /** Auf Server und Client gleich sortiert, darum reicht dem Menü die Nummer. */
    public static List<FusionRecipe> all(RecipeManager recipes) {
        return recipes.getAllRecipesFor(ModContent.FUSION_TYPE.get()).stream()
                .filter(r -> r.value().known())
                .sorted(Comparator.comparingInt((RecipeHolder<FusionRecipe> r) -> r.value().stage).thenComparingLong(r -> r.value().energy)
                        .thenComparing(RecipeHolder::id))
                .map(RecipeHolder::value).toList();
    }

    private boolean known() {
        return BuiltInRegistries.ENTITY_TYPE.containsKey(first) && BuiltInRegistries.ENTITY_TYPE.containsKey(second)
                && BuiltInRegistries.ENTITY_TYPE.containsKey(result);
    }

    @Override
    public boolean matches(RecipeInput input, Level level) {
        return false;
    }

    @Override
    public ItemStack assemble(RecipeInput input, HolderLookup.Provider registries) {
        return getResultItem(registries);
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return ShadowItem.of(result, 0);
    }

    /** Hält die Rezepte aus dem Rezeptbuch heraus. */
    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModContent.FUSION_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ModContent.FUSION_TYPE.get();
    }

    public static final class Serializer implements RecipeSerializer<FusionRecipe> {
        @Override
        public MapCodec<FusionRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, FusionRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
