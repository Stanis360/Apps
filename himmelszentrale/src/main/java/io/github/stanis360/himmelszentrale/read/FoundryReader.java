package io.github.stanis360.himmelszentrale.read;

import io.github.stanis360.himmelszentrale.hub.Gauge;
import io.github.stanis360.himmelszentrale.hub.Gauge.Unit;
import io.github.stanis360.himmelszentrale.hub.Group;
import io.github.stanis360.himmelszentrale.hub.Report;
import io.github.stanis360.himmelszentrale.logic.State;
import io.github.stanis360.sternengiesserei.block.CrucibleBlockEntity;

final class FoundryReader implements Readers.ModReader {
    @Override
    public void register(Readers readers) {
        readers.kind("sternengiesserei:crucible", Group.WORK, CrucibleBlockEntity.class, "station.himmelszentrale.foundry", (crucible, helpers) -> crucible(crucible));
    }

    private static Report crucible(CrucibleBlockEntity crucible) {
        if (crucible.room() == null) {
            return Report.say(State.WARN, "foundry_open", crucible.missing().size());
        }
        return Report.theirs(switch (crucible.status()) {
            case IDLE -> State.IDLE;
            case WORKING -> State.GOOD;
            case FULL, TOO_HOT -> State.WARN;
            case NO_FUEL -> State.ALARM;
        }, "gui.sternengiesserei.status." + Readers.low(crucible.status()))
                .gauge("metal", crucible.total(), crucible.capacity(), Gauge.HEAT, Unit.MILLIBUCKET);
    }
}
