package io.github.stanis360.himmelszentrale.read;

import io.github.stanis360.himmelszentrale.hub.Gauge;
import io.github.stanis360.himmelszentrale.hub.Gauge.Unit;
import io.github.stanis360.himmelszentrale.hub.Group;
import io.github.stanis360.himmelszentrale.hub.Report;
import io.github.stanis360.himmelszentrale.logic.State;
import io.github.stanis360.sternweber.block.LoomBlockEntity;

final class LoomReader implements Readers.ModReader {
    @Override
    public void register(Readers readers) {
        readers.kind("sternweber:star_loom", Group.WORK, LoomBlockEntity.class, (loom, helpers) -> {
            boolean full = loom.status() == LoomBlockEntity.Status.FULL;
            int spells = (int) loom.sky().constellations().stream().filter(c -> c.shape() != null && c.enabled()).count();
            return (full ? Report.theirs(State.WARN, "gui.sternweber.status.full")
                    : spells == 0 ? Report.say(State.IDLE, "loom_no_spell") : Report.say(State.GOOD, "loom_spells", spells))
                    .number("light", loom.light(), Unit.NONE);
        });
    }
}
