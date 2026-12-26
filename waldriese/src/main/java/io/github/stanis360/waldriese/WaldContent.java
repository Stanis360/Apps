package io.github.stanis360.waldriese;

import io.github.stanis360.waldriese.block.NestBlock;
import io.github.stanis360.waldriese.block.NestBlockEntity;
import io.github.stanis360.waldriese.block.SoilBlock;
import io.github.stanis360.waldriese.entity.GiantEntity;
import io.github.stanis360.waldriese.item.HintBlockItem;
import io.github.stanis360.waldriese.item.NestItem;
import io.github.stanis360.waldriese.item.SproutItem;
import io.github.stanis360.waldriese.item.UpgradeItem;
import io.github.stanis360.waldriese.menu.NestMenu;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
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

public final class WaldContent {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Waldriese.ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Waldriese.ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(BuiltInRegistries.BLOCK_ENTITY_TYPE, Waldriese.ID);
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(BuiltInRegistries.ENTITY_TYPE, Waldriese.ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(BuiltInRegistries.MENU, Waldriese.ID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Waldriese.ID);

    /** Woraus Stämme bestehen. Nur solche Blöcke direkt auf Waldboden machen einen Baum. */
    public static final TagKey<Block> TRUNK = TagKey.create(Registries.BLOCK, Waldriese.id("trunk"));
    /** Was zur Krone eines Baums gehört. */
    public static final TagKey<Block> CANOPY = TagKey.create(Registries.BLOCK, Waldriese.id("canopy"));

    public static final DeferredBlock<SoilBlock> SOIL = BLOCKS.registerBlock("forest_soil", SoilBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.PODZOL).strength(0.5f).sound(SoundType.ROOTED_DIRT).isValidSpawn((s, l, p, t) -> false));
    public static final DeferredItem<HintBlockItem> SOIL_ITEM = ITEMS.registerItem("forest_soil", p -> new HintBlockItem(SOIL.get(), p, 2));
    public static final DeferredBlock<NestBlock> NEST = BLOCKS.registerBlock("nest", NestBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2, 6).sound(SoundType.WOOD).noOcclusion());
    public static final DeferredItem<NestItem> NEST_ITEM = ITEMS.registerItem("nest", p -> new NestItem(NEST.get(), p), new Item.Properties().stacksTo(1));
    public static final DeferredItem<SproutItem> SPROUT = ITEMS.registerItem("giant_sprout", SproutItem::new, new Item.Properties().stacksTo(16));
    public static final Map<Upgrade, DeferredItem<UpgradeItem>> UPGRADES = new EnumMap<>(Upgrade.class);

    public static final Supplier<BlockEntityType<NestBlockEntity>> NEST_ENTITY = BLOCK_ENTITIES.register("nest",
            () -> BlockEntityType.Builder.of(NestBlockEntity::new, NEST.get()).build(null));
    public static final Supplier<EntityType<GiantEntity>> GIANT = ENTITIES.register("giant",
            () -> EntityType.Builder.<GiantEntity>of(GiantEntity::new, MobCategory.MISC).sized(1, 2.1f).fireImmune().noSummon()
                    .clientTrackingRange(8).updateInterval(2).build("giant"));
    public static final Supplier<MenuType<NestMenu>> NEST_MENU = MENUS.register("nest", () -> IMenuTypeExtension.create(NestMenu::new));

    static {
        for (Upgrade upgrade : Upgrade.values()) {
            UPGRADES.put(upgrade, ITEMS.registerItem(upgrade.id(), p -> new UpgradeItem(upgrade, p)));
        }
        TABS.register("main", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.waldriese"))
                .icon(SPROUT::toStack)
                .displayItems((params, out) -> {
                    out.accept(SOIL_ITEM);
                    out.accept(NEST_ITEM);
                    out.accept(SPROUT);
                    UPGRADES.values().forEach(out::accept);
                })
                .build());
    }

    private WaldContent() {}

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        BLOCK_ENTITIES.register(bus);
        ENTITIES.register(bus);
        MENUS.register(bus);
        TABS.register(bus);
    }
}
