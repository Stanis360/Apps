package io.github.stanis360.wolkenweide.animal;

import io.github.stanis360.wolkenweide.ModContent;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.neoforged.neoforge.common.Tags;
import org.jetbrains.annotations.Nullable;

/** Alle Tierarten. Die ersten neun gibt es auch unten auf der Insel, die anderen entstehen nur auf der Wolke. */
public enum Species {
    CHICKEN(EntityType.CHICKEN, Decor.NEST, null, null, lure(Items.WHEAT_SEEDS, 16), item(0.6, Items.EGG), item(0.8, Items.FEATHER)),
    SHEEP(EntityType.SHEEP, Decor.SALT, null, null, lure(Items.WHEAT, 12), item(1, Items.WHITE_WOOL)),
    COW(EntityType.COW, Decor.SALT, null, null, lure(Items.WHEAT, 16), liquid(250, Product.Liquid.MILK), item(0.5, Items.LEATHER)),
    PIG(EntityType.PIG, Decor.TREE, null, null, lure(Items.CARROT, 12), item(1.5, Items.BONE_MEAL), item(0.3, Items.BROWN_MUSHROOM), item(0.3, Items.RED_MUSHROOM)),
    RABBIT(EntityType.RABBIT, Decor.FLOWERS, null, Decor.FLOWERS, lure(Items.CARROT, 16), item(0.8, Items.RABBIT_HIDE), item(0.1, Items.RABBIT_FOOT)),
    BEE(EntityType.BEE, Decor.FLOWERS, null, Decor.FLOWERS, () -> List.of(new Cost(Ingredient.of(net.minecraft.tags.ItemTags.SMALL_FLOWERS), 12)),
            item(0.8, Items.HONEYCOMB), item(0.25, Items.HONEY_BLOCK)),
    SQUID(EntityType.SQUID, Decor.POND, null, Decor.POND, lure(Items.KELP, 16), item(1, Items.INK_SAC)),
    TURTLE(EntityType.TURTLE, Decor.POND, null, Decor.POND, lure(Items.SEAGRASS, 16), item(0.3, Items.TURTLE_SCUTE)),
    FROG(EntityType.FROG, Decor.POND, null, Decor.POND, lure(Items.SLIME_BALL, 8),
            item(0.4, Items.OCHRE_FROGLIGHT, Items.VERDANT_FROGLIGHT, Items.PEARLESCENT_FROGLIGHT)),

    CLOUD_SHEEP(EntityType.SHEEP, Decor.SALT, SHEEP, null, lure(Items.FEATHER, 16), new Product(0.5, Product.Liquid.NONE, List.of(() -> ModContent.FLUFF.get()))),
    EARTH_PIG(EntityType.PIG, Decor.TREE, PIG, null, lure(Items.DIRT, 32), item(1, Items.DIRT), item(1, Items.CLAY_BALL), item(0.6, Items.SAND), item(0.6, Items.GRAVEL)),
    SILK_RABBIT(EntityType.RABBIT, Decor.FLOWERS, RABBIT, null, lure(Items.STRING, 24), item(1.5, Items.STRING)),
    SNOW_RABBIT(EntityType.RABBIT, Decor.FLOWERS, RABBIT, null, lure(Items.SNOWBALL, 16), item(2, Items.SNOWBALL), item(0.5, Items.ICE)),
    MOOSHROOM(EntityType.MOOSHROOM, Decor.TREE, COW, null, lure(Items.RED_MUSHROOM, 16), item(1.5, Items.RED_MUSHROOM), item(1.5, Items.BROWN_MUSHROOM), liquid(150, Product.Liquid.MILK)),
    BLOSSOM_BEE(EntityType.BEE, Decor.FLOWERS, BEE, null, () -> List.of(new Cost(Ingredient.of(Tags.Items.DYES), 32)), new Product(1.2, Product.Liquid.NONE, dyes())),
    GOLD_HEN(EntityType.CHICKEN, Decor.NEST, CHICKEN, null, lure(Items.GOLD_INGOT, 16), item(1, Items.GOLD_NUGGET)),
    GLOW_SQUID(EntityType.GLOW_SQUID, Decor.LANTERN, SQUID, null, lure(Items.TORCH, 32), item(1, Items.GLOW_INK_SAC)),
    GLOW_COW(EntityType.COW, Decor.LANTERN, COW, null, lure(Items.GLOWSTONE_DUST, 32), item(1.5, Items.GLOWSTONE_DUST)),
    LAVA_COW(EntityType.COW, Decor.LANTERN, COW, null, lure(Items.MAGMA_BLOCK, 16), liquid(200, Product.Liquid.LAVA)),
    CRYSTAL_SHEEP(EntityType.SHEEP, Decor.SALT, CLOUD_SHEEP, null, lure(Items.AMETHYST_SHARD, 16), item(0.6, Items.AMETHYST_SHARD),
            new Product(0.25, Product.Liquid.NONE, List.of(() -> ModContent.CRYSTAL_WOOL_ITEM.get()))),
    PEARL_HEN(EntityType.CHICKEN, Decor.NEST, GOLD_HEN, null, lure(Items.ENDER_PEARL, 16), item(0.25, Items.ENDER_PEARL)),
    MOON_RABBIT(EntityType.RABBIT, Decor.LANTERN, SILK_RABBIT, null, lure(Items.PHANTOM_MEMBRANE, 8), item(0.25, Items.PHANTOM_MEMBRANE)),
    SNIFFER(EntityType.SNIFFER, Decor.TREE, EARTH_PIG, null, () -> List.of(new Cost(Ingredient.of(net.minecraft.tags.ItemTags.SAPLINGS), 32)),
            item(1, Items.MOSS_BLOCK), item(0.4, Items.TORCHFLOWER, Items.PITCHER_PLANT)),
    RAINBOW_SHEEP(EntityType.SHEEP, Decor.SALT, CRYSTAL_SHEEP, null, () -> List.of(new Cost(Ingredient.of(Tags.Items.DYES), 64)), new Product(2, Product.Liquid.NONE, wools())),
    GOLDEN_RAM(EntityType.SHEEP, Decor.SALT, RAINBOW_SHEEP, null, () -> List.of(new Cost(Ingredient.of(Items.GOLD_BLOCK), 32), new Cost(Ingredient.of(Items.NETHER_STAR), 1)),
            new Product(0.02, Product.Liquid.NONE, List.of(() -> ModContent.FLEECE.get())));

    /** Etwas, das beim Anlocken oder Züchten verbraucht wird. */
    public record Cost(Ingredient what, int count) {}

    public final String id = name().toLowerCase(Locale.ROOT);
    public final EntityType<?> body;
    /** Mit diesem Schmuck auf der Wolke liefert die Art mehr. */
    public final Decor favourite;
    @Nullable
    public final Species parent;
    /** Ohne diesen Schmuck kommt die Art gar nicht erst. */
    @Nullable
    public final Decor needs;
    public final List<Product> products;
    private final Supplier<List<Cost>> costs;

    Species(EntityType<?> body, Decor favourite, @Nullable Species parent, @Nullable Decor needs, Supplier<List<Cost>> costs, Product... products) {
        this.body = body;
        this.favourite = favourite;
        this.parent = parent;
        this.needs = needs;
        this.costs = costs;
        this.products = List.of(products);
    }

    public List<Cost> costs() {
        return costs.get();
    }

    public boolean special() {
        return parent != null;
    }

    /** Wassertiere brauchen den Teich, solange sie auf der Wolke sind. */
    public boolean swims() {
        return this == SQUID || this == GLOW_SQUID;
    }

    /** Ob es dieses Tier genau so auch unten auf der Insel gibt. */
    public boolean wild() {
        return !special() || this == MOOSHROOM || this == GLOW_SQUID || this == SNIFFER;
    }

    @Nullable
    public static Species of(EntityType<?> type) {
        return Arrays.stream(values()).filter(s -> s.wild() && s.body == type).findFirst().orElse(null);
    }

    @Nullable
    public static Species byId(String id) {
        return Arrays.stream(values()).filter(s -> s.id.equals(id)).findFirst().orElse(null);
    }

    public String key() {
        return "animal.wolkenweide." + id;
    }

    private static Supplier<List<Cost>> lure(Item item, int count) {
        return () -> List.of(new Cost(Ingredient.of(new ItemStack(item)), count));
    }

    private static Product item(double perMinute, Item... items) {
        List<Supplier<? extends ItemLike>> all = new ArrayList<>();
        for (Item item : items) {
            all.add(() -> item);
        }
        return new Product(perMinute, Product.Liquid.NONE, all);
    }

    private static Product liquid(double perMinute, Product.Liquid liquid) {
        return new Product(perMinute, liquid, List.of(() -> liquid == Product.Liquid.MILK ? Items.MILK_BUCKET : Items.LAVA_BUCKET));
    }

    private static List<Supplier<? extends ItemLike>> dyes() {
        List<Supplier<? extends ItemLike>> all = new ArrayList<>();
        for (DyeColor color : DyeColor.values()) {
            all.add(() -> DyeItem.byColor(color));
        }
        return all;
    }

    private static List<Supplier<? extends ItemLike>> wools() {
        List<Supplier<? extends ItemLike>> all = new ArrayList<>();
        for (DyeColor color : DyeColor.values()) {
            all.add(() -> BuiltInRegistries.ITEM.get(ResourceLocation.withDefaultNamespace(color.getName() + "_wool")));
        }
        return all;
    }
}
