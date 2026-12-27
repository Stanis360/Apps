package io.github.stanis360.himmelszentrale.read;

import io.github.stanis360.himmelszentrale.hub.Gauge;
import io.github.stanis360.himmelszentrale.hub.Gauge.Unit;
import io.github.stanis360.himmelszentrale.hub.Group;
import io.github.stanis360.himmelszentrale.hub.Report;
import io.github.stanis360.himmelszentrale.logic.State;
import io.github.stanis360.himmelsherz.block.PedestalBlockEntity;

final class HeartReader implements Readers.ModReader {
    @Override
    public void register(Readers readers) {
        readers.kind("himmelsherz:pedestal", Group.WORK, PedestalBlockEntity.class, (pedestal, helpers) -> heart(pedestal));
    }

    private static Report heart(PedestalBlockEntity pedestal) {
        return switch (pedestal.phase()) {
            case COLLECT -> Report.say(State.IDLE, "heart_collect").percent("progress", pedestal.totalProgress(), Gauge.HEAT);
            case READY -> Report.say(State.IDLE, "heart_ready").percent("reserve", pedestal.bufferShare(), Gauge.ENERGY);
            case RITUAL -> {
                boolean flickers = false;
                for (int i = 0; i < pedestal.pillars().size(); i++) {
                    flickers |= pedestal.flicker(i) > 0;
                }
                Report report = !pedestal.powered() ? Report.say(State.ALARM, "heart_starved").urgent()
                        : flickers ? Report.say(State.ALARM, "heart_flicker").urgent() : Report.say(State.GOOD, "heart_ritual");
                yield report.percent("progress", pedestal.ritual(), Gauge.HEAT).percent("reserve", pedestal.bufferShare(), Gauge.ENERGY);
            }
            case ALIGHT -> Report.say(State.GOOD, "heart_alight");
            case DARK -> Report.say(State.IDLE, "heart_dark");
        };
    }
}
