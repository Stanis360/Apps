package io.github.stanis360.stahlhimmel;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Die Flüssigkeiten der Säure- und Solewege. Es gibt sie nur in Tanks, Kabeln und Eimern, nicht als Block in der Welt. */
public final class ModFluids {
    private static final DeferredRegister<FluidType> TYPES = DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, Stahlhimmel.ID);
    private static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(BuiltInRegistries.FLUID, Stahlhimmel.ID);
    public static final List<Entry> ALL = new ArrayList<>();

    public static final class Entry {
        public final String name;
        public final int color;
        public Supplier<FluidType> type;
        public Supplier<Fluid> still;
        private Supplier<Fluid> flowing;
        public DeferredItem<Item> bucket;

        private Entry(String name, int color) {
            this.name = name;
            this.color = color;
        }

        private BaseFlowingFluid.Properties properties() {
            return new BaseFlowingFluid.Properties(type, still, flowing).bucket(bucket);
        }
    }

    private ModFluids() {}

    static Entry add(DeferredRegister.Items items, String name, int color) {
        Entry entry = new Entry(name, color);
        entry.type = TYPES.register(name, () -> new FluidType(FluidType.Properties.create().descriptionId("fluid.stahlhimmel." + name)));
        entry.still = FLUIDS.register(name, () -> new BaseFlowingFluid.Source(entry.properties()));
        entry.flowing = FLUIDS.register("flowing_" + name, () -> new BaseFlowingFluid.Flowing(entry.properties()));
        entry.bucket = items.registerItem(name + "_bucket", p -> new BucketItem(entry.still.get(), p), new Item.Properties().stacksTo(1).craftRemainder(Items.BUCKET));
        ALL.add(entry);
        return entry;
    }

    static void register(IEventBus bus) {
        TYPES.register(bus);
        FLUIDS.register(bus);
    }
}
