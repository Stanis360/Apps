package io.github.stanis360.traumaquarium;

import com.mojang.serialization.Codec;
import io.github.stanis360.traumaquarium.block.HeartBlock;
import io.github.stanis360.traumaquarium.block.HeartBlockEntity;
import io.github.stanis360.traumaquarium.block.ReefGlassBlock;
import io.github.stanis360.traumaquarium.item.CoralItem;
import io.github.stanis360.traumaquarium.item.FishItem;
import io.github.stanis360.traumaquarium.item.HeartItem;
import io.github.stanis360.traumaquarium.item.HintItem;
import io.github.stanis360.traumaquarium.item.UpgradeItem;
import io.github.stanis360.traumaquarium.logic.Coral;
import io.github.stanis360.traumaquarium.logic.ReefMath;
import io.github.stanis360.traumaquarium.logic.Species;
import io.github.stanis360.traumaquarium.menu.HeartMenu;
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

public final class ModContent {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Traumaquarium.ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Traumaquarium.ID);
    private static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, Traumaquarium.ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(BuiltInRegistries.BLOCK_ENTITY_TYPE, Traumaquarium.ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(BuiltInRegistries.MENU, Traumaquarium.ID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Traumaquarium.ID);

    /** Güte eines Fischs, 1 bis 10. Fehlt sie, gilt 1. */
    public static final Supplier<DataComponentType<Integer>> QUALITY = COMPONENTS.registerComponentType("quality",
            b -> b.persistent(ExtraCodecs.intRange(1, ReefMath.MAX_QUALITY)).networkSynchronized(ByteBufCodecs.VAR_INT));
    /** Wachstum einer Koralle, 1 bis 5 mit Nachkommastellen. */
    public static final Supplier<DataComponentType<Double>> GROWTH = COMPONENTS.registerComponentType("growth",
            b -> b.persistent(Codec.doubleRange(1, ReefMath.MAX_CORAL)).networkSynchronized(ByteBufCodecs.DOUBLE));

    public static final DeferredBlock<HeartBlock> HEART = BLOCKS.registerBlock("reef_heart", HeartBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PINK).strength(2, 1200).sound(SoundType.CORAL_BLOCK).lightLevel(s -> 15).noOcclusion());
    public static final DeferredItem<HeartItem> HEART_ITEM = ITEMS.registerItem("reef_heart", p -> new HeartItem(HEART.get(), p), new Item.Properties().stacksTo(1));
    public static final DeferredBlock<ReefGlassBlock> GLASS = BLOCKS.registerBlock("reef_glass", ReefGlassBlock::new,
            BlockBehaviour.Properties.of().strength(0.4f, 1200).sound(SoundType.GLASS).noOcclusion()
                    .isValidSpawn((s, l, p, t) -> false).isRedstoneConductor((s, l, p) -> false).isSuffocating((s, l, p) -> false).isViewBlocking((s, l, p) -> false));
    public static final DeferredItem<BlockItem> GLASS_ITEM = ITEMS.registerSimpleBlockItem(GLASS);
    public static final DeferredBlock<Block> SAND = BLOCKS.registerSimpleBlock("dream_sand",
            BlockBehaviour.Properties.of().mapColor(MapColor.SAND).strength(0.6f).sound(SoundType.SAND));
    public static final DeferredItem<BlockItem> SAND_ITEM = ITEMS.registerSimpleBlockItem(SAND);

    public static final List<DeferredItem<UpgradeItem>> SHELLS = new ArrayList<>();
    public static final DeferredItem<Item> JAR = ITEMS.registerSimpleItem("dream_jar");
    public static final DeferredItem<HintItem> FOOD = ITEMS.registerItem("dream_food", HintItem::new);
    public static final DeferredItem<HintItem> PEARL = ITEMS.registerItem("dream_pearl", HintItem::new);
    public static final DeferredItem<Item> NECKLACE = ITEMS.registerSimpleItem("pearl_necklace");
    public static final Map<Species, DeferredItem<FishItem>> FISH = new EnumMap<>(Species.class);
    public static final Map<Coral, DeferredItem<CoralItem>> CORALS = new EnumMap<>(Coral.class);

    static {
        for (int tier = 2; tier <= ReefMath.MAX_TIER; tier++) {
            int t = tier;
            SHELLS.add(ITEMS.registerItem("heart_shell_" + tier, p -> new UpgradeItem(t, p),
                    new Item.Properties().stacksTo(1).rarity(tier < 4 ? Rarity.UNCOMMON : tier == 4 ? Rarity.RARE : Rarity.EPIC)));
        }
        for (Species species : Species.values()) {
            FISH.put(species, ITEMS.registerItem(species.id(), p -> new FishItem(species, p), new Item.Properties().stacksTo(1)
                    .rarity(new Rarity[] {Rarity.COMMON, Rarity.UNCOMMON, Rarity.UNCOMMON, Rarity.RARE, Rarity.EPIC}[species.tier - 1])));
        }
        for (Coral coral : Coral.values()) {
            CORALS.put(coral, ITEMS.registerItem("dream_coral_" + coral.id(), p -> new CoralItem(coral, p), new Item.Properties().stacksTo(1)));
        }
    }

    public static final Supplier<BlockEntityType<HeartBlockEntity>> HEART_ENTITY = BLOCK_ENTITIES.register("reef_heart",
            () -> BlockEntityType.Builder.of(HeartBlockEntity::new, HEART.get()).build(null));
    public static final Supplier<MenuType<HeartMenu>> HEART_MENU = MENUS.register("reef_heart", () -> IMenuTypeExtension.create(HeartMenu::new));

    static {
        TABS.register("main", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.traumaquarium"))
                .icon(() -> FISH.get(Species.LAPISBARSCH).toStack())
                .displayItems((params, out) -> ITEMS.getEntries().forEach(item -> out.accept(item.get())))
                .build());
    }

    private ModContent() {}

    public static ItemStack fish(Species species, int quality) {
        ItemStack stack = FISH.get(species).toStack();
        if (quality > 1) {
            stack.set(QUALITY, quality);
        }
        return stack;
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
