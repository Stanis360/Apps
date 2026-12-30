package io.github.stanis360.stadtimglas;

import io.github.stanis360.stadtimglas.block.CityBlock;
import io.github.stanis360.stadtimglas.block.CityBlockEntity;
import io.github.stanis360.stadtimglas.block.PartBlock;
import io.github.stanis360.stadtimglas.craft.CityPart;
import io.github.stanis360.stadtimglas.craft.CityRecipe;
import io.github.stanis360.stadtimglas.menu.CityMenu;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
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
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModContent {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(StadtImGlas.ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(StadtImGlas.ID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES =
            DeferredRegister.create(BuiltInRegistries.BLOCK_ENTITY_TYPE, StadtImGlas.ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(BuiltInRegistries.MENU, StadtImGlas.ID);
    private static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, StadtImGlas.ID);

    public static final DeferredBlock<CityBlock> CITY_BLOCK = BLOCKS.registerBlock("city", CityBlock::new, dome());
    public static final DeferredBlock<PartBlock> PART = BLOCKS.registerBlock("dome_part", PartBlock::new, dome().noLootTable());
    public static final DeferredItem<BlockItem> CITY =
            ITEMS.registerItem("city", p -> new BlockItem(CITY_BLOCK.get(), p), new Item.Properties().stacksTo(1).fireResistant());

    public static final Supplier<BlockEntityType<CityBlockEntity>> CITY_ENTITY = ENTITIES.register("city",
            () -> BlockEntityType.Builder.of(CityBlockEntity::new, CITY_BLOCK.get()).build(null));
    public static final Supplier<MenuType<CityMenu>> CITY_MENU = MENUS.register("city", () -> IMenuTypeExtension.create(CityMenu::new));

    private static final DeferredRegister<RecipeType<?>> RECIPE_TYPES = DeferredRegister.create(BuiltInRegistries.RECIPE_TYPE, StadtImGlas.ID);
    private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(BuiltInRegistries.RECIPE_SERIALIZER, StadtImGlas.ID);
    public static final Supplier<RecipeType<CityRecipe>> CITY_RECIPE = RECIPE_TYPES.register("city", id -> RecipeType.simple(id));
    public static final Supplier<RecipeSerializer<CityRecipe>> CITY_SERIALIZER = SERIALIZERS.register("city", CityRecipe.Serializer::new);

    // Gibt es nur aus der Stadt.
    public static final DeferredItem<Item> GEARBOX = ITEMS.registerItem("gearbox", CityPart::new, new Item.Properties());
    public static final DeferredItem<Item> LENS = ITEMS.registerItem("lens", CityPart::new, new Item.Properties());
    public static final DeferredItem<Item> CLOCKWORK_HEART =
            ITEMS.registerItem("clockwork_heart", CityPart::new, new Item.Properties().rarity(Rarity.RARE));
    public static final DeferredItem<Item> MASTERPIECE =
            ITEMS.registerItem("masterpiece", CityPart::new, new Item.Properties().rarity(Rarity.EPIC).stacksTo(16).fireResistant());

    static {
        TABS.register("main", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.stadtimglas"))
                .icon(() -> CITY.toStack())
                .displayItems((params, out) -> List.of(CITY, GEARBOX, LENS, CLOCKWORK_HEART, MASTERPIECE).forEach(out::accept))
                .build());
    }

    private ModContent() {}

    private static BlockBehaviour.Properties dome() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.GOLD).strength(2.5f, 1200).sound(SoundType.GLASS)
                .lightLevel(s -> 9).noOcclusion().forceSolidOn().pushReaction(PushReaction.BLOCK)
                .isSuffocating((s, l, p) -> false).isViewBlocking((s, l, p) -> false).isRedstoneConductor((s, l, p) -> false)
                .isValidSpawn((s, l, p, e) -> false);
    }

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
        MENUS.register(bus);
        TABS.register(bus);
        RECIPE_TYPES.register(bus);
        SERIALIZERS.register(bus);
    }
}
