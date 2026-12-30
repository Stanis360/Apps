package io.github.stanis360.stahlhimmel.item;

import io.github.stanis360.stahlhimmel.ModContent;
import io.github.stanis360.stahlhimmel.Stahlhimmel;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Wer den Fluggurt irgendwo im Inventar hat, darf fliegen. So bleibt der Platz für die Rüstung frei. */
public final class FlightBelt {
    private static final AttributeModifier FLIES = new AttributeModifier(Stahlhimmel.id("flight_belt"), 1, AttributeModifier.Operation.ADD_VALUE);

    private FlightBelt() {}

    public static void tick(PlayerTickEvent.Post event) {
        if (!event.getEntity().level().isClientSide && event.getEntity().tickCount % 10 == 0) {
            update(event.getEntity());
        }
    }

    public static void update(Player player) {
        var flight = player.getAttribute(NeoForgeMod.CREATIVE_FLIGHT);
        if (flight == null) {
            return;
        }
        boolean has = player.getInventory().contains(s -> s.is(ModContent.simple("flight_belt")));
        if (has && !flight.hasModifier(FLIES.id())) {
            flight.addTransientModifier(FLIES);
        } else if (!has) {
            flight.removeModifier(FLIES.id());
        }
    }
}
