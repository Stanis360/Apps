package io.github.stanis360.sternweber;

import io.github.stanis360.sternweber.beast.StarBeast;
import io.github.stanis360.sternweber.block.EyeBlock;
import io.github.stanis360.sternweber.block.EyeBlockEntity;
import io.github.stanis360.sternweber.block.GateBlock;
import io.github.stanis360.sternweber.block.GateBlockEntity;
import io.github.stanis360.sternweber.block.LoomBlock;
import io.github.stanis360.sternweber.block.LoomBlockEntity;
import io.github.stanis360.sternweber.item.PrismItem;
import io.github.stanis360.sternweber.item.WandData;
import io.github.stanis360.sternweber.item.WandItem;
import io.github.stanis360.sternweber.logic.StarColor;
import io.github.stanis360.sternweber.magic.WeavingRecipe;
import io.github.stanis360.sternweber.menu.LoomMenu;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class ModContent {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Sternweber.ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Sternweber.ID);
    private static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, Sternweber.ID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES =
            DeferredRegister.create(BuiltInRegistries.BLOCK_ENTITY_TYPE, Sternweber.ID);
    private static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(BuiltInRegistries.ENTITY_TYPE, Sternweber.ID);
    private static final DeferredRegister<FluidType> FLUID_TYPES = DeferredRegister.create(NeoForgeRegistries.FLUID_TYPES, Sternweber.ID);
    private static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(BuiltInRegistries.FLUID, Sternweber.ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(BuiltInRegistries.MENU, Sternweber.ID);
    private static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(BuiltInRegistries.MOB_EFFECT, Sternweber.ID);
    private static final DeferredRegister<RecipeType<?>> RECIPE_TYPES = DeferredRegister.create(BuiltInRegistries.RECIPE_TYPE, Sternweber.ID);
    private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS =
            DeferredRegister.create(BuiltInRegistries.RECIPE_SERIALIZER, Sternweber.ID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Sternweber.ID);

    public static final Supplier<FluidType> STARLIGHT_TYPE = FLUID_TYPES.register("starlight",
            () -> new FluidType(FluidType.Properties.create().lightLevel(12).rarity(Rarity.UNCOMMON)));
    /** Sternenlicht für Tanks und das ME-Netz. In der Welt fließt es nicht. */
    public static final Supplier<FlowingFluid> STARLIGHT = FLUIDS.register("starlight", () -> new BaseFlowingFluid.Source(ModContent.starlight()));
    public static final Supplier<FlowingFluid> FLOWING_STARLIGHT = FLUIDS.register("flowing_starlight", () -> new BaseFlowingFluid.Flowing(ModContent.starlight()));

    private static BaseFlowingFluid.Properties starlight() {
        return new BaseFlowingFluid.Properties(STARLIGHT_TYPE, STARLIGHT, FLOWING_STARLIGHT);
    }

    public static final DeferredBlock<LoomBlock> LOOM = BLOCKS.registerBlock("star_loom", LoomBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLUE).strength(2.5f, 1200).sound(SoundType.WOOD)
                    .lightLevel(s -> 10).noOcclusion());
    public static final DeferredItem<LoomBlock.Item> LOOM_ITEM =
            ITEMS.registerItem("star_loom", p -> new LoomBlock.Item(LOOM.get(), p), new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON));
    public static final DeferredBlock<EyeBlock> EYE = BLOCKS.registerBlock("star_eye", EyeBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLUE).strength(2, 1200).sound(SoundType.WOOD).lightLevel(s -> 8).noOcclusion());
    public static final DeferredItem<BlockItem> EYE_ITEM = ITEMS.registerSimpleBlockItem(EYE);
    public static final DeferredBlock<GateBlock> GATE = BLOCKS.registerBlock("star_gate", GateBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(2.5f, 1200).sound(SoundType.WOOD).lightLevel(s -> 12).noOcclusion());
    public static final DeferredItem<BlockItem> GATE_ITEM = ITEMS.registerSimpleBlockItem(GATE, new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final DeferredItem<WandItem> WAND =
            ITEMS.registerItem("star_wand", WandItem::new, new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON));

    public static final DeferredItem<PrismItem> PRISM =
            ITEMS.registerItem("star_prism", PrismItem::new, new Item.Properties().stacksTo(16).rarity(Rarity.RARE));
    public static final Map<StarColor, DeferredItem<Item>> DUSTS = new EnumMap<>(StarColor.class);

    static {
        for (StarColor color : StarColor.values()) {
            DUSTS.put(color, ITEMS.registerSimpleItem("star_dust_" + color.id()));
        }
        for (StarColor color : StarColor.values()) {
            ITEMS.registerSimpleBlockItem(BLOCKS.registerSimpleBlock("star_lantern_" + color.id(), BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BLUE).strength(1).sound(SoundType.GLASS).lightLevel(s -> 15).noOcclusion()));
        }
    }

    /** Sternenholz in vier Farben. */
    public enum WoodColor { EMBER, FOREST, SEA, NIGHT }

    public enum WoodPart { LOG, PLANKS, STAIRS, SLAB, FENCE, FENCE_GATE, DOOR, TRAPDOOR, LEAVES }

    private static final Map<WoodColor, Map<WoodPart, DeferredBlock<? extends Block>>> WOOD = new EnumMap<>(WoodColor.class);

    static {
        for (WoodColor color : WoodColor.values()) {
            Map<WoodPart, DeferredBlock<? extends Block>> parts = new EnumMap<>(WoodPart.class);
            for (WoodPart part : WoodPart.values()) {
                String name = color.name().toLowerCase(Locale.ROOT) + "_" + part.name().toLowerCase(Locale.ROOT);
                parts.put(part, BLOCKS.register(name, () -> wood(part, () -> WOOD.get(color).get(WoodPart.PLANKS).get())));
                ITEMS.registerSimpleBlockItem(parts.get(part));
            }
            WOOD.put(color, parts);
        }
    }

    public static Block wood(WoodColor color, WoodPart part) {
        return WOOD.get(color).get(part).get();
    }

    private static Block wood(WoodPart part, Supplier<Block> planks) {
        BlockBehaviour.Properties base = BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLUE).strength(2, 3).sound(SoundType.CHERRY_WOOD);
        return switch (part) {
            case LOG -> new RotatedPillarBlock(base.lightLevel(s -> 5));
            case PLANKS -> new Block(base);
            case STAIRS -> new StairBlock(planks.get().defaultBlockState(), base);
            case SLAB -> new SlabBlock(base);
            case FENCE -> new FenceBlock(base);
            case FENCE_GATE -> new FenceGateBlock(WoodType.CHERRY, base);
            case DOOR -> new DoorBlock(BlockSetType.CHERRY, base.noOcclusion());
            case TRAPDOOR -> new TrapDoorBlock(BlockSetType.CHERRY, base.noOcclusion());
            // Zum Bauen gedacht, darum verwelkt das Laub nicht.
            case LEAVES -> new Block(base.strength(0.2f).sound(SoundType.CHERRY_LEAVES).lightLevel(s -> 7).noOcclusion()
                    .isSuffocating((s, l, p) -> false).isViewBlocking((s, l, p) -> false));
        };
    }

    public static final Supplier<DataComponentType<WandData>> WAND_DATA = COMPONENTS.registerComponentType("wand",
            b -> b.persistent(WandData.CODEC).networkSynchronized(WandData.STREAM_CODEC));
    /** Das erste Tor, solange der Stab auf das zweite wartet. */
    public static final Supplier<DataComponentType<GlobalPos>> FIRST_GATE = COMPONENTS.registerComponentType("first_gate",
            b -> b.persistent(GlobalPos.CODEC).networkSynchronized(GlobalPos.STREAM_CODEC));
    public static final Supplier<BlockEntityType<LoomBlockEntity>> LOOM_ENTITY = ENTITIES.register("star_loom",
            () -> BlockEntityType.Builder.of(LoomBlockEntity::new, LOOM.get()).build(null));
    public static final Supplier<BlockEntityType<EyeBlockEntity>> EYE_ENTITY = ENTITIES.register("star_eye",
            () -> BlockEntityType.Builder.of(EyeBlockEntity::new, EYE.get()).build(null));
    public static final Supplier<BlockEntityType<GateBlockEntity>> GATE_ENTITY = ENTITIES.register("star_gate",
            () -> BlockEntityType.Builder.of(GateBlockEntity::new, GATE.get()).build(null));
    public static final Supplier<EntityType<StarBeast>> STAR_BEAST = ENTITY_TYPES.register("star_beast",
            () -> EntityType.Builder.<StarBeast>of(StarBeast::new, MobCategory.MISC).sized(1, 1).noSave().noSummon().fireImmune()
                    .clientTrackingRange(12).updateInterval(2).build("star_beast"));
    public static final Supplier<MenuType<LoomMenu>> LOOM_MENU = MENUS.register("star_loom", () -> IMenuTypeExtension.create(LoomMenu::new));
    public static final DeferredHolder<MobEffect, MobEffect> STAR_FLIGHT = EFFECTS.register("star_flight",
            () -> new MobEffect(MobEffectCategory.BENEFICIAL, 0xB868FF) {}.addAttributeModifier(NeoForgeMod.CREATIVE_FLIGHT,
                    Sternweber.id("star_flight"), 1, AttributeModifier.Operation.ADD_VALUE));
    public static final Supplier<RecipeType<WeavingRecipe>> WEAVING =
            RECIPE_TYPES.register("weaving", () -> RecipeType.simple(Sternweber.id("weaving")));
    public static final Supplier<RecipeSerializer<WeavingRecipe>> WEAVING_SERIALIZER =
            SERIALIZERS.register("weaving", WeavingRecipe.Serializer::new);

    static {
        TABS.register("main", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.sternweber"))
                .icon(() -> LOOM_ITEM.toStack())
                .displayItems((params, out) -> ITEMS.getEntries().forEach(item -> out.accept(item.get())))
                .build());
    }

    private ModContent() {}

    public static void register(IEventBus bus) {
        FLUID_TYPES.register(bus);
        FLUIDS.register(bus);
        BLOCKS.register(bus);
        ITEMS.register(bus);
        COMPONENTS.register(bus);
        ENTITIES.register(bus);
        ENTITY_TYPES.register(bus);
        MENUS.register(bus);
        EFFECTS.register(bus);
        RECIPE_TYPES.register(bus);
        SERIALIZERS.register(bus);
        TABS.register(bus);
    }
}
