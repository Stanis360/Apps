package io.github.stanis360.schleichrohre;

import io.github.stanis360.schleichrohre.menu.PipeMenu;
import io.github.stanis360.schleichrohre.part.FunnelBlock;
import io.github.stanis360.schleichrohre.part.FunnelBlockEntity;
import io.github.stanis360.schleichrohre.part.PumpItem;
import io.github.stanis360.schleichrohre.part.RelayBlock;
import io.github.stanis360.schleichrohre.part.RelayBlockEntity;
import io.github.stanis360.schleichrohre.part.WrenchItem;
import io.github.stanis360.schleichrohre.pipe.Lane;
import io.github.stanis360.schleichrohre.pipe.PipeBlock;
import io.github.stanis360.schleichrohre.pipe.PipeBlockEntity;
import io.github.stanis360.schleichrohre.pipe.PipeItem;
import java.util.function.Supplier;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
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
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class Content {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Schleichrohre.ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Schleichrohre.ID);
    private static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, Schleichrohre.ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(BuiltInRegistries.BLOCK_ENTITY_TYPE, Schleichrohre.ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(BuiltInRegistries.MENU, Schleichrohre.ID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Schleichrohre.ID);

    public static final TagKey<Item> WRENCHES = Tags.Items.TOOLS_WRENCH;
    /** Blöcke, in die sich kein Rohr legen lässt. */
    public static final TagKey<Block> NO_COVER = TagKey.create(Registries.BLOCK, Schleichrohre.id("no_cover"));

    public static final DeferredBlock<PipeBlock> PIPE = BLOCKS.registerBlock("pipe", PipeBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.METAL)
            .strength(0.3f, 6).sound(SoundType.COPPER).forceSolidOn().pushReaction(PushReaction.BLOCK).isValidSpawn((s, l, p, e) -> s.getValue(PipeBlock.COVERED))
            .isSuffocating((s, l, p) -> s.getValue(PipeBlock.COVERED)).isViewBlocking((s, l, p) -> s.getValue(PipeBlock.COVERED))
            .isRedstoneConductor((s, l, p) -> s.getValue(PipeBlock.COVERED)));
    public static final DeferredBlock<RelayBlock> RELAY = BLOCKS.registerBlock("relay", RelayBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(1.5f, 6).sound(SoundType.COPPER).lightLevel(s -> s.getValue(RelayBlock.LINKED) ? 6 : 0).noOcclusion());
    public static final DeferredBlock<FunnelBlock> FUNNEL = BLOCKS.registerBlock("funnel", FunnelBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(1.5f, 6).sound(SoundType.COPPER).noOcclusion());

    public static final DeferredItem<PipeItem> PIPE_ITEM = ITEMS.registerItem("pipe", p -> new PipeItem(PIPE.get(), p));
    public static final DeferredItem<WrenchItem> WRENCH = ITEMS.registerItem("wrench", WrenchItem::new, new Item.Properties().stacksTo(1));
    public static final DeferredItem<PumpItem> GOLD_PUMP = ITEMS.registerItem("gold_pump", p -> new PumpItem(1, p));
    public static final DeferredItem<PumpItem> DIAMOND_PUMP = ITEMS.registerItem("diamond_pump", p -> new PumpItem(2, p));
    public static final DeferredItem<PumpItem> NETHERITE_PUMP = ITEMS.registerItem("netherite_pump", p -> new PumpItem(3, p), new Item.Properties().rarity(Rarity.RARE).fireResistant());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Lane>> LANE = COMPONENTS.registerComponentType("lane",
            b -> b.persistent(Lane.CODEC).networkSynchronized(Lane.STREAM_CODEC));
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<GlobalPos>> FIRST_RELAY = COMPONENTS.registerComponentType("first_relay",
            b -> b.persistent(GlobalPos.CODEC).networkSynchronized(GlobalPos.STREAM_CODEC));

    public static final Supplier<BlockEntityType<PipeBlockEntity>> PIPE_ENTITY = BLOCK_ENTITIES.register("pipe",
            () -> BlockEntityType.Builder.of(PipeBlockEntity::new, PIPE.get()).build(null));
    public static final Supplier<BlockEntityType<RelayBlockEntity>> RELAY_ENTITY = BLOCK_ENTITIES.register("relay",
            () -> BlockEntityType.Builder.of(RelayBlockEntity::new, RELAY.get()).build(null));
    public static final Supplier<BlockEntityType<FunnelBlockEntity>> FUNNEL_ENTITY = BLOCK_ENTITIES.register("funnel",
            () -> BlockEntityType.Builder.of(FunnelBlockEntity::new, FUNNEL.get()).build(null));
    public static final Supplier<MenuType<PipeMenu>> PIPE_MENU = MENUS.register("pipe", () -> IMenuTypeExtension.create((id, inventory, data) -> new PipeMenu(id, inventory)));

    static {
        ITEMS.registerSimpleBlockItem(RELAY);
        ITEMS.registerSimpleBlockItem(FUNNEL);
        TABS.register("main", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.schleichrohre"))
                .icon(PIPE_ITEM::toStack)
                .displayItems((params, out) -> {
                    out.accept(PIPE_ITEM);
                    out.accept(WRENCH);
                    out.accept(GOLD_PUMP);
                    out.accept(DIAMOND_PUMP);
                    out.accept(NETHERITE_PUMP);
                    out.accept(FUNNEL);
                    out.accept(RELAY);
                })
                .build());
    }

    private Content() {}

    public static void award(ServerPlayer player, String name) {
        AdvancementHolder advancement = player.server.getAdvancements().get(Schleichrohre.id(name));
        if (advancement != null) {
            player.getAdvancements().award(advancement, "done");
        }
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
