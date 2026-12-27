package io.github.stanis360.himmelszentrale.read;

import io.github.stanis360.himmelszentrale.hub.Gauge;
import io.github.stanis360.himmelszentrale.hub.Gauge.Unit;
import io.github.stanis360.himmelszentrale.hub.Group;
import io.github.stanis360.himmelszentrale.hub.Report;
import io.github.stanis360.himmelszentrale.logic.State;
import io.github.stanis360.klangkraftwerk.block.HeartBlockEntity;

final class SoundReader implements Readers.ModReader {
    @Override
    public void register(Readers readers) {
        readers.kind("klangkraftwerk:heart", Group.POWER, HeartBlockEntity.class, (heart, helpers) ->
                Report.theirs(switch (heart.status()) {
                    case NO_SONG, NO_CRYSTALS, FEW_CRYSTALS -> State.ALARM;
                    case FULL, RISING, STABLE -> State.GOOD;
                }, "gui.klangkraftwerk.status." + Readers.low(heart.status()), Math.round(heart.resonance() * 100))
                        .makes(heart.output())
                        .percent("resonance", heart.resonance(), Gauge.MAGIC)
                        .energy(heart.energy(), heart.energyCapacity())
                        .number("crystals", heart.crystals().size(), Unit.NONE));
    }
}
