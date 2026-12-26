package io.github.stanis360.schleimlabor;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.stanis360.schleimlabor.block.BreederBlock;
import io.github.stanis360.schleimlabor.block.BreederBlockEntity;
import io.github.stanis360.schleimlabor.block.JarBlock;
import io.github.stanis360.schleimlabor.block.JarBlockEntity;
import io.github.stanis360.schleimlabor.block.PadBlock;
import io.github.stanis360.schleimlabor.item.DishItem;
import io.github.stanis360.schleimlabor.item.FertilizerItem;
import io.github.stanis360.schleimlabor.item.HintBlockItem;
import io.github.stanis360.schleimlabor.item.SampleItem;
import io.github.stanis360.schleimlabor.item.SlimeItem;
import io.github.stanis360.schleimlabor.logic.Genes;
import io.github.stanis360.schleimlabor.logic.SlimeMath;
import io.github.stanis360.schleimlabor.logic.Species;
import io.github.stanis360.schleimlabor.menu.BreederMenu;
import io.github.stanis360.schleimlabor.menu.JarMenu;
import io.github.stanis360.schleimlabor.work.WorkRecipe;
import io.netty.buffer.ByteBuf;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.tags.TagKey;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HalfTransparentBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class Content {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Schleimlabor.ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Schleimlabor.ID);
    private static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, Schleimlabor.ID);
    private static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(BuiltInRegistries.FLUID, Schleimlabor.ID);
    private static final DeferredRegister<FluidType> FLUID_TYPES = DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, Schleimlabor.ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(BuiltInRegistries.BLOCK_ENTITY_TYPE, Schleimlabor.ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(BuiltInRegistries.MENU, Schleimlabor.ID);
    private static final DeferredRegister<RecipeType<?>> RECIPES = DeferredRegister.create(BuiltInRegistries.RECIPE_TYPE, Schleimlabor.ID);
    private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(BuiltInRegistries.RECIPE_SERIALIZER, Schleimlabor.ID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Schleimlabor.ID);

    /** Kisten, die ein Schleim ohne Nachfrage leert und füllt. */
    public static final TagKey<Block> CHESTS = blockTag("chests");
    /** Blöcke, denen ein Schleim ohne Nachfrage sein Ergebnis gibt. */
    public static final TagKey<Block> GETS = blockTag("gets");
    /** Was Dünger nicht anrührt. */
    public static final TagKey<Block> NOT_FERTILIZED = blockTag("not_fertilized");
    /** Pflanzen, die kein Knochenmehl kennen und trotzdem schneller wachsen sollen. */
    public static final TagKey<Block> HURRIED = blockTag("hurried");
    /** Woraus die Petrischale welche Probe nimmt. */
    public static final Map<Species, TagKey<Block>> SAMPLED = new EnumMap<>(Species.class);

    private static TagKey<Block> blockTag(String name) {
        return TagKey.create(Registries.BLOCK, Schleimlabor.id(name));
    }

    // ---------------------------------------------------------------- Blöcke

    private static BlockBehaviour.Properties glass() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.WARPED_WART_BLOCK).strength(0.8f, 6).sound(SoundType.GLASS).noOcclusion().lightLevel(state -> 5)
                .isViewBlocking((state, level, pos) -> false).isSuffocating((state, level, pos) -> false).isRedstoneConductor((state, level, pos) -> false);
    }

    private static <B extends Block> DeferredBlock<B> block(String name, Function<BlockBehaviour.Properties, B> make, BlockBehaviour.Properties properties) {
        DeferredBlock<B> block = BLOCKS.registerBlock(name, make, properties);
        ITEMS.registerItem(name, p -> new HintBlockItem(block.get(), p));
        return block;
    }

    public static final DeferredBlock<JarBlock> JAR = block("slime_jar", JarBlock::new, glass());
    public static final DeferredBlock<BreederBlock> BREEDER = block("breeding_tank", BreederBlock::new, glass());
    public static final DeferredBlock<PadBlock> PAD = block("bounce_pad", PadBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_GREEN).strength(0.3f).sound(SoundType.SLIME_BLOCK).noOcclusion());
    public static final Map<DyeColor, DeferredItem<BlockItem>> PLASTIC_BLOCKS = new EnumMap<>(DyeColor.class);
    public static final Map<DyeColor, DeferredItem<BlockItem>> GLOW_GEL = new EnumMap<>(DyeColor.class);

    public static final Supplier<BlockEntityType<JarBlockEntity>> JAR_ENTITY = BLOCK_ENTITIES.register("slime_jar",
            () -> BlockEntityType.Builder.of(JarBlockEntity::new, JAR.get()).build(null));
    public static final Supplier<BlockEntityType<BreederBlockEntity>> BREEDER_ENTITY = BLOCK_ENTITIES.register("breeding_tank",
            () -> BlockEntityType.Builder.of(BreederBlockEntity::new, BREEDER.get()).build(null));
    public static final Supplier<MenuType<JarMenu>> JAR_MENU = MENUS.register("slime_jar", () -> IMenuTypeExtension.create(JarMenu::new));
    public static final Supplier<MenuType<BreederMenu>> BREEDER_MENU = MENUS.register("breeding_tank", () -> IMenuTypeExtension.create(BreederMenu::new));
    public static final Supplier<RecipeType<WorkRecipe>> WORK = RECIPES.register("work", () -> RecipeType.simple(Schleimlabor.id("work")));
    public static final Supplier<RecipeSerializer<WorkRecipe>> WORK_SERIALIZER = SERIALIZERS.register("work", WorkRecipe.Serializer::new);

    // ---------------------------------------------------------------- Latex

    private static final BaseFlowingFluid.Properties[] LATEX_PROPERTIES = new BaseFlowingFluid.Properties[1];
    public static final DeferredHolder<FluidType, FluidType> LATEX_TYPE = FLUID_TYPES.register("latex",
            () -> new FluidType(FluidType.Properties.create().descriptionId("fluid.schleimlabor.latex").density(1200).viscosity(3000)));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> LATEX = FLUIDS.register("latex", () -> new BaseFlowingFluid.Source(LATEX_PROPERTIES[0]));
    private static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> LATEX_FLOWING = FLUIDS.register("flowing_latex",
            () -> new BaseFlowingFluid.Flowing(LATEX_PROPERTIES[0]));

    // ---------------------------------------------------------------- Gegenstände

    private static final Codec<Genes> GENES_CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.intRange(1, Genes.BEST).fieldOf("tempo").forGetter(Genes::tempo),
            Codec.intRange(1, Genes.BEST).fieldOf("yield").forGetter(Genes::yield),
            Codec.intRange(1, Genes.BEST).fieldOf("thrift").forGetter(Genes::thrift),
            Codec.intRange(1, SlimeMath.MAX_SIZE).fieldOf("size").forGetter(Genes::size)).apply(i, Genes::new));
    private static final StreamCodec<ByteBuf, Genes> GENES_STREAM = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, Genes::tempo, ByteBufCodecs.VAR_INT, Genes::yield,
            ByteBufCodecs.VAR_INT, Genes::thrift, ByteBufCodecs.VAR_INT, Genes::size, Genes::new);
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Genes>> GENES = COMPONENTS.registerComponentType("genes",
            b -> b.persistent(GENES_CODEC).networkSynchronized(GENES_STREAM));

    public static final DeferredItem<DishItem> DISH = ITEMS.registerItem("petri_dish", DishItem::new);
    public static final DeferredItem<Item> GEL = ITEMS.registerSimpleItem("nutrient_gel");
    public static final DeferredItem<FertilizerItem> FERTILIZER = ITEMS.registerItem("fertilizer", FertilizerItem::new);
    public static final DeferredItem<Item> RUBBER = ITEMS.registerSimpleItem("raw_rubber");
    public static final DeferredItem<Item> PLASTIC = ITEMS.registerSimpleItem("plastic");
    public static final Map<Species, DeferredItem<SampleItem>> SAMPLES = new EnumMap<>(Species.class);
    public static final Map<Species, DeferredItem<SlimeItem>> SLIMES = new EnumMap<>(Species.class);

    static {
        LATEX_PROPERTIES[0] = new BaseFlowingFluid.Properties(LATEX_TYPE, LATEX, LATEX_FLOWING);
        for (Species species : Species.values()) {
            if (species.wild()) {
                SAMPLED.put(species, blockTag("samples/" + species.id()));
                SAMPLES.put(species, ITEMS.registerItem("sample_" + species.id(), p -> new SampleItem(species, p)));
            }
            SLIMES.put(species, ITEMS.registerItem("slime_" + species.id(), p -> new SlimeItem(species, p)));
        }
        for (DyeColor color : DyeColor.values()) {
            PLASTIC_BLOCKS.put(color, ITEMS.registerSimpleBlockItem(BLOCKS.registerSimpleBlock(color.getName() + "_plastic_block",
                    BlockBehaviour.Properties.of().mapColor(color).strength(1, 6).sound(SoundType.BAMBOO_WOOD))));
            GLOW_GEL.put(color, ITEMS.registerSimpleBlockItem(BLOCKS.registerBlock(color.getName() + "_glow_gel", HalfTransparentBlock::new,
                    BlockBehaviour.Properties.of().mapColor(color).strength(0.4f).sound(SoundType.SLIME_BLOCK).noOcclusion().lightLevel(state -> 13)
                            .isViewBlocking((state, level, pos) -> false).isSuffocating((state, level, pos) -> false))));
        }
        TABS.register("main", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.schleimlabor"))
                .icon(() -> new ItemStack(SLIMES.get(Species.MIXER).get()))
                .displayItems((params, out) -> {
                    out.accept(DISH);
                    out.accept(JAR);
                    out.accept(BREEDER);
                    out.accept(GEL);
                    out.accept(FERTILIZER);
                    out.accept(RUBBER);
                    out.accept(PLASTIC);
                    out.accept(PAD);
                    SAMPLES.values().forEach(out::accept);
                    SLIMES.values().forEach(out::accept);
                    PLASTIC_BLOCKS.values().forEach(out::accept);
                    GLOW_GEL.values().forEach(out::accept);
                })
                .build());
    }

    private Content() {}

    public static Genes genes(ItemStack stack) {
        return stack.getOrDefault(GENES.get(), Genes.START);
    }

    public static ItemStack slime(Species species, Genes genes) {
        ItemStack stack = new ItemStack(SLIMES.get(species).get());
        if (!genes.equals(Genes.START)) {
            stack.set(GENES.get(), genes);
        }
        return stack;
    }

    public static void register(IEventBus bus) {
        COMPONENTS.register(bus);
        FLUID_TYPES.register(bus);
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
