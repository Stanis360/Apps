package io.github.stanis360.leerenwerk;

import com.mojang.serialization.Codec;
import io.github.stanis360.leerenwerk.anlage.Anlagen;
import io.github.stanis360.leerenwerk.ausruestung.Ausruestung;
import io.github.stanis360.leerenwerk.item.AusbauItem;
import io.github.stanis360.leerenwerk.item.DatenkarteItem;
import io.github.stanis360.leerenwerk.item.InfoItem;
import io.github.stanis360.leerenwerk.item.StufenBlockItem;
import io.github.stanis360.leerenwerk.leitwarte.Leitwarten;
import io.github.stanis360.leerenwerk.leitwarte.LeittablettItem;
import io.github.stanis360.leerenwerk.maschine.MaschinenBlock;
import io.github.stanis360.leerenwerk.maschine.MaschinenBE;
import io.github.stanis360.leerenwerk.maschine.MaschinenMenu;
import io.github.stanis360.leerenwerk.maschine.Rezept;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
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
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Meldet alles an, was in der Inhaltsliste steht. */
public final class Register {
    public static final DeferredRegister.Blocks BLOECKE = DeferredRegister.createBlocks(Leerenwerk.ID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Leerenwerk.ID);
    public static final DeferredRegister<BlockEntityType<?>> BES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Leerenwerk.ID);
    public static final DeferredRegister<MenuType<?>> MENUES = DeferredRegister.create(Registries.MENU, Leerenwerk.ID);
    public static final DeferredRegister<FluidType> FLUIDTYPEN = DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, Leerenwerk.ID);
    public static final DeferredRegister<net.minecraft.world.level.material.Fluid> FLUIDS = DeferredRegister.create(Registries.FLUID, Leerenwerk.ID);
    public static final DeferredRegister<RecipeType<?>> REZEPTTYPEN = DeferredRegister.create(Registries.RECIPE_TYPE, Leerenwerk.ID);
    public static final DeferredRegister<RecipeSerializer<?>> REZEPTLESER = DeferredRegister.create(Registries.RECIPE_SERIALIZER, Leerenwerk.ID);
    public static final DeferredRegister<DataComponentType<?>> DATEN = DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, Leerenwerk.ID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Leerenwerk.ID);

    /** Ausbaustufe einer Maschine als Gegenstand. Ohne Eintrag gilt Stufe 1. */
    public static final Supplier<DataComponentType<Integer>> STUFE = DATEN.register("stufe",
            () -> DataComponentType.<Integer>builder().persistent(Codec.intRange(1, 5)).networkSynchronized(ByteBufCodecs.VAR_INT).build());
    /** Kopierte Einstellungen auf der Datenkarte. */
    public static final Supplier<DataComponentType<CompoundTag>> EINSTELLUNGEN = DATEN.register("einstellungen",
            () -> DataComponentType.<CompoundTag>builder().persistent(CompoundTag.CODEC).networkSynchronized(ByteBufCodecs.COMPOUND_TAG).build());

    public static final Map<String, DeferredBlock<? extends Block>> BLOCK = new LinkedHashMap<>();
    public static final Map<String, DeferredItem<? extends Item>> ITEM = new LinkedHashMap<>();
    public static final Map<String, DeferredBlock<MaschinenBlock>> MASCHINE = new LinkedHashMap<>();
    public static final Map<String, Supplier<BaseFlowingFluid.Source>> FLUID = new LinkedHashMap<>();
    public static final Map<String, DeferredHolder<FluidType, FluidType>> FLUIDTYP = new LinkedHashMap<>();

    public static final Supplier<RecipeType<Rezept>> REZEPTTYP = REZEPTTYPEN.register("verarbeitung", () -> RecipeType.simple(Leerenwerk.id("verarbeitung")));
    public static final Supplier<RecipeSerializer<Rezept>> REZEPTFORM = REZEPTLESER.register("verarbeitung", Rezept.Leser::new);
    public static final Supplier<MenuType<MaschinenMenu>> MASCHINENMENUE = MENUES.register("maschine", () -> IMenuTypeExtension.create(MaschinenMenu::new));
    public static final Supplier<BlockEntityType<MaschinenBE>> MASCHINENBE;

    static {
        for (Inhalt.Maschine m : Inhalt.ALLES.maschinen()) {
            DeferredBlock<MaschinenBlock> block = BLOECKE.register(m.id(), () -> new MaschinenBlock(m, gehaeuse()));
            MASCHINE.put(m.id(), block);
            BLOCK.put(m.id(), block);
            ITEM.put(m.id(), ITEMS.register(m.id(), () -> new StufenBlockItem(block.get(), new Item.Properties())));
        }
        MASCHINENBE = BES.register("maschine", () -> BlockEntityType.Builder.of(MaschinenBE::new, MASCHINE.values().stream().map(Supplier::get).toArray(Block[]::new)).build(null));
        Anlagen.laden();
        Leitwarten.laden();
        for (Inhalt.Block b : Inhalt.ALLES.bloecke()) {
            BlockBehaviour.Properties p = BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).strength(2, 8).sound(SoundType.METAL).lightLevel(s -> b.licht());
            DeferredBlock<? extends Block> block = b.art().equals("glas") || b.art().equals("gitter")
                    ? BLOECKE.register(b.id(), () -> new TransparentBlock(p.noOcclusion().isViewBlocking((s, l, o) -> false).isSuffocating((s, l, o) -> false).isValidSpawn((s, l, o, e) -> false)))
                    : BLOECKE.register(b.id(), () -> new Block(p));
            BLOCK.put(b.id(), block);
            ITEM.put(b.id(), ITEMS.register(b.id(), () -> new BlockItem(block.get(), new Item.Properties())));
        }
        for (String id : Inhalt.ALLES.items()) {
            ITEM.put(id, ITEMS.register(id, () -> neu(id)));
        }
        for (Inhalt.Fluid f : Inhalt.ALLES.fluessig()) {
            fluid(f);
        }
    }

    public static final Supplier<CreativeModeTab> TAB = TABS.register("leerenwerk", () -> CreativeModeTab.builder().title(Component.translatable("itemGroup.leerenwerk"))
            .icon(() -> ITEM.get("lichtbogenofen").toStack()).displayItems((p, out) -> ITEM.values().forEach(i -> out.accept(i.get()))).build());

    private Register() {}

    public static BlockBehaviour.Properties gehaeuse() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).strength(3, 10).sound(SoundType.METAL).noOcclusion().isRedstoneConductor((s, l, p) -> false);
    }

    private static Item neu(String id) {
        if (id.startsWith("ausbau_")) {
            return new AusbauItem(id.charAt(id.length() - 1) - '0', new Item.Properties().stacksTo(16));
        }
        if (id.equals("datenkarte")) {
            return new DatenkarteItem(new Item.Properties().stacksTo(1));
        }
        if (id.equals("leittablett")) {
            return new LeittablettItem(new Item.Properties().stacksTo(1));
        }
        if (id.startsWith("modul_") || id.equals("sternsiegel") || id.equals("leerenstern")) {
            return new InfoItem(new Item.Properties().rarity(id.contains("stern") ? net.minecraft.world.item.Rarity.EPIC : net.minecraft.world.item.Rarity.COMMON));
        }
        Item ausruestung = Ausruestung.neu(id);
        return ausruestung != null ? ausruestung : new Item(new Item.Properties());
    }

    private static void fluid(Inhalt.Fluid f) {
        DeferredHolder<FluidType, FluidType> typ = FLUIDTYPEN.register(f.id(), () -> new FluidType(FluidType.Properties.create().descriptionId("fluid_type.leerenwerk." + f.id())
                .density(f.gas() ? -100 : 1000).viscosity(f.gas() ? 200 : 1000).temperature(f.id().startsWith("fluessig") ? 77 : f.id().equals("plasma") ? 10000 : 300)));
        FLUIDTYP.put(f.id(), typ);
        BaseFlowingFluid.Properties[] p = new BaseFlowingFluid.Properties[1];
        DeferredHolder<net.minecraft.world.level.material.Fluid, BaseFlowingFluid.Source> quelle = FLUIDS.register(f.id(), () -> new BaseFlowingFluid.Source(p[0]));
        DeferredHolder<net.minecraft.world.level.material.Fluid, FlowingFluid> fluss = FLUIDS.register("fliessend_" + f.id(), () -> new BaseFlowingFluid.Flowing(p[0]));
        DeferredItem<BucketItem> eimer = ITEMS.register("eimer_" + f.id(), () -> new BucketItem(quelle.get(), new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)));
        DeferredBlock<LiquidBlock> block = BLOECKE.register("fluessig_" + f.id(), () -> new LiquidBlock(quelle.get(), BlockBehaviour.Properties.of().noCollission().strength(100).noLootTable().liquid().replaceable()));
        p[0] = new BaseFlowingFluid.Properties(typ, quelle, fluss).bucket(eimer).block(block);
        FLUID.put(f.id(), quelle);
        ITEM.put("eimer_" + f.id(), eimer);
    }

    public static Item item(String id) {
        return ITEM.get(id).get();
    }

    public static boolean gehoertUns(Item item) {
        return BuiltInRegistries.ITEM.getKey(item).getNamespace().equals(Leerenwerk.ID);
    }

    static void anmelden(IEventBus bus) {
        for (DeferredRegister<?> r : new DeferredRegister<?>[] {FLUIDTYPEN, FLUIDS, BLOECKE, ITEMS, BES, MENUES, REZEPTTYPEN, REZEPTLESER, DATEN, TABS}) {
            r.register(bus);
        }
    }
}
