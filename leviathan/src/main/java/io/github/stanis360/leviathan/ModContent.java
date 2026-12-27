package io.github.stanis360.leviathan;

import io.github.stanis360.leviathan.block.CraneBlock;
import io.github.stanis360.leviathan.block.CraneEntity;
import io.github.stanis360.leviathan.block.DockBlock;
import io.github.stanis360.leviathan.block.DockEntity;
import io.github.stanis360.leviathan.block.NestBlock;
import io.github.stanis360.leviathan.block.NestEntity;
import io.github.stanis360.leviathan.block.TowerBlock;
import io.github.stanis360.leviathan.block.TowerEntity;
import io.github.stanis360.leviathan.data.Creature;
import io.github.stanis360.leviathan.entity.LeviathanEntity;
import io.github.stanis360.leviathan.item.HintBlockItem;
import io.github.stanis360.leviathan.item.HintItem;
import io.github.stanis360.leviathan.item.PearlItem;
import io.github.stanis360.leviathan.item.UpgradeItem;
import io.github.stanis360.leviathan.item.UpgradeType;
import io.github.stanis360.leviathan.logic.LevMath;
import io.github.stanis360.leviathan.menu.CraneMenu;
import io.github.stanis360.leviathan.menu.DockMenu;
import io.github.stanis360.leviathan.menu.NestMenu;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.IntStream;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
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
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Leviathan.ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Leviathan.ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(BuiltInRegistries.BLOCK_ENTITY_TYPE, Leviathan.ID);
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(BuiltInRegistries.ENTITY_TYPE, Leviathan.ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(BuiltInRegistries.MENU, Leviathan.ID);
    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(BuiltInRegistries.SOUND_EVENT, Leviathan.ID);
    private static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, Leviathan.ID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Leviathan.ID);

    /** Farben der Haut. Aus ihnen bestehen die Leviathane, und man kann damit bauen. */
    private static final List<String> SCALE_COLORS = List.of("moss", "forest", "verdigris", "teal", "sculk", "sky", "azure", "navy", "midnight", "violet",
            "wine", "crimson", "ember", "copper", "gold", "endshell", "ice", "pearl", "ash", "slate", "coal");
    private static final List<String> HIDE_COLORS = List.of("sand", "pearl", "bone", "rose", "ash", "teal", "violet", "gold");
    private static final List<String> GLOW_COLORS = List.of("green", "cyan", "amber", "red", "violet", "white");

    public static final DeferredBlock<CraneBlock> CRANE = machine("crane", CraneBlock::new, SoundType.CHAIN);
    public static final DeferredBlock<DockBlock> DOCK = machine("dock", DockBlock::new, SoundType.CHAIN);
    public static final DeferredBlock<NestBlock> NEST = machine("nest", NestBlock::new, SoundType.MOSS);
    public static final List<DeferredBlock<TowerBlock>> TOWERS = IntStream.rangeClosed(1, 4)
            .mapToObj(mark -> machine("harpoon_tower_mk" + mark, p -> new TowerBlock(mark, p), SoundType.COPPER)).toList();

    public static final DeferredItem<HintItem> SCALE = hint("scale", Rarity.COMMON);
    public static final DeferredItem<HintItem> GLOW_SCALE = hint("glow_scale", Rarity.UNCOMMON);
    public static final DeferredItem<HintItem> ELDER_SCALE = hint("elder_scale", Rarity.EPIC);
    public static final DeferredItem<PearlItem> PEARL = ITEMS.registerItem("pearl", PearlItem::new, new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON));
    public static final List<DeferredItem<UpgradeItem>> CHAINS = IntStream.rangeClosed(2, LevMath.MAX_TIER)
            .mapToObj(tier -> upgrade("chain_tier_" + tier, UpgradeType.CHAIN, tier)).toList();
    public static final DeferredItem<UpgradeItem> MOTOR = upgrade("motor", UpgradeType.MOTOR, 0);
    public static final DeferredItem<UpgradeItem> LURE = upgrade("lure", UpgradeType.LURE, 0);
    public static final DeferredItem<UpgradeItem> HOOKS = upgrade("hooks", UpgradeType.HOOKS, 0);
    public static final DeferredItem<UpgradeItem> CLAW = upgrade("claw", UpgradeType.CLAW, 0);
    public static final DeferredItem<UpgradeItem> CHARM = upgrade("charm", UpgradeType.CHARM, 0);
    public static final DeferredItem<UpgradeItem> PILOT = upgrade("pilot", UpgradeType.PILOT, 0);
    public static final DeferredItem<UpgradeItem> BRUSH = upgrade("brush", UpgradeType.BRUSH, 0);
    public static final DeferredItem<UpgradeItem> FEEDER = upgrade("feeder", UpgradeType.FEEDER, 0);

    /** Schlüssel: {@code scales_moss}, {@code hide_sand}, {@code glow_cyan}, {@code eye_amber} und so weiter. */
    public static final Map<String, DeferredBlock<Block>> SKIN = new LinkedHashMap<>();

    static {
        SCALE_COLORS.forEach(c -> skin("scales_" + c, 0, false));
        HIDE_COLORS.forEach(c -> skin("hide_" + c, 0, false));
        GLOW_COLORS.forEach(c -> skin("glow_" + c, 13, true));
        GLOW_COLORS.stream().filter(c -> !c.equals("green")).forEach(c -> skin("eye_" + c, 8, true));
        skin("horn", 0, false);
    }

    public static final Supplier<BlockEntityType<CraneEntity>> CRANE_ENTITY = BLOCK_ENTITIES.register("crane",
            () -> BlockEntityType.Builder.of(CraneEntity::new, CRANE.get()).build(null));
    public static final Supplier<BlockEntityType<DockEntity>> DOCK_ENTITY = BLOCK_ENTITIES.register("dock",
            () -> BlockEntityType.Builder.of(DockEntity::new, DOCK.get()).build(null));
    public static final Supplier<BlockEntityType<NestEntity>> NEST_ENTITY = BLOCK_ENTITIES.register("nest",
            () -> BlockEntityType.Builder.of(NestEntity::new, NEST.get()).build(null));
    public static final Supplier<BlockEntityType<TowerEntity>> TOWER_ENTITY = BLOCK_ENTITIES.register("harpoon_tower",
            () -> BlockEntityType.Builder.of(TowerEntity::new, TOWERS.stream().map(DeferredBlock::get).toArray(Block[]::new)).build(null));

    public static final Supplier<EntityType<LeviathanEntity>> LEVIATHAN = ENTITIES.register("leviathan",
            () -> EntityType.Builder.<LeviathanEntity>of(LeviathanEntity::new, MobCategory.MISC).sized(1.2f, 1.2f).noSave().noSummon().fireImmune()
                    .clientTrackingRange(16).updateInterval(1).build("leviathan"));

    public static final Supplier<MenuType<CraneMenu>> CRANE_MENU = MENUS.register("crane", () -> IMenuTypeExtension.create(CraneMenu::new));
    public static final Supplier<MenuType<DockMenu>> DOCK_MENU = MENUS.register("dock", () -> IMenuTypeExtension.create(DockMenu::new));
    public static final Supplier<MenuType<NestMenu>> NEST_MENU = MENUS.register("nest", () -> IMenuTypeExtension.create(NestMenu::new));

    public static final Supplier<SoundEvent> SONG = sound("song");
    public static final Supplier<SoundEvent> BITE_SOUND = sound("bite");

    public static final Supplier<DataComponentType<Creature>> CREATURE = COMPONENTS.registerComponentType("creature",
            builder -> builder.persistent(Creature.CODEC).networkSynchronized(Creature.STREAM_CODEC));

    static {
        TABS.register("main", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.leviathan"))
                .icon(() -> CRANE.toStack())
                .displayItems((params, out) -> ITEMS.getEntries().forEach(item -> out.accept(item.get())))
                .build());
    }

    private ModContent() {}

    private static <T extends Block> DeferredBlock<T> machine(String name, Function<BlockBehaviour.Properties, T> factory, SoundType sound) {
        DeferredBlock<T> block = BLOCKS.registerBlock(name, factory,
                BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(2.5f, 1200).sound(sound).noOcclusion().pushReaction(PushReaction.BLOCK));
        ITEMS.register(name, () -> new HintBlockItem(block.get(), new Item.Properties().fireResistant()));
        return block;
    }

    private static DeferredItem<HintItem> hint(String name, Rarity rarity) {
        return ITEMS.registerItem(name, HintItem::new, new Item.Properties().rarity(rarity));
    }

    private static DeferredItem<UpgradeItem> upgrade(String name, UpgradeType type, int tier) {
        return ITEMS.registerItem(name, p -> new UpgradeItem(type, tier, p), new Item.Properties().stacksTo(16));
    }

    private static void skin(String name, int light, boolean emissive) {
        DeferredBlock<Block> block = BLOCKS.registerSimpleBlock(name, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE).strength(1.2f, 6)
                .sound(emissive ? SoundType.SHROOMLIGHT : SoundType.NETHERITE_BLOCK).lightLevel(s -> light).emissiveRendering((s, l, p) -> emissive));
        ITEMS.registerSimpleBlockItem(block);
        SKIN.put(name, block);
    }

    private static Supplier<SoundEvent> sound(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(Leviathan.id(name)));
    }

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        BLOCK_ENTITIES.register(bus);
        ENTITIES.register(bus);
        MENUS.register(bus);
        SOUNDS.register(bus);
        COMPONENTS.register(bus);
        TABS.register(bus);
    }
}
