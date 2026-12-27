package io.github.stanis360.himmelszentrale.read;

import io.github.stanis360.himmelszentrale.hub.Gauge.Unit;
import io.github.stanis360.himmelszentrale.hub.Group;
import io.github.stanis360.himmelszentrale.hub.Report;
import io.github.stanis360.himmelszentrale.logic.State;
import io.github.stanis360.lagerkrake.block.KrakenBlockEntity;
import io.github.stanis360.lagerkrake.craft.Order;

final class KrakenReader implements Readers.ModReader {
    /** Ab so vielen Ticks ohne Fortschritt sagt auch die Krake selbst, dass sie wartet. */
    private static final int STUCK = 40;

    @Override
    public void register(Readers readers) {
        readers.kind("lagerkrake:kraken_barrel", Group.WORK, KrakenBlockEntity.class, (kraken, helpers) -> kraken(kraken));
    }

    private static Report kraken(KrakenBlockEntity kraken) {
        Report report = work(kraken);
        return report.number("chests", kraken.chests().boxes().size(), Unit.NONE);
    }

    private static Report work(KrakenBlockEntity kraken) {
        if (kraken.arms().isEmpty()) {
            return Report.say(State.IDLE, "kraken_no_chest");
        }
        if (kraken.table() == null && kraken.recipes().iterator().hasNext()) {
            return Report.say(State.WARN, "kraken_no_table");
        }
        Order moving = null;
        Order stuck = null;
        for (Order order : kraken.orders()) {
            if (order.stuck <= STUCK) {
                moving = moving == null ? order : moving;
            } else if (stuck == null || stuck.automatic && !order.automatic) {
                stuck = order;
            }
        }
        if (moving != null) {
            return Report.theirs(State.GOOD, "gui.lagerkrake.status.working", moving.total - moving.left(), moving.total);
        }
        if (stuck == null) {
            return Report.theirs(State.IDLE, "gui.lagerkrake.status.idle");
        }
        // Ob die Kisten voll sind, verrät sie nur zusammen mit allem anderen, was ihr Fenster zeigt.
        if (kraken.state(kraken.getLevel().registryAccess()).getBoolean("full")) {
            return Report.theirs(State.ALARM, "gui.lagerkrake.status.full");
        }
        // Ein fester Vorrat darf warten, ein Auftrag vom Spieler nicht.
        return Report.theirs(stuck.automatic ? State.IDLE : State.WARN, "gui.lagerkrake.status.waiting");
    }
}
