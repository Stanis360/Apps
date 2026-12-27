package io.github.stanis360.weltenbaum;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import io.github.stanis360.weltenbaum.block.BasketBlock;
import io.github.stanis360.weltenbaum.block.BasketBlockEntity;
import io.github.stanis360.weltenbaum.block.CrownBudBlock;
import io.github.stanis360.weltenbaum.block.DrapeBlock;
import io.github.stanis360.weltenbaum.block.FruitBlock;
import io.github.stanis360.weltenbaum.block.HeartBlock;
import io.github.stanis360.weltenbaum.block.HeartBlockEntity;
import io.github.stanis360.weltenbaum.block.NaturalBlock;
import io.github.stanis360.weltenbaum.block.TreeLeavesBlock;
import io.github.stanis360.weltenbaum.block.TreeStepBlock;
import io.github.stanis360.weltenbaum.data.Power;
import io.github.stanis360.weltenbaum.item.CrownFruitItem;
import io.github.stanis360.weltenbaum.item.FruitItem;
import io.github.stanis360.weltenbaum.item.HintBlockItem;
import io.github.stanis360.weltenbaum.item.ScionItem;
import io.github.stanis360.weltenbaum.item.UpgradeItem;
import io.github.stanis360.weltenbaum.item.UpgradeType;
import io.github.stanis360.weltenbaum.logic.Sort;
import io.github.stanis360.weltenbaum.logic.TreeMath;
import io.github.stanis360.weltenbaum.menu.BasketMenu;
import io.github.stanis360.weltenbaum.menu.HeartMenu;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class ModContent {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Weltenbaum.ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Weltenbaum.ID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(BuiltInRegistries.BLOCK_ENTITY_TYPE, Weltenbaum.ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(BuiltInRegistries.MENU, Weltenbaum.ID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Weltenbaum.ID);
    private static final DeferredRegister<ParticleType<?>> PARTICLES = DeferredRegister.create(BuiltInRegistries.PARTICLE_TYPE, Weltenbaum.ID);
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, Weltenbaum.ID);

    /** Dünger nach Nährwert. Alles Kompostierbare zählt außerdem mit seiner Kompostchance in Prozent. */
    public static final List<FertilizerTag> FERTILIZERS = List.of(fertilizerTag(100), fertilizerTag(900), fertilizerTag(8100));

    public record FertilizerTag(TagKey<Item> tag, int value) {}

    // ---------------------------------------------------------------- Blöcke

    public static final DeferredBlock<HeartBlock> HEART = BLOCKS.registerBlock("root_heart", HeartBlock::new,
            wood().strength(3, 1200).lightLevel(s -> 13).noOcclusion());
    public static final DeferredBlock<NaturalBlock> WOOD = BLOCKS.registerBlock("world_wood", NaturalBlock::new, wood());
    public static final DeferredBlock<NaturalBlock> GLOW_WOOD = BLOCKS.registerBlock("glow_wood", NaturalBlock::new, wood().lightLevel(s -> 11));
    /** Innenwand der hohlen Bäume. */
    public static final DeferredBlock<NaturalBlock> HEARTWOOD = BLOCKS.registerBlock("heartwood", NaturalBlock::new, wood().mapColor(MapColor.TERRACOTTA_ORANGE));
    public static final DeferredBlock<NaturalBlock> PLANKS = BLOCKS.registerBlock("world_planks", NaturalBlock::new, wood().mapColor(MapColor.SAND));
    public static final DeferredBlock<NaturalBlock> LANTERN = BLOCKS.registerBlock("fruit_lantern", NaturalBlock.Lantern::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.GOLD).strength(0.5f).sound(SoundType.LANTERN).lightLevel(s -> 15).noOcclusion());
    public static final DeferredBlock<RotatedPillarBlock> LOG = BLOCKS.registerBlock("world_log", RotatedPillarBlock::new, wood());
    public static final DeferredBlock<StairBlock> STAIRS = BLOCKS.registerBlock("world_stairs",
            p -> new StairBlock(PLANKS.get().defaultBlockState(), p), wood().mapColor(MapColor.SAND));
    public static final DeferredBlock<SlabBlock> SLAB = BLOCKS.registerBlock("world_slab", SlabBlock::new, wood().mapColor(MapColor.SAND));
    public static final DeferredBlock<TreeStepBlock> STEP = BLOCKS.registerBlock("tree_step", TreeStepBlock::new, wood().mapColor(MapColor.SAND));
    public static final DeferredBlock<DrapeBlock> CORD = BLOCKS.registerBlock("fruit_cord", DrapeBlock::new, hanging());
    public static final DeferredBlock<CrownBudBlock> CROWN_BUD = BLOCKS.registerBlock("crown_bud", CrownBudBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.GOLD).strength(1, 1200).sound(SoundType.AZALEA)
                    .lightLevel(s -> 6 + 3 * s.getValue(CrownBudBlock.AGE)).noOcclusion().pushReaction(PushReaction.BLOCK));
    public static final DeferredBlock<BasketBlock> BASKET = BLOCKS.registerBlock("harvest_basket", BasketBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(1.5f).sound(SoundType.WOOD).lightLevel(s -> 7).noOcclusion());
    public static final Map<Sort, DeferredBlock<TreeLeavesBlock>> LEAVES = new EnumMap<>(Sort.class);
    public static final Map<Sort, DeferredBlock<DrapeBlock>> DRAPES = new EnumMap<>(Sort.class);
    public static final Map<Sort, DeferredBlock<FruitBlock>> FRUITS = new EnumMap<>(Sort.class);

    // ---------------------------------------------------------------- Gegenstände

    public static final List<DeferredItem<UpgradeItem>> RINGS = new ArrayList<>();
    public static final DeferredItem<UpgradeItem> FERTILIZER;
    public static final DeferredItem<UpgradeItem> SWEETNESS;
    public static final DeferredItem<UpgradeItem> DEEP_ROOTS;
    public static final DeferredItem<UpgradeItem> FIREFLIES;
    public static final DeferredItem<UpgradeItem> PRESS;
    public static final Map<Sort, DeferredItem<ScionItem>> SCIONS = new EnumMap<>(Sort.class);
    public static final Map<Sort, DeferredItem<FruitItem>> FRUIT_ITEMS = new EnumMap<>(Sort.class);
    public static final Map<Power, DeferredItem<CrownFruitItem>> CROWN_FRUITS = new EnumMap<>(Power.class);

    static {
        ITEMS.register("root_heart", () -> new HintBlockItem(HEART.get(), new Item.Properties().stacksTo(1)));
        ITEMS.register("harvest_basket", () -> new HintBlockItem(BASKET.get(), new Item.Properties()));
        for (int stage = 2; stage <= TreeMath.MAX_STAGE; stage++) {
            RINGS.add(upgrade("ring_" + stage, UpgradeType.RING, stage));
        }
        FERTILIZER = upgrade("fertilizer_upgrade", UpgradeType.FERTILIZER, 0);
        SWEETNESS = upgrade("sweetness_upgrade", UpgradeType.SWEETNESS, 0);
        DEEP_ROOTS = upgrade("roots_upgrade", UpgradeType.ROOTS, 0);
        FIREFLIES = upgrade("fireflies_upgrade", UpgradeType.FIREFLIES, 0);
        PRESS = upgrade("press_upgrade", UpgradeType.PRESS, 0);
        for (Sort sort : Sort.values()) {
            SCIONS.put(sort, ITEMS.registerItem("scion_" + sort.id(), p -> new ScionItem(sort, p)));
        }
        for (Sort sort : Sort.values()) {
            FRUIT_ITEMS.put(sort, ITEMS.registerItem("fruit_" + sort.id(), p -> new FruitItem(sort, p)));
        }
        for (Power power : Power.values()) {
            CROWN_FRUITS.put(power, ITEMS.registerItem("crown_fruit_" + power.id(), p -> new CrownFruitItem(power, p)));
        }
        for (DeferredBlock<?> block : List.of(LOG, WOOD, HEARTWOOD, GLOW_WOOD, PLANKS, STAIRS, SLAB, LANTERN)) {
            ITEMS.registerSimpleBlockItem(block);
        }
        for (Sort sort : Sort.values()) {
            DeferredBlock<TreeLeavesBlock> leaves = BLOCKS.registerBlock("leaves_" + sort.id(), p -> new TreeLeavesBlock(sort, p),
                    BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).strength(0.2f).sound(SoundType.CHERRY_LEAVES).noOcclusion()
                            .lightLevel(s -> sort.glow / 2)
                            .isValidSpawn((s, l, p, e) -> false).isSuffocating((s, l, p) -> false).isViewBlocking((s, l, p) -> false)
                            .pushReaction(PushReaction.DESTROY));
            LEAVES.put(sort, leaves);
            ITEMS.registerSimpleBlockItem(leaves);
            DRAPES.put(sort, BLOCKS.registerBlock("drape_" + sort.id(), DrapeBlock::new,
                    hanging().lightLevel(s -> s.getValue(DrapeBlock.TIP) ? 4 + sort.glow / 2 : 0)));
            FRUITS.put(sort, BLOCKS.registerBlock("fruit_block_" + sort.id(), p -> new FruitBlock(sort, p),
                    hanging().sound(SoundType.AZALEA).lightLevel(s -> s.getValue(FruitBlock.AGE) * (2 + sort.glow / 4))));
        }
    }

    // ---------------------------------------------------------------- Übriges

    public static final Supplier<BlockEntityType<HeartBlockEntity>> HEART_ENTITY = ENTITIES.register("root_heart",
            () -> BlockEntityType.Builder.of(HeartBlockEntity::new, HEART.get()).build(null));
    public static final Supplier<BlockEntityType<BasketBlockEntity>> BASKET_ENTITY = ENTITIES.register("harvest_basket",
            () -> BlockEntityType.Builder.of(BasketBlockEntity::new, BASKET.get()).build(null));
    public static final Supplier<MenuType<HeartMenu>> HEART_MENU = MENUS.register("root_heart", () -> IMenuTypeExtension.create(HeartMenu::new));
    public static final Supplier<MenuType<BasketMenu>> BASKET_MENU = MENUS.register("harvest_basket", () -> IMenuTypeExtension.create(BasketMenu::new));

    /** Fallendes Blütenblatt in der Farbe der Krone. */
    public static final Supplier<ParticleType<ColorParticleOption>> PETAL = PARTICLES.register("petal", () -> new ParticleType<ColorParticleOption>(false) {
        @Override
        public MapCodec<ColorParticleOption> codec() {
            return ColorParticleOption.codec(this);
        }

        @Override
        public StreamCodec<? super RegistryFriendlyByteBuf, ColorParticleOption> streamCodec() {
            return ColorParticleOption.streamCodec(this);
        }
    });
    public static final Supplier<ParticleType<ColorParticleOption>> GLIMMER = PARTICLES.register("glimmer", () -> new ParticleType<ColorParticleOption>(false) {
        @Override
        public MapCodec<ColorParticleOption> codec() {
            return ColorParticleOption.codec(this);
        }

        @Override
        public StreamCodec<? super RegistryFriendlyByteBuf, ColorParticleOption> streamCodec() {
            return ColorParticleOption.streamCodec(this);
        }
    });

    /** Gegessene Kronenfrüchte. Bleiben beim Tod erhalten. */
    public static final Supplier<AttachmentType<Map<Power, Integer>>> POWERS = ATTACHMENTS.register("powers",
            () -> AttachmentType.<Map<Power, Integer>>builder(() -> Map.of())
                    .serialize(Codec.unboundedMap(Power.CODEC, Codec.INT)).copyOnDeath().build());

    static {
        TABS.register("main", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.weltenbaum"))
                .icon(() -> HEART.toStack())
                .displayItems((params, out) -> ITEMS.getEntries().forEach(item -> out.accept(item.get())))
                .build());
    }

    private ModContent() {}

    private static BlockBehaviour.Properties wood() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_BROWN).strength(2, 6).sound(SoundType.CHERRY_WOOD);
    }

    private static BlockBehaviour.Properties hanging() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).instabreak().sound(SoundType.CAVE_VINES).noOcclusion()
                .noCollission().pushReaction(PushReaction.DESTROY);
    }

    private static FertilizerTag fertilizerTag(int value) {
        return new FertilizerTag(ItemTags.create(Weltenbaum.id("fertilizer/" + value)), value);
    }

    private static DeferredItem<UpgradeItem> upgrade(String name, UpgradeType type, int stage) {
        return ITEMS.registerItem(name, p -> new UpgradeItem(type, stage, p), new Item.Properties().stacksTo(16));
    }

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
        MENUS.register(bus);
        TABS.register(bus);
        PARTICLES.register(bus);
        ATTACHMENTS.register(bus);
    }
}
