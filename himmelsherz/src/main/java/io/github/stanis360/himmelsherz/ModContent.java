package io.github.stanis360.himmelsherz;

import io.github.stanis360.himmelsherz.block.PedestalBlock;
import io.github.stanis360.himmelsherz.block.PedestalBlockEntity;
import io.github.stanis360.himmelsherz.block.PillarBlock;
import io.github.stanis360.himmelsherz.item.HeartItem;
import io.github.stanis360.himmelsherz.item.PedestalItem;
import io.github.stanis360.himmelsherz.menu.PedestalMenu;
import java.util.function.Supplier;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.CustomData;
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
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Himmelsherz.ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Himmelsherz.ID);
    private static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, Himmelsherz.ID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(BuiltInRegistries.BLOCK_ENTITY_TYPE, Himmelsherz.ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(BuiltInRegistries.MENU, Himmelsherz.ID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Himmelsherz.ID);

    /** Was das brennende Herz endlos liefern darf. */
    public static final TagKey<Item> ENDLESS = ItemTags.create(Himmelsherz.id("endless"));

    public static final DeferredBlock<PedestalBlock> PEDESTAL = BLOCKS.registerBlock("pedestal", PedestalBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLUE).strength(4, 3_600_000).sound(SoundType.AMETHYST)
                    .lightLevel(s -> 12).noOcclusion());
    public static final DeferredBlock<PillarBlock> PILLAR = BLOCKS.registerBlock("pillar", PillarBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ).strength(3, 1200).sound(SoundType.AMETHYST)
                    .lightLevel(s -> 10).noOcclusion());
    public static final DeferredItem<PedestalItem> PEDESTAL_ITEM = ITEMS.registerItem("pedestal", p -> new PedestalItem(PEDESTAL.get(), p),
            new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant());
    public static final DeferredItem<BlockItem> PILLAR_ITEM = ITEMS.registerSimpleBlockItem(PILLAR);
    public static final DeferredItem<HeartItem> HEART = ITEMS.registerItem("himmelsherz", HeartItem::new,
            new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant());

    /** Was der Sockel beim Abbauen behält. Darin stecken viele Stunden Arbeit. */
    public static final Supplier<DataComponentType<CustomData>> PROGRESS = COMPONENTS.registerComponentType("progress",
            b -> b.persistent(CustomData.CODEC).networkSynchronized(CustomData.STREAM_CODEC));
    public static final Supplier<BlockEntityType<PedestalBlockEntity>> PEDESTAL_ENTITY = ENTITIES.register("pedestal",
            () -> BlockEntityType.Builder.of(PedestalBlockEntity::new, PEDESTAL.get()).build(null));
    public static final Supplier<MenuType<PedestalMenu>> PEDESTAL_MENU =
            MENUS.register("pedestal", () -> IMenuTypeExtension.create(PedestalMenu::new));

    static {
        TABS.register("main", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.himmelsherz"))
                .icon(() -> HEART.toStack())
                .displayItems((params, out) -> ITEMS.getEntries().forEach(item -> out.accept(item.get())))
                .build());
    }

    private ModContent() {}

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        COMPONENTS.register(bus);
        ENTITIES.register(bus);
        MENUS.register(bus);
        TABS.register(bus);
    }
}
