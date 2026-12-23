package io.github.stanis360.spiegelinsel;

import com.mojang.serialization.Codec;
import io.github.stanis360.spiegelinsel.block.MirrorBlock;
import io.github.stanis360.spiegelinsel.block.MirrorBlockEntity;
import io.github.stanis360.spiegelinsel.item.HandMirrorItem;
import io.github.stanis360.spiegelinsel.item.HintItem;
import io.github.stanis360.spiegelinsel.item.MirrorBlockItem;
import io.github.stanis360.spiegelinsel.item.UpgradeItem;
import io.github.stanis360.spiegelinsel.item.UpgradeType;
import io.github.stanis360.spiegelinsel.logic.MirrorMath;
import io.github.stanis360.spiegelinsel.menu.MirrorMenu;
import io.github.stanis360.spiegelinsel.reverse.LifeRecipe;
import java.util.List;
import java.util.function.Supplier;
import java.util.stream.IntStream;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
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
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Spiegelinsel.ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Spiegelinsel.ID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(BuiltInRegistries.BLOCK_ENTITY_TYPE, Spiegelinsel.ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(BuiltInRegistries.MENU, Spiegelinsel.ID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Spiegelinsel.ID);
    private static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, Spiegelinsel.ID);
    private static final DeferredRegister<RecipeType<?>> RECIPE_TYPES = DeferredRegister.create(BuiltInRegistries.RECIPE_TYPE, Spiegelinsel.ID);
    private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(BuiltInRegistries.RECIPE_SERIALIZER, Spiegelinsel.ID);

    /** Lässt sich weder zerlegen noch entbrennen oder entzaubern. */
    public static final TagKey<Item> NOT_REVERSIBLE = ItemTags.create(Spiegelinsel.id("nicht_umkehrbar"));
    /** Kommt beim Umkehren nie als Zutat zurück. */
    public static final TagKey<Item> NEVER_RETURNED = ItemTags.create(Spiegelinsel.id("kommt_nie_zurueck"));
    /** Steht in einem Rezept auch etwas Billigeres zur Wahl, kommt das Billigere zurück. */
    public static final TagKey<Item> PRECIOUS = ItemTags.create(Spiegelinsel.id("kostbar"));
    /** Passt in ein Rezept vieles, kommt das hier Genannte zuerst zurück. */
    public static final TagKey<Item> ORDINARY = ItemTags.create(Spiegelinsel.id("gewoehnlich"));
    public static final TagKey<Item> NOT_REPAIRABLE = ItemTags.create(Spiegelinsel.id("nicht_reparierbar"));
    /** Preis einer Abschrift in Schimmer. Was hier fehlt, lässt sich nicht abschreiben, außer verzauberten Büchern. */
    public static final DataMapType<Item, Integer> COPY_COST =
            DataMapType.builder(Spiegelinsel.id("abschrift"), Registries.ITEM, Codec.intRange(1, Integer.MAX_VALUE)).synced(Codec.INT, true).build();

    /** Zu diesem Spiegelkern führt ein Handspiegel zurück. */
    public static final Supplier<DataComponentType<GlobalPos>> HOME = COMPONENTS.registerComponentType("home",
            b -> b.persistent(GlobalPos.CODEC).networkSynchronized(GlobalPos.STREAM_CODEC));

    public static final DeferredBlock<MirrorBlock> MIRROR = BLOCKS.registerBlock("mirror", MirrorBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE).strength(3, 1200).sound(SoundType.AMETHYST)
                    .lightLevel(s -> 12).noOcclusion());
    static {
        ITEMS.register("mirror", () -> new MirrorBlockItem(MIRROR.get(), new Item.Properties().fireResistant()));
    }
    public static final DeferredItem<HintItem> SHARD = ITEMS.registerItem("shard", HintItem::new);
    public static final DeferredItem<HintItem> DEEP_GLASS = ITEMS.registerItem("deep_glass", HintItem::new, new Item.Properties().rarity(Rarity.EPIC));
    public static final DeferredItem<HandMirrorItem> HAND_MIRROR = ITEMS.registerItem("hand_mirror", HandMirrorItem::new,
            new Item.Properties().stacksTo(1).rarity(Rarity.RARE));
    public static final List<DeferredItem<UpgradeItem>> FRAMES = IntStream.rangeClosed(2, MirrorMath.MAX_TIER)
            .mapToObj(t -> upgrade("frame_tier_" + t, UpgradeType.FRAME, t)).toList();
    public static final DeferredItem<UpgradeItem> POLISH = upgrade("polish_upgrade", UpgradeType.POLISH, 0);
    public static final DeferredItem<UpgradeItem> TEMPO = upgrade("tempo_upgrade", UpgradeType.TEMPO, 0);
    public static final DeferredItem<UpgradeItem> GLEAM = upgrade("gleam_upgrade", UpgradeType.GLEAM, 0);
    public static final DeferredItem<UpgradeItem> SAVING = upgrade("saving_upgrade", UpgradeType.SAVING, 0);
    public static final DeferredItem<UpgradeItem> TWIN = upgrade("twin_mirror", UpgradeType.TWIN, 0);

    public static final Supplier<BlockEntityType<MirrorBlockEntity>> MIRROR_ENTITY = ENTITIES.register("mirror",
            () -> BlockEntityType.Builder.of(MirrorBlockEntity::new, MIRROR.get()).build(null));
    public static final Supplier<MenuType<MirrorMenu>> MIRROR_MENU = MENUS.register("mirror", () -> IMenuTypeExtension.create(MirrorMenu::new));
    public static final Supplier<RecipeType<LifeRecipe>> LIFE_TYPE = RECIPE_TYPES.register("life", RecipeType::simple);
    public static final Supplier<RecipeSerializer<LifeRecipe>> LIFE_SERIALIZER = SERIALIZERS.register("life", LifeRecipe.Serializer::new);

    static {
        TABS.register("main", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.spiegelinsel"))
                .icon(() -> MIRROR.toStack())
                .displayItems((params, out) -> ITEMS.getEntries().forEach(item -> out.accept(item.get())))
                .build());
    }

    private ModContent() {}

    private static DeferredItem<UpgradeItem> upgrade(String name, UpgradeType type, int tier) {
        return ITEMS.registerItem(name, p -> new UpgradeItem(type, tier, p), new Item.Properties().stacksTo(16));
    }

    public static void register(IEventBus bus) {
        COMPONENTS.register(bus);
        BLOCKS.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
        MENUS.register(bus);
        TABS.register(bus);
        RECIPE_TYPES.register(bus);
        SERIALIZERS.register(bus);
    }
}
