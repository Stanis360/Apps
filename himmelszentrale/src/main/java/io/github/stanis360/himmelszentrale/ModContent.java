package io.github.stanis360.himmelszentrale;

import io.github.stanis360.himmelszentrale.screen.ScreenBlock;
import io.github.stanis360.himmelszentrale.screen.ScreenBlockEntity;
import io.github.stanis360.himmelszentrale.screen.ScreenItem;
import io.github.stanis360.himmelszentrale.screen.TabletItem;
import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModContent {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Himmelszentrale.ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Himmelszentrale.ID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(BuiltInRegistries.BLOCK_ENTITY_TYPE, Himmelszentrale.ID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Himmelszentrale.ID);

    public static final DeferredBlock<ScreenBlock> SCREEN = BLOCKS.registerBlock("screen", ScreenBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLUE).strength(1.5f, 12).sound(SoundType.COPPER)
                    .lightLevel(s -> 6).noOcclusion());
    public static final DeferredItem<ScreenItem> SCREEN_ITEM = ITEMS.registerItem("screen", p -> new ScreenItem(SCREEN.get(), p));
    public static final DeferredItem<TabletItem> TABLET = ITEMS.registerItem("tablet", TabletItem::new, new Item.Properties().stacksTo(1));
    public static final Supplier<BlockEntityType<ScreenBlockEntity>> SCREEN_ENTITY = ENTITIES.register("screen",
            () -> BlockEntityType.Builder.of(ScreenBlockEntity::new, SCREEN.get()).build(null));

    static {
        TABS.register("main", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.himmelszentrale"))
                .icon(() -> TABLET.toStack())
                .displayItems((params, out) -> ITEMS.getEntries().forEach(item -> out.accept(item.get())))
                .build());
    }

    private ModContent() {}

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
        TABS.register(bus);
    }
}
