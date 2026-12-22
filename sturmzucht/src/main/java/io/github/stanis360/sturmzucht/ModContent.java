package io.github.stanis360.sturmzucht;

import io.github.stanis360.sturmzucht.block.KettleBlock;
import io.github.stanis360.sturmzucht.block.KettleBlockEntity;
import io.github.stanis360.sturmzucht.block.MastBlock;
import io.github.stanis360.sturmzucht.block.MastBlockEntity;
import io.github.stanis360.sturmzucht.block.MastTier;
import io.github.stanis360.sturmzucht.item.HintBlockItem;
import io.github.stanis360.sturmzucht.item.UpgradeItem;
import io.github.stanis360.sturmzucht.item.UpgradeType;
import io.github.stanis360.sturmzucht.logic.StormMath;
import io.github.stanis360.sturmzucht.menu.KettleMenu;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.stream.IntStream;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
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
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModContent {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Sturmzucht.ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Sturmzucht.ID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES =
            DeferredRegister.create(BuiltInRegistries.BLOCK_ENTITY_TYPE, Sturmzucht.ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(BuiltInRegistries.MENU, Sturmzucht.ID);
    private static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Sturmzucht.ID);

    /** Staub nach Stärke, der erste Eintrag ist Stufe 1. */
    private static final List<TagKey<Item>> DUSTS = IntStream.rangeClosed(1, StormMath.maxDust())
            .mapToObj(i -> ItemTags.create(Sturmzucht.id("dust/" + i))).toList();

    public static final DeferredBlock<KettleBlock> KETTLE = BLOCKS.registerBlock("kettle", KettleBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(2.5f, 1200).sound(SoundType.COPPER)
                    .lightLevel(s -> 9).noOcclusion());
    public static final Map<MastTier, DeferredBlock<MastBlock>> MASTS = new EnumMap<>(MastTier.class);

    public static final List<DeferredItem<UpgradeItem>> HEARTS;
    public static final DeferredItem<UpgradeItem> POWER = upgrade("power_upgrade", UpgradeType.POWER, 0);
    public static final DeferredItem<UpgradeItem> SPEED = upgrade("speed_upgrade", UpgradeType.SPEED, 0);
    public static final DeferredItem<UpgradeItem> SAVING = upgrade("saving_upgrade", UpgradeType.SAVING, 0);
    public static final DeferredItem<UpgradeItem> COIL = upgrade("heating_coil", UpgradeType.COIL, 0);

    static {
        ITEMS.register("kettle", () -> new HintBlockItem(KETTLE.get(), "block.sturmzucht.kettle.hint", new Item.Properties()));
        for (MastTier tier : MastTier.values()) {
            DeferredBlock<MastBlock> block = BLOCKS.registerBlock(tier.id(), p -> new MastBlock(tier, p),
                    BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(2.5f, 1200).sound(SoundType.COPPER)
                            .lightLevel(s -> 7).noOcclusion());
            MASTS.put(tier, block);
            ITEMS.register(tier.id(), () -> new HintBlockItem(block.get(), "block.sturmzucht.mast.hint", new Item.Properties()));
        }
        HEARTS = IntStream.rangeClosed(2, StormMath.MAX_TIER)
                .mapToObj(t -> upgrade("heart_tier_" + t, UpgradeType.HEART, t)).toList();
    }

    public static final Supplier<BlockEntityType<KettleBlockEntity>> KETTLE_ENTITY = ENTITIES.register("kettle",
            () -> BlockEntityType.Builder.of(KettleBlockEntity::new, KETTLE.get()).build(null));
    public static final Supplier<BlockEntityType<MastBlockEntity>> MAST_ENTITY = ENTITIES.register("mast",
            () -> BlockEntityType.Builder.of(MastBlockEntity::new,
                    MASTS.values().stream().map(DeferredBlock::get).toArray(Block[]::new)).build(null));
    public static final Supplier<MenuType<KettleMenu>> KETTLE_MENU =
            MENUS.register("kettle", () -> IMenuTypeExtension.create(KettleMenu::new));

    static {
        TABS.register("main", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.sturmzucht"))
                .icon(() -> KETTLE.toStack())
                .displayItems((params, out) -> ITEMS.getEntries().forEach(item -> out.accept(item.get())))
                .build());
    }

    private ModContent() {}

    private static DeferredItem<UpgradeItem> upgrade(String name, UpgradeType type, int tier) {
        return ITEMS.registerItem(name, p -> new UpgradeItem(type, tier, p), new Item.Properties().stacksTo(16));
    }

    /** Stufe des Staubs, 0 wenn der Gegenstand keiner ist. */
    public static int dustTier(ItemStack stack) {
        for (int i = DUSTS.size(); i > 0; i--) {
            if (stack.is(DUSTS.get(i - 1))) {
                return i;
            }
        }
        return 0;
    }

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
        MENUS.register(bus);
        TABS.register(bus);
    }
}
