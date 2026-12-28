package io.github.stanis360.wurmloch;

import io.github.stanis360.wurmloch.block.Machine;
import io.github.stanis360.wurmloch.block.MachineBlock;
import io.github.stanis360.wurmloch.block.MirrorBlock;
import io.github.stanis360.wurmloch.data.PressRecipe;
import io.github.stanis360.wurmloch.data.Worlds;
import io.github.stanis360.wurmloch.item.EchoSphere;
import io.github.stanis360.wurmloch.item.HintItem;
import io.github.stanis360.wurmloch.item.LensItem;
import io.github.stanis360.wurmloch.item.MachineItem;
import io.github.stanis360.wurmloch.menu.MachineMenu;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.minecraft.advancements.CriterionTrigger;
import net.minecraft.advancements.critereon.PlayerTrigger;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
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
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Wurmloch.ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Wurmloch.ID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wurmloch.ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(BuiltInRegistries.MENU, Wurmloch.ID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Wurmloch.ID);
    private static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, Wurmloch.ID);
    private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(BuiltInRegistries.RECIPE_SERIALIZER, Wurmloch.ID);
    private static final DeferredRegister<RecipeType<?>> RECIPE_TYPES = DeferredRegister.create(BuiltInRegistries.RECIPE_TYPE, Wurmloch.ID);
    private static final DeferredRegister<CriterionTrigger<?>> TRIGGERS = DeferredRegister.create(BuiltInRegistries.TRIGGER_TYPES, Wurmloch.ID);

    /** Welches Tier in der Echokugel steckt. */
    public static final Supplier<DataComponentType<ResourceLocation>> CAUGHT = COMPONENTS.registerComponentType("caught",
            b -> b.persistent(ResourceLocation.CODEC).networkSynchronized(ResourceLocation.STREAM_CODEC));
    public static final TagKey<Item> GROWS = TagKey.create(Registries.ITEM, Wurmloch.id("grows"));
    /** Woraus die Rahmen der Fabriken bestehen dürfen. */
    public static final TagKey<Block> FRAMES = TagKey.create(Registries.BLOCK, Wurmloch.id("frames"));
    public static final TagKey<Item> NOT_FETCHABLE = TagKey.create(Registries.ITEM, Wurmloch.id("not_fetchable"));

    public static final Map<Kind, DeferredBlock<MachineBlock>> MACHINES = new EnumMap<>(Kind.class);
    private static final Map<Kind, Supplier<BlockEntityType<Machine>>> MACHINE_ENTITIES = new EnumMap<>(Kind.class);

    static {
        for (Kind kind : Kind.values()) {
            DeferredBlock<MachineBlock> block = BLOCKS.registerBlock(kind.id(), p -> new MachineBlock(kind, p), look(MapColor.COLOR_PURPLE, 2.5f)
                    .lightLevel(s -> kind.big ? 12 : 8).noOcclusion());
            MACHINES.put(kind, block);
            ITEMS.register(kind.id(), () -> new MachineItem(block.get(), new Item.Properties().rarity(kind.maxTier == 1 && kind.power != Kind.Power.NONE ? Rarity.EPIC : Rarity.COMMON)));
            MACHINE_ENTITIES.put(kind, ENTITIES.register(kind.id(),
                    () -> BlockEntityType.Builder.of((pos, state) -> Machine.create(kind, pos, state), block.get()).build(null)));
        }
    }

    public static final DeferredBlock<MirrorBlock> MIRROR = BLOCKS.registerBlock("mirror", MirrorBlock::new, look(MapColor.GOLD, 1).noOcclusion());
    public static final DeferredBlock<Block> FRAME_DARK = deco("frame_dark", 0);
    public static final DeferredBlock<Block> FRAME_LIGHT = deco("frame_light", 0);
    public static final DeferredBlock<Block> FRAME_BRASS = deco("frame_brass", 0);
    public static final DeferredBlock<Block> FRAME_LAMP = deco("frame_lamp", 15);

    static {
        ITEMS.register("mirror", () -> new MachineItem(MIRROR.get(), new Item.Properties()));
    }

    public static final DeferredItem<HintItem> SHARD = hint("shard", Rarity.COMMON);
    public static final DeferredItem<HintItem> ALLOY = hint("warped_alloy", Rarity.COMMON);
    public static final DeferredItem<HintItem> THROAT = hint("throat", Rarity.COMMON);
    public static final DeferredItem<HintItem> STABILIZER = hint("stabilizer", Rarity.UNCOMMON);
    public static final DeferredItem<HintItem> CHIP = hint("curvature_chip", Rarity.UNCOMMON);
    public static final DeferredItem<HintItem> EXOTIC = hint("exotic_matter", Rarity.RARE);
    public static final DeferredItem<HintItem> NULLPOINT = hint("nullpoint", Rarity.EPIC);
    private static final List<DeferredItem<HintItem>> RINGS = IntStream.rangeClosed(2, Kind.MAX_TIER).mapToObj(t -> hint("ring_" + t, Rarity.values()[Math.min(3, t / 2)])).toList();
    /** Kommt nur aus dem offenen Ewigen Wurmloch und ist die Grundlage für alles danach. */
    public static final DeferredItem<HintItem> ETERNITY = hint("eternity_shard", Rarity.EPIC);
    public static final DeferredItem<HintItem> BLANK_LENS = hint("lens_blank", Rarity.COMMON);
    public static final List<DeferredItem<LensItem>> LENSES = Stream.of(Worlds.Lens.values()).map(lens ->
            ITEMS.registerItem("lens_" + lens.name().toLowerCase(Locale.ROOT), p -> new LensItem(lens, p), new Item.Properties().stacksTo(1))).toList();
    public static final DeferredItem<EchoSphere> ECHO_SPHERE = ITEMS.registerItem("echo_sphere", EchoSphere::new, new Item.Properties().stacksTo(16));
    public static final List<DeferredItem<HintItem>> SEGMENTS = Stream.of("ore", "power", "network", "chemistry", "storage", "life", "links", "origin")
            .map(name -> ITEMS.registerItem("segment_" + name, HintItem::new, new Item.Properties().stacksTo(1).rarity(Rarity.EPIC))).toList();

    /** Eigene Geräusche. Die mit HUM laufen beim Spieler in einer Schleife, siehe client/Hum. */
    public static final class Sounds {
        private static final DeferredRegister<SoundEvent> ALL = DeferredRegister.create(BuiltInRegistries.SOUND_EVENT, Wurmloch.ID);
        public static final Supplier<SoundEvent> PRESS = sound("press");
        public static final Supplier<SoundEvent> COLLAPSE = sound("collapse");
        public static final Supplier<SoundEvent> UPGRADE = sound("upgrade");
        public static final Supplier<SoundEvent> OPEN = sound("open");
        public static final Supplier<SoundEvent> SHARD = sound("shard");
        public static final Supplier<SoundEvent> HUM_HOLE = sound("hum_hole");
        public static final Supplier<SoundEvent> HUM_POWER = sound("hum_power");
        public static final Supplier<SoundEvent> HUM_FACTORY = sound("hum_factory");
        public static final Supplier<SoundEvent> HUM_GIANT = sound("hum_giant");

        private Sounds() {}

        private static Supplier<SoundEvent> sound(String name) {
            return ALL.register(name, () -> SoundEvent.createVariableRangeEvent(Wurmloch.id(name)));
        }
    }

    public static final Supplier<MenuType<MachineMenu>> MENU = MENUS.register("machine", () -> IMenuTypeExtension.create(MachineMenu::new));
    public static final Supplier<RecipeType<PressRecipe>> PRESSING = RECIPE_TYPES.register("pressing", () -> RecipeType.simple(Wurmloch.id("pressing")));
    public static final Supplier<RecipeSerializer<PressRecipe>> PRESSING_SERIALIZER = SERIALIZERS.register("pressing", PressRecipe.Serializer::new);
    /** Fürs Questbuch: Das Ewige Wurmloch ist offen. */
    public static final Supplier<PlayerTrigger> OPENED = TRIGGERS.register("eternal_wormhole_opened", PlayerTrigger::new);

    static {
        TABS.register("main", () -> CreativeModeTab.builder().title(Component.translatable("itemGroup.wurmloch"))
                .icon(() -> MACHINES.get(Kind.EXCAVATOR).toStack())
                .displayItems((params, out) -> ITEMS.getEntries().forEach(item -> out.accept(item.get()))).build());
    }

    private ModContent() {}

    private static BlockBehaviour.Properties look(MapColor color, float strength) {
        return BlockBehaviour.Properties.of().mapColor(color).strength(strength, 1200).sound(SoundType.COPPER);
    }

    private static DeferredBlock<Block> deco(String name, int light) {
        DeferredBlock<Block> block = BLOCKS.registerSimpleBlock(name, look(MapColor.COLOR_PURPLE, 1.5f).lightLevel(s -> light));
        ITEMS.registerSimpleBlockItem(block);
        return block;
    }

    private static DeferredItem<HintItem> hint(String name, Rarity rarity) {
        return ITEMS.registerItem(name, HintItem::new, new Item.Properties().rarity(rarity));
    }

    public static BlockEntityType<Machine> entityType(Kind kind) {
        return MACHINE_ENTITIES.get(kind).get();
    }

    public static DeferredItem<HintItem> ring(int tier) {
        return RINGS.get(tier - 2);
    }

    public static void register(IEventBus bus) {
        Stream.of(COMPONENTS, BLOCKS, ITEMS, ENTITIES, MENUS, TABS, SERIALIZERS, RECIPE_TYPES, TRIGGERS, Sounds.ALL).forEach(r -> r.register(bus));
    }
}
