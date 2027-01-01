package io.github.stanis360.atomwerk.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.stanis360.atomwerk.Content;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;

/** Fügen: Atome nach Formel zu einem Stoff. order bestimmt den Platz im Menü, das Wichtige steht vorn. core heißt: nur in der Kernschmiede. */
public record FuseRecipe(Atoms atoms, ItemStack result, int time, int order, boolean core) implements AtomRecipe {
    public static final MapCodec<FuseRecipe> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Atoms.CODEC.fieldOf("atoms").forGetter(FuseRecipe::atoms),
            ItemStack.CODEC.fieldOf("result").forGetter(FuseRecipe::result),
            Codec.intRange(1, 100_000).optionalFieldOf("time", 40).forGetter(FuseRecipe::time),
            Codec.INT.optionalFieldOf("order", 1000).forGetter(FuseRecipe::order),
            Codec.BOOL.optionalFieldOf("core", false).forGetter(FuseRecipe::core)
    ).apply(i, FuseRecipe::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, FuseRecipe> STREAM = StreamCodec.composite(
            Atoms.STREAM.cast(), FuseRecipe::atoms, ItemStack.STREAM_CODEC, FuseRecipe::result, ByteBufCodecs.VAR_INT, FuseRecipe::time, ByteBufCodecs.VAR_INT, FuseRecipe::order, ByteBufCodecs.BOOL, FuseRecipe::core, FuseRecipe::new);

    @Override
    public RecipeSerializer<?> getSerializer() {
        return Content.FUSE_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return Content.FUSE.get();
    }
}
