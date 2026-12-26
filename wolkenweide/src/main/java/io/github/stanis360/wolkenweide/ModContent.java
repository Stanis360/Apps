package io.github.stanis360.wolkenweide;

import com.mojang.serialization.Codec;
import io.github.stanis360.wolkenweide.animal.Decor;
import io.github.stanis360.wolkenweide.animal.Species;
import io.github.stanis360.wolkenweide.block.AnchorBlock;
import io.github.stanis360.wolkenweide.block.AnchorBlockEntity;
import io.github.stanis360.wolkenweide.block.CloudBlock;
import io.github.stanis360.wolkenweide.item.AnchorItem;
import io.github.stanis360.wolkenweide.item.AnimalItem;
import io.github.stanis360.wolkenweide.item.HintItem;
import io.github.stanis360.wolkenweide.item.LassoItem;
import io.github.stanis360.wolkenweide.logic.PastureMath;
import io.github.stanis360.wolkenweide.menu.AnchorMenu;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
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
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.datamaps.DataMapType;

public final class ModContent {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Wolkenweide.ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Wolkenweide.ID);
    private static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, Wolkenweide.ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wolkenweide.ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(BuiltInRegistries.MENU, Wolkenweide.ID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Wolkenweide.ID);

    /** Wie satt ein Stück macht, aus {@code data_maps/item/feed.json}. */
    public static final DataMapType<Item, Integer> FEED = DataMapType.builder(Wolkenweide.id("feed"), Registries.ITEM, ExtraCodecs.POSITIVE_INT)
            .synced(ExtraCodecs.POSITIVE_INT, false).build();
    /** Welches Tier im Wölkchen sitzt. */
    public static final Supplier<DataComponentType<String>> ANIMAL = COMPONENTS.registerComponentType("animal",
            b -> b.persistent(Codec.STRING).networkSynchronized(ByteBufCodecs.STRING_UTF8));

    public static final DeferredBlock<AnchorBlock> ANCHOR = BLOCKS.registerBlock("cloud_anchor", AnchorBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2, 6).sound(SoundType.WOOD).noOcclusion());
    public static final DeferredItem<AnchorItem> ANCHOR_ITEM = ITEMS.registerItem("cloud_anchor", p -> new AnchorItem(ANCHOR.get(), p), new Item.Properties().stacksTo(16));
    public static final DeferredBlock<CloudBlock> CLOUD = BLOCKS.registerBlock("cloud_block", CloudBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).strength(0.3f).sound(SoundType.WOOL));
    public static final DeferredItem<BlockItem> CLOUD_ITEM = ITEMS.registerSimpleBlockItem(CLOUD);
    public static final DeferredBlock<Block> CRYSTAL_WOOL = BLOCKS.registerSimpleBlock("crystal_wool",
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(0.8f).sound(SoundType.AMETHYST).lightLevel(s -> 11));
    public static final DeferredItem<BlockItem> CRYSTAL_WOOL_ITEM = ITEMS.registerSimpleBlockItem(CRYSTAL_WOOL);

    public static final DeferredItem<LassoItem> LASSO = ITEMS.registerItem("lasso", LassoItem::new, new Item.Properties().durability(128));
    public static final DeferredItem<AnimalItem> ANIMAL_ITEM = ITEMS.registerItem("cloud_animal", AnimalItem::new, new Item.Properties().stacksTo(16));
    public static final DeferredItem<HintItem> FLUFF = ITEMS.registerItem("cloud_fluff", HintItem::new);
    public static final Map<Decor, DeferredItem<HintItem>> DECOR = new EnumMap<>(Decor.class);
    /** Wolkenherzen für Stufe 2 bis 5. */
    public static final List<DeferredItem<HintItem>> HEARTS = new ArrayList<>();
    public static final DeferredItem<HintItem> RESCUE;
    public static final DeferredItem<HintItem> FLEECE;

    static {
        for (int tier = 2; tier <= PastureMath.MAX_TIER; tier++) {
            HEARTS.add(ITEMS.registerItem("cloud_heart_" + tier, HintItem::new, new Item.Properties().stacksTo(1)
                    .rarity(tier < 4 ? Rarity.UNCOMMON : tier == 4 ? Rarity.RARE : Rarity.EPIC)));
        }
        for (Decor decor : Decor.values()) {
            DECOR.put(decor, ITEMS.registerItem("decor_" + decor.id, HintItem::new, new Item.Properties().stacksTo(1)));
        }
        RESCUE = ITEMS.registerItem("rescue_cloud", HintItem::new, new Item.Properties().stacksTo(16));
        FLEECE = ITEMS.registerItem("golden_fleece", HintItem::new, new Item.Properties().rarity(Rarity.EPIC).fireResistant());
    }

    public static final Supplier<BlockEntityType<AnchorBlockEntity>> ANCHOR_ENTITY = BLOCK_ENTITIES.register("cloud_anchor",
            () -> BlockEntityType.Builder.of(AnchorBlockEntity::new, ANCHOR.get()).build(null));
    public static final Supplier<MenuType<AnchorMenu>> ANCHOR_MENU = MENUS.register("cloud_anchor", () -> IMenuTypeExtension.create(AnchorMenu::new));

    static {
        TABS.register("main", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.wolkenweide"))
                .icon(ANCHOR_ITEM::toStack)
                .displayItems((params, out) -> {
                    ITEMS.getEntries().stream().filter(item -> item.get() != ANIMAL_ITEM.get()).forEach(item -> out.accept(item.get()));
                    for (Species species : Species.values()) {
                        out.accept(animal(species));
                    }
                })
                .build());
    }

    private ModContent() {}

    public static ItemStack animal(Species species) {
        ItemStack stack = ANIMAL_ITEM.toStack();
        stack.set(ANIMAL, species.id);
        return stack;
    }

    /** Futterwert eines Stücks, 0 wenn kein Tier es frisst. */
    public static int feed(ItemStack stack) {
        Integer value = stack.getItemHolder().getData(FEED);
        return value == null ? 0 : value;
    }

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        COMPONENTS.register(bus);
        ITEMS.register(bus);
        BLOCK_ENTITIES.register(bus);
        MENUS.register(bus);
        TABS.register(bus);
    }
}
