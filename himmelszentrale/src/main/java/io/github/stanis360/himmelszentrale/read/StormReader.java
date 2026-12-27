package io.github.stanis360.himmelszentrale.read;

import io.github.stanis360.himmelszentrale.hub.Gauge;
import io.github.stanis360.himmelszentrale.hub.Gauge.Unit;
import io.github.stanis360.himmelszentrale.hub.Group;
import io.github.stanis360.himmelszentrale.hub.Report;
import io.github.stanis360.himmelszentrale.logic.State;
import io.github.stanis360.sturmzucht.block.KettleBlockEntity;

final class StormReader implements Readers.ModReader {
    @Override
    public void register(Readers readers) {
        readers.kind("sturmzucht:kettle", Group.POWER, KettleBlockEntity.class, (kettle, helpers) -> storm(kettle));
    }

    private static Report storm(KettleBlockEntity kettle) {
        Report report = Report.theirs(switch (kettle.status()) {
            case NO_WATER, NO_HEAT, NO_MAST -> State.ALARM;
            case STRAY, WEAK_MAST -> State.WARN;
            case OFF -> State.IDLE;
            case FULL, GROWING, STABLE -> State.GOOD;
        }, "gui.sturmzucht.status." + Readers.low(kettle.status()));
        if (kettle.dust() == 0 && report.state() == State.GOOD) {
            report.note("storm_no_dust");
        }
        report.makes(kettle.output()).supply("water", kettle.water(), kettle.waterCapacity(), Gauge.WATER, Unit.MILLIBUCKET);
        // Steht der Kessel auf Lava oder Magma, braucht er keinen Brennstoff.
        double fuel = Readers.sum(kettle.items(), KettleBlockEntity.FUEL_SLOT, 1, stack -> stack.getBurnTime(null));
        if (kettle.warmth() + fuel > 0 || kettle.status() == KettleBlockEntity.Status.NO_HEAT) {
            // Kohleblöcke im Brennstofffach reichen weit über die Anzeige des Kessels hinaus.
            report.supply("warmth", Math.min(kettle.warmth() + fuel, kettle.warmthCapacity()), kettle.warmthCapacity(), Gauge.HEAT, Unit.NONE);
        }
        return report.energy(kettle.energy(), kettle.energyCapacity());
    }
}
