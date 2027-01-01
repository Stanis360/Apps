package io.github.stanis360.bunkerwerk.client;

import io.github.stanis360.bunkerwerk.Bunkerwerk;
import io.github.stanis360.bunkerwerk.Inhalt;
import io.github.stanis360.bunkerwerk.Register;
import io.github.stanis360.bunkerwerk.Stufe;
import io.github.stanis360.bunkerwerk.me.WerksBE;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.level.block.Block;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

/** Alles, was es nur auf der Spielerseite gibt. */
@EventBusSubscriber(modid = Bunkerwerk.ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class ClientStart {
    private ClientStart() {}

    @SubscribeEvent
    static void modelle(ModelEvent.RegisterAdditional e) {
        Minecraft.getInstance().getResourceManager().listResources("models/block/teil", p -> p.getNamespace().equals(Bunkerwerk.ID) && p.getPath().endsWith(".json"))
                .keySet().forEach(p -> e.register(ModelResourceLocation.standalone(Bunkerwerk.id(p.getPath().substring(7, p.getPath().length() - 5)))));
    }

    @SubscribeEvent
    static void nachladen(RegisterClientReloadListenersEvent e) {
        e.registerReloadListener((ResourceManagerReloadListener) Teile::lesen);
    }

    @SubscribeEvent
    static void zeichner(EntityRenderersEvent.RegisterRenderers e) {
        e.registerBlockEntityRenderer(Register.MASCHINE_BE.get(), Teile::new);
    }

    @SubscribeEvent
    static void blockfarben(RegisterColorHandlersEvent.Block e) {
        e.register((s, l, p, i) -> i == 1 ? Stufe.farbe(l != null && p != null && l.getBlockEntity(p) instanceof WerksBE w ? w.stufe() : 1) : -1,
                Register.MASCHINEN.values().stream().map(b -> (Block) b.get()).toArray(Block[]::new));
    }

    @SubscribeEvent
    static void itemfarben(RegisterColorHandlersEvent.Item e) {
        e.register((s, i) -> i == 1 ? 0xFF000000 | Stufe.farbe(s.getOrDefault(Register.STUFE.get(), 1)) : -1,
                Register.MASCHINEN.values().stream().map(b -> (net.minecraft.world.level.ItemLike) b.get()).toArray(net.minecraft.world.level.ItemLike[]::new));
        // Eimer: Schicht 1 ist die Flüssigkeit
        for (Inhalt.Fluid f : Inhalt.FLUIDE) {
            e.register((s, i) -> i == 1 ? 0xFF000000 | f.farbe() : -1, Register.FLUID.get(f.id()).get().getBucket());
        }
    }

    @SubscribeEvent
    static void durchsichtig(net.neoforged.fml.event.lifecycle.FMLClientSetupEvent e) {
        e.enqueueWork(() -> Register.FLUID.values().forEach(f -> {
            net.minecraft.client.renderer.ItemBlockRenderTypes.setRenderLayer(f.get().getSource(), net.minecraft.client.renderer.RenderType.translucent());
            net.minecraft.client.renderer.ItemBlockRenderTypes.setRenderLayer(f.get().getFlowing(), net.minecraft.client.renderer.RenderType.translucent());
        }));
    }

    @SubscribeEvent
    static void fluide(RegisterClientExtensionsEvent e) {
        for (Inhalt.Fluid f : Inhalt.FLUIDE) {
            ResourceLocation still = Bunkerwerk.id(f.gas() ? "block/fluid_gas" : "block/fluid_still");
            ResourceLocation fluss = Bunkerwerk.id(f.gas() ? "block/fluid_gas" : "block/fluid_fluss");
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
            }, Register.FLUID.get(f.id()).get().getFluidType());
        }
    }
}
