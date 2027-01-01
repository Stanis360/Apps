package io.github.stanis360.bunkerwerk;

import com.mojang.serialization.Codec;
import io.github.stanis360.bunkerwerk.item.AusbauItem;
import io.github.stanis360.bunkerwerk.item.BauplanItem;
import io.github.stanis360.bunkerwerk.item.WerksBlockItem;
import io.github.stanis360.bunkerwerk.maschine.MaschinenBE;
import io.github.stanis360.bunkerwerk.maschine.MaschinenBlock;
import io.github.stanis360.bunkerwerk.maschine.Rezept;
import io.github.stanis360.bunkerwerk.net.WerksMenu;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Meldet alles beim Spiel an. Maschinen, Gegenstände, Blöcke und Flüssigkeiten kommen aus {@link Inhalt}, Sonderblöcke melden ihre Pakete selbst an. */
public final class Register {
    public static final DeferredRegister.Blocks BLOECKE = DeferredRegister.createBlocks(Bunkerwerk.ID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Bunkerwerk.ID);
    public static final DeferredRegister<BlockEntityType<?>> BES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Bunkerwerk.ID);
    private static final DeferredRegister<net.minecraft.world.level.material.Fluid> FLUIDE = DeferredRegister.create(Registries.FLUID, Bunkerwerk.ID);
    private static final DeferredRegister<FluidType> FLUIDARTEN = DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, Bunkerwerk.ID);
    private static final DeferredRegister<DataComponentType<?>> DATEN = DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, Bunkerwerk.ID);
    private static final DeferredRegister<RecipeSerializer<?>> REZEPTE = DeferredRegister.create(Registries.RECIPE_SERIALIZER, Bunkerwerk.ID);
    private static final DeferredRegister<RecipeType<?>> REZEPTARTEN = DeferredRegister.create(Registries.RECIPE_TYPE, Bunkerwerk.ID);
    public static final DeferredRegister<MenuType<?>> MENUES = DeferredRegister.create(Registries.MENU, Bunkerwerk.ID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Bunkerwerk.ID);

    public static final Supplier<DataComponentType<Integer>> STUFE = DATEN.register("stufe",
            () -> DataComponentType.<Integer>builder().persistent(Codec.intRange(1, 5)).networkSynchronized(ByteBufCodecs.VAR_INT).build());
    public static final Supplier<RecipeSerializer<Rezept>> VERARBEITUNG = REZEPTE.register("verarbeitung", Rezept.Schreiber::new);
    public static final Supplier<RecipeType<Rezept>> VERARBEITUNG_ART = REZEPTARTEN.register("verarbeitung", () -> RecipeType.simple(Bunkerwerk.id("verarbeitung")));
    public static final Supplier<MenuType<WerksMenu>> WERKS_MENU = MENUES.register("geraet", () -> IMenuTypeExtension.create(WerksMenu::new));

    /** Alles, was im Kreativmenü steht, in dieser Reihenfolge. */
    private static final List<Supplier<? extends Item>> AUSLAGE = new ArrayList<>();
    public static final Map<String, DeferredBlock<MaschinenBlock>> MASCHINEN = new LinkedHashMap<>();
    /** Einfache Blöcke, Gegenstände und Quellflüssigkeiten nach Id. */
    public static final Map<String, DeferredBlock<? extends Block>> BLOCK = new LinkedHashMap<>();
    public static final Map<String, DeferredItem<? extends Item>> ITEM = new LinkedHashMap<>();
    public static final Map<String, DeferredHolder<net.minecraft.world.level.material.Fluid, FlowingFluid>> FLUID = new LinkedHashMap<>();

    public static final Supplier<BlockEntityType<MaschinenBE>> MASCHINE_BE;

    static {
        // Sonderblöcke zuerst, sie melden sich über block() an
        io.github.stanis360.bunkerwerk.anlage.AnlagenRegister.laden();
        io.github.stanis360.bunkerwerk.welt.WeltRegister.laden();
        io.github.stanis360.bunkerwerk.zentrale.ZentralenRegister.laden();
        for (Inhalt.Maschine m : Inhalt.MASCHINEN) {
            MASCHINEN.put(m.id(), block(m.id(), p -> new MaschinenBlock(m, p), geraet(), WerksBlockItem::new));
        }
        MASCHINE_BE = BES.register("maschine", () -> BlockEntityType.Builder.of(MaschinenBE::new, MASCHINEN.values().stream().map(DeferredBlock::get).toArray(Block[]::new)).build(null));
        for (Inhalt.Gegenstand g : Inhalt.GEGENSTAENDE) {
            var i = ITEMS.registerItem(g.id(), p -> switch (g.art()) {
                case "bauplan" -> new BauplanItem(p.stacksTo(1));
                case "ausbau" -> new AusbauItem(g.stufe(), p);
                default -> new Item(p);
            });
            ITEM.put(g.id(), i);
            AUSLAGE.add(i);
        }
        for (Inhalt.Fluid f : Inhalt.FLUIDE) {
            fluid(f);
        }
        for (Inhalt.Block b : Inhalt.BLOECKE) {
            BlockBehaviour.Properties p = BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(2, 12).requiresCorrectToolForDrops().sound(SoundType.NETHERITE_BLOCK).lightLevel(s -> b.licht());
            if (b.art().equals("glas") || b.art().equals("gitter")) {
                p.noOcclusion().isValidSpawn((s, l, q, e) -> false).isRedstoneConductor((s, l, q) -> false).isSuffocating((s, l, q) -> false).isViewBlocking((s, l, q) -> false);
            }
            if (b.art().equals("glas")) {
                p.sound(SoundType.GLASS);
            }
            Function<BlockBehaviour.Properties, Block> bau = switch (b.art()) {
                case "glas", "gitter" -> TransparentBlock::new;
                case "saeule" -> RotatedPillarBlock::new;
                case "stufe" -> SlabBlock::new;
                case "treppe" -> q -> new StairBlock(BLOCK.get(b.von()).get().defaultBlockState(), q);
                default -> Block::new;
            };
            block(b.id(), bau, p, BlockItem::new);
        }
    }

    private Register() {}

    static void anmelden(IEventBus bus) {
        TABS.register("alles", () -> CreativeModeTab.builder().title(Component.translatable("itemGroup.bunkerwerk")).icon(() -> MASCHINEN.get("brecher").toStack())
                .displayItems((p, a) -> AUSLAGE.forEach(i -> a.accept(i.get()))).build());
        for (DeferredRegister<?> r : List.of(BLOECKE, ITEMS, BES, FLUIDE, FLUIDARTEN, DATEN, REZEPTE, REZEPTARTEN, MENUES, TABS)) {
            r.register(bus);
        }
    }

    /** Eigenschaften aller Geräte: stabil, aber schnell abzubauen, und nie ein voller Würfel. */
    public static BlockBehaviour.Properties geraet() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(2, 30).sound(SoundType.METAL).noOcclusion().pushReaction(PushReaction.BLOCK)
                .isRedstoneConductor((s, l, p) -> false).isSuffocating((s, l, p) -> false).isViewBlocking((s, l, p) -> false);
    }

    /** Meldet einen Block samt Gegenstand an und legt ihn ins Kreativmenü. */
    public static <B extends Block> DeferredBlock<B> block(String id, Function<BlockBehaviour.Properties, B> bau, BlockBehaviour.Properties p,
            java.util.function.BiFunction<Block, Item.Properties, ? extends BlockItem> item) {
        DeferredBlock<B> b = BLOECKE.registerBlock(id, bau, p);
        BLOCK.put(id, b);
        AUSLAGE.add(ITEMS.registerItem(id, q -> item.apply(b.get(), q)));
        return b;
    }

    @SafeVarargs
    public static <T extends BlockEntity> Supplier<BlockEntityType<T>> be(String id, BlockEntityType.BlockEntitySupplier<T> bau, DeferredBlock<? extends Block>... bloecke) {
        return BES.register(id, () -> BlockEntityType.Builder.of(bau, java.util.Arrays.stream(bloecke).map(DeferredBlock::get).toArray(Block[]::new)).build(null));
    }

    private static void fluid(Inhalt.Fluid f) {
        var art = FLUIDARTEN.register(f.id(), () -> new FluidType(FluidType.Properties.create().descriptionId("fluid.bunkerwerk." + f.id()).density(f.gas() ? -500 : 1000).viscosity(1000)));
        BaseFlowingFluid.Properties[] p = new BaseFlowingFluid.Properties[1];
        DeferredHolder<net.minecraft.world.level.material.Fluid, FlowingFluid> still = FLUIDE.register(f.id(), () -> new BaseFlowingFluid.Source(p[0]));
        var fluss = FLUIDE.register(f.id() + "_fluss", () -> new BaseFlowingFluid.Flowing(p[0]));
        var block = BLOECKE.register(f.id(), () -> new LiquidBlock(still.get(), BlockBehaviour.Properties.of().noCollission().strength(100).noLootTable().replaceable().liquid()));
        var eimer = ITEMS.register(f.id() + "_eimer", () -> new BucketItem(still.get(), new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)));
        p[0] = new BaseFlowingFluid.Properties(art, still, fluss).bucket(eimer).block(block);
        FLUID.put(f.id(), still);
        AUSLAGE.add(eimer);
    }
}
