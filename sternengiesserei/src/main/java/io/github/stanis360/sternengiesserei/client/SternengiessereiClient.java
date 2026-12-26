package io.github.stanis360.sternengiesserei.client;

import io.github.stanis360.sternengiesserei.Content;
import io.github.stanis360.sternengiesserei.Sternengiesserei;
import io.github.stanis360.sternengiesserei.logic.Metal;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

@Mod(value = Sternengiesserei.ID, dist = Dist.CLIENT)
public final class SternengiessereiClient {
    public SternengiessereiClient(IEventBus modBus, ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        modBus.addListener((RegisterMenuScreensEvent event) -> event.register(Content.CRUCIBLE_MENU.get(), CrucibleScreen::new));
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerBlockEntityRenderer(Content.CRUCIBLE_ENTITY.get(), context -> new CrucibleRenderer());
            event.registerBlockEntityRenderer(Content.TAP_ENTITY.get(), context -> new TapRenderer());
            event.registerBlockEntityRenderer(Content.CHANNEL_ENTITY.get(), context -> new ChannelRenderer());
            event.registerBlockEntityRenderer(Content.CASTER_ENTITY.get(), context -> new CasterRenderer());
            event.registerBlockEntityRenderer(Content.WHEEL_ENTITY.get(), context -> new WheelRenderer());
            event.registerBlockEntityRenderer(Content.BELLOWS_ENTITY.get(), context -> new BellowsRenderer());
            event.registerBlockEntityRenderer(Content.COIL_ENTITY.get(), context -> new CoilRenderer());
        });
        modBus.addListener((RegisterClientExtensionsEvent event) -> {
            for (Metal metal : Metal.values()) {
                event.registerFluidType(new Look(0xFF000000 | metal.molten), Content.molten(metal).getFluidType());
            }
        });
    }

    private record Look(int color) implements IClientFluidTypeExtensions {
        @Override
        public ResourceLocation getStillTexture() {
            return Paint.STILL;
        }

        @Override
        public ResourceLocation getFlowingTexture() {
            return Paint.FLOW;
        }

        @Override
        public int getTintColor() {
            return color;
        }
    }
}
