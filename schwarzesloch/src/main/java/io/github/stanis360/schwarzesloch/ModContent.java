package io.github.stanis360.schwarzesloch;

import io.github.stanis360.schwarzesloch.block.HoleBlock;
import io.github.stanis360.schwarzesloch.block.HoleBlockEntity;
import io.github.stanis360.schwarzesloch.fusion.FusionRecipe;
import io.github.stanis360.schwarzesloch.fusion.TransformRecipe;
import io.github.stanis360.schwarzesloch.item.HintItem;
import io.github.stanis360.schwarzesloch.item.HoleBlockItem;
import io.github.stanis360.schwarzesloch.item.ShadowData;
import io.github.stanis360.schwarzesloch.item.ShadowGlassItem;
import io.github.stanis360.schwarzesloch.item.ShadowItem;
import io.github.stanis360.schwarzesloch.item.UpgradeItem;
import io.github.stanis360.schwarzesloch.item.UpgradeType;
import io.github.stanis360.schwarzesloch.logic.HoleMath;
import io.github.stanis360.schwarzesloch.menu.HoleMenu;
import com.mojang.serialization.Codec;
import java.util.List;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.IntStream;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.datamaps.DataMapType;

public final class ModContent {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(SchwarzesLoch.ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(SchwarzesLoch.ID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(BuiltInRegistries.BLOCK_ENTITY_TYPE, SchwarzesLoch.ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(BuiltInRegistries.MENU, SchwarzesLoch.ID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, SchwarzesLoch.ID);
    private static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, SchwarzesLoch.ID);
    private static final DeferredRegister<RecipeType<?>> RECIPE_TYPES = DeferredRegister.create(BuiltInRegistries.RECIPE_TYPE, SchwarzesLoch.ID);
    private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(BuiltInRegistries.RECIPE_SERIALIZER, SchwarzesLoch.ID);

    /** Wirft man das neben den Sockel, zieht das Loch es ein. Alles andere bleibt liegen, damit keine Ausrüstung verloren geht. */
    public static final TagKey<Item> FOOD = ItemTags.create(SchwarzesLoch.id("futter"));
    public static final TagKey<EntityType<?>> NO_SHADOW = TagKey.create(Registries.ENTITY_TYPE, SchwarzesLoch.id("kein_schatten"));
    public static final TagKey<Block> NO_LENS = BlockTags.create(SchwarzesLoch.id("keine_zeitlinse"));
    /** Masse pro Stück. Was hier fehlt, zählt 1. */
    public static final DataMapType<Item, Integer> MASS =
            DataMapType.builder(SchwarzesLoch.id("masse"), Registries.ITEM, Codec.intRange(0, 1_000_000_000)).build();
    private static final Pattern COMPRESSED = Pattern.compile(".*_([1-9])x");

    public static final Supplier<DataComponentType<ShadowData>> SHADOW_DATA = COMPONENTS.registerComponentType("shadow",
            b -> b.persistent(ShadowData.CODEC).networkSynchronized(ShadowData.STREAM_CODEC));

    public static final DeferredBlock<HoleBlock> HOLE = BLOCKS.registerBlock("hole", HoleBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(3, 1200).sound(SoundType.NETHERITE_BLOCK)
                    .lightLevel(s -> 10).noOcclusion());
    static {
        ITEMS.register("hole", () -> new HoleBlockItem(HOLE.get(), new Item.Properties().fireResistant()));
    }
    public static final DeferredItem<ShadowGlassItem> SHADOW_GLASS = ITEMS.registerItem("shadow_glass", ShadowGlassItem::new);
    public static final DeferredItem<ShadowItem> SHADOW = ITEMS.registerItem("shadow", ShadowItem::new, new Item.Properties().stacksTo(1).fireResistant());
    public static final DeferredItem<HintItem> DARK_MATTER = ITEMS.registerItem("dark_matter", HintItem::new, new Item.Properties().rarity(Rarity.EPIC));
    public static final List<DeferredItem<UpgradeItem>> RINGS = IntStream.rangeClosed(2, HoleMath.MAX_STAGE)
            .mapToObj(t -> upgrade("ring_tier_" + t, UpgradeType.RING, t)).toList();
    public static final DeferredItem<UpgradeItem> PULL = upgrade("pull_upgrade", UpgradeType.PULL, 0);
    public static final DeferredItem<UpgradeItem> LOOTING = upgrade("looting_upgrade", UpgradeType.LOOTING, 0);
    public static final DeferredItem<UpgradeItem> LUCK = upgrade("luck_upgrade", UpgradeType.LUCK, 0);
    public static final DeferredItem<UpgradeItem> SAVING = upgrade("saving_upgrade", UpgradeType.SAVING, 0);
    public static final DeferredItem<UpgradeItem> LENS = upgrade("time_lens", UpgradeType.LENS, 0);
    public static final DeferredItem<UpgradeItem> TWIN = upgrade("twin_horizon", UpgradeType.TWIN, 0);

    public static final Supplier<BlockEntityType<HoleBlockEntity>> HOLE_ENTITY = ENTITIES.register("hole",
            () -> BlockEntityType.Builder.of(HoleBlockEntity::new, HOLE.get()).build(null));
    public static final Supplier<MenuType<HoleMenu>> HOLE_MENU = MENUS.register("hole", () -> IMenuTypeExtension.create(HoleMenu::new));
    public static final Supplier<RecipeType<FusionRecipe>> FUSION_TYPE = RECIPE_TYPES.register("fusion", RecipeType::simple);
    public static final Supplier<RecipeSerializer<FusionRecipe>> FUSION_SERIALIZER = SERIALIZERS.register("fusion", FusionRecipe.Serializer::new);
    public static final Supplier<RecipeType<TransformRecipe>> TRANSFORM_TYPE = RECIPE_TYPES.register("transform", RecipeType::simple);
    public static final Supplier<RecipeSerializer<TransformRecipe>> TRANSFORM_SERIALIZER = SERIALIZERS.register("transform", TransformRecipe.Serializer::new);

    static {
        TABS.register("main", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.schwarzesloch"))
                .icon(() -> HOLE.toStack())
                .displayItems((params, out) -> {
                    ITEMS.getEntries().stream().filter(item -> item.get() != SHADOW.get()).forEach(item -> out.accept(item.get()));
                    for (EntityType<?> type : List.of(EntityType.ZOMBIE, EntityType.SKELETON, EntityType.SPIDER, EntityType.CREEPER,
                            EntityType.ENDERMAN, EntityType.BLAZE, EntityType.WITHER_SKELETON, EntityType.GUARDIAN, EntityType.SHULKER, EntityType.WITHER)) {
                        out.accept(ShadowItem.of(EntityType.getKey(type), 0));
                    }
                })
                .build());
    }

    private ModContent() {}

    private static DeferredItem<UpgradeItem> upgrade(String name, UpgradeType type, int tier) {
        return ITEMS.registerItem(name, p -> new UpgradeItem(type, tier, p), new Item.Properties().stacksTo(16));
    }

    /** Masse eines einzelnen Stücks. */
    public static long mass(ItemStack stack) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (id.getNamespace().equals("allthecompressed")) {
            Matcher matcher = COMPRESSED.matcher(id.getPath());
            if (matcher.matches()) {
                return (long) Math.pow(9, Integer.parseInt(matcher.group(1)));
            }
        }
        Integer listed = stack.getItemHolder().getData(MASS);
        return listed == null ? 1 : listed;
    }

    public static void register(IEventBus bus) {
        COMPONENTS.register(bus);
        BLOCKS.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
        MENUS.register(bus);
        TABS.register(bus);
        RECIPE_TYPES.register(bus);
        SERIALIZERS.register(bus);
    }
}
