package io.github.stanis360.lagerkrake;

import io.github.stanis360.lagerkrake.block.KrakenBlock;
import io.github.stanis360.lagerkrake.block.KrakenBlockEntity;
import io.github.stanis360.lagerkrake.item.KrakenBlockItem;
import io.github.stanis360.lagerkrake.item.PointerItem;
import io.github.stanis360.lagerkrake.menu.KrakenMenu;
import java.util.function.Supplier;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.TagKey;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.datamaps.DataMapType;

public final class KrakenContent {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Lagerkrake.ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Lagerkrake.ID);
    private static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, Lagerkrake.ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(BuiltInRegistries.BLOCK_ENTITY_TYPE, Lagerkrake.ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(BuiltInRegistries.MENU, Lagerkrake.ID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Lagerkrake.ID);

    /** Wovon die Krake wächst, aus {@code data_maps/item/food.json}. */
    public static final DataMapType<Item, Float> FOOD = DataMapType.builder(Lagerkrake.id("food"), Registries.ITEM, ExtraCodecs.POSITIVE_FLOAT)
            .synced(ExtraCodecs.POSITIVE_FLOAT, false).build();
    /** Kisten, die sich an eine gezeigte Kiste anschließen, wenn sie sich berühren. */
    public static final TagKey<Block> CHESTS = TagKey.create(Registries.BLOCK, Lagerkrake.id("chests"));
    /** Blöcke mit Fächern, in die die Krake nie greift, etwa Öfen. */
    public static final TagKey<Block> NO_CHEST = TagKey.create(Registries.BLOCK, Lagerkrake.id("no_chest"));
    /** Steuerungen, die schon den Inhalt anderer Kisten zeigen. */
    public static final TagKey<Block> CONTROLLERS = TagKey.create(Registries.BLOCK, Lagerkrake.id("controllers"));
    public static final TagKey<Block> WORKBENCHES = TagKey.create(Registries.BLOCK, Lagerkrake.id("workbenches"));

    public static final DeferredBlock<KrakenBlock> KRAKEN = BLOCKS.registerBlock("kraken_barrel", KrakenBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2, 6).sound(SoundType.WOOD).noOcclusion());
    public static final DeferredItem<KrakenBlockItem> KRAKEN_ITEM = ITEMS.registerItem("kraken_barrel",
            p -> new KrakenBlockItem(KRAKEN.get(), p), new Item.Properties().stacksTo(1));
    public static final DeferredItem<PointerItem> POINTER = ITEMS.registerItem("pointer", PointerItem::new, new Item.Properties().stacksTo(1));

    /** Zu welcher Krake der Zeigestock gehört. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<GlobalPos>> BOUND = COMPONENTS.registerComponentType("bound",
            b -> b.persistent(GlobalPos.CODEC).networkSynchronized(GlobalPos.STREAM_CODEC));

    public static final Supplier<BlockEntityType<KrakenBlockEntity>> KRAKEN_ENTITY = BLOCK_ENTITIES.register("kraken_barrel",
            () -> BlockEntityType.Builder.of(KrakenBlockEntity::new, KRAKEN.get()).build(null));
    public static final Supplier<MenuType<KrakenMenu>> KRAKEN_MENU = MENUS.register("kraken", () -> IMenuTypeExtension.create(KrakenMenu::new));

    static {
        TABS.register("main", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.lagerkrake"))
                .icon(KRAKEN_ITEM::toStack)
                .displayItems((params, out) -> {
                    out.accept(KRAKEN_ITEM);
                    out.accept(POINTER);
                })
                .build());
    }

    private KrakenContent() {}

    /** Futterwert eines Stücks, 0 wenn die Krake es nicht mag. */
    public static float food(ItemStack stack) {
        Float value = stack.getItemHolder().getData(FOOD);
        return value == null ? 0 : value;
    }

    public static void register(IEventBus bus) {
        COMPONENTS.register(bus);
        BLOCKS.register(bus);
        ITEMS.register(bus);
        BLOCK_ENTITIES.register(bus);
        MENUS.register(bus);
        TABS.register(bus);
    }
}
