package io.github.stanis360.stahlhimmel;

import io.github.stanis360.stahlhimmel.block.DecoBlock;
import io.github.stanis360.stahlhimmel.block.Machine;
import io.github.stanis360.stahlhimmel.block.MachineBlock;
import io.github.stanis360.stahlhimmel.cable.CableBlock;
import io.github.stanis360.stahlhimmel.cable.CableBlockEntity;
import io.github.stanis360.stahlhimmel.cable.CableItem;
import io.github.stanis360.stahlhimmel.cable.CableMenu;
import io.github.stanis360.stahlhimmel.cable.Lane;
import io.github.stanis360.stahlhimmel.cable.WrenchItem;
import io.github.stanis360.stahlhimmel.data.ProcessRecipe;
import io.github.stanis360.stahlhimmel.item.ChipItem;
import io.github.stanis360.stahlhimmel.item.ChiselItem;
import io.github.stanis360.stahlhimmel.item.HintItem;
import io.github.stanis360.stahlhimmel.item.MachineItem;
import io.github.stanis360.stahlhimmel.menu.MachineMenu;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.minecraft.advancements.CriterionTrigger;
import net.minecraft.advancements.critereon.PlayerTrigger;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModContent {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Stahlhimmel.ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Stahlhimmel.ID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(BuiltInRegistries.BLOCK_ENTITY_TYPE, Stahlhimmel.ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(BuiltInRegistries.MENU, Stahlhimmel.ID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Stahlhimmel.ID);
    private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(BuiltInRegistries.RECIPE_SERIALIZER, Stahlhimmel.ID);
    private static final DeferredRegister<RecipeType<?>> RECIPE_TYPES = DeferredRegister.create(BuiltInRegistries.RECIPE_TYPE, Stahlhimmel.ID);
    private static final DeferredRegister<CriterionTrigger<?>> TRIGGERS = DeferredRegister.create(BuiltInRegistries.TRIGGER_TYPES, Stahlhimmel.ID);

    /** Woraus die Rahmen der Anlagen bestehen dürfen. */
    public static final TagKey<Block> FRAMES = TagKey.create(Registries.BLOCK, Stahlhimmel.id("frames"));
    /** Blöcke, in die sich kein Kabel legen lässt. */
    public static final TagKey<Block> NO_COVER = TagKey.create(Registries.BLOCK, Stahlhimmel.id("no_cover"));
    public static final TagKey<Item> WRENCHES = Tags.Items.TOOLS_WRENCH;
    /** Was die Weltmaschine herstellen darf, sobald man es einmal hatte. */
    public static final TagKey<Item> WORLD_GOODS = TagKey.create(Registries.ITEM, Stahlhimmel.id("world_goods"));

    public static final Map<Kind, DeferredBlock<MachineBlock>> MACHINES = new EnumMap<>(Kind.class);
    private static final Map<Kind, Supplier<BlockEntityType<Machine>>> MACHINE_ENTITIES = new EnumMap<>(Kind.class);

    static {
        for (Kind kind : Kind.values()) {
            DeferredBlock<MachineBlock> block = BLOCKS.registerBlock(kind.id(), p -> new MachineBlock(kind, p), look(MapColor.COLOR_PURPLE, 2.5f)
                    .lightLevel(s -> kind.form == Kind.Form.SMALL ? 4 : 10).noOcclusion());
            MACHINES.put(kind, block);
            ITEMS.register(kind.id(), () -> new MachineItem(block.get(), new Item.Properties().rarity(kind == Kind.WORLD_MACHINE ? Rarity.EPIC : Rarity.COMMON)));
            MACHINE_ENTITIES.put(kind, ENTITIES.register(kind.id(),
                    () -> BlockEntityType.Builder.of((pos, state) -> Machine.create(kind, pos, state), block.get()).build(null)));
        }
    }

    public static final DeferredBlock<Block> FRAME_DARK = deco("frame_dark", 0);
    public static final DeferredBlock<Block> FRAME_LIGHT = deco("frame_light", 0);
    public static final DeferredBlock<Block> FRAME_BRASS = deco("frame_brass", 0);
    public static final DeferredBlock<Block> FRAME_LAMP = deco("frame_lamp", 15);

    public static final DeferredBlock<CableBlock> CABLE = BLOCKS.registerBlock("cable", CableBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.METAL)
            .strength(0.3f, 6).sound(SoundType.COPPER).forceSolidOn().pushReaction(PushReaction.BLOCK).isValidSpawn((s, l, p, e) -> s.getValue(CableBlock.COVERED))
            .isSuffocating((s, l, p) -> s.getValue(CableBlock.COVERED)).isViewBlocking((s, l, p) -> s.getValue(CableBlock.COVERED))
            .isRedstoneConductor((s, l, p) -> s.getValue(CableBlock.COVERED)));
    public static final Map<Lane, List<DeferredItem<CableItem>>> CABLES = new EnumMap<>(Lane.class);

    static {
        for (Lane lane : new Lane[] {Lane.POWER, Lane.ITEM, Lane.FLUID}) {
            CABLES.put(lane, IntStream.rangeClosed(1, Kind.MAX_TIER)
                    .mapToObj(tier -> ITEMS.registerItem(lane.id + "_cable_" + tier, p -> new CableItem(CABLE.get(), lane, tier, p))).toList());
        }
    }

    public static final DeferredItem<WrenchItem> WRENCH = ITEMS.registerItem("wrench", WrenchItem::new, new Item.Properties().stacksTo(1));
    public static final DeferredItem<ChiselItem> CHISEL = ITEMS.registerItem("chisel", ChiselItem::new, new Item.Properties().durability(256));
    /** Bleibt beim Bauen von Platten in der Werkbank liegen und nutzt sich ab. */
    public static final DeferredItem<Item> HAMMER = ITEMS.registerItem("hammer", p -> new HintItem(p) {
        @Override
        public boolean hasCraftingRemainingItem(ItemStack stack) {
            return true;
        }

        @Override
        public ItemStack getCraftingRemainingItem(ItemStack stack) {
            var rest = stack.copyWithCount(1);
            rest.setDamageValue(stack.getDamageValue() + 1);
            return rest.getDamageValue() >= rest.getMaxDamage() ? ItemStack.EMPTY : rest;
        }
    }, new Item.Properties().durability(256));

    /** Alle einfachen Dinge aus der Liste, die tools/assets.py schreibt: Metalle, Bauteile, Bohrköpfe. */
    public static final Map<String, DeferredItem<Item>> SIMPLE = new HashMap<>();
    /** Metallblöcke aus derselben Liste. */
    public static final Map<String, DeferredBlock<Block>> METAL_BLOCKS = new HashMap<>();

    /** Blöcke, die nur schön sind. */
    public static final List<DeferredBlock<Block>> DECO = new ArrayList<>();

    static {
        try (BufferedReader in = new BufferedReader(new InputStreamReader(ModContent.class.getResourceAsStream("/stahlhimmel_items.txt"), StandardCharsets.UTF_8))) {
            for (String line : in.lines().filter(l -> !l.isBlank()).toList()) {
                String[] parts = line.split(" ");
                Item.Properties properties = new Item.Properties().rarity(Rarity.valueOf(parts[2]));
                switch (parts[0]) {
                    case "block" -> {
                        DeferredBlock<Block> block = BLOCKS.registerSimpleBlock(parts[1], look(MapColor.METAL, 4).requiresCorrectToolForDrops());
                        METAL_BLOCKS.put(parts[1], block);
                        ITEMS.registerSimpleBlockItem(block, properties);
                    }
                    case "hint" -> SIMPLE.put(parts[1], ITEMS.registerItem(parts[1],
                            p -> parts[1].equals("world_chip") ? (Item) new ChipItem(p) : new HintItem(p), properties));
                    case "deko" -> {
                        DeferredBlock<Block> block = BLOCKS.registerBlock(parts[1], p -> DecoBlock.create(parts[1], p), look(MapColor.METAL, 1.5f)
                                .lightLevel(s -> parts[1].equals("warning_lamp") ? 14 : 0));
                        DECO.add(block);
                        ITEMS.registerSimpleBlockItem(block, properties);
                    }
                    case "single" -> SIMPLE.put(parts[1], ITEMS.registerItem(parts[1], p -> (Item) new HintItem(p), properties.stacksTo(1)));
                    default -> SIMPLE.put(parts[1], ITEMS.registerItem(parts[1], Item::new, properties));
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Je Säule der Weltmaschine ein Kern, in der Reihenfolge der Säulen. */
    public static final List<DeferredItem<Item>> CORES = Stream.of("furnace", "copper", "power", "acid", "circuit", "titanium", "tungsten", "iridium")
            .map(name -> SIMPLE.get("core_" + name)).toList();

    public static final Supplier<Fluid> SULFURIC_ACID = fluid("sulfuric_acid", 0xFFD6E84A);
    public static final Supplier<Fluid> HYDROCHLORIC_ACID = fluid("hydrochloric_acid", 0xFF8ADE2E);
    public static final Supplier<Fluid> AQUA_REGIA = fluid("aqua_regia", 0xFFFF8A3C);
    public static final Supplier<Fluid> BRINE = fluid("brine", 0xFF6FD6E8);
    public static final Supplier<Fluid> CHLORINE = fluid("chlorine", 0xFFD8F08A);
    public static final Supplier<Fluid> GAS = fluid("gas", 0xFFC9B8F0);

    /** Eigene Geräusche. Die mit HUM laufen beim Spieler in einer Schleife, siehe client/Hum. */
    public static final class Sounds {
        private static final DeferredRegister<SoundEvent> ALL = DeferredRegister.create(BuiltInRegistries.SOUND_EVENT, Stahlhimmel.ID);
        public static final Supplier<SoundEvent> UPGRADE = sound("upgrade");
        public static final Supplier<SoundEvent> OPEN = sound("open");
        public static final Supplier<SoundEvent> HUM_SMALL = sound("hum_small");
        public static final Supplier<SoundEvent> HUM_POWER = sound("hum_power");
        public static final Supplier<SoundEvent> HUM_PLANT = sound("hum_plant");
        public static final Supplier<SoundEvent> HUM_GIANT = sound("hum_giant");

        private Sounds() {}

        private static Supplier<SoundEvent> sound(String name) {
            return ALL.register(name, () -> SoundEvent.createVariableRangeEvent(Stahlhimmel.id(name)));
        }
    }

    public static final Supplier<MenuType<MachineMenu>> MENU =
            MENUS.register("machine", () -> IMenuTypeExtension.create(MachineMenu::new));
    public static final Supplier<MenuType<CableMenu>> CABLE_MENU = MENUS.register("cable", () -> IMenuTypeExtension.create((id, inventory, data) -> new CableMenu(id, inventory)));
    public static final Supplier<BlockEntityType<CableBlockEntity>> CABLE_ENTITY = ENTITIES.register("cable",
            () -> BlockEntityType.Builder.of(CableBlockEntity::new, CABLE.get()).build(null));
    public static final Supplier<RecipeType<ProcessRecipe>> PROCESS = RECIPE_TYPES.register("process", () -> RecipeType.simple(Stahlhimmel.id("process")));
    public static final Supplier<RecipeSerializer<ProcessRecipe>> PROCESS_SERIALIZER = SERIALIZERS.register("process", ProcessRecipe.Serializer::new);
    /** Fürs Questbuch: Die Weltmaschine läuft. */
    public static final Supplier<PlayerTrigger> OPENED = TRIGGERS.register("world_machine_running", PlayerTrigger::new);

    static {
        TABS.register("main", () -> CreativeModeTab.builder().title(Component.translatable("itemGroup.stahlhimmel"))
                .icon(() -> MACHINES.get(Kind.CRUSHER).toStack())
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

    private static Supplier<Fluid> fluid(String name, int color) {
        return ModFluids.add(ITEMS, name, color).still;
    }

    public static BlockEntityType<Machine> entityType(Kind kind) {
        return MACHINE_ENTITIES.get(kind).get();
    }

    public static Item simple(String name) {
        return SIMPLE.get(name).get();
    }

    public static DeferredItem<Item> casing(int tier) {
        return SIMPLE.get("casing_" + tier);
    }

    public static DeferredItem<Item> motor(int tier) {
        return SIMPLE.get("motor_" + tier);
    }

    public static DeferredItem<Item> circuit(int tier) {
        return SIMPLE.get("circuit_" + tier);
    }

    public static void register(IEventBus bus) {
        ModFluids.register(bus);
        Stream.of(BLOCKS, ITEMS, ENTITIES, MENUS, TABS, SERIALIZERS, RECIPE_TYPES, TRIGGERS, Sounds.ALL).forEach(r -> r.register(bus));
    }
}
