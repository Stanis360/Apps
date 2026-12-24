package io.github.stanis360.beutegolem;

import io.github.stanis360.beutegolem.block.GateBlock;
import io.github.stanis360.beutegolem.block.GateBlockEntity;
import io.github.stanis360.beutegolem.entity.GolemEntity;
import io.github.stanis360.beutegolem.item.BodyItem;
import io.github.stanis360.beutegolem.item.GateItem;
import io.github.stanis360.beutegolem.item.HintItem;
import io.github.stanis360.beutegolem.item.Rune;
import io.github.stanis360.beutegolem.item.RuneItem;
import io.github.stanis360.beutegolem.menu.GateMenu;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.SimpleTier;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.datamaps.DataMapType;

public final class ModContent {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Beutegolem.ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Beutegolem.ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(BuiltInRegistries.BLOCK_ENTITY_TYPE, Beutegolem.ID);
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(BuiltInRegistries.ENTITY_TYPE, Beutegolem.ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(BuiltInRegistries.MENU, Beutegolem.ID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Beutegolem.ID);

    /** Wie viel Leben ein Stück beim Flicken zurückgibt, aus {@code data_maps/item/patch.json}. */
    public static final DataMapType<Item, Float> PATCH = DataMapType.builder(Beutegolem.id("patch"), Registries.ITEM, ExtraCodecs.POSITIVE_FLOAT)
            .synced(ExtraCodecs.POSITIVE_FLOAT, false).build();

    public static final DeferredBlock<GateBlock> GATE = BLOCKS.registerBlock("gate", GateBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(3, 1200).sound(SoundType.DEEPSLATE_BRICKS)
                    .lightLevel(s -> 9).noOcclusion());
    public static final DeferredItem<GateItem> GATE_ITEM = ITEMS.registerItem("gate", p -> new GateItem(GATE.get(), p), new Item.Properties().stacksTo(1));
    public static final DeferredItem<HintItem> CORE = ITEMS.registerItem("golem_core", HintItem::new);

    public static final DeferredItem<HintItem> WILD_HEART = ITEMS.registerItem("wild_heart", HintItem::new, new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final DeferredItem<HintItem> EMBER_HEART = ITEMS.registerItem("ember_heart", HintItem::new, new Item.Properties().rarity(Rarity.RARE).fireResistant());
    public static final DeferredItem<HintItem> VOID_HEART = ITEMS.registerItem("void_heart", HintItem::new, new Item.Properties().rarity(Rarity.EPIC));

    public static final List<DeferredItem<BodyItem>> BODIES = new ArrayList<>();
    public static final DeferredItem<Item> BLANK_RUNE = ITEMS.registerSimpleItem("blank_rune");
    public static final Map<Rune, DeferredItem<RuneItem>> RUNES = new EnumMap<>(Rune.class);

    static {
        for (String name : new String[] {"deepslate", "blackstone", "obsidian", "star"}) {
            int tier = BODIES.size() + 1;
            BODIES.add(ITEMS.registerItem("body_" + name, p -> new BodyItem(tier, p),
                    new Item.Properties().stacksTo(1).rarity(tier < 3 ? Rarity.UNCOMMON : Rarity.EPIC).fireResistant()));
        }
        for (Rune rune : Rune.values()) {
            RUNES.put(rune, ITEMS.registerItem("rune_" + rune.id(), p -> new RuneItem(rune, p)));
        }
    }

    // Waffen, die nur der Golem findet. Damit rüstet er sich zum Teil selbst aus.
    private static final Tier GRAVE = new SimpleTier(BlockTags.INCORRECT_FOR_DIAMOND_TOOL, 1400, 8, 4, 14, () -> Ingredient.of(WILD_HEART));
    private static final Tier EMBER = new SimpleTier(BlockTags.INCORRECT_FOR_NETHERITE_TOOL, 2400, 9, 6, 16, () -> Ingredient.of(EMBER_HEART));
    private static final Tier VOID = new SimpleTier(BlockTags.INCORRECT_FOR_NETHERITE_TOOL, 4000, 10, 12, 20, () -> Ingredient.of(VOID_HEART));
    public static final DeferredItem<AxeItem> GRAVE_SPLITTER = ITEMS.registerItem("grave_splitter",
            p -> new AxeItem(GRAVE, p), new Item.Properties().rarity(Rarity.UNCOMMON).attributes(AxeItem.createAttributes(GRAVE, 5, -2.9f)));
    public static final DeferredItem<SwordItem> EMBER_BLADE = ITEMS.registerItem("ember_blade",
            p -> new SwordItem(EMBER, p), new Item.Properties().rarity(Rarity.RARE).fireResistant().attributes(SwordItem.createAttributes(EMBER, 3, -2.2f)));
    public static final DeferredItem<SwordItem> VOID_BREAKER = ITEMS.registerItem("void_breaker",
            p -> new SwordItem(VOID, p), new Item.Properties().rarity(Rarity.EPIC).fireResistant().attributes(SwordItem.createAttributes(VOID, 3, -2.6f)));

    public static final Supplier<BlockEntityType<GateBlockEntity>> GATE_ENTITY = BLOCK_ENTITIES.register("gate",
            () -> BlockEntityType.Builder.of(GateBlockEntity::new, GATE.get()).build(null));
    /** Steht nur zur Zierde am Tor. Alles Wichtige liegt im Block, deshalb wird er nie gespeichert. */
    public static final Supplier<EntityType<GolemEntity>> GOLEM = ENTITIES.register("golem",
            () -> EntityType.Builder.<GolemEntity>of(GolemEntity::new, MobCategory.MISC).sized(0.95f, 2.45f).eyeHeight(2.05f)
                    .noSave().noSummon().fireImmune().clientTrackingRange(8).build("beutegolem:golem"));
    public static final Supplier<MenuType<GateMenu>> GATE_MENU = MENUS.register("gate", () -> IMenuTypeExtension.create(GateMenu::new));

    static {
        TABS.register("main", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.beutegolem"))
                .icon(CORE::toStack)
                .displayItems((params, out) -> ITEMS.getEntries().forEach(item -> out.accept(item.get())))
                .build());
    }

    private ModContent() {}

    public static float patch(ItemStack stack) {
        Float value = stack.getItemHolder().getData(PATCH);
        return value == null ? 0 : value;
    }

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        BLOCK_ENTITIES.register(bus);
        ENTITIES.register(bus);
        MENUS.register(bus);
        TABS.register(bus);
    }
}
