package io.github.stanis360.stahlhimmel.client;

import io.github.stanis360.stahlhimmel.Kind;
import io.github.stanis360.stahlhimmel.ModContent;
import io.github.stanis360.stahlhimmel.ModFluids;
import io.github.stanis360.stahlhimmel.Stahlhimmel;
import io.github.stanis360.stahlhimmel.cable.CableBlock;
import io.github.stanis360.stahlhimmel.cable.CableBlockEntity;
import io.github.stanis360.stahlhimmel.data.Recipes;
import io.github.stanis360.stahlhimmel.menu.MachineMenu;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RecipesUpdatedEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.client.model.DynamicFluidContainerModel;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = Stahlhimmel.ID, dist = Dist.CLIENT)
public final class StahlhimmelClient {
    private static final ResourceLocation STILL = ResourceLocation.withDefaultNamespace("block/water_still");
    private static final ResourceLocation FLOWING = ResourceLocation.withDefaultNamespace("block/water_flow");

    public StahlhimmelClient(IEventBus modBus, ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        modBus.addListener((RegisterMenuScreensEvent event) -> {
            event.<MachineMenu, AbstractContainerScreen<MachineMenu>>register(ModContent.MENU.get(), (menu, inventory, title) ->
                    menu.machine.kind == Kind.CONTROL_ROOM ? new ControlScreen(menu, inventory, title) : new MachineScreen(menu, inventory, title));
            event.register(ModContent.CABLE_MENU.get(), CableScreen::new);
        });
        modBus.addListener((RegisterClientReloadListenersEvent event) -> event.registerReloadListener(Shapes3D.INSTANCE));
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            for (Kind kind : Kind.values()) {
                event.registerBlockEntityRenderer(ModContent.entityType(kind), context -> new MachineRenderer());
            }
        });
        modBus.addListener((ModelEvent.ModifyBakingResult event) -> event.getModels().replaceAll((id, model) ->
                id.id().equals(Stahlhimmel.id("cable")) && !id.getVariant().equals("inventory") ? new CableModel(model, event.getTextureGetter()) : model));
        // Gras oder Laub als Verkleidung behält seine Farbe
        modBus.addListener((RegisterColorHandlersEvent.Block event) -> event.register((state, level, pos, tint) -> {
            CableBlockEntity cable = level == null || pos == null || !state.getValue(CableBlock.COVERED) ? null : CableBlock.at(level, pos);
            return cable == null || cable.cover() == null ? -1 : event.getBlockColors().getColor(cable.cover(), level, pos, tint);
        }, ModContent.CABLE.get()));
        modBus.addListener((RegisterColorHandlersEvent.Item event) ->
                ModFluids.ALL.forEach(fluid -> event.register(new DynamicFluidContainerModel.Colors(), fluid.bucket)));
        modBus.addListener((RegisterClientExtensionsEvent event) -> ModFluids.ALL.forEach(fluid -> event.registerFluidType(new IClientFluidTypeExtensions() {
            @Override
            public ResourceLocation getStillTexture() {
                return STILL;
            }

            @Override
            public ResourceLocation getFlowingTexture() {
                return FLOWING;
            }

            @Override
            public int getTintColor() {
                return fluid.color;
            }
        }, fluid.type.get())));
        NeoForge.EVENT_BUS.addListener(XRay::render);
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> Hum.tick());
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> {
            Hum.clear();
            Recipes.clear();
        });
        NeoForge.EVENT_BUS.addListener((RecipesUpdatedEvent event) -> Recipes.clear());
        NeoForge.EVENT_BUS.addListener(Hum::filter);
    }
}
