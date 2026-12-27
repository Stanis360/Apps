package io.github.stanis360.himmelszentrale.read;

import io.github.stanis360.beutegolem.block.GateBlockEntity;
import io.github.stanis360.beutegolem.data.Area;
import io.github.stanis360.beutegolem.logic.GolemMath;
import io.github.stanis360.himmelszentrale.hub.Gauge;
import io.github.stanis360.himmelszentrale.hub.Group;
import io.github.stanis360.himmelszentrale.hub.Report;
import io.github.stanis360.himmelszentrale.logic.State;

final class GolemReader implements Readers.ModReader {
    /** Ab hier hält das Tor den Golem für ausgeruht. */
    private static final double RESTED = 0.95;

    @Override
    public void register(Readers readers) {
        readers.kind("beutegolem:gate", Group.WORK, GateBlockEntity.class, "station.himmelszentrale.golem", (gate, helpers) -> gate(gate));
    }

    private static Report gate(GateBlockEntity gate) {
        Report report = switch (gate.phase()) {
            case NONE -> Report.say(State.IDLE, "golem_none");
            case HOME -> home(gate);
            case LEAVING -> Report.theirs(State.GOOD, "gui.beutegolem.status.leaving");
            case AWAY -> {
                Area.Active area = gate.area(gate.tripArea());
                yield (area == null ? Report.say(State.GOOD, "golem_away") : Report.theirs(State.GOOD, "gui.beutegolem.status.away", area.title(), gate.tripStage()))
                        .percent("progress", gate.fight() / (double) GolemMath.FIGHTS, Gauge.MAGIC);
            }
        };
        return gate.hasGolem() ? report.percent("health", gate.health() / Math.max(1, gate.maxHealth()), Gauge.LIFE) : report;
    }

    private static Report home(GateBlockEntity gate) {
        boolean resting = gate.health() < gate.maxHealth() * RESTED;
        Report report = Report.theirs(resting && gate.repeat() ? State.GOOD : State.IDLE, "gui.beutegolem.status." + (resting ? "resting" : "ready"));
        if (gate.fallen()) {
            report.worsen(State.WARN, Report.text("golem_fallen"));
        }
        return report;
    }
}
