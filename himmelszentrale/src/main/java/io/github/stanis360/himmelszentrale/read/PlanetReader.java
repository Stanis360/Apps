package io.github.stanis360.himmelszentrale.read;

import io.github.stanis360.himmelszentrale.hub.Gauge;
import io.github.stanis360.himmelszentrale.hub.Gauge.Unit;
import io.github.stanis360.himmelszentrale.hub.Group;
import io.github.stanis360.himmelszentrale.hub.Report;
import io.github.stanis360.himmelszentrale.logic.State;
import io.github.stanis360.miniplanet.block.AnchorBlockEntity;
import io.github.stanis360.miniplanet.block.LaserBlockEntity;
import io.github.stanis360.miniplanet.block.OrbitBlockEntity;
import io.github.stanis360.miniplanet.block.ShellBlockEntity;
import io.github.stanis360.miniplanet.block.StarBlockEntity;
import java.util.List;
import net.minecraft.world.level.block.entity.BlockEntity;

final class PlanetReader implements Readers.ModReader {
    @Override
    public void register(Readers readers) {
        readers.kind("miniplanet:anchor", Group.RESOURCES, AnchorBlockEntity.class, PlanetReader::planet);
        readers.helper("miniplanet:laser", "miniplanet:anchor", 16);
        readers.kind("miniplanet:orbit_station", Group.RESOURCES, OrbitBlockEntity.class, (orbit, helpers) -> {
            String text = "gui.miniplanet.orbit.status." + Readers.low(orbit.status());
            return Report.theirs(switch (orbit.status()) {
                case ORBITING -> State.GOOD;
                case FULL -> State.WARN;
                default -> State.ALARM;
            }, text);
        });
        readers.kind("miniplanet:shell_controller", Group.POWER, ShellBlockEntity.class, (shell, helpers) ->
                Report.theirs(switch (shell.status()) {
                    case RUNNING -> State.GOOD;
                    case OVERHEATED -> State.WARN;
                    default -> State.ALARM;
                }, "gui.miniplanet.shell.status." + Readers.low(shell.status()))
                        .makes(shell.perTick())
                        .gauge("heat", shell.temperature(), 100, Gauge.HEAT, Unit.NONE));
        readers.kind("miniplanet:star_cradle", Group.RESOURCES, StarBlockEntity.class, (star, helpers) -> {
            Report report = Report.theirs(switch (star.status()) {
                case SHINING -> State.GOOD;
                case FULL -> State.WARN;
                case COLD, NO_PLANETS -> State.IDLE;
                case HUNGRY -> State.ALARM;
            }, "gui.miniplanet.star.status." + Readers.low(star.status()));
            if (star.status() == StarBlockEntity.Status.COLD) {
                report.percent("ignition", star.ignition(), Gauge.HEAT);
            }
            return report.supply("mass", star.mass(), 0, Gauge.MASS, Unit.NONE).number("planets", star.planets().size(), Unit.NONE);
        });
    }

    private static Report planet(AnchorBlockEntity anchor, List<BlockEntity> lasers) {
        // Ein ausgewachsener Planet braucht gerade kein Futter, erst wieder beim nächsten abgebauten Block.
        boolean grown = anchor.grownCells() >= anchor.cellCount() * 0.9;
        Report report = Report.theirs(switch (anchor.status()) {
            case GROWING, COMPLETE, NOVA -> State.GOOD;
            case NO_MASS, NO_ENERGY -> grown && lasers.isEmpty() ? State.WARN : State.ALARM;
            case BLOCKED -> State.ALARM;
        }, "gui.miniplanet.status." + Readers.low(anchor.status()));
        int full = 0;
        int powerless = 0;
        for (BlockEntity entity : lasers) {
            LaserBlockEntity.Status status = ((LaserBlockEntity) entity).status();
            full += status == LaserBlockEntity.Status.FULL ? 1 : 0;
            powerless += status == LaserBlockEntity.Status.NO_ENERGY ? 1 : 0;
        }
        if (powerless > 0) {
            report.worsen(State.WARN, Report.text("lasers_powerless", powerless, lasers.size()));
        }
        if (full > 0) {
            report.worsen(State.WARN, Report.text("lasers_full", full, lasers.size()));
        }
        double stored = Readers.sum(anchor.items(), 0, AnchorBlockEntity.FEED_SLOTS, AnchorBlockEntity::feedMass);
        report.supply("mass", anchor.mass() + stored, anchor.massCapacity(), Gauge.MASS, Unit.NONE)
                .percent("grown", anchor.grownCells() / (double) anchor.cellCount(), Gauge.LIFE);
        if (anchor.heat() > 10 || anchor.pressure() > 10 || !lasers.isEmpty()) {
            report.energy(anchor.energy(), anchor.energyCapacity());
        }
        return lasers.isEmpty() ? report : report.number("lasers", lasers.size(), Unit.NONE);
    }
}
