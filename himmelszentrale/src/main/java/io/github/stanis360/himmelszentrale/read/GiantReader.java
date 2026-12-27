package io.github.stanis360.himmelszentrale.read;

import io.github.stanis360.himmelszentrale.hub.Gauge.Unit;
import io.github.stanis360.himmelszentrale.hub.Group;
import io.github.stanis360.himmelszentrale.hub.Report;
import io.github.stanis360.himmelszentrale.logic.State;
import io.github.stanis360.waldriese.block.NestBlockEntity;

final class GiantReader implements Readers.ModReader {
    @Override
    public void register(Readers readers) {
        readers.kind("waldriese:nest", Group.NATURE, NestBlockEntity.class, "station.himmelszentrale.giants", (nest, helpers) -> Report.say(switch (nest.status()) {
            case NO_GIANT, PAUSED -> State.IDLE;
            case NO_SOIL, NO_SPACE, NO_SEEDS -> State.WARN;
            case FULL, OUT_OF_SEEDS -> State.ALARM;
            case FINE -> State.GOOD;
        }, "giant_" + Readers.low(nest.status())).number("giants", nest.herd().size(), Unit.NONE));
    }
}
