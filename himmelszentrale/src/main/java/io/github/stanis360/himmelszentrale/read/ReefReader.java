package io.github.stanis360.himmelszentrale.read;

import io.github.stanis360.himmelszentrale.hub.Gauge;
import io.github.stanis360.himmelszentrale.hub.Gauge.Unit;
import io.github.stanis360.himmelszentrale.hub.Group;
import io.github.stanis360.himmelszentrale.hub.Report;
import io.github.stanis360.himmelszentrale.logic.State;
import io.github.stanis360.traumaquarium.block.HeartBlockEntity;
import io.github.stanis360.traumaquarium.logic.Species;

final class ReefReader implements Readers.ModReader {
    @Override
    public void register(Readers readers) {
        readers.kind("traumaquarium:reef_heart", Group.NATURE, HeartBlockEntity.class, "station.himmelszentrale.reef", (heart, helpers) -> reef(heart));
    }

    private static Report reef(HeartBlockEntity heart) {
        int bonuses = 0;
        for (Species species : Species.values()) {
            bonuses += heart.effect(species) > 0 ? 1 : 0;
        }
        Report report = heart.water() == 0 ? Report.say(State.WARN, "reef_dry")
                : heart.asleep() ? Report.say(State.IDLE, "reef_asleep")
                : bonuses == 0 ? Report.say(State.IDLE, "reef_no_bonus")
                : bonuses == 1 ? Report.say(State.GOOD, "reef_bonus") : Report.say(State.GOOD, "reef_bonuses", bonuses);
        switch (heart.nest()) {
            case NO_FOOD -> report.worsen(State.WARN, Report.text("reef_no_food"));
            case FULL -> report.worsen(State.WARN, Report.text("reef_fry_full"));
            case BREEDING -> report.percent("brood", heart.progress(), Gauge.MAGIC);
            default -> { }
        }
        return report.gauge("places", heart.usedPlaces(), heart.places(), Gauge.WATER, Unit.NONE);
    }
}
