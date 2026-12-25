package io.github.stanis360.wetterwerkstatt;

import com.mojang.serialization.Codec;
import io.github.stanis360.wetterwerkstatt.block.CannonBlock;
import io.github.stanis360.wetterwerkstatt.block.CannonBlockEntity;
import io.github.stanis360.wetterwerkstatt.block.CatcherBlock;
import io.github.stanis360.wetterwerkstatt.block.CatcherBlockEntity;
import io.github.stanis360.wetterwerkstatt.block.MixerBlock;
import io.github.stanis360.wetterwerkstatt.block.MixerBlockEntity;
import io.github.stanis360.wetterwerkstatt.block.TrayBlock;
import io.github.stanis360.wetterwerkstatt.block.TrayBlockEntity;
import io.github.stanis360.wetterwerkstatt.block.WeatheringRecipe;
import io.github.stanis360.wetterwerkstatt.entity.BottleEntity;
import io.github.stanis360.wetterwerkstatt.item.AlmanacItem;
import io.github.stanis360.wetterwerkstatt.item.BottleItem;
import io.github.stanis360.wetterwerkstatt.item.HintItem;
import io.github.stanis360.wetterwerkstatt.logic.Weather;
import io.github.stanis360.wetterwerkstatt.logic.WeatherMath;
import io.github.stanis360.wetterwerkstatt.menu.CannonMenu;
import io.github.stanis360.wetterwerkstatt.menu.MixerMenu;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.storage.loot.LootTable;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModContent {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Wetterwerkstatt.ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Wetterwerkstatt.ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wetterwerkstatt.ID);
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(BuiltInRegistries.ENTITY_TYPE, Wetterwerkstatt.ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(BuiltInRegistries.MENU, Wetterwerkstatt.ID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Wetterwerkstatt.ID);
    private static final DeferredRegister<RecipeType<?>> RECIPE_TYPES = DeferredRegister.create(BuiltInRegistries.RECIPE_TYPE, Wetterwerkstatt.ID);
    private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(BuiltInRegistries.RECIPE_SERIALIZER, Wetterwerkstatt.ID);
    private static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, Wetterwerkstatt.ID);

    /** Anlagen, die dieses Wetter schneller macht. */
    public static final Map<Weather, TagKey<Block>> LIKES = new EnumMap<>(Weather.class);
    /** Worauf ein Wetterfänger stehen muss, damit er immer diese Grundsorte fängt. */
    public static final Map<Weather, TagKey<Block>> FLOORS = new EnumMap<>(Weather.class);
    public static final TagKey<Block> POWER_PLANTS = blockTag("power_plants");
    public static final TagKey<Block> GROWS = blockTag("grows");
    public static final TagKey<Item> STIR_MIX = itemTag("stir/mix");
    public static final TagKey<Item> STIR_MASTER = itemTag("stir/master");
    public static final TagKey<Item> STIR_GRADE_2 = itemTag("stir/grade_2");
    public static final TagKey<Item> STIR_GRADE_3 = itemTag("stir/grade_3");
    public static final ResourceKey<LootTable> METEOR_LOOT = ResourceKey.create(Registries.LOOT_TABLE, Wetterwerkstatt.id("gameplay/meteor"));

    static {
        Weather.ALL.forEach(w -> LIKES.put(w, blockTag("likes/" + w.id())));
        Weather.BASICS.forEach(w -> FLOORS.put(w, blockTag("floor/" + w.id())));
    }

    /** Stärke einer Flasche von 1 bis 3. */
    public static final Supplier<DataComponentType<Integer>> GRADE = COMPONENTS.registerComponentType("grade",
            b -> b.persistent(Codec.intRange(1, WeatherMath.MAX_GRADE)).networkSynchronized(ByteBufCodecs.VAR_INT));

    public static final DeferredBlock<CatcherBlock> CATCHER = BLOCKS.registerBlock("catcher", CatcherBlock::new, metal());
    public static final DeferredBlock<MixerBlock> MIXER = BLOCKS.registerBlock("mixer", MixerBlock::new, metal().lightLevel(s -> 7));
    public static final DeferredBlock<TrayBlock> TRAY = BLOCKS.registerBlock("tray", TrayBlock::new, metal());
    public static final DeferredBlock<CannonBlock> CANNON = BLOCKS.registerBlock("cannon", CannonBlock::new, metal());

    public static final DeferredItem<AlmanacItem> ALMANAC = ITEMS.registerItem("almanac", AlmanacItem::new, new Item.Properties().stacksTo(1));
    public static final DeferredItem<BlockItem> CATCHER_ITEM = ITEMS.registerSimpleBlockItem(CATCHER);
    public static final DeferredItem<BlockItem> MIXER_ITEM = ITEMS.registerSimpleBlockItem(MIXER);
    public static final DeferredItem<BlockItem> TRAY_ITEM = ITEMS.registerSimpleBlockItem(TRAY);
    public static final DeferredItem<BlockItem> CANNON_ITEM = ITEMS.registerSimpleBlockItem(CANNON);
    /** Wetterfahnen für den Fänger, jede fängt doppelt so schnell wie die davor. */
    public static final List<DeferredItem<HintItem>> VANES = new ArrayList<>();
    public static final DeferredItem<HintItem> RANGE_UPGRADE = ITEMS.registerItem("range_upgrade", HintItem::new);
    public static final DeferredItem<HintItem> DURATION_UPGRADE = ITEMS.registerItem("duration_upgrade", HintItem::new);
    public static final DeferredItem<HintItem> SAVING_UPGRADE = ITEMS.registerItem("saving_upgrade", HintItem::new);
    public static final Map<Weather, DeferredItem<BottleItem>> BOTTLES = new EnumMap<>(Weather.class);

    static {
        for (String name : new String[] {"gold", "diamond", "star"}) {
            VANES.add(ITEMS.registerItem("vane_" + name, HintItem::new, new Item.Properties().rarity(name.equals("star") ? Rarity.RARE : Rarity.COMMON)));
        }
        for (Weather weather : Weather.ALL) {
            Rarity rarity = weather.tier() == 1 ? Rarity.COMMON : weather.tier() == 2 ? Rarity.UNCOMMON : Rarity.EPIC;
            BOTTLES.put(weather, ITEMS.registerItem("bottle_" + weather.id(), p -> new BottleItem(weather, p), new Item.Properties().stacksTo(16).rarity(rarity)));
        }
    }

    public static final Supplier<BlockEntityType<CatcherBlockEntity>> CATCHER_ENTITY = BLOCK_ENTITIES.register("catcher",
            () -> BlockEntityType.Builder.of(CatcherBlockEntity::new, CATCHER.get()).build(null));
    public static final Supplier<BlockEntityType<MixerBlockEntity>> MIXER_ENTITY = BLOCK_ENTITIES.register("mixer",
            () -> BlockEntityType.Builder.of(MixerBlockEntity::new, MIXER.get()).build(null));
    public static final Supplier<BlockEntityType<TrayBlockEntity>> TRAY_ENTITY = BLOCK_ENTITIES.register("tray",
            () -> BlockEntityType.Builder.of(TrayBlockEntity::new, TRAY.get()).build(null));
    public static final Supplier<BlockEntityType<CannonBlockEntity>> CANNON_ENTITY = BLOCK_ENTITIES.register("cannon",
            () -> BlockEntityType.Builder.of(CannonBlockEntity::new, CANNON.get()).build(null));
    public static final Supplier<EntityType<BottleEntity>> BOTTLE_ENTITY = ENTITIES.register("bottle",
            () -> EntityType.Builder.<BottleEntity>of(BottleEntity::new, MobCategory.MISC).sized(0.3f, 0.3f)
                    .clientTrackingRange(8).updateInterval(5).build("wetterwerkstatt:bottle"));

    public static final Supplier<MenuType<MixerMenu>> MIXER_MENU = MENUS.register("mixer", () -> IMenuTypeExtension.create(MixerMenu::new));
    public static final Supplier<MenuType<CannonMenu>> CANNON_MENU = MENUS.register("cannon", () -> IMenuTypeExtension.create(CannonMenu::new));

    public static final Supplier<RecipeType<WeatheringRecipe>> WEATHERING = RECIPE_TYPES.register("weathering",
            () -> RecipeType.simple(Wetterwerkstatt.id("weathering")));
    public static final Supplier<RecipeSerializer<WeatheringRecipe>> WEATHERING_SERIALIZER = SERIALIZERS.register("weathering", WeatheringRecipe.Serializer::new);

    static {
        TABS.register("main", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.wetterwerkstatt"))
                .icon(() -> BOTTLES.get(Weather.RAINBOW).toStack())
                .displayItems((params, out) -> {
                    ITEMS.getEntries().stream().filter(item -> !(item.get() instanceof BottleItem)).forEach(item -> out.accept(item.get()));
                    for (int grade = 1; grade <= WeatherMath.MAX_GRADE; grade++) {
                        for (Weather weather : Weather.ALL) {
                            out.accept(BottleItem.stack(weather, grade));
                        }
                    }
                })
                .build());
    }

    private ModContent() {}

    private static BlockBehaviour.Properties metal() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(2.5f, 1200).sound(SoundType.COPPER).noOcclusion();
    }

    private static TagKey<Block> blockTag(String name) {
        return TagKey.create(Registries.BLOCK, Wetterwerkstatt.id(name));
    }

    private static TagKey<Item> itemTag(String name) {
        return TagKey.create(Registries.ITEM, Wetterwerkstatt.id(name));
    }

    static void register(IEventBus bus) {
        COMPONENTS.register(bus);
        BLOCKS.register(bus);
        ITEMS.register(bus);
        BLOCK_ENTITIES.register(bus);
        ENTITIES.register(bus);
        MENUS.register(bus);
        RECIPE_TYPES.register(bus);
        SERIALIZERS.register(bus);
        TABS.register(bus);
    }
}
