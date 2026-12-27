package io.github.stanis360.himmelszentrale.read;

import io.github.stanis360.himmelszentrale.hub.Gauge;
import io.github.stanis360.himmelszentrale.hub.Gauge.Unit;
import io.github.stanis360.himmelszentrale.hub.Group;
import io.github.stanis360.himmelszentrale.hub.Report;
import io.github.stanis360.himmelszentrale.logic.State;
import io.github.stanis360.schleimlabor.block.BreederBlockEntity;
import io.github.stanis360.schleimlabor.block.JarBlockEntity;
import java.util.List;
import net.minecraft.world.level.block.entity.BlockEntity;

/** Ein Labor hat schnell Dutzende Gläser. Alle, die beieinander stehen, sind eine Kachel. */
final class SlimeReader implements Readers.ModReader {
    private static final int RANGE = 16;

    @Override
    public void register(Readers readers) {
        readers.swarm("schleimlabor:slime_jar", Group.NATURE, JarBlockEntity.class, RANGE, "itemGroup.schleimlabor", SlimeReader::lab);
        readers.helper("schleimlabor:breeding_tank", "schleimlabor:slime_jar", RANGE);
    }

    private static Report lab(JarBlockEntity first, List<BlockEntity> helpers) {
        int slimes = 0;
        int working = 0;
        int full = 0;
        for (JarBlockEntity jar : Readers.all(first, helpers, JarBlockEntity.class)) {
            if (jar.status() != JarBlockEntity.Status.EMPTY) {
                slimes++;
            }
            working += jar.status() == JarBlockEntity.Status.WORKING ? 1 : 0;
            full += jar.status() == JarBlockEntity.Status.FULL ? 1 : 0;
        }
        Report report = slimes == 0 ? Report.say(State.IDLE, "slimes_none")
                : working > 0 ? Report.say(State.GOOD, "slimes_working", working, slimes)
                : full > 0 ? Report.say(State.ALARM, "slimes_full", full, slimes)
                : Report.say(State.IDLE, "slimes_waiting");
        if (working > 0 && full > 0) {
            report.note("slimes_full", full, slimes);
        }
        if (helpers.stream().anyMatch(helper -> helper instanceof BreederBlockEntity breeder && breeder.busy())) {
            report.note("slimes_breeding");
        }
        return report.gauge("slimes", working, slimes, Gauge.LIFE, Unit.NONE);
    }
}
