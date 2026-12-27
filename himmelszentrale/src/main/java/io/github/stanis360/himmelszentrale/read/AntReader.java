package io.github.stanis360.himmelszentrale.read;

import io.github.stanis360.ameisenstaat.block.Cell;
import io.github.stanis360.ameisenstaat.block.NestBlockEntity;
import io.github.stanis360.ameisenstaat.logic.AntMath;
import io.github.stanis360.himmelszentrale.hub.Gauge;
import io.github.stanis360.himmelszentrale.hub.Gauge.Unit;
import io.github.stanis360.himmelszentrale.hub.Group;
import io.github.stanis360.himmelszentrale.hub.Report;
import io.github.stanis360.himmelszentrale.logic.State;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.network.chat.Component;

final class AntReader implements Readers.ModReader {
    @Override
    public void register(Readers readers) {
        readers.kind("ameisenstaat:nest", Group.WORK, NestBlockEntity.class, "station.himmelszentrale.ants", (nest, helpers) -> nest(nest));
    }

    private static Report nest(NestBlockEntity nest) {
        if (nest.queen() == null) {
            return Report.say(State.IDLE, "ants_no_queen");
        }
        boolean busy = false;
        Set<Cell.State> seen = new HashSet<>();
        List<Component> trouble = new ArrayList<>();
        for (Cell cell : nest.cells()) {
            if (!cell.open() || !nest.linked().contains(cell.key())) {
                continue;
            }
            busy |= cell.state() == Cell.State.WORKING;
            boolean stuck = cell.state() == Cell.State.FULL || cell.state() == Cell.State.NO_RECIPE || cell.state() == Cell.State.NO_ANTS;
            if (stuck && seen.add(cell.state())) {
                trouble.add(Report.text("ants_chamber", Component.translatable("gui.ameisenstaat.chamber." + Readers.low(cell.chamber)),
                        Component.translatable("gui.ameisenstaat.state." + Readers.low(cell.state()))));
            }
        }
        Report report = Report.say(busy ? State.GOOD : State.IDLE, busy ? "ants_busy" : "ants_idle");
        if (nest.hungry()) {
            report.worsen(State.WARN, Report.text("ants_hungry"));
        }
        if (seen.contains(Cell.State.FULL)) {
            report.worsen(State.WARN, trouble.removeFirst());
        }
        trouble.forEach(report::note);
        return report.supply("food", nest.food(), AntMath.foodLimit(nest.ants()), Gauge.MASS, Unit.NONE)
                .gauge("ants", nest.ants(), nest.maxAnts(), Gauge.LIFE, Unit.NONE);
    }
}
