package io.github.stanis360.flickwerk;

import io.github.stanis360.flickwerk.craft.PatchRecipe;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class Content {
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Flickwerk.ID);
    private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, Flickwerk.ID);

    /** Wird weder vom Talisman noch in der Werkbank repariert. */
    public static final TagKey<Item> NOT_PATCHED = ItemTags.create(Flickwerk.id("not_repaired"));

    public static final DeferredItem<TalismanItem> SMALL = talisman("small_talisman", 1, Rarity.COMMON);
    public static final DeferredItem<TalismanItem> MEDIUM = talisman("talisman", 2, Rarity.UNCOMMON);
    public static final DeferredItem<TalismanItem> LARGE = talisman("large_talisman", 3, Rarity.EPIC);
    public static final List<DeferredItem<TalismanItem>> TALISMANS = List.of(SMALL, MEDIUM, LARGE);

    public static final Supplier<RecipeSerializer<PatchRecipe>> PATCH =
            SERIALIZERS.register("patch", () -> new SimpleCraftingRecipeSerializer<>(PatchRecipe::new));

    private Content() {}

    private static DeferredItem<TalismanItem> talisman(String name, int tier, Rarity rarity) {
        return ITEMS.registerItem(name, properties -> new TalismanItem(properties.stacksTo(1).rarity(rarity).fireResistant(), tier));
    }

    static void register(IEventBus modBus) {
        ITEMS.register(modBus);
        SERIALIZERS.register(modBus);
        modBus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
                TALISMANS.forEach(event::accept);
            }
        });
    }
}
