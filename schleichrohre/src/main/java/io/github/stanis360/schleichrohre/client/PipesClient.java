package io.github.stanis360.schleichrohre.client;

import io.github.stanis360.schleichrohre.Content;
import io.github.stanis360.schleichrohre.Schleichrohre;
import io.github.stanis360.schleichrohre.pipe.PipeBlock;
import io.github.stanis360.schleichrohre.pipe.PipeBlockEntity;
import io.github.stanis360.schleichrohre.pipe.PipeItem;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = Schleichrohre.ID, dist = Dist.CLIENT)
public final class PipesClient {
    public PipesClient(IEventBus modBus, ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        modBus.addListener((RegisterMenuScreensEvent event) -> event.register(Content.PIPE_MENU.get(), PipeScreen::new));
        modBus.addListener((ModelEvent.ModifyBakingResult event) -> event.getModels().replaceAll((id, model) ->
                id.id().equals(Schleichrohre.id("pipe")) && !id.getVariant().equals("inventory") ? new PipeModel(model, event.getTextureGetter()) : model));
        // Die Farbe der Leitung am Rohr in der Hand
        modBus.addListener((RegisterColorHandlersEvent.Item event) ->
                event.register((stack, layer) -> layer == 1 ? 0xFF000000 | PipeItem.lane(stack).color : -1, Content.PIPE_ITEM));
        // Gras oder Laub als Verkleidung behält seine Farbe
        modBus.addListener((RegisterColorHandlersEvent.Block event) -> event.register((state, level, pos, tint) -> {
            PipeBlockEntity pipe = level == null || pos == null || !state.getValue(PipeBlock.COVERED) ? null : PipeBlock.at(level, pos);
            return pipe == null || pipe.cover() == null ? -1 : event.getBlockColors().getColor(pipe.cover(), level, pos, tint);
        }, Content.PIPE.get()));
        NeoForge.EVENT_BUS.addListener(XRay::render);
    }
}
