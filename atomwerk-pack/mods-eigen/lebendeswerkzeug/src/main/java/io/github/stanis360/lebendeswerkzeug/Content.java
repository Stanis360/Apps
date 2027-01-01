package io.github.stanis360.lebendeswerkzeug;

import io.github.stanis360.lebendeswerkzeug.egg.EggBlock;
import io.github.stanis360.lebendeswerkzeug.egg.EggBlockEntity;
import io.github.stanis360.lebendeswerkzeug.egg.SparkBlock;
import io.github.stanis360.lebendeswerkzeug.logic.LifeMath;
import io.github.stanis360.lebendeswerkzeug.offshoot.Gene;
import io.github.stanis360.lebendeswerkzeug.offshoot.Kind;
import io.github.stanis360.lebendeswerkzeug.offshoot.OffshootBlock;
import io.github.stanis360.lebendeswerkzeug.offshoot.OffshootBlockEntity;
import io.github.stanis360.lebendeswerkzeug.offshoot.OffshootItem;
import io.github.stanis360.lebendeswerkzeug.offshoot.OffshootMenu;
import io.github.stanis360.lebendeswerkzeug.tool.Food;
import io.github.stanis360.lebendeswerkzeug.tool.Life;
import io.github.stanis360.lebendeswerkzeug.tool.LivingToolItem;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.datamaps.DataMapType;

public final class Content {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(LebendesWerkzeug.ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(LebendesWerkzeug.ID);
    private static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, LebendesWerkzeug.ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(BuiltInRegistries.BLOCK_ENTITY_TYPE, LebendesWerkzeug.ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(BuiltInRegistries.MENU, LebendesWerkzeug.ID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, LebendesWerkzeug.ID);

    /** Hält das Ei warm. Blöcke mit an und aus zählen nur, wenn sie an sind. */
    public static final TagKey<Block> WARM = TagKey.create(Registries.BLOCK, LebendesWerkzeug.id("warm"));
    /** Wird nie als Fläche, Ader oder Baum mitgenommen. */
    /** Stein, aus dem auch Erzkrümel fallen. Ohne ein Pack, das ihn füllt, ist der Tag leer. */
    public static final TagKey<Block> CRUMBLY = TagKey.create(Registries.BLOCK, LebendesWerkzeug.id("crumbly"));
    public static final TagKey<Block> NEVER_WIDE = TagKey.create(Registries.BLOCK, LebendesWerkzeug.id("never_wide"));
    /** Lässt der Nager-Ableger stehen. */
    public static final TagKey<Block> NOT_NIBBLED = TagKey.create(Registries.BLOCK, LebendesWerkzeug.id("not_nibbled"));
    public static final DataMapType<Item, Food> FOOD = DataMapType.builder(LebendesWerkzeug.id("food"), Registries.ITEM, Food.CODEC).synced(Food.CODEC, true).build();

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Life>> LIFE = COMPONENTS.registerComponentType("life",
            b -> b.persistent(Life.CODEC).networkSynchronized(ByteBufCodecs.fromCodec(Life.CODEC)).cacheEncoding());
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Gene>> GENE = COMPONENTS.registerComponentType("gene",
            b -> b.persistent(Gene.CODEC).networkSynchronized(ByteBufCodecs.fromCodec(Gene.CODEC)));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ItemContainerContents>> POUCH = COMPONENTS.registerComponentType("pouch",
            b -> b.persistent(ItemContainerContents.CODEC).networkSynchronized(ItemContainerContents.STREAM_CODEC).cacheEncoding());

    public static final DeferredItem<LivingToolItem> TOOL = ITEMS.registerItem("living_tool", LivingToolItem::new,
            new Item.Properties().stacksTo(1).fireResistant().rarity(Rarity.RARE));

    public static final DeferredBlock<EggBlock> EGG = BLOCKS.registerBlock("metal_egg", EggBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(0.8f).sound(SoundType.COPPER).noOcclusion().pushReaction(PushReaction.DESTROY));
    public static final DeferredItem<BlockItem> EGG_ITEM = ITEMS.registerSimpleBlockItem(EGG, new Item.Properties().stacksTo(1));
    public static final DeferredBlock<SparkBlock> SPARK = BLOCKS.registerBlock("spark", SparkBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.NONE).instabreak().noCollission().noOcclusion().replaceable().lightLevel(s -> 14).sound(SoundType.AMETHYST_CLUSTER)
                    .noLootTable().pushReaction(PushReaction.DESTROY));

    public static final Map<Kind, DeferredBlock<OffshootBlock>> OFFSHOOT_BLOCKS = new EnumMap<>(Kind.class);
    public static final Map<Kind, DeferredItem<OffshootItem>> OFFSHOOTS = new EnumMap<>(Kind.class);

    static {
        for (Kind kind : Kind.values()) {
            var block = BLOCKS.registerBlock(kind.id(), p -> new OffshootBlock(kind, p),
                    BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(1, 8).sound(SoundType.COPPER).noOcclusion());
            OFFSHOOT_BLOCKS.put(kind, block);
            OFFSHOOTS.put(kind, ITEMS.registerItem(kind.id(), p -> new OffshootItem(block.get(), p)));
        }
    }

    public static final Supplier<BlockEntityType<EggBlockEntity>> EGG_ENTITY = BLOCK_ENTITIES.register("metal_egg",
            () -> BlockEntityType.Builder.of(EggBlockEntity::new, EGG.get()).build(null));
    public static final Supplier<BlockEntityType<OffshootBlockEntity>> OFFSHOOT_ENTITY = BLOCK_ENTITIES.register("offshoot",
            () -> BlockEntityType.Builder.of(OffshootBlockEntity::new, OFFSHOOT_BLOCKS.values().stream().map(DeferredBlock::get).toArray(Block[]::new)).build(null));
    public static final Supplier<MenuType<OffshootMenu>> OFFSHOOT_MENU = MENUS.register("offshoot", () -> IMenuTypeExtension.create(OffshootMenu::new));

    static {
        TABS.register("main", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.lebendeswerkzeug"))
                .icon(TOOL::toStack)
                .displayItems((params, out) -> {
                    out.accept(EGG_ITEM);
                    for (int stage = 1; stage <= LifeMath.STAGES; stage++) {
                        out.accept(grown(stage));
                    }
                    OFFSHOOTS.values().forEach(out::accept);
                })
                .build());
    }

    private Content() {}

    /** Ein sattes Werkzeug ohne Übung auf dieser Stufe. */
    public static ItemStack grown(int stage) {
        ItemStack stack = TOOL.toStack();
        Life.Edit life = Life.NEWBORN.edit();
        life.stage = stage;
        life.food = LifeMath.maxFood(stage);
        life.save(stack);
        return stack;
    }

    /** Ersetzt Just Dire Things: Fehlt die Mod, wird aus ihren Sachen in alten Welten das Nächstbeste, statt dass sie verschwinden. */
    private static void adopt() {
        if (ModList.get().isLoaded("justdirethings")) {
            return;
        }
        for (String tier : List.of("t1", "t2")) {
            alias(BLOCKS, "blockbreaker" + tier, own("nibbler"));
            alias(BLOCKS, "blockplacer" + tier, own("setter"));
            alias(BLOCKS, "clicker" + tier, own("tapper"));
            alias(ITEMS, "blockbreaker" + tier, own("nibbler"));
            alias(ITEMS, "blockplacer" + tier, own("setter"));
            alias(ITEMS, "clicker" + tier, own("tapper"));
            alias(BLOCK_ENTITIES, "blockbreaker" + tier, own("offshoot"));
            alias(BLOCK_ENTITIES, "blockplacer" + tier, own("offshoot"));
            alias(BLOCK_ENTITIES, "clicker" + tier, own("offshoot"));
        }
        metal("ferricore", "ferricore_ingot", "iron", "iron_ingot", "raw_iron");
        metal("blazegold", "blazegold_ingot", "golden", "gold_ingot", "raw_gold");
        metal("celestigem", "celestigem", "diamond", "diamond", null);
        metal("eclipsealloy", "eclipsealloy_ingot", "netherite", "netherite_ingot", "netherite_scrap");
    }

    private static void metal(String from, String ingot, String gear, String to, String raw) {
        alias(ITEMS, ingot, to);
        String block = gear.equals("golden") ? "gold_block" : gear + "_block";
        alias(ITEMS, from + "_block", block);
        alias(BLOCKS, from + "_block", block);
        if (raw != null) {
            alias(ITEMS, "raw_" + from, raw);
        }
        for (String part : List.of("axe", "shovel", "hoe", "sword", "helmet", "chestplate", "leggings", "boots")) {
            alias(ITEMS, from + "_" + part, gear + "_" + part);
        }
        alias(ITEMS, from + "_pickaxe", own("living_tool"));
        if (!from.equals("ferricore") && !from.equals("blazegold")) {
            alias(ITEMS, from + "_paxel", own("living_tool"));
        }
    }

    private static String own(String name) {
        return LebendesWerkzeug.ID + ":" + name;
    }

    private static void alias(DeferredRegister<?> register, String from, String to) {
        register.addAlias(ResourceLocation.fromNamespaceAndPath("justdirethings", from), ResourceLocation.parse(to));
    }

    public static void register(IEventBus bus) {
        adopt();
        COMPONENTS.register(bus);
        BLOCKS.register(bus);
        ITEMS.register(bus);
        BLOCK_ENTITIES.register(bus);
        MENUS.register(bus);
        TABS.register(bus);
    }
}
