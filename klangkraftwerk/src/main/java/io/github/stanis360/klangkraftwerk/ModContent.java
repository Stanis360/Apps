package io.github.stanis360.klangkraftwerk;

import com.mojang.serialization.Codec;
import io.github.stanis360.klangkraftwerk.block.CrystalBlock;
import io.github.stanis360.klangkraftwerk.block.CrystalBlockEntity;
import io.github.stanis360.klangkraftwerk.block.HeartBlock;
import io.github.stanis360.klangkraftwerk.block.HeartBlockEntity;
import io.github.stanis360.klangkraftwerk.item.HintBlockItem;
import io.github.stanis360.klangkraftwerk.item.HintItem;
import io.github.stanis360.klangkraftwerk.item.UpgradeItem;
import io.github.stanis360.klangkraftwerk.item.UpgradeType;
import io.github.stanis360.klangkraftwerk.logic.KlangMath;
import io.github.stanis360.klangkraftwerk.menu.HeartMenu;
import java.util.List;
import java.util.function.Supplier;
import java.util.stream.IntStream;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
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
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Klangkraftwerk.ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Klangkraftwerk.ID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES =
            DeferredRegister.create(BuiltInRegistries.BLOCK_ENTITY_TYPE, Klangkraftwerk.ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(BuiltInRegistries.MENU, Klangkraftwerk.ID);
    private static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Klangkraftwerk.ID);
    private static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(BuiltInRegistries.SOUND_EVENT, Klangkraftwerk.ID);
    private static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, Klangkraftwerk.ID);

    /** Das Lied eines abgebauten Klangherzens, damit es beim Umziehen nicht verloren geht. */
    public static final Supplier<DataComponentType<List<Integer>>> SONG = COMPONENTS.registerComponentType("song",
            builder -> builder.persistent(Codec.INT.listOf(0, KlangMath.MAX_BARS))
                    .networkSynchronized(ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list(KlangMath.MAX_BARS))));

    public static final DeferredBlock<HeartBlock> HEART = BLOCKS.registerBlock("heart", HeartBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(2.5f, 1200).sound(SoundType.AMETHYST)
                    .lightLevel(s -> 12).noOcclusion());
    /** Nach Stufe, der erste Eintrag ist Stufe 1. */
    public static final List<DeferredBlock<CrystalBlock>> CRYSTALS;

    public static final List<DeferredItem<UpgradeItem>> HEART_TIERS;
    public static final DeferredItem<UpgradeItem> POWER = upgrade("power_upgrade", UpgradeType.POWER, 0);
    public static final DeferredItem<UpgradeItem> ECHO = upgrade("echo_upgrade", UpgradeType.ECHO, 0);
    public static final DeferredItem<UpgradeItem> GROWTH = upgrade("growth_upgrade", UpgradeType.GROWTH, 0);
    public static final DeferredItem<UpgradeItem> CONDUCTOR = upgrade("conductor", UpgradeType.CONDUCTOR, 0);
    public static final DeferredItem<HintItem> SHARD = ITEMS.registerItem("sound_shard", HintItem::new);
    public static final DeferredItem<HintItem> MALLET = ITEMS.registerItem("mallet", HintItem::new, new Item.Properties().stacksTo(1));

    static {
        ITEMS.register("heart", () -> new HintBlockItem(HEART.get(), "block.klangkraftwerk.heart.hint", new Item.Properties()));
        CRYSTALS = IntStream.rangeClosed(1, KlangMath.MAX_TIER).mapToObj(tier -> {
            DeferredBlock<CrystalBlock> block = BLOCKS.registerBlock("crystal_" + tier, p -> new CrystalBlock(tier, p),
                    BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE).strength(1, 1200)
                            .sound(SoundType.AMETHYST_CLUSTER).lightLevel(s -> 8).noOcclusion());
            ITEMS.register("crystal_" + tier,
                    () -> new HintBlockItem(block.get(), "block.klangkraftwerk.crystal.hint", new Item.Properties()));
            return block;
        }).toList();
        HEART_TIERS = IntStream.rangeClosed(2, KlangMath.MAX_TIER)
                .mapToObj(tier -> upgrade("heart_tier_" + tier, UpgradeType.HEART, tier)).toList();
    }

    public static final Supplier<BlockEntityType<HeartBlockEntity>> HEART_ENTITY = ENTITIES.register("heart",
            () -> BlockEntityType.Builder.of(HeartBlockEntity::new, HEART.get()).build(null));
    public static final Supplier<BlockEntityType<CrystalBlockEntity>> CRYSTAL_ENTITY = ENTITIES.register("crystal",
            () -> BlockEntityType.Builder.of(CrystalBlockEntity::new,
                    CRYSTALS.stream().map(DeferredBlock::get).toArray(Block[]::new)).build(null));
    public static final Supplier<MenuType<HeartMenu>> HEART_MENU =
            MENUS.register("heart", () -> IMenuTypeExtension.create(HeartMenu::new));

    public static final Supplier<SoundEvent> CHIME = sound("chime");
    public static final Supplier<SoundEvent> BASS = sound("bass");
    public static final Supplier<SoundEvent> CHOIR = sound("choir");
    public static final Supplier<SoundEvent> SPARKLE = sound("sparkle");
    public static final Supplier<SoundEvent> GONG = sound("gong");

    static {
        TABS.register("main", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.klangkraftwerk"))
                .icon(() -> HEART.toStack())
                .displayItems((params, out) -> {
                    out.accept(HEART);
                    CRYSTALS.forEach(out::accept);
                    out.accept(MALLET);
                    out.accept(SHARD);
                    HEART_TIERS.forEach(out::accept);
                    List.of(POWER, ECHO, GROWTH, CONDUCTOR).forEach(out::accept);
                })
                .build());
    }

    private ModContent() {}

    private static DeferredItem<UpgradeItem> upgrade(String name, UpgradeType type, int tier) {
        return ITEMS.registerItem(name, p -> new UpgradeItem(type, tier, p), new Item.Properties().stacksTo(16));
    }

    private static Supplier<SoundEvent> sound(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(Klangkraftwerk.id(name)));
    }

    public static void register(IEventBus bus) {
        COMPONENTS.register(bus);
        BLOCKS.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
        MENUS.register(bus);
        SOUNDS.register(bus);
        TABS.register(bus);
    }
}
