package io.github.stanis360.himmelszentrale.read;

import io.github.stanis360.himmelszentrale.hub.Gauge;
import io.github.stanis360.himmelszentrale.hub.Gauge.Unit;
import io.github.stanis360.himmelszentrale.hub.Group;
import io.github.stanis360.himmelszentrale.hub.Report;
import io.github.stanis360.himmelszentrale.logic.State;
import io.github.stanis360.weltenbaum.block.BasketBlockEntity;
import io.github.stanis360.weltenbaum.block.HeartBlockEntity;
import java.util.List;
import net.minecraft.world.level.block.entity.BlockEntity;

final class TreeReader implements Readers.ModReader {
    @Override
    public void register(Readers readers) {
        readers.kind("weltenbaum:root_heart", Group.RESOURCES, HeartBlockEntity.class, TreeReader::tree);
        readers.helper("weltenbaum:harvest_basket", "weltenbaum:root_heart", 32);
    }

    private static Report tree(HeartBlockEntity heart, List<BlockEntity> baskets) {
        Report report = Report.say(switch (heart.status()) {
            case GROWING, COMPLETE, RESHAPING -> State.GOOD;
            case THIRSTY, HUNGRY -> State.ALARM;
        }, "tree_" + Readers.low(heart.status()));
        long full = baskets.stream().filter(basket -> ((BasketBlockEntity) basket).isFull()).count();
        if (full > 0) {
            report.worsen(State.WARN, Report.text("baskets_full", full, baskets.size()));
        }
        if (heart.cuts() > 0) {
            report.note("tree_cuts", heart.cuts());
        }
        int ripe = 0;
        for (int site = 0; site < heart.sites(); site++) {
            ripe += heart.ripeFruits(site);
        }
        report.supply("water", heart.water(), heart.waterCapacity(), Gauge.WATER, Unit.MILLIBUCKET)
                .supply("compost", heart.nutrients(), heart.nutrientCapacity(), Gauge.MASS, Unit.NONE);
        if (heart.status() == HeartBlockEntity.Status.GROWING) {
            report.percent("grown", heart.growth() / 1000.0, Gauge.LIFE);
        }
        return report.number("ripe", ripe, Unit.NONE);
    }
}
