package io.github.stanis360.himmelszentrale.read;

import io.github.stanis360.himmelszentrale.hub.Gauge;
import io.github.stanis360.himmelszentrale.hub.Gauge.Unit;
import io.github.stanis360.himmelszentrale.hub.Group;
import io.github.stanis360.himmelszentrale.hub.Report;
import io.github.stanis360.himmelszentrale.logic.State;
import io.github.stanis360.albtraumfaenger.block.CatcherBlockEntity;

final class DreamReader implements Readers.ModReader {
    @Override
    public void register(Readers readers) {
        readers.kind("albtraumfaenger:catcher", Group.WORK, CatcherBlockEntity.class, (catcher, helpers) -> {
            String status = catcher.dream() != null ? catcher.beaten() ? "beaten" : "caught" : catcher.canDream() ? "sleep" : "empty";
            Report report = Report.theirs(State.IDLE, "gui.albtraumfaenger.status." + status);
            return catcher.watcher() == null ? report : report.percent("watch", catcher.watchShare(), Gauge.MAGIC);
        });
    }
}
