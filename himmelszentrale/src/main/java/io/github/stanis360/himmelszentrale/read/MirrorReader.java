package io.github.stanis360.himmelszentrale.read;

import io.github.stanis360.himmelszentrale.hub.Gauge;
import io.github.stanis360.himmelszentrale.hub.Gauge.Unit;
import io.github.stanis360.himmelszentrale.hub.Group;
import io.github.stanis360.himmelszentrale.hub.Report;
import io.github.stanis360.himmelszentrale.logic.State;
import io.github.stanis360.spiegelinsel.block.MirrorBlockEntity;

final class MirrorReader implements Readers.ModReader {
    @Override
    public void register(Readers readers) {
        readers.kind("spiegelinsel:mirror", Group.WORK, MirrorBlockEntity.class, (mirror, helpers) ->
                Report.theirs(switch (mirror.status()) {
                    case WORKING, SCANNING -> State.GOOD;
                    case IDLE, NO_MACHINE -> State.IDLE;
                    case NO_POWER, NEED_SHIMMER -> State.WARN;
                    case FULL -> State.ALARM;
                }, "gui.spiegelinsel.status." + Readers.low(mirror.status()))
                        .gauge("shimmer", mirror.shimmer(), mirror.shimmerCapacity(), Gauge.MAGIC, Unit.NONE)
                        .energy(mirror.energy(), mirror.energyCapacity())
                        .number("waiting", mirror.waiting(), Unit.NONE));
    }
}
