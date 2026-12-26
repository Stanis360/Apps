package io.github.stanis360.lebendeswerk;

import com.mojang.serialization.Codec;
import io.github.stanis360.lebendeswerk.block.HousePart;
import io.github.stanis360.lebendeswerk.block.NestBlock;
import io.github.stanis360.lebendeswerk.block.NestBlockEntity;
import io.github.stanis360.lebendeswerk.item.NestItem;
import io.github.stanis360.lebendeswerk.item.OrganItem;
import io.github.stanis360.lebendeswerk.logic.Organ;
import io.github.stanis360.lebendeswerk.menu.WorkMenu;
import io.github.stanis360.lebendeswerk.work.OrganRecipe;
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
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class Content {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Lebendeswerk.ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Lebendeswerk.ID);
    private static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, Lebendeswerk.ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(BuiltInRegistries.BLOCK_ENTITY_TYPE, Lebendeswerk.ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(BuiltInRegistries.MENU, Lebendeswerk.ID);
    private static final DeferredRegister<RecipeType<?>> RECIPES = DeferredRegister.create(BuiltInRegistries.RECIPE_TYPE, Lebendeswerk.ID);
    private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(BuiltInRegistries.RECIPE_SERIALIZER, Lebendeswerk.ID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Lebendeswerk.ID);

    /** Stufe eines Organs. Fehlt sie, ist es Stufe 1. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> LEVEL = COMPONENTS.registerComponentType("level",
            b -> b.persistent(Codec.intRange(1, 16)).networkSynchronized(ByteBufCodecs.VAR_INT));
    /** Schalter, die anders stehen als von allein. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<List<String>>> TOGGLED = COMPONENTS.registerComponentType("toggled",
            b -> b.persistent(Codec.STRING.listOf()).networkSynchronized(ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list())));

    public static final DeferredBlock<NestBlock> NEST = BLOCKS.registerBlock("nest", NestBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK)
            .strength(2, 3_600_000).sound(SoundType.DEEPSLATE_TILES).lightLevel(s -> 8).pushReaction(PushReaction.BLOCK));
    public static final DeferredBlock<HousePart.Wall> WALL = BLOCKS.registerBlock("wall", HousePart.Wall::new, house(MapColor.SNOW).sound(SoundType.STONE)
            .lightLevel(s -> s.getValue(HousePart.Wall.LOOK) == HousePart.Paint.LAMP ? 15 : 0));
    public static final DeferredBlock<HousePart.Glass> GLASS = BLOCKS.registerBlock("glass", HousePart.Glass::new, house(MapColor.NONE).sound(SoundType.GLASS).noOcclusion()
            .isSuffocating((s, l, p) -> false).isViewBlocking((s, l, p) -> false).isRedstoneConductor((s, l, p) -> false));
    public static final DeferredBlock<HousePart.Step> STEP = BLOCKS.registerBlock("step", HousePart.Step::new, house(MapColor.SNOW).sound(SoundType.STONE));
    public static final DeferredBlock<HousePart.Room> ROOM = BLOCKS.registerBlock("room", HousePart.Room::new, house(MapColor.COLOR_RED).sound(SoundType.SLIME_BLOCK).noOcclusion().dynamicShape()
            .isSuffocating((s, l, p) -> false).isViewBlocking((s, l, p) -> false).isRedstoneConductor((s, l, p) -> false));

    private static BlockBehaviour.Properties house(MapColor color) {
        return BlockBehaviour.Properties.of().mapColor(color).strength(-1, 3_600_000).noLootTable().pushReaction(PushReaction.BLOCK).isValidSpawn((s, l, p, e) -> false);
    }

    public static final DeferredItem<NestItem> NEST_ITEM = ITEMS.registerItem("nest", p -> new NestItem(NEST.get(), p));
    public static final Map<Organ, DeferredItem<OrganItem>> ORGANS = new EnumMap<>(Organ.class);
    /** Lebende Metalle, vom einfachsten zum besten. Jedes bezahlt die nächste Stufe. */
    public static final List<DeferredItem<Item>> LIVING = new ArrayList<>();
    private static final List<DeferredItem<Item>> DUSTS = new ArrayList<>();

    static {
        for (Organ organ : Organ.values()) {
            ORGANS.put(organ, ITEMS.registerItem(organ.id(), p -> new OrganItem(organ, p)));
        }
        for (String name : new String[] {"living_iron", "living_steel", "living_diamond", "living_netherite"}) {
            LIVING.add(ITEMS.registerSimpleItem(name));
        }
        for (String name : new String[] {"iron", "copper", "gold"}) {
            DUSTS.add(ITEMS.registerSimpleItem(name + "_dust"));
        }
    }

    /** Leichte, zähe Platten, der Kunststoff des Hauses. */
    public static final DeferredItem<Item> CHITIN = ITEMS.registerSimpleItem("chitin");

    public static final Supplier<BlockEntityType<NestBlockEntity>> NEST_ENTITY = BLOCK_ENTITIES.register("nest",
            () -> BlockEntityType.Builder.of(NestBlockEntity::new, NEST.get()).build(null));
    public static final Supplier<MenuType<WorkMenu>> WORK_MENU = MENUS.register("work", () -> IMenuTypeExtension.create(WorkMenu::new));
    public static final Supplier<RecipeType<OrganRecipe>> ORGAN_RECIPE = RECIPES.register("organ", () -> RecipeType.simple(Lebendeswerk.id("organ")));
    public static final Supplier<RecipeSerializer<OrganRecipe>> ORGAN_SERIALIZER = SERIALIZERS.register("organ", OrganRecipe.Serializer::new);

    static {
        TABS.register("main", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.lebendeswerk"))
                .icon(() -> ORGANS.get(Organ.HEART).toStack())
                .displayItems((params, out) -> {
                    out.accept(NEST_ITEM);
                    ORGANS.values().forEach(out::accept);
                    LIVING.forEach(out::accept);
                    out.accept(CHITIN);
                    DUSTS.forEach(out::accept);
                })
                .build());
    }

    private Content() {}

    public static void register(IEventBus bus) {
        COMPONENTS.register(bus);
        BLOCKS.register(bus);
        ITEMS.register(bus);
        BLOCK_ENTITIES.register(bus);
        MENUS.register(bus);
        RECIPES.register(bus);
        SERIALIZERS.register(bus);
        TABS.register(bus);
    }
}
