package io.github.stanis360.himmelszentrale.read;

import io.github.stanis360.himmelszentrale.hub.Gauge;
import io.github.stanis360.himmelszentrale.hub.Gauge.Unit;
import io.github.stanis360.himmelszentrale.hub.Group;
import io.github.stanis360.himmelszentrale.hub.Report;
import io.github.stanis360.himmelszentrale.logic.State;
import io.github.stanis360.vulkanzucht.ModContent;
import io.github.stanis360.vulkanzucht.block.CoreBlockEntity;
import io.github.stanis360.vulkanzucht.item.UpgradeType;

final class VolcanoReader implements Readers.ModReader {
    @Override
    public void register(Readers readers) {
        readers.kind("vulkanzucht:core", Group.POWER, CoreBlockEntity.class, (core, helpers) -> volcano(core));
    }

    private static Report volcano(CoreBlockEntity core) {
        Report report = Report.theirs(switch (core.status()) {
            case HUNGRY, NO_TAPS -> State.ALARM;
            case TURBINES_TOO_SMALL -> State.WARN;
            case FULL, READY, ERUPTING, WORKING -> State.GOOD;
        }, "gui.vulkanzucht.status." + Readers.low(core.status()));
        report.makes(core.output());
        double food = Readers.sum(core.items(), 0, CoreBlockEntity.FOOD_SLOTS, ModContent::foodValue);
        double perSecond = core.hunger() * 20;
        if (perSecond > 0 && core.upgrades(UpgradeType.SELF_FEEDING) == 0) {
            report.supply("food", food, 0, Gauge.MASS, Unit.NONE, food / perSecond);
        }
        return report.percent("pressure", core.pressureShare(), Gauge.HEAT).energy(core.energy(), core.energyCapacity());
    }
}
