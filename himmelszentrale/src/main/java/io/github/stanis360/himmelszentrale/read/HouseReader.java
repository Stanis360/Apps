package io.github.stanis360.himmelszentrale.read;

import io.github.stanis360.himmelszentrale.hub.Gauge;
import io.github.stanis360.himmelszentrale.hub.Gauge.Unit;
import io.github.stanis360.himmelszentrale.hub.Group;
import io.github.stanis360.himmelszentrale.hub.Report;
import io.github.stanis360.himmelszentrale.logic.State;
import io.github.stanis360.lebendeswerk.block.NestBlockEntity;
import io.github.stanis360.lebendeswerk.work.Juices;
import io.github.stanis360.lebendeswerk.work.Metabolism;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.network.chat.Component;

/** Das lebende Haus. Was ihm fehlt, steht hier genauso wie in seinem eigenen Menü. */
final class HouseReader implements Readers.ModReader {
    private static final String STATUS = "status.lebendeswerk.";

    @Override
    public void register(Readers readers) {
        readers.kind("lebendeswerk:nest", Group.WORK, NestBlockEntity.class, "station.himmelszentrale.house", (house, helpers) -> house(house));
    }

    private static Report house(NestBlockEntity house) {
        Metabolism body = house.metabolism;
        boolean busy = house.anyWorking();
        boolean powerless = false;
        // Mehrere gleiche Organe, denen dasselbe fehlt, zählen als eins.
        Map<String, Component> needs = new LinkedHashMap<>();
        Map<String, Component> hints = new LinkedHashMap<>();
        for (int chamber = 0; chamber < house.organs.getSlots(); chamber++) {
            Metabolism.Cell cell = body.cell(chamber);
            if (cell == null || cell.busy > 0) {
                continue;
            }
            String key = STATUS + Readers.low(cell.status);
            Component organ = Component.translatable("item.lebendeswerk." + cell.organ.id());
            Component why = cell.missing == null ? Component.translatable(key) : Component.translatable(key, cell.missing);
            switch (cell.status) {
                case ENERGY -> {
                    powerless = true;
                    needs.put("energy", why);
                }
                case MISSING -> needs.putIfAbsent(cell.missingKey, Report.text("house_organ", organ, why));
                case BLOODLESS -> needs.putIfAbsent("blood " + cell.organ.id(), Report.text("house_organ", organ, why));
                case FULL -> hints.putIfAbsent(cell.missingKey, Report.text("house_organ", organ, why));
                default -> { }
            }
        }
        Report report = Report.theirs(busy ? State.GOOD : State.IDLE, STATUS + (busy ? "working" : "idle"));
        if (powerless && !busy) {
            report = Report.theirs(State.ALARM, STATUS + "energy");
            needs.remove("energy");
        }
        for (Component need : needs.values()) {
            report.worsen(State.WARN, need);
        }
        hints.values().forEach(report::note);
        report.energy(body.energy, body.energyCap());
        int water = body.juice(Juices.WATER);
        if (water > 0) {
            report.gauge("water", water, body.juiceCap(), Gauge.WATER, Unit.MILLIBUCKET);
        }
        return report;
    }
}
