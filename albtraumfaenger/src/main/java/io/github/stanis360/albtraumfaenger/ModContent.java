package io.github.stanis360.albtraumfaenger;

import io.github.stanis360.albtraumfaenger.block.CatcherBlock;
import io.github.stanis360.albtraumfaenger.block.CatcherBlockEntity;
import io.github.stanis360.albtraumfaenger.block.CloudBlock;
import io.github.stanis360.albtraumfaenger.block.CushionBlock;
import io.github.stanis360.albtraumfaenger.block.CushionBlockEntity;
import io.github.stanis360.albtraumfaenger.entity.NightmareEntity;
import io.github.stanis360.albtraumfaenger.entity.OmenEntity;
import io.github.stanis360.albtraumfaenger.entity.OrbEntity;
import io.github.stanis360.albtraumfaenger.item.HintBlockItem;
import io.github.stanis360.albtraumfaenger.item.HintItem;
import io.github.stanis360.albtraumfaenger.item.TamedItem;
import io.github.stanis360.albtraumfaenger.item.ThreadItem;
import io.github.stanis360.albtraumfaenger.logic.DreamMath;
import io.github.stanis360.albtraumfaenger.logic.Fear;
import io.github.stanis360.albtraumfaenger.logic.Nightmare;
import io.github.stanis360.albtraumfaenger.menu.CatcherMenu;
import io.github.stanis360.albtraumfaenger.player.Gifts;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.stream.IntStream;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.network.payload.SyncAttachmentsPayload;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import org.jetbrains.annotations.Nullable;

public final class ModContent {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Albtraumfaenger.ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Albtraumfaenger.ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(BuiltInRegistries.BLOCK_ENTITY_TYPE, Albtraumfaenger.ID);
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(BuiltInRegistries.ENTITY_TYPE, Albtraumfaenger.ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(BuiltInRegistries.MENU, Albtraumfaenger.ID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Albtraumfaenger.ID);
    private static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, Albtraumfaenger.ID);
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, Albtraumfaenger.ID);

    private static final Map<Fear, TagKey<Item>> FEAR_TAGS = new EnumMap<>(Fear.class);

    public static final Supplier<DataComponentType<Nightmare>> NIGHTMARE = COMPONENTS.registerComponentType("nightmare",
            b -> b.persistent(Nightmare.CODEC).networkSynchronized(Nightmare.STREAM_CODEC));
    /** Ziel, das ein Traumfaden gerade festhält. */
    public static final Supplier<DataComponentType<GlobalPos>> TARGET = COMPONENTS.registerComponentType("target",
            b -> b.persistent(GlobalPos.CODEC).networkSynchronized(GlobalPos.STREAM_CODEC));
    public static final Supplier<AttachmentType<Gifts>> GIFTS = ATTACHMENTS.register("gifts",
            () -> AttachmentType.builder(() -> Gifts.NONE).serialize(Gifts.CODEC).copyOnDeath()
                    .sync((holder, to) -> holder == to && to.connection.hasChannel(SyncAttachmentsPayload.TYPE), Gifts.STREAM_CODEC).build());

    public static final DeferredBlock<CatcherBlock> CATCHER = BLOCKS.registerBlock("catcher", CatcherBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2, 1200).sound(SoundType.WOOD).noOcclusion().lightLevel(s -> 10));
    public static final DeferredBlock<CushionBlock> CUSHION = BLOCKS.registerBlock("cushion", CushionBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(0.8f, 1200).sound(SoundType.WOOL).noOcclusion().lightLevel(s -> 6));
    public static final DeferredBlock<CloudBlock> CLOUD = BLOCKS.registerBlock("cloud", CloudBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE).strength(0.4f).sound(SoundType.WOOL));
    public static final DeferredBlock<Block> BRICKS = BLOCKS.registerBlock("dream_bricks", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(1.5f, 6).sound(SoundType.AMETHYST).requiresCorrectToolForDrops());
    public static final DeferredBlock<TransparentBlock> GLASS = BLOCKS.registerBlock("dream_glass", TransparentBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_MAGENTA).strength(0.4f).sound(SoundType.GLASS).noOcclusion()
                    .isValidSpawn((s, l, p, e) -> false).isRedstoneConductor((s, l, p) -> false)
                    .isSuffocating((s, l, p) -> false).isViewBlocking((s, l, p) -> false));
    public static final Map<Fear, DeferredBlock<Block>> LIGHTS = new EnumMap<>(Fear.class);

    public static final Map<Fear, DeferredItem<HintItem>> SHARDS = new EnumMap<>(Fear.class);
    public static final DeferredItem<HintItem> PEARL;
    public static final List<DeferredItem<HintItem>> NETS;
    public static final DeferredItem<HintItem> PLUSH;
    public static final DeferredItem<ThreadItem> THREAD;
    public static final DeferredItem<TamedItem> TAMED;

    static {
        ITEMS.register("catcher", () -> new HintBlockItem(CATCHER.get(), new Item.Properties().stacksTo(1)));
        ITEMS.register("cushion", () -> new HintBlockItem(CUSHION.get(), new Item.Properties()));
        for (Fear fear : Fear.values()) {
            FEAR_TAGS.put(fear, ItemTags.create(Albtraumfaenger.id("angst/" + fear.key())));
            SHARDS.put(fear, ITEMS.registerItem("shard_" + fear.key(), p -> new HintItem("item.albtraumfaenger.shard.hint", p), new Item.Properties()));
        }
        PEARL = ITEMS.registerItem("pearl", HintItem::new, new Item.Properties());
        NETS = IntStream.rangeClosed(2, DreamMath.MAX_TIER).mapToObj(tier -> ITEMS.registerItem("net_" + tier,
                p -> new HintItem("item.albtraumfaenger.net.hint", p, DreamMath.maxDepth(tier), DreamMath.fearSlots(tier)), new Item.Properties().stacksTo(1))).toList();
        PLUSH = ITEMS.registerItem("plush", HintItem::new, new Item.Properties().stacksTo(DreamMath.MAX_PLUSH));
        THREAD = ITEMS.registerItem("thread", ThreadItem::new, new Item.Properties().stacksTo(1));
        TAMED = ITEMS.registerItem("tamed", TamedItem::new, new Item.Properties().stacksTo(1).fireResistant());
        ITEMS.registerSimpleBlockItem(CLOUD);
        ITEMS.registerSimpleBlockItem(BRICKS);
        ITEMS.registerSimpleBlockItem(GLASS);
        for (Fear fear : Fear.values()) {
            DeferredBlock<Block> light = BLOCKS.registerBlock("light_" + fear.key(), Block::new,
                    BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(0.4f).sound(SoundType.GLASS).lightLevel(s -> 15));
            LIGHTS.put(fear, light);
            ITEMS.registerSimpleBlockItem(light);
        }
    }

    public static final Supplier<BlockEntityType<CatcherBlockEntity>> CATCHER_ENTITY = BLOCK_ENTITIES.register("catcher",
            () -> BlockEntityType.Builder.of(CatcherBlockEntity::new, CATCHER.get()).build(null));
    public static final Supplier<BlockEntityType<CushionBlockEntity>> CUSHION_ENTITY = BLOCK_ENTITIES.register("cushion",
            () -> BlockEntityType.Builder.of(CushionBlockEntity::new, CUSHION.get()).build(null));

    public static final Supplier<EntityType<NightmareEntity>> NIGHTMARE_ENTITY = entity("nightmare", NightmareEntity::new, 1.2f, 1.2f, 1);
    public static final Supplier<EntityType<OrbEntity>> ORB_ENTITY = entity("orb", OrbEntity::new, 0.8f, 0.8f, 1);
    public static final Supplier<EntityType<OmenEntity>> OMEN_ENTITY = entity("omen", OmenEntity::new, 0.5f, 0.1f, 20);

    public static final Supplier<MenuType<CatcherMenu>> CATCHER_MENU =
            MENUS.register("catcher", () -> IMenuTypeExtension.create(CatcherMenu::new));

    static {
        TABS.register("main", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.albtraumfaenger"))
                .icon(() -> CATCHER.toStack())
                .displayItems((params, out) -> ITEMS.getEntries().forEach(item -> {
                    if (item.get() == TAMED.get()) {
                        for (Fear fear : Fear.values()) {
                            out.accept(tamed(new Nightmare(List.of(fear), 25)));
                        }
                    } else {
                        out.accept(item.get());
                    }
                }))
                .build());
    }

    private ModContent() {}

    /** Diese Wesen gehören immer zu einem Traumfänger und werden darum nie einzeln gespeichert. */
    private static <T extends Entity> Supplier<EntityType<T>> entity(String name, EntityType.EntityFactory<T> factory, float width, float height, int interval) {
        return ENTITIES.register(name, () -> EntityType.Builder.of(factory, MobCategory.MISC).sized(width, height)
                .noSave().noSummon().fireImmune().clientTrackingRange(8).updateInterval(interval).build(name));
    }

    public static ItemStack tamed(Nightmare nightmare) {
        ItemStack stack = TAMED.toStack();
        stack.set(NIGHTMARE.get(), nightmare);
        return stack;
    }

    public static TagKey<Item> fearTag(Fear fear) {
        return FEAR_TAGS.get(fear);
    }

    /** Welche Angst dieser Gegenstand weckt, oder {@code null}. */
    @Nullable
    public static Fear fearOf(ItemStack stack) {
        for (Fear fear : Fear.values()) {
            if (stack.is(FEAR_TAGS.get(fear))) {
                return fear;
            }
        }
        return null;
    }

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        BLOCK_ENTITIES.register(bus);
        ENTITIES.register(bus);
        MENUS.register(bus);
        TABS.register(bus);
        COMPONENTS.register(bus);
        ATTACHMENTS.register(bus);
    }
}
