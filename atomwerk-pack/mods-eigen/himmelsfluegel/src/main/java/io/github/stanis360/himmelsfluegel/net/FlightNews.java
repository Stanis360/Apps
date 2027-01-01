package io.github.stanis360.himmelsfluegel.net;

import io.github.stanis360.himmelsfluegel.Himmelsfluegel;
import io.github.stanis360.himmelsfluegel.logic.Mode;
import io.github.stanis360.himmelsfluegel.wings.Flight;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Der Server sagt, was jemand in der Luft tut und wie viel Wind und wie viele Dashes er noch hat. */
public record FlightNews(int entity, int mode, float wind, boolean spent, float dashes) implements CustomPacketPayload {
    private static final int KEEP = 99;
    public static final Type<FlightNews> TYPE = new Type<>(Himmelsfluegel.id("flight"));
    public static final StreamCodec<FriendlyByteBuf, FlightNews> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, FlightNews::entity,
            ByteBufCodecs.VAR_INT, FlightNews::mode,
            ByteBufCodecs.FLOAT, FlightNews::wind,
            ByteBufCodecs.BOOL, FlightNews::spent,
            ByteBufCodecs.FLOAT, FlightNews::dashes,
            FlightNews::new);

    public static FlightNews of(Player player) {
        Flight flight = Flight.of(player);
        return new FlightNews(player.getId(), flight.mode.ordinal(), flight.wind, flight.spent, flight.dashes);
    }

    /** Nur die Vorräte. Der eigene Client kann beim Zustand schon weiter sein. */
    public static FlightNews supplies(Player player) {
        Flight flight = Flight.of(player);
        return new FlightNews(player.getId(), KEEP, flight.wind, flight.spent, flight.dashes);
    }

    @Override
    public Type<FlightNews> type() {
        return TYPE;
    }

    public static void handle(FlightNews news, IPayloadContext context) {
        if (context.player().level().getEntity(news.entity) instanceof Player player) {
            Flight flight = Flight.of(player);
            flight.wind = news.wind;
            flight.spent = news.spent;
            if (news.mode == KEEP) {
                // Ein eben begonnener Dash ist hier schon abgezogen, die Nachricht weiß davon vielleicht noch nichts.
                flight.dashes = Math.min(flight.dashes, news.dashes);
            } else {
                flight.dashes = news.dashes;
                flight.change(Mode.of(news.mode));
            }
        }
    }
}
