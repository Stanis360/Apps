package io.github.stanis360.ameisenstaat;

import io.github.stanis360.ameisenstaat.block.AntGlassBlock;
import io.github.stanis360.ameisenstaat.block.NestBlock;
import io.github.stanis360.ameisenstaat.block.NestBlockEntity;
import io.github.stanis360.ameisenstaat.item.HintBlockItem;
import io.github.stanis360.ameisenstaat.item.QueenItem;
import io.github.stanis360.ameisenstaat.logic.AntMath;
import io.github.stanis360.ameisenstaat.logic.Queen;
import io.github.stanis360.ameisenstaat.logic.Species;
import io.github.stanis360.ameisenstaat.menu.NestMenu;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.TagKey;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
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

public final class ModContent {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Ameisenstaat.ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Ameisenstaat.ID);
    private static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, Ameisenstaat.ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(BuiltInRegistries.BLOCK_ENTITY_TYPE, Ameisenstaat.ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(BuiltInRegistries.MENU, Ameisenstaat.ID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Ameisenstaat.ID);

    /** Futter, das sich das Volk auch selbst aus angeschlossenen Kisten holt, aus {@code data_maps/item/ant_food.json}. */
    public static final DataMapType<Item, Float> ANT_FOOD = DataMapType.builder(Ameisenstaat.id("ant_food"), Registries.ITEM, ExtraCodecs.POSITIVE_FLOAT)
            .synced(ExtraCodecs.POSITIVE_FLOAT, false).build();
    /** Womit sich eine wilde Königin dieser Art anlocken lässt. */
    public static final Map<Species, TagKey<Item>> LURES = new EnumMap<>(Species.class);
    /** Kisten, die ohne Einstellung mitmachen und über die der Staat weitere Kisten erreicht. */
    public static final TagKey<Block> CHESTS = TagKey.create(Registries.BLOCK, Ameisenstaat.id("chests"));
    /** Blöcke mit Fächern, die nie als Kiste zählen, etwa Rohre. */
    public static final TagKey<Block> NO_CHEST = TagKey.create(Registries.BLOCK, Ameisenstaat.id("no_chest"));
    public static final TagKey<Block> NO_HARVEST = TagKey.create(Registries.BLOCK, Ameisenstaat.id("no_harvest"));
    public static final TagKey<Item> ORES = TagKey.create(Registries.ITEM, Ameisenstaat.id("smelts_like_ore"));

    static {
        for (Species species : Species.values()) {
            LURES.put(species, TagKey.create(Registries.ITEM, Ameisenstaat.id("lures/" + species.getSerializedName())));
        }
    }

    private static BlockBehaviour.Properties glass() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(1, 6).sound(SoundType.GLASS).lightLevel(s -> 6).noOcclusion()
                .isViewBlocking((state, level, pos) -> false).isSuffocating((state, level, pos) -> false);
    }

    public static final DeferredBlock<AntGlassBlock> GLASS = BLOCKS.registerBlock("ant_glass", AntGlassBlock::new, glass());
    public static final DeferredBlock<NestBlock> NEST = BLOCKS.registerBlock("nest", NestBlock::new, glass());
    public static final DeferredItem<HintBlockItem> NEST_ITEM = ITEMS.registerItem("nest", p -> new HintBlockItem(NEST.get(), p), new Item.Properties().stacksTo(1));
    public static final DeferredItem<HintBlockItem> GLASS_ITEM = ITEMS.registerItem("ant_glass", p -> new HintBlockItem(GLASS.get(), p));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Queen>> QUEEN_DATA = COMPONENTS.registerComponentType("queen",
            b -> b.persistent(Queen.CODEC).networkSynchronized(Queen.STREAM_CODEC));
    public static final DeferredItem<QueenItem> QUEEN = ITEMS.registerItem("queen", QueenItem::new, new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON));

    public static final Supplier<BlockEntityType<NestBlockEntity>> NEST_ENTITY = BLOCK_ENTITIES.register("nest",
            () -> BlockEntityType.Builder.of(NestBlockEntity::new, NEST.get()).build(null));
    public static final Supplier<MenuType<NestMenu>> NEST_MENU = MENUS.register("nest", () -> IMenuTypeExtension.create(NestMenu::new));

    static {
        TABS.register("main", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.ameisenstaat"))
                .icon(QUEEN::toStack)
                .displayItems((params, out) -> {
                    out.accept(NEST_ITEM);
                    out.accept(GLASS_ITEM);
                    for (Species species : Species.values()) {
                        out.accept(QueenItem.stack(new Queen(species, species, 3, 3, 3, 3, 1)));
                    }
                    int max = AntMath.MAX_GENE;
                    out.accept(QueenItem.stack(new Queen(Species.FIRE, Species.WANDERER, max, max, max, max, 30)));
                })
                .build());
    }

    private ModContent() {}

    /** Futterwert dieses Stücks, 0 wenn Ameisen es nicht mögen. */
    public static double food(ItemStack stack) {
        double snack = snack(stack);
        if (snack > 0) {
            return snack;
        }
        FoodProperties food = stack.getFoodProperties(null);
        return food == null ? 0 : food.nutrition();
    }

    /** Wie {@link #food}, aber nur für alltägliches Futter. Nur das holt sich das Volk ungefragt. */
    public static double snack(ItemStack stack) {
        Float value = stack.getItemHolder().getData(ANT_FOOD);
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
