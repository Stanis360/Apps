package io.github.stanis360.himmelszentrale;

import io.github.stanis360.himmelszentrale.hub.Hub;
import io.github.stanis360.himmelszentrale.net.AlertPayload;
import io.github.stanis360.himmelszentrale.net.BoardPayload;
import io.github.stanis360.himmelszentrale.net.EditPayload;
import io.github.stanis360.himmelszentrale.net.OpenPayload;
import io.github.stanis360.himmelszentrale.net.RequestPayload;
import io.github.stanis360.himmelszentrale.net.TerrainPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

@Mod(Himmelszentrale.ID)
public final class Himmelszentrale {
    public static final String ID = "himmelszentrale";

    public Himmelszentrale(IEventBus modBus, ModContainer container) {
        ModContent.register(modBus);
        container.registerConfig(ModConfig.Type.SERVER, HubConfig.SERVER);
        container.registerConfig(ModConfig.Type.CLIENT, HubConfig.CLIENT);
        modBus.addListener((RegisterPayloadHandlersEvent event) -> {
            PayloadRegistrar registrar = event.registrar("1");
            registrar.playToClient(BoardPayload.TYPE, BoardPayload.STREAM_CODEC, BoardPayload::handle);
            registrar.playToClient(TerrainPayload.TYPE, TerrainPayload.STREAM_CODEC, TerrainPayload::handle);
            registrar.playToClient(OpenPayload.TYPE, OpenPayload.STREAM_CODEC, OpenPayload::handle);
            registrar.playToClient(AlertPayload.TYPE, AlertPayload.STREAM_CODEC, AlertPayload::handle);
            registrar.playToServer(RequestPayload.TYPE, RequestPayload.STREAM_CODEC, RequestPayload::handle);
            registrar.playToServer(EditPayload.TYPE, EditPayload.STREAM_CODEC, EditPayload::handle);
        });
        NeoForge.EVENT_BUS.addListener((ServerStartedEvent event) -> Hub.start(event.getServer()));
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> Hub.stop());
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> {
            Hub hub = Hub.get();
            if (hub != null) {
                hub.tick();
            }
        });
        NeoForge.EVENT_BUS.addListener((ChunkEvent.Load event) -> chunk(event, true));
        NeoForge.EVENT_BUS.addListener((ChunkEvent.Unload event) -> chunk(event, false));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player && Hub.get() != null) {
                Hub.get().joined(player);
            }
        });
    }

    private static void chunk(ChunkEvent event, boolean loaded) {
        if (event.getLevel() instanceof ServerLevel level) {
            Hub.chunk(level, event.getChunk().getPos(), loaded);
        }
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ID, path);
    }
}
