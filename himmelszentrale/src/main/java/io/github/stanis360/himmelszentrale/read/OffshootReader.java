package io.github.stanis360.himmelszentrale.read;

import io.github.stanis360.himmelszentrale.hub.Group;
import io.github.stanis360.himmelszentrale.hub.Report;
import io.github.stanis360.himmelszentrale.logic.State;
import io.github.stanis360.lebendeswerkzeug.offshoot.Kind;
import io.github.stanis360.lebendeswerkzeug.offshoot.OffshootBlockEntity;
import java.util.List;
import net.minecraft.world.level.block.entity.BlockEntity;

/** Ableger vom lebenden Werkzeug. Sie stehen oft in Reihen, darum bekommt die ganze Reihe eine Kachel. */
final class OffshootReader implements Readers.ModReader {
    private static final int RANGE = 16;

    @Override
    public void register(Readers readers) {
        readers.swarm("lebendeswerkzeug:offshoot", Group.WORK, OffshootBlockEntity.class, RANGE, "station.himmelszentrale.offshoots", OffshootReader::offshoots);
    }

    private static Report offshoots(OffshootBlockEntity first, List<BlockEntity> helpers) {
        List<OffshootBlockEntity> all = Readers.all(first, helpers, OffshootBlockEntity.class);
        long full = all.stream().filter(OffshootReader::isFull).count();
        Report report = all.size() == 1 ? Report.say(State.GOOD, "offshoot") : Report.say(State.GOOD, "offshoots", all.size());
        if (full > 0) {
            report.worsen(State.WARN, Report.text("offshoots_full", full, all.size()));
        }
        return report;
    }

    private static boolean isFull(OffshootBlockEntity offshoot) {
        if (offshoot.kind() == Kind.SETTER) {
            return false;
        }
        for (int slot = offshoot.kind().inputs(); slot < offshoot.items().getSlots(); slot++) {
            if (offshoot.items().getStackInSlot(slot).isEmpty()) {
                return false;
            }
        }
        return true;
    }
}
