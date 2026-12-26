package io.github.stanis360.miniplanet;

import io.github.stanis360.miniplanet.block.AnchorBlock;
import io.github.stanis360.miniplanet.block.AnchorBlockEntity;
import io.github.stanis360.miniplanet.block.LaserBlock;
import io.github.stanis360.miniplanet.block.LaserBlockEntity;
import io.github.stanis360.miniplanet.block.LaserTier;
import io.github.stanis360.miniplanet.block.MachineBlock;
import io.github.stanis360.miniplanet.block.MachineBlockEntity;
import io.github.stanis360.miniplanet.block.OrbitBlockEntity;
import io.github.stanis360.miniplanet.block.ShellBlockEntity;
import io.github.stanis360.miniplanet.block.StarBlockEntity;
import io.github.stanis360.miniplanet.item.CapsuleItem;
import io.github.stanis360.miniplanet.item.HintBlockItem;
import io.github.stanis360.miniplanet.item.HintItem;
import io.github.stanis360.miniplanet.item.MoonData;
import io.github.stanis360.miniplanet.item.MoonItem;
import io.github.stanis360.miniplanet.item.MoonType;
import io.github.stanis360.miniplanet.item.PlanetData;
import io.github.stanis360.miniplanet.item.UpgradeItem;
import io.github.stanis360.miniplanet.item.UpgradeType;
import io.github.stanis360.miniplanet.menu.AnchorMenu;
import io.github.stanis360.miniplanet.menu.MachineMenu;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.CustomData;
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

    /** Früchte, die einen Kern dauerhaft reicher machen. Andere Mods hängen ihre hier ein. */
    public static final TagKey<Item> PLANET_FRUIT = ItemTags.create(MiniPlanet.id("planet_fruit"));

    private static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, MiniPlanet.ID);
    public static final Supplier<DataComponentType<PlanetData>> PLANET_DATA = COMPONENTS.registerComponentType("planet",
            b -> b.persistent(PlanetData.CODEC).networkSynchronized(PlanetData.STREAM_CODEC));
    public static final Supplier<DataComponentType<MoonData>> MOON_DATA = COMPONENTS.registerComponentType("moon",
            b -> b.persistent(MoonData.CODEC).networkSynchronized(MoonData.STREAM_CODEC));
    /** Was Maschinen beim Abbauen behalten: Supernova-Stufe und große Beutevorräte. */
    public static final Supplier<DataComponentType<CustomData>> MACHINE_DATA = COMPONENTS.registerComponentType("machine",
            b -> b.persistent(CustomData.CODEC).networkSynchronized(CustomData.STREAM_CODEC));

    public static final DeferredBlock<AnchorBlock> ANCHOR = BLOCKS.registerBlock("anchor", AnchorBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(2.5f, 1200).sound(SoundType.STONE)
                    .lightLevel(s -> 9).noOcclusion());
    public static final DeferredBlock<Block> PLANET_CORE = BLOCKS.registerSimpleBlock("planet_core",
            BlockBehaviour.Properties.of().mapColor(MapColor.FIRE).strength(50, 1200).sound(SoundType.AMETHYST)
                    .lightLevel(s -> 15).noLootTable());
    public static final DeferredBlock<Block> SAND_CLOD = clod("sand_clod", MapColor.SAND, SoundType.SAND);
    public static final DeferredBlock<Block> GRAVEL_CLOD = clod("gravel_clod", MapColor.STONE, SoundType.GRAVEL);
    public static final DeferredBlock<MachineBlock> ORBIT_STATION = machine("orbit_station", OrbitBlockEntity::new, 9);
    public static final DeferredBlock<MachineBlock> SHELL_CONTROLLER = machine("shell_controller", ShellBlockEntity::new, 9);
    public static final DeferredBlock<MachineBlock> STAR_CRADLE = machine("star_cradle", StarBlockEntity::new, 15);
    public static final Map<LaserTier, DeferredBlock<LaserBlock>> LASERS = new EnumMap<>(LaserTier.class);

    public static final List<DeferredItem<UpgradeItem>> CORES;
    public static final DeferredItem<UpgradeItem> GROWTH = upgrade("growth_upgrade", UpgradeType.GROWTH, 0);
    public static final DeferredItem<UpgradeItem> RICHNESS = upgrade("richness_upgrade", UpgradeType.RICHNESS, 0);
    public static final DeferredItem<UpgradeItem> DENSITY = upgrade("density_upgrade", UpgradeType.DENSITY, 0);
    public static final DeferredItem<HintItem> FORTUNE_LENS =
            ITEMS.registerItem("fortune_lens", HintItem::new, new Item.Properties().stacksTo(16));
    public static final DeferredItem<HintItem> MELT_LENS =
            ITEMS.registerItem("melt_lens", HintItem::new, new Item.Properties().stacksTo(16));

    public static final Map<MoonType, DeferredItem<MoonItem>> MOONS = new EnumMap<>(MoonType.class);
    public static final DeferredItem<HintItem> RING_SEGMENT = hint("ring_segment", 64);
    public static final DeferredItem<HintItem> NOVA_IGNITER = hint("nova_igniter", 16);
    public static final DeferredItem<HintItem> STAR_REMNANT = hint("star_remnant", 64);
    public static final DeferredItem<HintItem> BLEND_CRYSTAL = hint("blend_crystal", 16);
    public static final DeferredItem<CapsuleItem> CAPSULE =
            ITEMS.registerItem("planet_capsule", CapsuleItem::new, new Item.Properties().stacksTo(1));
    /** Von Kupfer bis Stern, die Reihenfolge entspricht den Stärken in OrbitMath. */
    public static final List<DeferredItem<HintItem>> PLATES =
            Stream.of("copper", "gold", "diamond", "star").map(n -> hint(n + "_plate", 96)).toList();
    public static final DeferredItem<HintItem> COOLER = hint("shell_cooler", 16);

    static {
        for (MoonType moon : MoonType.values()) {
            MOONS.put(moon, ITEMS.registerItem(moon.id(), p -> new MoonItem(moon, p), new Item.Properties().stacksTo(1)));
        }
        for (DeferredBlock<MachineBlock> block : List.of(ORBIT_STATION, SHELL_CONTROLLER, STAR_CRADLE)) {
            String name = block.getId().getPath();
            ITEMS.register(name, () -> new HintBlockItem(block.get(), "block.miniplanet." + name + ".hint", new Item.Properties()));
        }
        ITEMS.registerSimpleBlockItem(SAND_CLOD);
        ITEMS.registerSimpleBlockItem(GRAVEL_CLOD);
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
    public static final Supplier<BlockEntityType<OrbitBlockEntity>> ORBIT_ENTITY = ENTITIES.register("orbit_station",
            () -> BlockEntityType.Builder.of(OrbitBlockEntity::new, ORBIT_STATION.get()).build(null));
    public static final Supplier<BlockEntityType<ShellBlockEntity>> SHELL_ENTITY = ENTITIES.register("shell_controller",
            () -> BlockEntityType.Builder.of(ShellBlockEntity::new, SHELL_CONTROLLER.get()).build(null));
    public static final Supplier<BlockEntityType<StarBlockEntity>> STAR_ENTITY = ENTITIES.register("star_cradle",
            () -> BlockEntityType.Builder.of(StarBlockEntity::new, STAR_CRADLE.get()).build(null));
    public static final Supplier<MenuType<MachineMenu>> MACHINE_MENU =
            MENUS.register("machine", () -> IMenuTypeExtension.create(MachineMenu::new));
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

    private static DeferredBlock<Block> clod(String name, MapColor color, SoundType sound) {
        return BLOCKS.registerSimpleBlock(name, BlockBehaviour.Properties.of().mapColor(color).strength(0.6f).sound(sound));
    }

    private static DeferredBlock<MachineBlock> machine(String name, BlockEntityType.BlockEntitySupplier<? extends MachineBlockEntity> entity, int light) {
        return BLOCKS.registerBlock(name, p -> new MachineBlock(entity, p),
                BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3, 1200).sound(SoundType.METAL)
                        .lightLevel(s -> light).noOcclusion());
    }

    private static DeferredItem<HintItem> hint(String name, int stackSize) {
        return ITEMS.registerItem(name, HintItem::new, new Item.Properties().stacksTo(stackSize));
    }

    private static FeedTag feed(int mass) {
        return new FeedTag(ItemTags.create(MiniPlanet.id("planet_feed/" + mass)), mass);
    }

    private static DeferredItem<UpgradeItem> upgrade(String name, UpgradeType type, int tier) {
        return ITEMS.registerItem(name, p -> new UpgradeItem(type, tier, p), new Item.Properties().stacksTo(16));
    }

    public static void register(IEventBus bus) {
        COMPONENTS.register(bus);
        BLOCKS.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
        MENUS.register(bus);
        TABS.register(bus);
    }
}
