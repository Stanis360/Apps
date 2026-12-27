package io.github.stanis360.himmelszentrale.read;

import io.github.stanis360.himmelszentrale.hub.Gauge;
import io.github.stanis360.himmelszentrale.hub.Gauge.Unit;
import io.github.stanis360.himmelszentrale.hub.Group;
import io.github.stanis360.himmelszentrale.hub.Report;
import io.github.stanis360.himmelszentrale.logic.State;
import io.github.stanis360.stadtimglas.block.CityBlockEntity;
import io.github.stanis360.stadtimglas.craft.Order;
import net.minecraft.network.chat.Component;

final class CityReader implements Readers.ModReader {
    @Override
    public void register(Readers readers) {
        readers.kind("stadtimglas:city", Group.WORK, CityBlockEntity.class, (city, helpers) -> city(city));
    }

    private static Report city(CityBlockEntity city) {
        Report report;
        if (city.population() < 1) {
            report = Report.theirs(State.ALARM, "gui.stadtimglas.hint.settlers");
        } else if (city.isHungry()) {
            report = Report.theirs(State.ALARM, "gui.stadtimglas.hint.hungry");
        } else {
            boolean busy = city.orders().stream().anyMatch(order -> order.state == Order.State.WORKING);
            boolean done = city.orders().stream().allMatch(order -> order.state == Order.State.DONE);
            report = city.orders().isEmpty() ? Report.theirs(State.IDLE, "gui.stadtimglas.hint.no_orders")
                    : Report.say(State.GOOD, busy ? "city_busy" : done ? "city_done" : "city_waiting");
        }
        for (Order order : city.orders()) {
            Component target = order.target.getHoverName();
            switch (order.state) {
                case MISSING -> report.worsen(State.WARN, order.missing.isEmpty() ? Report.text("city_stuck", target)
                        : Report.text("city_missing", target, order.missing.getHoverName()));
                case NO_RECIPE, NO_SMELTER, NO_WORKSHOP, FULL, LOCKED -> report.worsen(State.WARN, Report.text("city_stuck", target));
                case WAITING, WORKING, DONE -> { }
            }
        }
        if (!city.wish().isEmpty()) {
            report.note("city_wish", city.wish().getHoverName());
        }
        report.gauge("people", city.population(), city.stats().housing(), Gauge.LIFE, Unit.NONE)
                .percent("happiness", city.happiness(), Gauge.MAGIC);
        if (city.stats().powered() > 0) {
            report.energy(city.energy(), city.energyCapacity());
        }
        return report.number("made", city.madePerMinute(), Unit.PER_MINUTE);
    }
}
