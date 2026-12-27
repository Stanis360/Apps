package io.github.stanis360.himmelszentrale.read;

import io.github.stanis360.himmelszentrale.hub.Gauge;
import io.github.stanis360.himmelszentrale.hub.Gauge.Unit;
import io.github.stanis360.himmelszentrale.hub.Group;
import io.github.stanis360.himmelszentrale.hub.Report;
import io.github.stanis360.himmelszentrale.logic.State;
import io.github.stanis360.wetterwerkstatt.block.CannonBlockEntity;
import io.github.stanis360.wetterwerkstatt.block.CatcherBlockEntity;
import io.github.stanis360.wetterwerkstatt.block.MixerBlockEntity;
import java.util.List;
import net.minecraft.world.level.block.entity.BlockEntity;

final class WeatherReader implements Readers.ModReader {
    private static final int RANGE = 16;

    @Override
    public void register(Readers readers) {
        readers.swarm("wetterwerkstatt:catcher", Group.NATURE, CatcherBlockEntity.class, RANGE, "", WeatherReader::catchers);
        readers.kind("wetterwerkstatt:mixer", Group.NATURE, MixerBlockEntity.class, (mixer, helpers) -> mixer(mixer));
        readers.kind("wetterwerkstatt:cannon", Group.NATURE, CannonBlockEntity.class, (cannon, helpers) -> cannon(cannon));
    }

    /** Einer von mehreren Fängern darf ruhig voll sein, solange noch einer fängt. */
    private static Report catchers(CatcherBlockEntity first, List<BlockEntity> helpers) {
        List<CatcherBlockEntity> all = Readers.all(first, helpers, CatcherBlockEntity.class);
        CatcherBlockEntity.Status best = CatcherBlockEntity.Status.NO_SKY;
        int catching = 0;
        for (CatcherBlockEntity catcher : all) {
            best = catcher.status().ordinal() > best.ordinal() ? catcher.status() : best;
            catching += catcher.status() == CatcherBlockEntity.Status.CATCHING ? 1 : 0;
        }
        Report report = Report.say(switch (best) {
            case NO_SKY -> State.WARN;
            case NO_BOTTLES, FULL -> State.IDLE;
            case CATCHING -> State.GOOD;
        }, "catcher_" + Readers.low(best));
        return all.size() == 1 ? report : report.gauge("catchers", catching, all.size(), Gauge.WATER, Unit.NONE);
    }

    private static Report mixer(MixerBlockEntity mixer) {
        Report report = Report.say(switch (mixer.status()) {
            case EMPTY, STRONGEST -> State.IDLE;
            case CLASH, NEEDS_STIR, FULL -> State.WARN;
            case WORKING -> State.GOOD;
        }, "mixer_" + Readers.low(mixer.status()));
        return mixer.working() ? report.percent("progress", mixer.progress(), Gauge.MAGIC) : report;
    }

    private static Report cannon(CannonBlockEntity cannon) {
        return Report.theirs(switch (cannon.status()) {
            case NO_SKY -> State.WARN;
            case EMPTY -> cannon.automatic() ? State.ALARM : State.IDLE;
            case READY, PAUSED -> State.IDLE;
            case WAITING, ACTIVE -> State.GOOD;
        }, "gui.wetterwerkstatt.cannon.status." + Readers.low(cannon.status()));
    }
}
