package io.github.stanis360.wurmloch.data;

import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.Tags;

/** Preise am Tauschtor. Alles hat mindestens einen Punkt Wert, Angebotenes bringt beim Verkauf nur ein Fünftel. */
public final class Trade {
    public record Offer(Goods goods, int price, int tier) {}

    private static final List<Offer> OFFERS = List.of(
            o("minecraft:coal", 12, 1), o("minecraft:raw_copper", 24, 1), o("minecraft:raw_iron", 40, 1), o("wurmloch:shard", 60, 1),
            o("minecraft:redstone", 10, 2), o("minecraft:lapis_lazuli", 12, 2), o("minecraft:raw_gold", 100, 2),
            o("#c:raw_materials/tin", 50, 2), o("#c:raw_materials/osmium", 60, 2), o("minecraft:quartz", 20, 2), o("minecraft:glowstone_dust", 25, 2),
            o("ae2:certus_quartz_crystal", 30, 3), o("#c:raw_materials/lead", 70, 3), o("#c:gems/fluorite", 40, 3), o("minecraft:ender_pearl", 150, 3),
            o("minecraft:diamond", 500, 3), o("#c:raw_materials/uranium", 200, 4), o("minecraft:emerald", 500, 4), o("minecraft:blaze_rod", 250, 4),
            o("minecraft:netherite_scrap", 3_000, 5), o("minecraft:shulker_shell", 2_000, 5), o("minecraft:nether_star", 40_000, 5));
    private static final Map<TagKey<Item>, Integer> VALUES = Map.of(ItemTags.LOGS, 8, ItemTags.PLANKS, 2, ItemTags.SAPLINGS, 6, Tags.Items.CROPS, 8,
            Tags.Items.LEATHERS, 10, Tags.Items.BONES, 6, Tags.Items.GUNPOWDERS, 10, ItemTags.WOOL, 6,
            TagKey.create(Registries.ITEM, ResourceLocation.parse("c:foods/raw_meat")), 8, Tags.Items.STRINGS, 5);

    private Trade() {}

    private static Offer o(String key, int price, int tier) {
        return new Offer(Goods.of(key), price, tier);
    }

    public static List<Offer> offers() {
        return OFFERS.stream().filter(o -> o.goods.exists()).toList();
    }

    public static int value(ItemStack stack) {
        for (Offer offer : OFFERS) {
            if (stack.is(offer.goods.item())) {
                return Math.max(1, offer.price / 5);
            }
        }
        if (stack.is(Items.ROTTEN_FLESH)) {
            return 4;
        }
        return VALUES.entrySet().stream().filter(e -> stack.is(e.getKey())).mapToInt(Map.Entry::getValue).max().orElse(1);
    }
}
