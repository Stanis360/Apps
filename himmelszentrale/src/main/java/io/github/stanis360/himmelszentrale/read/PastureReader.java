package io.github.stanis360.himmelszentrale.read;

import io.github.stanis360.himmelszentrale.hub.Gauge;
import io.github.stanis360.himmelszentrale.hub.Gauge.Unit;
import io.github.stanis360.himmelszentrale.hub.Group;
import io.github.stanis360.himmelszentrale.hub.Report;
import io.github.stanis360.himmelszentrale.logic.State;
import io.github.stanis360.wolkenweide.block.AnchorBlockEntity;
import io.github.stanis360.wolkenweide.logic.PastureMath;
import net.minecraft.network.chat.Component;

final class PastureReader implements Readers.ModReader {
    @Override
    public void register(Readers readers) {
        readers.kind("wolkenweide:cloud_anchor", Group.NATURE, AnchorBlockEntity.class, "station.himmelszentrale.pasture", (anchor, helpers) -> pasture(anchor));
    }

    private static Report pasture(AnchorBlockEntity anchor) {
        int animals = anchor.animals();
        if (animals == 0) {
            return Report.say(State.IDLE, "pasture_empty");
        }
        Report report = Report.say(State.GOOD, "pasture_fine", animals);
        if (anchor.noChest()) {
            report = Report.say(State.ALARM, "pasture_no_chest");
        } else if (anchor.jammed()) {
            report = Report.say(State.ALARM, "pasture_jammed");
        }
        double hunger = anchor.hunger();
        if (anchor.feed() <= 0 && hunger > 0) {
            report.worsen(State.WARN, Component.translatable("gui.wolkenweide.feed.none"));
        }
        double capacity = PastureMath.feedCapacity(anchor.tier());
        if (hunger > 0 && anchor.feed() > 0) {
            report.supply("food", anchor.feed(), capacity, Gauge.MASS, Unit.NONE, anchor.feed() / hunger * 60);
        } else {
            report.gauge("food", anchor.feed(), capacity, Gauge.MASS, Unit.NONE);
        }
        return report.gauge("animals", animals, anchor.places(), Gauge.LIFE, Unit.NONE);
    }
}
