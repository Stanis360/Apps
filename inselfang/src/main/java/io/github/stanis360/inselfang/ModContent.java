package io.github.stanis360.inselfang;

import io.github.stanis360.inselfang.block.AnchorBlock;
import io.github.stanis360.inselfang.block.HeartBlock;
import io.github.stanis360.inselfang.block.WinchBlock;
import io.github.stanis360.inselfang.block.WinchBlockEntity;
import io.github.stanis360.inselfang.entity.ChainRide;
import io.github.stanis360.inselfang.item.HarpoonItem;
import io.github.stanis360.inselfang.item.HintBlockItem;
import io.github.stanis360.inselfang.item.HintItem;
import io.github.stanis360.inselfang.item.UpgradeItem;
import io.github.stanis360.inselfang.item.UpgradeType;
import io.github.stanis360.inselfang.logic.FangMath;
import io.github.stanis360.inselfang.menu.WinchMenu;
import java.util.List;
import java.util.function.Supplier;
import java.util.stream.IntStream;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModContent {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Inselfang.ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Inselfang.ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(BuiltInRegistries.BLOCK_ENTITY_TYPE, Inselfang.ID);
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(BuiltInRegistries.ENTITY_TYPE, Inselfang.ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(BuiltInRegistries.MENU, Inselfang.ID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Inselfang.ID);

    public static final DeferredBlock<WinchBlock> WINCH = BLOCKS.registerBlock("winch", WinchBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3, 1200).sound(SoundType.CHAIN).noOcclusion().pushReaction(PushReaction.BLOCK));
    /** Unzerstörbar, weil ohne sie der Rückweg und der Ertrag fehlen. Beim Zerlegen der Insel verschwinden beide. */
    public static final DeferredBlock<AnchorBlock> ANCHOR = BLOCKS.registerBlock("anchor", AnchorBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(-1, 3_600_000).noLootTable().sound(SoundType.CHAIN).noOcclusion().pushReaction(PushReaction.BLOCK));
    public static final DeferredBlock<HeartBlock> HEART = BLOCKS.registerBlock("heart", HeartBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.DIAMOND).strength(-1, 3_600_000).noLootTable().sound(SoundType.AMETHYST).lightLevel(s -> 14).noOcclusion().pushReaction(PushReaction.BLOCK));
    public static final DeferredBlock<Block> CLOUD = BLOCKS.registerSimpleBlock("cloud",
            BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).strength(0.3f).sound(SoundType.WOOL));
    public static final DeferredBlock<Block> SKY_GRASS = BLOCKS.registerSimpleBlock("sky_grass",
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE).strength(0.6f).sound(SoundType.GRASS));
    public static final DeferredBlock<Block> SKY_CRYSTAL = BLOCKS.registerSimpleBlock("sky_crystal",
            BlockBehaviour.Properties.of().mapColor(MapColor.DIAMOND).strength(1.5f).requiresCorrectToolForDrops().sound(SoundType.AMETHYST).lightLevel(s -> 9));

    static {
        ITEMS.register("winch", () -> new HintBlockItem(WINCH.get(), new Item.Properties().fireResistant()));
    }
    public static final DeferredItem<HarpoonItem> HARPOON = ITEMS.registerItem("harpoon", HarpoonItem::new, new Item.Properties().stacksTo(1));
    public static final DeferredItem<HintItem> SHARD = ITEMS.registerItem("shard", HintItem::new, new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final DeferredItem<HintItem> CORE = ITEMS.registerItem("core", HintItem::new, new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final DeferredItem<HintItem> WORLD_CORE = ITEMS.registerItem("world_core", HintItem::new, new Item.Properties().rarity(Rarity.RARE));
    public static final List<DeferredItem<UpgradeItem>> DRUMS = IntStream.rangeClosed(2, FangMath.MAX_TIER)
            .mapToObj(t -> upgrade("drum_tier_" + t, UpgradeType.DRUM, t)).toList();
    public static final DeferredItem<UpgradeItem> MOTOR = upgrade("motor", UpgradeType.MOTOR, 0);
    public static final DeferredItem<UpgradeItem> LENS = upgrade("lens", UpgradeType.LENS, 0);
    public static final DeferredItem<UpgradeItem> HARVEST = upgrade("harvest", UpgradeType.HARVEST, 0);
    public static final DeferredItem<UpgradeItem> HOOKS = upgrade("hooks", UpgradeType.HOOKS, 0);
    public static final DeferredItem<UpgradeItem> AUTOPILOT = upgrade("autopilot", UpgradeType.AUTOPILOT, 0);
    static {
        ITEMS.registerSimpleBlockItem(CLOUD);
        ITEMS.registerSimpleBlockItem(SKY_GRASS);
        ITEMS.registerSimpleBlockItem(SKY_CRYSTAL);
    }

    public static final Supplier<BlockEntityType<WinchBlockEntity>> WINCH_ENTITY = BLOCK_ENTITIES.register("winch",
            () -> BlockEntityType.Builder.of(WinchBlockEntity::new, WINCH.get()).build(null));
    public static final Supplier<EntityType<ChainRide>> CHAIN_RIDE = ENTITIES.register("chain_ride",
            () -> EntityType.Builder.<ChainRide>of(ChainRide::new, MobCategory.MISC).sized(0.3f, 0.3f).noSave().noSummon().fireImmune()
                    .clientTrackingRange(10).updateInterval(20).build("chain_ride"));
    public static final Supplier<MenuType<WinchMenu>> WINCH_MENU = MENUS.register("winch", () -> IMenuTypeExtension.create(WinchMenu::new));

    static {
        TABS.register("main", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.inselfang"))
                .icon(() -> WINCH.toStack())
                .displayItems((params, out) -> ITEMS.getEntries().forEach(item -> out.accept(item.get())))
                .build());
    }

    private ModContent() {}

    private static DeferredItem<UpgradeItem> upgrade(String name, UpgradeType type, int tier) {
        return ITEMS.registerItem(name, p -> new UpgradeItem(type, tier, p), new Item.Properties().stacksTo(16));
    }

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        BLOCK_ENTITIES.register(bus);
        ENTITIES.register(bus);
        MENUS.register(bus);
        TABS.register(bus);
    }
}
