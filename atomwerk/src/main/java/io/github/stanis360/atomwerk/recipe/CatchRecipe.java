package io.github.stanis360.atomwerk.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.stanis360.atomwerk.Content;
import io.github.stanis360.atomwerk.Element;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.network.codec.NeoForgeStreamCodecs;

/**
 * Fangen: So viele Atome eines Elements ergeben einen Gegenstand.
 * amount 0 heißt: nicht im Fänger. hand ist die Zahl Bruchsteine im Handspalter, 0 heißt: dort nicht.
 */
public record CatchRecipe(Element element, int amount, int hand, ItemStack result) implements AtomRecipe {
    public static final MapCodec<CatchRecipe> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Element.CODEC.fieldOf("element").forGetter(CatchRecipe::element),
            Codec.intRange(0, 100_000).optionalFieldOf("amount", 250).forGetter(CatchRecipe::amount),
            Codec.intRange(0, 64).optionalFieldOf("hand", 0).forGetter(CatchRecipe::hand),
            ItemStack.CODEC.fieldOf("result").forGetter(CatchRecipe::result)
    ).apply(i, CatchRecipe::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, CatchRecipe> STREAM = StreamCodec.composite(
            NeoForgeStreamCodecs.enumCodec(Element.class), CatchRecipe::element, ByteBufCodecs.VAR_INT, CatchRecipe::amount, ByteBufCodecs.VAR_INT, CatchRecipe::hand,
            ItemStack.STREAM_CODEC, CatchRecipe::result, CatchRecipe::new);

    @Override
    public RecipeSerializer<?> getSerializer() {
        return Content.CATCH_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return Content.CATCH.get();
    }
}
