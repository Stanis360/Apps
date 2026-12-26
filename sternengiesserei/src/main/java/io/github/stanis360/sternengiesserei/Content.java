package io.github.stanis360.sternengiesserei;

import com.mojang.serialization.Codec;
import io.github.stanis360.sternengiesserei.block.BellowsBlock;
import io.github.stanis360.sternengiesserei.block.BellowsBlockEntity;
import io.github.stanis360.sternengiesserei.block.CasterBlock;
import io.github.stanis360.sternengiesserei.block.CasterBlockEntity;
import io.github.stanis360.sternengiesserei.block.ChannelBlock;
import io.github.stanis360.sternengiesserei.block.ChannelBlockEntity;
import io.github.stanis360.sternengiesserei.block.CrucibleBlock;
import io.github.stanis360.sternengiesserei.block.CrucibleBlockEntity;
import io.github.stanis360.sternengiesserei.block.FoundryGlassBlock;
import io.github.stanis360.sternengiesserei.block.LightningCellBlock;
import io.github.stanis360.sternengiesserei.block.LightningCellBlockEntity;
import io.github.stanis360.sternengiesserei.block.LightningCoilBlock;
import io.github.stanis360.sternengiesserei.block.LightningCoilBlockEntity;
import io.github.stanis360.sternengiesserei.block.TapBlock;
import io.github.stanis360.sternengiesserei.block.TapBlockEntity;
import io.github.stanis360.sternengiesserei.block.WallBlock;
import io.github.stanis360.sternengiesserei.block.WheelBlock;
import io.github.stanis360.sternengiesserei.block.WheelBlockEntity;
import io.github.stanis360.sternengiesserei.cast.AlloyRecipe;
import io.github.stanis360.sternengiesserei.cast.MeltRecipe;
import io.github.stanis360.sternengiesserei.item.AlloyTools;
import io.github.stanis360.sternengiesserei.item.HintBlockItem;
import io.github.stanis360.sternengiesserei.item.MoldItem;
import io.github.stanis360.sternengiesserei.logic.FoundryMath;
import io.github.stanis360.sternengiesserei.logic.Metal;
import io.github.stanis360.sternengiesserei.logic.Shape;
import io.github.stanis360.sternengiesserei.menu.CrucibleMenu;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.SoundActions;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import org.jetbrains.annotations.Nullable;

public final class Content {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Sternengiesserei.ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Sternengiesserei.ID);
    private static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, Sternengiesserei.ID);
    private static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(BuiltInRegistries.FLUID, Sternengiesserei.ID);
    private static final DeferredRegister<FluidType> FLUID_TYPES = DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, Sternengiesserei.ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(BuiltInRegistries.BLOCK_ENTITY_TYPE, Sternengiesserei.ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(BuiltInRegistries.MENU, Sternengiesserei.ID);
    private static final DeferredRegister<RecipeType<?>> RECIPES = DeferredRegister.create(BuiltInRegistries.RECIPE_TYPE, Sternengiesserei.ID);
    private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(BuiltInRegistries.RECIPE_SERIALIZER, Sternengiesserei.ID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Sternengiesserei.ID);

    /** Woraus Boden und Wände des Tiegels bestehen dürfen. */
    public static final TagKey<Block> WALLS = TagKey.create(Registries.BLOCK, Sternengiesserei.id("crucible_walls"));
    /** Blöcke, die einen Gießtisch oder ein Becken daneben schneller abkühlen lassen. */
    public static final TagKey<Block> COOLS = TagKey.create(Registries.BLOCK, Sternengiesserei.id("cools"));

    // ---------------------------------------------------------------- Flüssigkeiten

    private static final Map<Metal, DeferredHolder<Fluid, BaseFlowingFluid.Source>> MOLTEN = new EnumMap<>(Metal.class);
    private static final Map<Fluid, Metal> METALS = new HashMap<>();

    static {
        for (Metal metal : Metal.values()) {
            String name = metal == Metal.STARLIGHT ? "liquid_starlight" : "molten_" + metal.id();
            var type = FLUID_TYPES.register(name, () -> new FluidType(FluidType.Properties.create().descriptionId("fluid.sternengiesserei." + metal.id())
                    .density(3000).viscosity(4000).temperature(1300).lightLevel(14)
                    .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL_LAVA).sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY_LAVA)));
            BaseFlowingFluid.Properties[] shared = new BaseFlowingFluid.Properties[1];
            var still = FLUIDS.register(name, () -> new BaseFlowingFluid.Source(shared[0]));
            var flowing = FLUIDS.register("flowing_" + name, () -> new BaseFlowingFluid.Flowing(shared[0]));
            shared[0] = new BaseFlowingFluid.Properties(type, still, flowing);
            MOLTEN.put(metal, still);
        }
    }

    public static Fluid molten(Metal metal) {
        return MOLTEN.get(metal).get();
    }

    public static FluidStack molten(Metal metal, int amount) {
        return new FluidStack(molten(metal), amount);
    }

    @Nullable
    public static Metal metal(Fluid fluid) {
        if (METALS.isEmpty()) {
            MOLTEN.forEach((metal, holder) -> METALS.put(holder.get(), metal));
        }
        return METALS.get(fluid);
    }

    public static String id(ItemLike item) {
        return BuiltInRegistries.ITEM.getKey(item.asItem()).getPath();
    }

    // ---------------------------------------------------------------- Blöcke

    private static BlockBehaviour.Properties brick() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_BLUE).strength(2, 8).sound(SoundType.DEEPSLATE_BRICKS);
    }

    private static BlockBehaviour.Properties metal() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_BLUE).strength(1.5f, 8).sound(SoundType.LANTERN).noOcclusion();
    }

    private static final List<DeferredItem<?>> MACHINES = new ArrayList<>();

    private static <B extends Block> DeferredBlock<B> block(String name, Function<BlockBehaviour.Properties, B> make, BlockBehaviour.Properties properties) {
        DeferredBlock<B> block = BLOCKS.registerBlock(name, make, properties);
        MACHINES.add(ITEMS.registerItem(name, p -> new HintBlockItem(block.get(), p)));
        return block;
    }

    public static final DeferredBlock<CrucibleBlock> CRUCIBLE = block("crucible", CrucibleBlock::new,
            brick().lightLevel(s -> s.getValue(CrucibleBlock.LIT) ? 13 : 0));
    public static final DeferredBlock<WallBlock> BRICKS = block("star_bricks", WallBlock::new, brick());
    public static final DeferredBlock<FoundryGlassBlock> GLASS = block("star_glass", FoundryGlassBlock::new,
            brick().sound(SoundType.GLASS).noOcclusion().lightLevel(s -> s.getValue(FoundryGlassBlock.LIT) ? 11 : 0)
                    .isViewBlocking((state, level, pos) -> false).isSuffocating((state, level, pos) -> false));
    public static final DeferredBlock<BellowsBlock> BELLOWS = block("bellows", BellowsBlock::new, metal().sound(SoundType.WOOD));
    /** Zählt wie vier Blasebälge. */
    public static final DeferredBlock<BellowsBlock> MOON_BELLOWS = block("moon_bellows", BellowsBlock::new, metal().sound(SoundType.WOOD));
    public static final DeferredBlock<TapBlock> TAP = block("tap", TapBlock::new, metal());
    public static final DeferredBlock<ChannelBlock> CHANNEL = block("channel", ChannelBlock::new, metal());
    public static final DeferredBlock<CasterBlock> TABLE = block("casting_table", p -> new CasterBlock(p, false), metal());
    public static final DeferredBlock<CasterBlock> BASIN = block("casting_basin", p -> new CasterBlock(p, true), metal());
    public static final DeferredBlock<WheelBlock> WHEEL = block("casting_wheel", WheelBlock::new, metal());
    public static final DeferredBlock<LightningCoilBlock> COIL = block("lightning_coil", LightningCoilBlock::new,
            metal().sound(SoundType.COPPER).lightLevel(s -> s.getValue(LightningCoilBlock.LIT) ? 9 : 0));
    public static final DeferredBlock<LightningCellBlock> CELL = block("lightning_cell", LightningCellBlock::new,
            brick().sound(SoundType.COPPER_BULB).lightLevel(s -> s.getValue(LightningCellBlock.CHARGE) * 3));

    public static final Supplier<BlockEntityType<CrucibleBlockEntity>> CRUCIBLE_ENTITY = BLOCK_ENTITIES.register("crucible",
            () -> BlockEntityType.Builder.of(CrucibleBlockEntity::new, CRUCIBLE.get()).build(null));
    public static final Supplier<BlockEntityType<BellowsBlockEntity>> BELLOWS_ENTITY = BLOCK_ENTITIES.register("bellows",
            () -> BlockEntityType.Builder.of(BellowsBlockEntity::new, BELLOWS.get(), MOON_BELLOWS.get()).build(null));
    public static final Supplier<BlockEntityType<TapBlockEntity>> TAP_ENTITY = BLOCK_ENTITIES.register("tap",
            () -> BlockEntityType.Builder.of(TapBlockEntity::new, TAP.get()).build(null));
    public static final Supplier<BlockEntityType<ChannelBlockEntity>> CHANNEL_ENTITY = BLOCK_ENTITIES.register("channel",
            () -> BlockEntityType.Builder.of(ChannelBlockEntity::new, CHANNEL.get()).build(null));
    public static final Supplier<BlockEntityType<CasterBlockEntity>> CASTER_ENTITY = BLOCK_ENTITIES.register("caster",
            () -> BlockEntityType.Builder.of(CasterBlockEntity::new, TABLE.get(), BASIN.get()).build(null));
    public static final Supplier<BlockEntityType<WheelBlockEntity>> WHEEL_ENTITY = BLOCK_ENTITIES.register("casting_wheel",
            () -> BlockEntityType.Builder.of(WheelBlockEntity::new, WHEEL.get()).build(null));
    public static final Supplier<BlockEntityType<LightningCoilBlockEntity>> COIL_ENTITY = BLOCK_ENTITIES.register("lightning_coil",
            () -> BlockEntityType.Builder.of(LightningCoilBlockEntity::new, COIL.get()).build(null));
    public static final Supplier<BlockEntityType<LightningCellBlockEntity>> CELL_ENTITY = BLOCK_ENTITIES.register("lightning_cell",
            () -> BlockEntityType.Builder.of(LightningCellBlockEntity::new, CELL.get()).build(null));

    public static final Supplier<MenuType<CrucibleMenu>> CRUCIBLE_MENU = MENUS.register("crucible", () -> IMenuTypeExtension.create(CrucibleMenu::new));

    // ---------------------------------------------------------------- Rezepte

    public static final Supplier<RecipeType<AlloyRecipe>> ALLOYING = RECIPES.register("alloying", () -> RecipeType.simple(Sternengiesserei.id("alloying")));
    public static final Supplier<RecipeType<MeltRecipe>> MELTING = RECIPES.register("melting", () -> RecipeType.simple(Sternengiesserei.id("melting")));
    public static final Supplier<RecipeSerializer<AlloyRecipe>> ALLOYING_SERIALIZER = SERIALIZERS.register("alloying", AlloyRecipe.Serializer::new);
    public static final Supplier<RecipeSerializer<MeltRecipe>> MELTING_SERIALIZER = SERIALIZERS.register("melting", MeltRecipe.Serializer::new);

    // ---------------------------------------------------------------- Gegenstände

    /** Welche Stufe ein abgebautes Gießrad hatte. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> WHEEL_LEVEL = COMPONENTS.registerComponentType("wheel_level",
            b -> b.persistent(Codec.intRange(1, FoundryMath.WHEEL_LEVELS)).networkSynchronized(ByteBufCodecs.VAR_INT));
    /** Der Strom in einem abgebauten Blitzspeicher. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Long>> CELL_ENERGY = COMPONENTS.registerComponentType("cell_energy",
            b -> b.persistent(Codec.LONG).networkSynchronized(ByteBufCodecs.VAR_LONG));

    public static final DeferredItem<Item> BLANK_MOLD = ITEMS.registerSimpleItem("blank_mold");
    public static final Map<Shape, DeferredItem<MoldItem>> MOLDS = new EnumMap<>(Shape.class);
    public static final Map<Metal, DeferredItem<Item>> INGOTS = new EnumMap<>(Metal.class);
    public static final Map<Metal, DeferredItem<Item>> NUGGETS = new EnumMap<>(Metal.class);
    public static final Map<Metal, DeferredItem<BlockItem>> METAL_BLOCKS = new EnumMap<>(Metal.class);
    public static final Map<Metal, Map<Shape, DeferredItem<? extends Item>>> TOOLS = new EnumMap<>(Metal.class);

    static {
        for (Shape shape : Shape.values()) {
            MOLDS.put(shape, ITEMS.registerItem("mold_" + shape.id(), p -> new MoldItem(shape, p)));
        }
        for (Metal metal : Metal.values()) {
            if (!metal.own) {
                continue;
            }
            Item.Properties properties = metal == Metal.NOVA || metal.stellar() ? new Item.Properties().fireResistant() : new Item.Properties();
            INGOTS.put(metal, ITEMS.registerSimpleItem(metal.id() + "_ingot", properties));
            NUGGETS.put(metal, ITEMS.registerSimpleItem(metal.id() + "_nugget", properties));
            var block = BLOCKS.registerSimpleBlock(metal.id() + "_block", BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(5, 8)
                    .sound(SoundType.METAL).requiresCorrectToolForDrops().lightLevel(s -> metal == Metal.EMBER_COPPER ? 4 : metal == Metal.NOVA || metal.stellar() ? 10 : 6));
            METAL_BLOCKS.put(metal, ITEMS.registerSimpleBlockItem(block, properties));
            Map<Shape, DeferredItem<? extends Item>> tools = new EnumMap<>(Shape.class);
            tools.put(Shape.PICKAXE, ITEMS.registerItem(metal.id() + "_pickaxe", p -> new AlloyTools.Pickaxe(metal, p)));
            tools.put(Shape.AXE, ITEMS.registerItem(metal.id() + "_axe", p -> new AlloyTools.Axe(metal, p)));
            tools.put(Shape.SHOVEL, ITEMS.registerItem(metal.id() + "_shovel", p -> new AlloyTools.Shovel(metal, p)));
            tools.put(Shape.SWORD, ITEMS.registerItem(metal.id() + "_sword", p -> new AlloyTools.Sword(metal, p)));
            TOOLS.put(metal, tools);
        }
        TABS.register("main", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.sternengiesserei"))
                .icon(CRUCIBLE::toStack)
                .displayItems((params, out) -> {
                    MACHINES.forEach(out::accept);
                    out.accept(BLANK_MOLD);
                    MOLDS.values().forEach(out::accept);
                    for (Metal metal : INGOTS.keySet()) {
                        out.accept(INGOTS.get(metal));
                        out.accept(NUGGETS.get(metal));
                        out.accept(METAL_BLOCKS.get(metal));
                        TOOLS.get(metal).values().forEach(out::accept);
                    }
                })
                .build());
    }

    private Content() {}

    public static void register(IEventBus bus) {
        COMPONENTS.register(bus);
        FLUID_TYPES.register(bus);
        Heirlooms.register(ITEMS, BLOCKS);
        FLUIDS.register(bus);
        BLOCKS.register(bus);
        ITEMS.register(bus);
        BLOCK_ENTITIES.register(bus);
        MENUS.register(bus);
        RECIPES.register(bus);
        SERIALIZERS.register(bus);
        TABS.register(bus);
    }
}
