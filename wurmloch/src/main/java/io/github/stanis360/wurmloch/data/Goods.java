package io.github.stanis360.wurmloch.data;

import java.util.Comparator;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Ein Gegenstand über seine Id oder über ein Tag ("#c:raw_materials/osmium"). Fehlt die Mod dazu, fällt er einfach weg. */
public record Goods(String key, int count) {
    private static final List<String> PREFERRED = List.of("minecraft", "mekanism", "ae2");

    public static Goods of(String key) {
        return of(key, 1);
    }

    public static Goods of(String key, int count) {
        return new Goods(key, count);
    }

    public Item item() {
        if (!key.startsWith("#")) {
            return BuiltInRegistries.ITEM.get(ResourceLocation.parse(key));
        }
        TagKey<Item> tag = TagKey.create(Registries.ITEM, ResourceLocation.parse(key.substring(1)));
        return BuiltInRegistries.ITEM.getTag(tag).stream().flatMap(set -> set.stream())
                .min(Comparator.comparingInt(holder -> {
                    int rank = PREFERRED.indexOf(holder.unwrapKey().orElseThrow().location().getNamespace());
                    return rank < 0 ? PREFERRED.size() : rank;
                })).map(holder -> holder.value()).orElse(Items.AIR);
    }

    public boolean exists() {
        return item() != Items.AIR;
    }

    public ItemStack stack() {
        return new ItemStack(item(), count);
    }
}
