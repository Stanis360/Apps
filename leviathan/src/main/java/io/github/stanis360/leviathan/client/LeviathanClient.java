package io.github.stanis360.leviathan.client;

import io.github.stanis360.leviathan.Leviathan;
import io.github.stanis360.leviathan.ModContent;
import io.github.stanis360.leviathan.entity.LeviathanEntity;
import io.github.stanis360.leviathan.entity.LeviathanPart;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.EntityHitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.CalculateDetachedCameraDistanceEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = Leviathan.ID, dist = Dist.CLIENT)
public final class LeviathanClient {
    public LeviathanClient(IEventBus modBus, ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        modBus.addListener((RegisterMenuScreensEvent event) -> {
            event.register(ModContent.CRANE_MENU.get(), CraneScreen::new);
            event.register(ModContent.DOCK_MENU.get(), DockScreen::new);
            event.register(ModContent.NEST_MENU.get(), NestScreen::new);
        });
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerBlockEntityRenderer(ModContent.CRANE_ENTITY.get(), context -> new CraneRenderer());
            event.registerBlockEntityRenderer(ModContent.DOCK_ENTITY.get(), context -> new DockRenderer());
            event.registerBlockEntityRenderer(ModContent.NEST_ENTITY.get(), context -> new NestRenderer());
            event.registerBlockEntityRenderer(ModContent.TOWER_ENTITY.get(), context -> new TowerRenderer());
            event.registerEntityRenderer(ModContent.LEVIATHAN.get(), LeviathanRenderer::new);
        });
        modBus.addListener((ModelEvent.RegisterAdditional event) -> event.register(PearlRenderer.GLASS));
        modBus.addListener((RegisterClientExtensionsEvent event) -> event.registerItem(new IClientItemExtensions() {
            private PearlRenderer renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) {
                    renderer = new PearlRenderer();
                }
                return renderer;
            }
        }, ModContent.PEARL.get()));
        // Nach einem Wechsel des Ressourcenpakets stimmen die Bilder in den fertigen Netzen nicht mehr.
        modBus.addListener((RegisterClientReloadListenersEvent event) ->
                event.registerReloadListener((ResourceManagerReloadListener) manager -> CreatureMesh.clear()));
        NeoForge.EVENT_BUS.addListener((RenderFrameEvent.Pre event) -> CreatureMesh.nextFrame());
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> CreatureMesh.clear());
        // Beim Reiten von außen soll das ganze Tier ins Bild passen.
        NeoForge.EVENT_BUS.addListener((CalculateDetachedCameraDistanceEvent event) -> {
            if (event.getCamera().getEntity().getVehicle() instanceof LeviathanEntity ridden) {
                event.setDistance(Math.max(event.getDistance(), 2 + ridden.species().body().length() * ridden.voxel() * 0.8f));
            }
        });
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> keepMining());
    }

    /** Wer die Abbautaste hält, baut am Fang weiter ab, wie an einem Block. */
    private static void keepMining() {
        Minecraft game = Minecraft.getInstance();
        if (game.player == null || game.gameMode == null || game.screen != null || !game.options.keyAttack.isDown()
                || !(game.hitResult instanceof EntityHitResult hit) || !(hit.getEntity() instanceof LeviathanPart)) {
            return;
        }
        // Erst wieder zuschlagen, wenn die Spitzhacke ausgeholt hat, sonst zählt der Schlag nicht.
        if (game.player.getAttackStrengthScale(0) >= 0.9f) {
            game.gameMode.attack(game.player, hit.getEntity());
            game.player.swing(InteractionHand.MAIN_HAND);
        }
    }
}
