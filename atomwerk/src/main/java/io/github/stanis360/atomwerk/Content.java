package io.github.stanis360.atomwerk;

import io.github.stanis360.atomwerk.machine.Catcher;
import io.github.stanis360.atomwerk.machine.Collector;
import io.github.stanis360.atomwerk.machine.Fuser;
import io.github.stanis360.atomwerk.machine.HandSplitter;
import io.github.stanis360.atomwerk.machine.Kind;
import io.github.stanis360.atomwerk.machine.MachineBlock;
import io.github.stanis360.atomwerk.machine.PanelMenu;
import io.github.stanis360.atomwerk.machine.Splitter;
import io.github.stanis360.atomwerk.recipe.CatchRecipe;
import io.github.stanis360.atomwerk.recipe.FuseRecipe;
import io.github.stanis360.atomwerk.recipe.Simple;
import io.github.stanis360.atomwerk.recipe.SplitRecipe;
import io.github.stanis360.atomwerk.ring.TubeBlock;
import io.github.stanis360.atomwerk.ring.TubeEntity;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.TagKey;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class Content {
    /** So viele Beschleuniger passen in eine Maschine. */
    public static final int MAX_SPEED = 8;
    public static final TagKey<Item> HAND_INPUT = TagKey.create(Registries.ITEM, Atomwerk.id("handspalter"));

    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Atomwerk.ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Atomwerk.ID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(BuiltInRegistries.BLOCK_ENTITY_TYPE, Atomwerk.ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(BuiltInRegistries.MENU, Atomwerk.ID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Atomwerk.ID);
    private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(BuiltInRegistries.RECIPE_SERIALIZER, Atomwerk.ID);
    private static final DeferredRegister<RecipeType<?>> TYPES = DeferredRegister.create(BuiltInRegistries.RECIPE_TYPE, Atomwerk.ID);

    public static final DeferredBlock<TubeBlock> TUBE = BLOCKS.registerBlock("atomrohr", TubeBlock::new,
            BlockBehaviour.Properties.of().strength(0.6F).sound(SoundType.GLASS).noOcclusion().lightLevel(s -> 4).isViewBlocking((s, l, p) -> false));
    public static final Map<Kind, DeferredBlock<MachineBlock>> MACHINES = new EnumMap<>(Kind.class);

    static {
        for (Kind kind : Kind.values()) {
            MACHINES.put(kind, BLOCKS.registerBlock(kind.getSerializedName(), p -> new MachineBlock(p, kind),
                    BlockBehaviour.Properties.of().strength(kind == Kind.HANDSPALTER ? 1.5F : 2.5F, 6).sound(kind == Kind.HANDSPALTER ? SoundType.STONE : SoundType.METAL)
                            .mapColor(MapColor.QUARTZ).noOcclusion().lightLevel(s -> kind == Kind.HANDSPALTER ? 0 : 5)));
        }
    }

    public static final DeferredItem<Item> ALUMINIUM = ITEMS.registerSimpleItem("aluminium");
    public static final DeferredItem<Item> KONZENTRAT = ITEMS.registerSimpleItem("konzentrat");
    public static final DeferredItem<Item> REINKONZENTRAT = ITEMS.registerSimpleItem("reinkonzentrat");
    public static final DeferredItem<Item> KRISTALLKONZENTRAT = ITEMS.registerSimpleItem("kristallkonzentrat");
    public static final DeferredItem<Item> BESCHLEUNIGER = ITEMS.registerSimpleItem("beschleuniger");

    public static final Supplier<BlockEntityType<TubeEntity>> TUBE_ENTITY = ENTITIES.register("atomrohr", () -> BlockEntityType.Builder.of(TubeEntity::new, TUBE.get()).build(null));
    public static final Supplier<BlockEntityType<HandSplitter>> HAND_SPLITTER = entity("handspalter", HandSplitter::new, Kind.HANDSPALTER);
    public static final Supplier<BlockEntityType<Splitter>> SPLITTER = entity("spalter", Splitter::new, Kind.SPALTER);
    public static final Supplier<BlockEntityType<Catcher>> CATCHER = entity("faenger", Catcher::new, Kind.FAENGER);
    public static final Supplier<BlockEntityType<Fuser>> FUSER = entity("fuegekammer", Fuser::new, Kind.FUEGEKAMMER);
    public static final Supplier<BlockEntityType<Collector>> COLLECTOR = entity("sammler", Collector::new, Kind.LUFTSAMMLER, Kind.SOLEPUMPE);

    public static final Supplier<MenuType<PanelMenu>> MENU = MENUS.register("maschine", () -> IMenuTypeExtension.create(PanelMenu::client));

    public static final Supplier<RecipeType<SplitRecipe>> SPLIT = type("spalten");
    public static final Supplier<RecipeType<CatchRecipe>> CATCH = type("fangen");
    public static final Supplier<RecipeType<FuseRecipe>> FUSE = type("fuegen");
    public static final Supplier<RecipeSerializer<SplitRecipe>> SPLIT_SERIALIZER = SERIALIZERS.register("spalten", () -> new Simple<>(SplitRecipe.CODEC, SplitRecipe.STREAM));
    public static final Supplier<RecipeSerializer<CatchRecipe>> CATCH_SERIALIZER = SERIALIZERS.register("fangen", () -> new Simple<>(CatchRecipe.CODEC, CatchRecipe.STREAM));
    public static final Supplier<RecipeSerializer<FuseRecipe>> FUSE_SERIALIZER = SERIALIZERS.register("fuegen", () -> new Simple<>(FuseRecipe.CODEC, FuseRecipe.STREAM));

    private static <T extends BlockEntity> Supplier<BlockEntityType<T>> entity(String name, BlockEntityType.BlockEntitySupplier<T> maker, Kind... kinds) {
        return ENTITIES.register(name, () -> BlockEntityType.Builder.of(maker, Arrays.stream(kinds).map(k -> MACHINES.get(k).get()).toArray(Block[]::new)).build(null));
    }

    private static <T extends Recipe<?>> Supplier<RecipeType<T>> type(String name) {
        return TYPES.register(name, () -> RecipeType.simple(Atomwerk.id(name)));
    }

    static void register(IEventBus bus) {
        ITEMS.registerSimpleBlockItem(TUBE);
        MACHINES.values().forEach(ITEMS::registerSimpleBlockItem);
        TABS.register("atomwerk", () -> CreativeModeTab.builder().title(Component.translatable("itemGroup.atomwerk"))
                .icon(() -> new ItemStack(MACHINES.get(Kind.SPALTER).get())).displayItems((p, out) -> ITEMS.getEntries().forEach(i -> out.accept(i.get()))).build());
        BLOCKS.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
        MENUS.register(bus);
        TABS.register(bus);
        SERIALIZERS.register(bus);
        TYPES.register(bus);
    }

    private Content() {}
}
