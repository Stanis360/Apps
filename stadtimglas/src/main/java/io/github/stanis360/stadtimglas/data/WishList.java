package io.github.stanis360.stadtimglas.data;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.stanis360.stadtimglas.StadtImGlas;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.RandomSource;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import com.mojang.logging.LogUtils;

/** Wünsche der Einwohner, geladen aus {@code data/<namespace>/city_wishes/*.json}. */
public final class WishList extends SimpleJsonResourceReloadListener {
    private static final Logger LOGGER = LogUtils.getLogger();

    public record Wish(int tier, ItemStack item) {
        static final Codec<Wish> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.intRange(1, 5).fieldOf("tier").forGetter(Wish::tier),
                ItemStack.CODEC.fieldOf("item").forGetter(Wish::item)).apply(i, Wish::new));
    }

    private static volatile List<Wish> wishes = List.of();

    public WishList() {
        super(new Gson(), "city_wishes");
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        List<Wish> loaded = new ArrayList<>();
        files.forEach((id, json) -> Wish.CODEC.listOf().parse(JsonOps.INSTANCE, json)
                .resultOrPartial(error -> LOGGER.warn("{}: Wunschliste {} fehlerhaft: {}", StadtImGlas.ID, id, error))
                .ifPresent(loaded::addAll));
        wishes = List.copyOf(loaded);
    }

    /** Ein zufälliger Wunsch, meist aus der eigenen Stufe und manchmal aus einer kleineren. */
    @Nullable
    public static Wish pick(int tier, RandomSource random, @Nullable ItemLike notAgain) {
        int wanted = tier > 1 && random.nextInt(4) == 0 ? tier - 1 : tier;
        List<Wish> fitting = wishes.stream()
                .filter(wish -> wish.tier == wanted && (notAgain == null || !wish.item.is(notAgain.asItem()))).toList();
        return fitting.isEmpty() ? null : fitting.get(random.nextInt(fitting.size()));
    }
}
