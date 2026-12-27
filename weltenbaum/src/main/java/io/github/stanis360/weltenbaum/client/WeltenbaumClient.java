package io.github.stanis360.weltenbaum.client;

import io.github.stanis360.weltenbaum.ModContent;
import io.github.stanis360.weltenbaum.Weltenbaum;
import java.util.function.Supplier;
import net.minecraft.world.level.block.Block;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

@Mod(value = Weltenbaum.ID, dist = Dist.CLIENT)
public final class WeltenbaumClient {
    public WeltenbaumClient(IEventBus modBus, ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        modBus.addListener((RegisterMenuScreensEvent event) -> {
            event.register(ModContent.HEART_MENU.get(), HeartScreen::new);
            event.register(ModContent.BASKET_MENU.get(), BasketScreen::new);
        });
        modBus.addListener((RegisterParticleProvidersEvent event) -> {
            event.registerSpriteSet(ModContent.PETAL.get(), PetalParticle.Provider::new);
            event.registerSpriteSet(ModContent.GLIMMER.get(), GlimmerParticle.Provider::new);
        });
        modBus.addListener((RegisterColorHandlersEvent.Block event) -> {
            event.register(TreeTint::bark, ModContent.WOOD.get(), ModContent.HEARTWOOD.get(), ModContent.GLOW_WOOD.get());
            event.register(TreeTint::leaves, ModContent.LEAVES.values().stream().map(Supplier::get).toArray(Block[]::new));
        });
    }
}
