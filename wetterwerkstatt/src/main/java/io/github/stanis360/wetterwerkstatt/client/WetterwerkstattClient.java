package io.github.stanis360.wetterwerkstatt.client;

import io.github.stanis360.wetterwerkstatt.ModContent;
import io.github.stanis360.wetterwerkstatt.Wetterwerkstatt;
import io.github.stanis360.wetterwerkstatt.item.AlmanacItem;
import io.github.stanis360.wetterwerkstatt.item.BottleItem;
import io.github.stanis360.wetterwerkstatt.net.MeteorPayload;
import io.github.stanis360.wetterwerkstatt.world.Weathers;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterItemDecorationsEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = Wetterwerkstatt.ID, dist = Dist.CLIENT)
public final class WetterwerkstattClient {
    public WetterwerkstattClient(IEventBus modBus, ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        AlmanacItem.open = () -> Minecraft.getInstance().setScreen(new AlmanacScreen());
        modBus.addListener((RegisterMenuScreensEvent event) -> {
            event.register(ModContent.MIXER_MENU.get(), MixerScreen::new);
            event.register(ModContent.CANNON_MENU.get(), CannonScreen::new);
        });
        modBus.addListener((ModelEvent.RegisterAdditional event) -> {
            List.of(MachineRenderers.HEADS).forEach(event::register);
            event.register(MachineRenderers.BARREL);
        });
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerEntityRenderer(ModContent.BOTTLE_ENTITY.get(), ThrownItemRenderer::new);
            event.registerBlockEntityRenderer(ModContent.CATCHER_ENTITY.get(), c -> (MachineRenderers.Drawing<io.github.stanis360.wetterwerkstatt.block.CatcherBlockEntity>) MachineRenderers::catcher);
            event.registerBlockEntityRenderer(ModContent.MIXER_ENTITY.get(), c -> (MachineRenderers.Drawing<io.github.stanis360.wetterwerkstatt.block.MixerBlockEntity>) MachineRenderers::mixer);
            event.registerBlockEntityRenderer(ModContent.TRAY_ENTITY.get(), c -> (MachineRenderers.Drawing<io.github.stanis360.wetterwerkstatt.block.TrayBlockEntity>) MachineRenderers::tray);
            event.registerBlockEntityRenderer(ModContent.CANNON_ENTITY.get(), c -> (MachineRenderers.Drawing<io.github.stanis360.wetterwerkstatt.block.CannonBlockEntity>) MachineRenderers::cannon);
        });
        modBus.addListener((RegisterGuiLayersEvent event) -> event.registerAbove(VanillaGuiLayers.EFFECTS, Wetterwerkstatt.id("weather"), Hud::draw));
        modBus.addListener((RegisterItemDecorationsEvent event) -> ModContent.BOTTLES.values().forEach(bottle ->
                event.register(bottle, (g, font, stack, x, y) -> grade(g, BottleItem.grade(stack), x, y))));
        NeoForge.EVENT_BUS.addListener(SkyView::render);
        NeoForge.EVENT_BUS.addListener(Air::color);
        NeoForge.EVENT_BUS.addListener(Air::distance);
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != null && mc.player != null && !mc.isPaused()) {
                Air.tick(mc.level, mc.gameRenderer.getMainCamera().getPosition());
                SkyView.particles(mc.level, mc.gameRenderer.getMainCamera().getPosition());
            }
        });
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> {
            Weathers.show(List.of());
            MeteorPayload.shown().clear();
        });
    }

    /** Kleine Striche in der Ecke zeigen die Stärke einer Flasche. */
    private static boolean grade(GuiGraphics g, int grade, int x, int y) {
        for (int i = 0; grade > 1 && i < grade; i++) {
            g.fill(x + 1 + i * 3, y + 1, x + 3 + i * 3, y + 5, 0xFF1A1208);
            g.fill(x + 1 + i * 3, y + 1, x + 2 + i * 3, y + 4, 0xFFFFD36B);
        }
        return false;
    }
}
