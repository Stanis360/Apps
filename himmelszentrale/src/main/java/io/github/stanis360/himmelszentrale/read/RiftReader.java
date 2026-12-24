package io.github.stanis360.himmelszentrale.read;

import io.github.stanis360.himmelszentrale.hub.Gauge;
import io.github.stanis360.himmelszentrale.hub.Gauge.Unit;
import io.github.stanis360.himmelszentrale.hub.Group;
import io.github.stanis360.himmelszentrale.hub.Report;
import io.github.stanis360.himmelszentrale.logic.State;
import io.github.stanis360.zeitriss.block.AnchorBlockEntity;
import net.minecraft.network.chat.Component;

final class RiftReader implements Readers.ModReader {
    /** Ab hier kann schon das nächste Beben den Riss zusammenbrechen lassen. */
    private static final double DANGEROUS = 85;

    @Override
    public void register(Readers readers) {
        readers.kind("zeitriss:anchor", Group.RESOURCES, AnchorBlockEntity.class, (anchor, helpers) -> rift(anchor));
    }

    private static Report rift(AnchorBlockEntity anchor) {
        Report report;
        if (anchor.isOpen()) {
            boolean danger = !anchor.automatic() && !anchor.armed() && anchor.instability() >= DANGEROUS;
            report = danger ? Report.say(State.ALARM, "rift_breaking").urgent() : Report.say(State.GOOD, "rift_open", (int) anchor.depth());
            if (anchor.starved()) {
                report.worsen(State.WARN, Report.text("rift_starved"));
            }
            report.gauge("depth", anchor.depth(), 100, Gauge.MAGIC, Unit.NONE)
                    .percent("unrest", anchor.instability() / 100, 0xFF6B6B)
                    .number("ores", anchor.blockRate() * 60, Unit.PER_MINUTE);
        } else if (anchor.rest() > 0) {
            report = Report.theirs(State.GOOD, "gui.zeitriss.resting", (anchor.rest() + 19) / 20);
        } else if (!anchor.automatic()) {
            report = Report.say(State.IDLE, "rift_closed");
        } else {
            report = anchor.epochOpen() ? Report.say(State.GOOD, "rift_opening") : Report.say(State.ALARM, "rift_locked");
        }
        if (anchor.epochId() != null) {
            report.note(Component.translatable("epoch." + anchor.epochId().toLanguageKey()));
        }
        return anchor.opening() > 25 || anchor.energy() > 0 ? report.energy(anchor.energy(), anchor.energyCapacity()) : report;
    }
}
