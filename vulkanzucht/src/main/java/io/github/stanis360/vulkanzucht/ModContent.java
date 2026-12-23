package io.github.stanis360.vulkanzucht;

import io.github.stanis360.vulkanzucht.block.BowlBlock;
import io.github.stanis360.vulkanzucht.block.CoreBlock;
import io.github.stanis360.vulkanzucht.block.CoreBlockEntity;
import io.github.stanis360.vulkanzucht.block.TapBlockEntity;
import io.github.stanis360.vulkanzucht.block.TurbineBlock;
import io.github.stanis360.vulkanzucht.block.TurbineTier;
import io.github.stanis360.vulkanzucht.item.HintBlockItem;
import io.github.stanis360.vulkanzucht.item.HintItem;
import io.github.stanis360.vulkanzucht.item.UpgradeItem;
import io.github.stanis360.vulkanzucht.item.UpgradeType;
import io.github.stanis360.vulkanzucht.logic.Layer;
import io.github.stanis360.vulkanzucht.logic.VolcanoMath;
import io.github.stanis360.vulkanzucht.menu.CoreMenu;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.stream.IntStream;
import java.util.stream.Stream;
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
import org.jetbrains.annotations.Nullable;

public final class ModContent {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Vulkanzucht.ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Vulkanzucht.ID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES =
            DeferredRegister.create(BuiltInRegistries.BLOCK_ENTITY_TYPE, Vulkanzucht.ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(BuiltInRegistries.MENU, Vulkanzucht.ID);
    private static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Vulkanzucht.ID);

    /** So viel Bruchstein ist ein Stück Futter wert, je Tag futter/1 bis futter/4. */
    private static final int[] FOOD_VALUES = {1, 4, 16, 64};
    private static final List<TagKey<Item>> FOODS = IntStream.rangeClosed(1, FOOD_VALUES.length)
            .mapToObj(i -> ItemTags.create(Vulkanzucht.id("futter/" + i))).toList();
    private static final Map<Layer, TagKey<Item>> LAYERS = new EnumMap<>(Layer.class);

    public static final DeferredBlock<CoreBlock> CORE = BLOCKS.registerBlock("core", CoreBlock::new, machine().lightLevel(s -> 12));
    public static final Map<TurbineTier, DeferredBlock<TurbineBlock>> TURBINES = new EnumMap<>(TurbineTier.class);
    public static final DeferredBlock<BowlBlock> BOWL = BLOCKS.registerBlock("bowl", BowlBlock::new,
            machine().lightLevel(s -> s.getValue(BowlBlock.LIT) ? 15 : 4));

    public static final List<DeferredItem<UpgradeItem>> HEARTS;
    public static final DeferredItem<UpgradeItem> HEAT;
    public static final DeferredItem<UpgradeItem> BELLOWS;
    public static final DeferredItem<UpgradeItem> SAVING;
    public static final DeferredItem<UpgradeItem> SELF_FEEDING;
    public static final DeferredItem<HintItem> EMBER;
    public static final DeferredItem<HintItem> GLASS;

    static {
        for (Layer layer : Layer.values()) {
            LAYERS.put(layer, ItemTags.create(Vulkanzucht.id("schicht/" + layer.key())));
        }
        ITEMS.register("core", () -> new HintBlockItem(CORE.get(), "block.vulkanzucht.core.hint", new Item.Properties().stacksTo(1)));
        for (TurbineTier tier : TurbineTier.values()) {
            DeferredBlock<TurbineBlock> block = BLOCKS.registerBlock(tier.id(), p -> new TurbineBlock(tier, p), machine().lightLevel(s -> 5));
            TURBINES.put(tier, block);
            ITEMS.register(tier.id(), () -> new HintBlockItem(block.get(), "block.vulkanzucht.turbine.hint", new Item.Properties()));
        }
        ITEMS.register("bowl", () -> new HintBlockItem(BOWL.get(), "block.vulkanzucht.bowl.hint", new Item.Properties()));
        HEARTS = IntStream.rangeClosed(2, VolcanoMath.MAX_TIER)
                .mapToObj(t -> upgrade("heart_tier_" + t, UpgradeType.HEART, t)).toList();
        HEAT = upgrade("heat_upgrade", UpgradeType.HEAT, 0);
        BELLOWS = upgrade("bellows_upgrade", UpgradeType.BELLOWS, 0);
        SAVING = upgrade("saving_upgrade", UpgradeType.SAVING, 0);
        SELF_FEEDING = upgrade("self_feeding", UpgradeType.SELF_FEEDING, 0);
        EMBER = ITEMS.registerItem("ember", HintItem::new, new Item.Properties().fireResistant());
        GLASS = ITEMS.registerItem("glass", HintItem::new, new Item.Properties().fireResistant());
    }

    public static final Supplier<BlockEntityType<CoreBlockEntity>> CORE_ENTITY = ENTITIES.register("core",
            () -> BlockEntityType.Builder.of(CoreBlockEntity::new, CORE.get()).build(null));
    public static final Supplier<BlockEntityType<TapBlockEntity>> TAP_ENTITY = ENTITIES.register("tap",
            () -> BlockEntityType.Builder.of(TapBlockEntity::new, Stream.concat(TURBINES.values().stream(), Stream.of(BOWL))
                    .map(DeferredBlock::get).toArray(Block[]::new)).build(null));
    public static final Supplier<MenuType<CoreMenu>> CORE_MENU =
            MENUS.register("core", () -> IMenuTypeExtension.create(CoreMenu::new));

    static {
        TABS.register("main", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.vulkanzucht"))
                .icon(() -> CORE.toStack())
                .displayItems((params, out) -> ITEMS.getEntries().forEach(item -> out.accept(item.get())))
                .build());
    }

    private ModContent() {}

    private static BlockBehaviour.Properties machine() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(2.5f, 1200).sound(SoundType.POLISHED_DEEPSLATE).noOcclusion();
    }

    private static DeferredItem<UpgradeItem> upgrade(String name, UpgradeType type, int tier) {
        return ITEMS.registerItem(name, p -> new UpgradeItem(type, tier, p), new Item.Properties().stacksTo(16).fireResistant());
    }

    /** Futterwert in Bruchstein, 0 wenn der Vulkan es nicht mag. */
    public static int foodValue(ItemStack stack) {
        for (int i = FOODS.size() - 1; i >= 0; i--) {
            if (stack.is(FOODS.get(i))) {
                return FOOD_VALUES[i];
            }
        }
        return 0;
    }

    /** Aus welcher Schicht dieser Gegenstand eine macht. Schlacke entsteht von selbst und braucht nichts. */
    @Nullable
    public static Layer layerOf(ItemStack stack) {
        return stack.isEmpty() ? null : Arrays.stream(Layer.values()).filter(layer -> stack.is(LAYERS.get(layer))).findFirst().orElse(null);
    }

    public static TagKey<Item> layerTag(Layer layer) {
        return LAYERS.get(layer);
    }

    public static int foodTiers() {
        return FOODS.size();
    }

    public static TagKey<Item> foodTag(int index) {
        return FOODS.get(index);
    }

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
        MENUS.register(bus);
        TABS.register(bus);
    }
}
