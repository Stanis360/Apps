package io.github.stanis360.zeitriss;

import io.github.stanis360.zeitriss.block.AnchorBlock;
import io.github.stanis360.zeitriss.block.AnchorBlockEntity;
import io.github.stanis360.zeitriss.block.StabilizerBlock;
import io.github.stanis360.zeitriss.block.StabilizerBlockEntity;
import io.github.stanis360.zeitriss.entity.KnotEntity;
import io.github.stanis360.zeitriss.item.HintBlockItem;
import io.github.stanis360.zeitriss.item.HintItem;
import io.github.stanis360.zeitriss.item.LoopData;
import io.github.stanis360.zeitriss.item.SpoolItem;
import io.github.stanis360.zeitriss.item.SpoolStacking;
import io.github.stanis360.zeitriss.item.UpgradeItem;
import io.github.stanis360.zeitriss.item.UpgradeType;
import io.github.stanis360.zeitriss.logic.RiftMath;
import io.github.stanis360.zeitriss.menu.AnchorMenu;
import java.util.List;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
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
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Zeitriss.ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Zeitriss.ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(BuiltInRegistries.BLOCK_ENTITY_TYPE, Zeitriss.ID);
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(BuiltInRegistries.ENTITY_TYPE, Zeitriss.ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(BuiltInRegistries.MENU, Zeitriss.ID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Zeitriss.ID);
    private static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, Zeitriss.ID);
    private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(BuiltInRegistries.RECIPE_SERIALIZER, Zeitriss.ID);

    public static final Supplier<DataComponentType<LoopData>> LOOP = COMPONENTS.registerComponentType("loop",
            b -> b.persistent(LoopData.CODEC).networkSynchronized(LoopData.STREAM_CODEC));

    public static final DeferredBlock<AnchorBlock> ANCHOR = block("anchor", AnchorBlock::new,
            p -> p.mapColor(MapColor.COLOR_PURPLE).strength(2.5f, 1200).sound(SoundType.DEEPSLATE_BRICKS).noOcclusion()
                    .lightLevel(s -> s.getValue(AnchorBlock.OPEN) ? 13 : 5), new Item.Properties());
    public static final List<DeferredBlock<StabilizerBlock>> STABILIZERS = IntStream.rangeClosed(1, 3).mapToObj(mark -> block("stabilizer_mk" + mark,
            p -> new StabilizerBlock(mark, p), p -> p.mapColor(MapColor.COLOR_BLACK).strength(2, 1200).sound(SoundType.COPPER).noOcclusion()
                    .lightLevel(s -> 9), new Item.Properties())).toList();
    /** Bausteine des Rahmens, auch zum Selbstbauen. */
    public static final DeferredBlock<Block> RIFT_BRICKS = block("rift_bricks", Block::new,
            p -> p.mapColor(MapColor.COLOR_PURPLE).strength(1.5f, 6).sound(SoundType.DEEPSLATE_BRICKS).requiresCorrectToolForDrops(), null);
    public static final DeferredBlock<Block> RIFT_BRASS = block("rift_brass", Block::new,
            p -> p.mapColor(MapColor.GOLD).strength(2, 6).sound(SoundType.COPPER).requiresCorrectToolForDrops(), null);
    public static final DeferredBlock<Block> RIFT_CRYSTAL = block("rift_crystal", Block::new,
            p -> p.mapColor(MapColor.COLOR_MAGENTA).strength(1, 3).sound(SoundType.AMETHYST).lightLevel(s -> 12), null);

    public static final List<DeferredItem<UpgradeItem>> FRAMES = IntStream.rangeClosed(2, RiftMath.MAX_TIER)
            .mapToObj(t -> upgrade("frame_tier_" + t, UpgradeType.FRAME, t)).toList();
    public static final DeferredItem<UpgradeItem> CLOCKWORK = upgrade("clockwork", UpgradeType.CLOCKWORK, 0);
    public static final DeferredItem<UpgradeItem> PULL = upgrade("pull_upgrade", UpgradeType.PULL, 0);
    public static final DeferredItem<UpgradeItem> DEPTH = upgrade("depth_upgrade", UpgradeType.DEPTH, 0);
    public static final DeferredItem<UpgradeItem> FORTUNE = upgrade("fortune_upgrade", UpgradeType.FORTUNE, 0);
    public static final DeferredItem<UpgradeItem> NET = upgrade("net_upgrade", UpgradeType.NET, 0);
    public static final DeferredItem<UpgradeItem> CATCHER = upgrade("catcher_upgrade", UpgradeType.CATCHER, 0);
    public static final DeferredItem<SpoolItem> SPOOL = ITEMS.registerItem("loop_spool", SpoolItem::new, new Item.Properties().stacksTo(16));
    public static final DeferredItem<HintItem> IGNITER = ITEMS.registerItem("turning_igniter", HintItem::new, new Item.Properties().stacksTo(16).rarity(Rarity.EPIC));
    public static final DeferredItem<HintItem> SHARD = ITEMS.registerItem("time_shard", HintItem::new);
    public static final List<DeferredItem<HintItem>> RELICS = Stream.of("green", "ice", "ember", "sea", "crystal", "origin")
            .map(name -> ITEMS.registerItem("relic_" + name, HintItem::new, new Item.Properties().rarity(Rarity.RARE))).toList();
    public static final DeferredItem<HintItem> MOMENT = ITEMS.registerItem("eternal_moment", HintItem::new,
            new Item.Properties().rarity(Rarity.EPIC).fireResistant());

    public static final Supplier<BlockEntityType<AnchorBlockEntity>> ANCHOR_ENTITY = BLOCK_ENTITIES.register("anchor",
            () -> BlockEntityType.Builder.of(AnchorBlockEntity::new, ANCHOR.get()).build(null));
    public static final Supplier<BlockEntityType<StabilizerBlockEntity>> STABILIZER_ENTITY = BLOCK_ENTITIES.register("stabilizer",
            () -> BlockEntityType.Builder.of(StabilizerBlockEntity::new, STABILIZERS.stream().map(DeferredBlock::get).toArray(Block[]::new)).build(null));
    public static final Supplier<EntityType<KnotEntity>> KNOT = ENTITIES.register("knot",
            () -> EntityType.Builder.<KnotEntity>of(KnotEntity::new, MobCategory.MISC).sized(0.9f, 0.9f).fireImmune().noSave().noSummon()
                    .clientTrackingRange(6).updateInterval(2).build("knot"));
    public static final Supplier<MenuType<AnchorMenu>> ANCHOR_MENU = MENUS.register("anchor", () -> IMenuTypeExtension.create(AnchorMenu::new));
    public static final Supplier<RecipeSerializer<SpoolStacking>> SPOOL_STACKING = SERIALIZERS.register("spool_stacking",
            () -> new SimpleCraftingRecipeSerializer<>(SpoolStacking::new));

    static {
        TABS.register("main", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.zeitriss"))
                .icon(() -> ANCHOR.toStack())
                .displayItems((params, out) -> ITEMS.getEntries().forEach(item -> out.accept(item.get())))
                .build());
    }

    private ModContent() {}

    private interface BlockMaker<T extends Block> {
        T make(BlockBehaviour.Properties properties);
    }

    /** Mit {@code hinted} bekommt der Gegenstand eine Zeile Erklärung. */
    private static <T extends Block> DeferredBlock<T> block(String name, BlockMaker<T> maker, UnaryOperator<BlockBehaviour.Properties> look, Item.Properties hinted) {
        DeferredBlock<T> block = BLOCKS.registerBlock(name, maker::make, look.apply(BlockBehaviour.Properties.of()));
        if (hinted == null) {
            ITEMS.registerSimpleBlockItem(block);
        } else {
            ITEMS.register(name, () -> new HintBlockItem(block.get(), hinted));
        }
        return block;
    }

    private static DeferredItem<UpgradeItem> upgrade(String name, UpgradeType type, int tier) {
        return ITEMS.registerItem(name, p -> new UpgradeItem(type, tier, p), new Item.Properties().stacksTo(16));
    }

    public static void register(IEventBus bus) {
        COMPONENTS.register(bus);
        BLOCKS.register(bus);
        ITEMS.register(bus);
        BLOCK_ENTITIES.register(bus);
        ENTITIES.register(bus);
        MENUS.register(bus);
        TABS.register(bus);
        SERIALIZERS.register(bus);
    }
}
