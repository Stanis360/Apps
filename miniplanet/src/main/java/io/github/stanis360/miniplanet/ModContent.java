package io.github.stanis360.miniplanet;

import io.github.stanis360.miniplanet.block.AnchorBlock;
import io.github.stanis360.miniplanet.block.AnchorBlockEntity;
import io.github.stanis360.miniplanet.block.LaserBlock;
import io.github.stanis360.miniplanet.block.LaserBlockEntity;
import io.github.stanis360.miniplanet.block.LaserTier;
import io.github.stanis360.miniplanet.item.HintBlockItem;
import io.github.stanis360.miniplanet.item.HintItem;
import io.github.stanis360.miniplanet.item.UpgradeItem;
import io.github.stanis360.miniplanet.item.UpgradeType;
import io.github.stanis360.miniplanet.menu.AnchorMenu;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.stream.IntStream;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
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

public final class ModContent {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MiniPlanet.ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MiniPlanet.ID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES =
            DeferredRegister.create(BuiltInRegistries.BLOCK_ENTITY_TYPE, MiniPlanet.ID);
    private static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(BuiltInRegistries.MENU, MiniPlanet.ID);
    private static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MiniPlanet.ID);

    public static final TagKey<Block> FILLER = BlockTags.create(MiniPlanet.id("planet_filler"));
    /** Futter nach Masse: ein normaler Block zählt 1, jede Verdichtung mal 9. */
    public static final List<FeedTag> FEED = List.of(feed(1), feed(9), feed(81), feed(729));

    public record FeedTag(TagKey<Item> tag, int mass) {}

    public static final DeferredBlock<AnchorBlock> ANCHOR = BLOCKS.registerBlock("anchor", AnchorBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(2.5f, 1200).sound(SoundType.STONE)
                    .lightLevel(s -> 9).noOcclusion());
    public static final DeferredBlock<Block> PLANET_CORE = BLOCKS.registerSimpleBlock("planet_core",
            BlockBehaviour.Properties.of().mapColor(MapColor.FIRE).strength(50, 1200).sound(SoundType.AMETHYST)
                    .lightLevel(s -> 15).noLootTable());
    public static final Map<LaserTier, DeferredBlock<LaserBlock>> LASERS = new EnumMap<>(LaserTier.class);

    public static final List<DeferredItem<UpgradeItem>> CORES;
    public static final DeferredItem<UpgradeItem> GROWTH = upgrade("growth_upgrade", UpgradeType.GROWTH, 0);
    public static final DeferredItem<UpgradeItem> RICHNESS = upgrade("richness_upgrade", UpgradeType.RICHNESS, 0);
    public static final DeferredItem<UpgradeItem> DENSITY = upgrade("density_upgrade", UpgradeType.DENSITY, 0);
    public static final DeferredItem<HintItem> FORTUNE_LENS =
            ITEMS.registerItem("fortune_lens", HintItem::new, new Item.Properties().stacksTo(16));
    public static final DeferredItem<HintItem> MELT_LENS =
            ITEMS.registerItem("melt_lens", HintItem::new, new Item.Properties().stacksTo(16));

    static {
        ITEMS.register("anchor", () -> new HintBlockItem(ANCHOR.get(), "block.miniplanet.anchor.hint", new Item.Properties()));
        for (LaserTier tier : LaserTier.values()) {
            DeferredBlock<LaserBlock> block = BLOCKS.registerBlock(tier.id(), p -> new LaserBlock(tier, p),
                    BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3, 1200).sound(SoundType.METAL)
                            .lightLevel(s -> 7).noOcclusion());
            LASERS.put(tier, block);
            ITEMS.register(tier.id(), () -> new HintBlockItem(block.get(), "block.miniplanet.laser.hint", new Item.Properties()));
        }
        CORES = IntStream.rangeClosed(2, 5).mapToObj(t -> upgrade("core_tier_" + t, UpgradeType.CORE, t)).toList();
    }

    public static final Supplier<BlockEntityType<AnchorBlockEntity>> ANCHOR_ENTITY = ENTITIES.register("anchor",
            () -> BlockEntityType.Builder.of(AnchorBlockEntity::new, ANCHOR.get()).build(null));
    public static final Supplier<BlockEntityType<LaserBlockEntity>> LASER_ENTITY = ENTITIES.register("laser",
            () -> BlockEntityType.Builder.of(LaserBlockEntity::new,
                    LASERS.values().stream().map(DeferredBlock::get).toArray(Block[]::new)).build(null));
    public static final Supplier<MenuType<AnchorMenu>> ANCHOR_MENU =
            MENUS.register("anchor", () -> IMenuTypeExtension.create(AnchorMenu::new));

    static {
        TABS.register("main", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.miniplanet"))
                .icon(() -> ANCHOR.toStack())
                .displayItems((params, out) -> ITEMS.getEntries().forEach(item -> out.accept(item.get())))
                .build());
    }

    private ModContent() {}

    private static FeedTag feed(int mass) {
        return new FeedTag(ItemTags.create(MiniPlanet.id("planet_feed/" + mass)), mass);
    }

    private static DeferredItem<UpgradeItem> upgrade(String name, UpgradeType type, int tier) {
        return ITEMS.registerItem(name, p -> new UpgradeItem(type, tier, p), new Item.Properties().stacksTo(16));
    }

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
        MENUS.register(bus);
        TABS.register(bus);
    }
}
