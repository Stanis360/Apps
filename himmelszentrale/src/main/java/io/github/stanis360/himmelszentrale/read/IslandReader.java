package io.github.stanis360.himmelszentrale.read;

import io.github.stanis360.himmelszentrale.hub.Gauge;
import io.github.stanis360.himmelszentrale.hub.Gauge.Unit;
import io.github.stanis360.himmelszentrale.hub.Group;
import io.github.stanis360.himmelszentrale.hub.Report;
import io.github.stanis360.himmelszentrale.logic.State;
import io.github.stanis360.inselfang.block.Docked;
import io.github.stanis360.inselfang.block.WinchBlockEntity;

final class IslandReader implements Readers.ModReader {
    @Override
    public void register(Readers readers) {
        readers.kind("inselfang:winch", Group.RESOURCES, WinchBlockEntity.class, (winch, helpers) -> winch(winch));
    }

    private static Report winch(WinchBlockEntity winch) {
        Docked docked = winch.docked();
        Report report;
        if (docked != null && docked.builtSize > 0 && !docked.claimed) {
            report = Report.say(State.WARN, "island_unclaimed", docked.kind.title());
        } else if (docked != null) {
            report = Report.say(State.GOOD, "island_docked", docked.kind.title(), docked.level());
        } else {
            report = Report.say(winch.phase() == WinchBlockEntity.Phase.HAULING ? State.GOOD : State.IDLE, "island_none");
        }
        if (winch.phase() == WinchBlockEntity.Phase.HAULING && winch.haul() != null) {
            report.note("island_hauling", winch.haul().island.kind().title()).percent("progress", winch.haul().progress, Gauge.WATER);
        }
        if (winch.phase() == WinchBlockEntity.Phase.READY && winch.lastProblem() != WinchBlockEntity.Result.OK
                && winch.lastProblem() != WinchBlockEntity.Result.GONE && winch.lastProblem() != WinchBlockEntity.Result.BUSY) {
            report.worsen(State.WARN, winch.lastProblem().message());
        }
        return winch.energy() > 0 ? report.energy(winch.energy(), winch.energyCapacity()) : report;
    }
}
