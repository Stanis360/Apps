package io.github.stanis360.himmelszentrale.read;

import io.github.stanis360.himmelszentrale.hub.Gauge;
import io.github.stanis360.himmelszentrale.hub.Gauge.Unit;
import io.github.stanis360.himmelszentrale.hub.Group;
import io.github.stanis360.himmelszentrale.hub.Report;
import io.github.stanis360.himmelszentrale.logic.State;
import io.github.stanis360.leviathan.block.CraneEntity;
import io.github.stanis360.leviathan.block.DockEntity;
import io.github.stanis360.leviathan.block.NestEntity;
import io.github.stanis360.leviathan.block.TowerEntity;
import io.github.stanis360.leviathan.data.Creature;
import io.github.stanis360.leviathan.item.UpgradeType;
import io.github.stanis360.leviathan.data.Bait;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntity;

final class LeviathanReader implements Readers.ModReader {
    @Override
    public void register(Readers readers) {
        readers.kind("leviathan:crane", Group.RESOURCES, CraneEntity.class, LeviathanReader::crane);
        readers.helper("leviathan:harpoon_tower", "leviathan:crane", TowerEntity.RANGE);
        readers.kind("leviathan:dock", Group.RESOURCES, DockEntity.class, (dock, helpers) -> dock(dock));
        readers.kind("leviathan:nest", Group.RESOURCES, NestEntity.class, (nest, helpers) -> nest(nest));
    }

    private static Report crane(CraneEntity crane, List<BlockEntity> towers) {
        boolean alone = crane.pilotOn() && crane.upgrades(UpgradeType.PILOT) > 0;
        Report report;
        if (crane.problem() != CraneEntity.Problem.NONE) {
            report = Report.theirs(State.ALARM, "gui.leviathan.problem." + Readers.low(crane.problem()));
        } else {
            State state = switch (crane.phase()) {
                case IDLE -> alone ? State.GOOD : State.IDLE;
                case BITE -> alone ? State.GOOD : State.WARN;
                // Ohne Klaue wartet der Fang darauf, dass jemand mit der Spitzhacke kommt.
                case HOOKED -> crane.upgrades(UpgradeType.CLAW) > 0 && !crane.hold() ? State.GOOD : State.IDLE;
                default -> State.GOOD;
            };
            report = Report.theirs(state, "gui.leviathan.phase." + Readers.low(crane.phase()),
                    crane.oresLeft(), Math.round(crane.trustShare() * 100));
        }
        if (alone && !crane.baited() && crane.phase() == CraneEntity.Phase.WAITING) {
            report.worsen(State.WARN, Report.text("no_bait"));
        }
        int powerless = 0;
        for (BlockEntity entity : towers) {
            powerless += ((TowerEntity) entity).hunting() == TowerEntity.State.NO_POWER ? 1 : 0;
        }
        if (powerless > 0) {
            report.worsen(State.WARN, Report.text("towers_powerless", powerless, towers.size()));
        }
        if (crane.phase() == CraneEntity.Phase.HOOKED) {
            report.percent("catch", crane.loadShare(), Gauge.MASS);
        }
        if (crane.upgrades(UpgradeType.MOTOR) > 0) {
            report.energy(crane.energy(), crane.energyCapacity());
        }
        return report;
    }

    private static Report dock(DockEntity dock) {
        Creature creature = dock.creature();
        if (creature == null) {
            return Report.say(State.IDLE, "dock_empty");
        }
        Component name = Component.translatable("species.leviathan." + creature.species().id());
        Report report = dock.hungry() ? Report.say(State.ALARM, "dock_hungry", name) : Report.say(State.GOOD, "dock_fed", name, creature.level());
        double food = Readers.sum(dock.items(), DockEntity.FOOD_SLOT, DockEntity.FOOD_SLOTS, Bait::value);
        double perMinute = dock.foodPerMinute();
        if (perMinute > 0) {
            report.supply("food", food, 0, Gauge.LIFE, Unit.NONE, food / perMinute * 60);
        }
        return report.number("ores", dock.rate(), Unit.PER_MINUTE);
    }

    private static Report nest(NestEntity nest) {
        if (nest.child() != null) {
            return Report.say(State.IDLE, "nest_done");
        }
        if (nest.parent(NestEntity.FIRST_SLOT) == null || nest.parent(NestEntity.SECOND_SLOT) == null) {
            return Report.say(State.IDLE, "nest_empty");
        }
        return (nest.hungry() ? Report.theirs(State.ALARM, "gui.leviathan.nest_hungry") : Report.say(State.GOOD, "nest_breeding"))
                .percent("progress", nest.progress(), Gauge.LIFE);
    }
}
