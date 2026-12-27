package io.github.stanis360.leerenwerk.client;

import io.github.stanis360.leerenwerk.Inhalt;
import io.github.stanis360.leerenwerk.Leerenwerk;
import io.github.stanis360.leerenwerk.Register;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

@EventBusSubscriber(modid = Leerenwerk.ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class ClientStart {
    private ClientStart() {}

    @SubscribeEvent
    static void menues(RegisterMenuScreensEvent e) {
        e.register(Register.MASCHINENMENUE.get(), MaschinenScreen::new);
        AnlagenClient.menues(e);
    }

    @SubscribeEvent
    static void start(FMLClientSetupEvent e) {
        e.enqueueWork(() -> {
            // Das Bild im Inventar zeigt die Ausbaustufe.
            Register.MASCHINE.values().forEach(b -> ItemProperties.register(b.asItem(), Leerenwerk.id("stufe"), (s, l, w, i) -> s.getOrDefault(Register.STUFE.get(), 1) / 10f));
            Register.FLUID.values().forEach(f -> {
                ItemBlockRenderTypes.setRenderLayer(f.get(), RenderType.translucent());
                ItemBlockRenderTypes.setRenderLayer(f.get().getFlowing(), RenderType.translucent());
            });
        });
    }

    @SubscribeEvent
    static void fluids(RegisterClientExtensionsEvent e) {
        for (Inhalt.Fluid f : Inhalt.ALLES.fluessig()) {
            ResourceLocation still = Leerenwerk.id("block/fluid_" + (f.gas() ? "gas" : "still"));
            ResourceLocation fluss = Leerenwerk.id("block/fluid_" + (f.gas() ? "gas" : "fluss"));
            e.registerFluidType(new IClientFluidTypeExtensions() {
                @Override
                public ResourceLocation getStillTexture() {
                    return still;
                }

                @Override
                public ResourceLocation getFlowingTexture() {
                    return fluss;
                }

                @Override
                public int getTintColor() {
                    return 0xFF000000 | f.farbe();
                }
            }, Register.FLUIDTYP.get(f.id()).get());
        }
    }

    @SubscribeEvent
    static void farben(RegisterColorHandlersEvent.Item e) {
        for (Inhalt.Fluid f : Inhalt.ALLES.fluessig()) {
            e.register((s, schicht) -> schicht == 1 ? 0xFF000000 | f.farbe() : -1, Register.item("eimer_" + f.id()));
        }
    }
}
