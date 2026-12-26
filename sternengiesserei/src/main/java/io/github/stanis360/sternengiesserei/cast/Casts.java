package io.github.stanis360.sternengiesserei.cast;

import io.github.stanis360.sternengiesserei.Content;
import io.github.stanis360.sternengiesserei.FoundryConfig;
import io.github.stanis360.sternengiesserei.logic.Metal;
import io.github.stanis360.sternengiesserei.logic.Shape;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Welches fertige Teil aus einem Metall und einer Form wird. */
public final class Casts {
    private record Key(Metal metal, Shape shape) {}

    private static final Map<Key, ItemStack> CACHE = new ConcurrentHashMap<>();

    private Casts() {}

    public static void clear() {
        CACHE.clear();
    }

    static TagKey<Item> tag(String folder, String name) {
        return TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", folder + "/" + name));
    }

    /** Leer, wenn es das Teil nicht gibt. Nicht verändern, sondern kopieren. */
    public static ItemStack result(Metal metal, Shape shape) {
        return CACHE.computeIfAbsent(new Key(metal, shape), key -> find(metal, shape));
    }

    private static ItemStack find(Metal metal, Shape shape) {
        if (metal == Metal.STARLIGHT) {
            return ItemStack.EMPTY;
        }
        if (shape.tool()) {
            var tools = Content.TOOLS.get(metal);
            return tools == null ? ItemStack.EMPTY : new ItemStack(tools.get(shape).get());
        }
        if (metal == Metal.NETHERITE_SCRAP) {
            return shape == Shape.INGOT ? new ItemStack(Items.NETHERITE_SCRAP) : ItemStack.EMPTY;
        }
        List<? extends String> mods = FoundryConfig.SPEC.isLoaded() ? FoundryConfig.PREFERRED.get() : FoundryConfig.PREFERRED.getDefault();
        Item best = null;
        int rank = Integer.MAX_VALUE;
        for (Holder<Item> holder : BuiltInRegistries.ITEM.getTagOrEmpty(tag(shape.tag, metal.id()))) {
            int at = mods.indexOf(BuiltInRegistries.ITEM.getKey(holder.value()).getNamespace());
            at = at < 0 ? mods.size() : at;
            if (at < rank) {
                best = holder.value();
                rank = at;
            }
        }
        // Metall aus der Zeit vor den Sternenmetallen, zu dem es keinen Barren mehr gibt, wird zu seinem Nachfolger.
        return best != null ? new ItemStack(best) : metal.heir() != null ? find(metal.heir(), shape) : ItemStack.EMPTY;
    }
}
