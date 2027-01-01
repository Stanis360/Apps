package io.github.stanis360.luftschloss;

import io.github.stanis360.luftschloss.item.BlueprintItem;
import io.github.stanis360.luftschloss.job.Sites;
import io.github.stanis360.luftschloss.net.BuildPayload;
import io.github.stanis360.luftschloss.net.LinkPayload;
import io.github.stanis360.luftschloss.net.SavePlanPayload;
import io.github.stanis360.luftschloss.net.StockPayload;
import io.github.stanis360.luftschloss.net.StockRequestPayload;
import io.github.stanis360.luftschloss.net.UndoPayload;
import io.github.stanis360.luftschloss.plan.Plan;
import java.util.function.Supplier;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(Luftschloss.ID)
public final class Luftschloss {
    public static final String ID = "luftschloss";

    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ID);
    private static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, ID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ID);

    public static final Supplier<DataComponentType<Plan>> PLAN = COMPONENTS.registerComponentType("plan",
            b -> b.persistent(Plan.CODEC).networkSynchronized(Plan.STREAM_CODEC).cacheEncoding());
    /** Kiste oder ME-Netz, aus dem das Material kommt. */
    public static final Supplier<DataComponentType<GlobalPos>> LINK = COMPONENTS.registerComponentType("link",
            b -> b.persistent(GlobalPos.CODEC).networkSynchronized(GlobalPos.STREAM_CODEC));
    public static final DeferredItem<BlueprintItem> BLUEPRINT = ITEMS.registerItem("blueprint", BlueprintItem::new, new Item.Properties().stacksTo(1));

    public static final ModConfigSpec.BooleanValue FREE;
    public static final ModConfigSpec.IntValue BUILD_SECONDS;
    private static final ModConfigSpec SERVER;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        FREE = b.comment("Gebäude kosten auch im Überlebensmodus kein Material").define("free", false);
        BUILD_SECONDS = b.comment("So viele Sekunden dauert ein Gebäude ungefähr, wenn alles Material da ist").defineInRange("build_seconds", 10, 1, 600);
        SERVER = b.build();
        TABS.register("main", () -> CreativeModeTab.builder().title(Component.translatable("itemGroup.luftschloss"))
                .icon(() -> BLUEPRINT.toStack()).displayItems((params, out) -> out.accept(BLUEPRINT)).build());
    }

    public Luftschloss(IEventBus modBus, ModContainer container) {
        ITEMS.register(modBus);
        COMPONENTS.register(modBus);
        TABS.register(modBus);
        container.registerConfig(ModConfig.Type.SERVER, SERVER);
        modBus.addListener((RegisterPayloadHandlersEvent event) -> event.registrar("1")
                .playToServer(SavePlanPayload.TYPE, SavePlanPayload.CODEC, SavePlanPayload::handle)
                .playToServer(BuildPayload.TYPE, BuildPayload.CODEC, BuildPayload::handle)
                .playToServer(LinkPayload.TYPE, LinkPayload.CODEC, LinkPayload::handle)
                .playToServer(UndoPayload.TYPE, UndoPayload.CODEC, UndoPayload::handle)
                .playToServer(StockRequestPayload.TYPE, StockRequestPayload.CODEC, StockRequestPayload::handle)
                .playToClient(StockPayload.TYPE, StockPayload.CODEC, StockPayload::handle));
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> Sites.of(event.getServer()).tick(event.getServer()));
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ID, path);
    }
}
