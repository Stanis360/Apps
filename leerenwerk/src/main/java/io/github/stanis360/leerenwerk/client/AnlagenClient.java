package io.github.stanis360.leerenwerk.client;

import io.github.stanis360.leerenwerk.Leerenwerk;
import io.github.stanis360.leerenwerk.Register;
import io.github.stanis360.leerenwerk.anlage.Anlagen;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

/** Menüs und bewegte Teile der Anlagen. */
@EventBusSubscriber(modid = Leerenwerk.ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
final class AnlagenClient {
    private AnlagenClient() {}

    static void menues(RegisterMenuScreensEvent e) {
        e.register(Anlagen.MENUE.get(), AnlagenScreen::new);
    }

    @SubscribeEvent
    static void start(FMLClientSetupEvent e) {
        e.enqueueWork(() -> Anlagen.BE.keySet().forEach(id -> ItemProperties.register(Register.item(id), Leerenwerk.id("stufe"), (s, l, w, i) -> s.getOrDefault(Register.STUFE.get(), 1) / 10f)));
    }

    @SubscribeEvent
    static void modelle(ModelEvent.RegisterAdditional e) {
        for (String t : AnlagenRenderer.TEILE) {
            e.register(AnlagenRenderer.ort(t));
        }
    }

    @SubscribeEvent
    static void renderer(EntityRenderersEvent.RegisterRenderers e) {
        anmelden(e, "leerenbohrer", new AnlagenRenderer.Bohrer());
        anmelden(e, "magnetkran", new AnlagenRenderer.Kran());
        anmelden(e, "schwungrad", new AnlagenRenderer.Rad());
        anmelden(e, "spiegelturm", new AnlagenRenderer.Glut());
        anmelden(e, "heliostat", new AnlagenRenderer.Spiegel());
        anmelden(e, "gasturbine", new AnlagenRenderer.Rotor(false));
        anmelden(e, "plasmakraftwerk", new AnlagenRenderer.Rotor(true));
        anmelden(e, "tank", new AnlagenRenderer.Fuellung());
        anmelden(e, "weltmaschine", new AnlagenRenderer.Welt());
        anmelden(e, "erdwaerme", new KraftwerkRenderer.Erdwaerme());
        anmelden(e, "leerenkraftwerk", new KraftwerkRenderer.Leere());
        anmelden(e, "versandrampe", new VersandRenderer.Rampe());
        anmelden(e, "sternenherz", new VersandRenderer.Herz());
    }

    @SuppressWarnings("unchecked")
    private static void anmelden(EntityRenderersEvent.RegisterRenderers e, String id, BlockEntityRenderer<? extends BlockEntity> r) {
        e.registerBlockEntityRenderer(Anlagen.BE.get(id).get(), ctx -> (BlockEntityRenderer<BlockEntity>) r);
    }
}
