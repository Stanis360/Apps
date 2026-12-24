package io.github.stanis360.himmelszentrale.read;

import io.github.stanis360.himmelszentrale.hub.Gauge;
import io.github.stanis360.himmelszentrale.hub.Gauge.Unit;
import io.github.stanis360.himmelszentrale.hub.Group;
import io.github.stanis360.himmelszentrale.hub.Report;
import io.github.stanis360.himmelszentrale.logic.State;
import io.github.stanis360.schwarzesloch.block.HoleBlockEntity;

final class HoleReader implements Readers.ModReader {
    @Override
    public void register(Readers readers) {
        readers.kind("schwarzesloch:hole", Group.WORK, HoleBlockEntity.class, (hole, helpers) ->
                Report.theirs(switch (hole.status()) {
                    case EMPTY, NO_POWER -> State.ALARM;
                    case NO_SHADOW -> State.IDLE;
                    case TOO_SMALL, FULL -> State.WARN;
                    case WORKING -> State.GOOD;
                }, "gui.schwarzesloch.status." + Readers.low(hole.status()))
                        .supply("mass", hole.mass(), hole.massCapacity(), Gauge.MAGIC, Unit.NONE)
                        .energy(hole.energy(), hole.energyCapacity())
                        .number("mobs", hole.killRate() * 60, Unit.PER_MINUTE));
    }
}
