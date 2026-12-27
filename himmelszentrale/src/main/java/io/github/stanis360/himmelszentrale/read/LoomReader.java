package io.github.stanis360.himmelszentrale.read;

import io.github.stanis360.himmelszentrale.hub.Gauge.Unit;
import io.github.stanis360.himmelszentrale.hub.Group;
import io.github.stanis360.himmelszentrale.hub.Report;
import io.github.stanis360.himmelszentrale.logic.State;
import io.github.stanis360.sternweber.block.EyeBlockEntity;
import io.github.stanis360.sternweber.block.LoomBlockEntity;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntity;

final class LoomReader implements Readers.ModReader {
    private static final int RANGE = 16;

    @Override
    public void register(Readers readers) {
        readers.kind("sternweber:star_loom", Group.WORK, LoomBlockEntity.class, (loom, helpers) -> {
            boolean full = loom.status() == LoomBlockEntity.Status.FULL;
            int spells = (int) loom.sky().constellations().stream().filter(c -> c.shape() != null && c.enabled()).count();
            return (full ? Report.theirs(State.WARN, "gui.sternweber.status.full")
                    : spells == 0 ? Report.say(State.IDLE, "loom_no_spell") : Report.say(State.GOOD, "loom_spells", spells))
                    .number("light", loom.light(), Unit.NONE);
        });
        readers.swarm("sternweber:star_eye", Group.WORK, EyeBlockEntity.class, RANGE, "", LoomReader::eyes);
    }

    private static Report eyes(EyeBlockEntity first, List<BlockEntity> helpers) {
        List<EyeBlockEntity> all = Readers.all(first, helpers, EyeBlockEntity.class);
        long ready = all.stream().filter(eye -> !eye.spell().isEmpty()).count();
        Report report = ready == 0 ? Report.say(State.IDLE, "eyes_empty") : all.size() == 1 ? Report.say(State.GOOD, "eye") : Report.say(State.GOOD, "eyes", ready);
        all.stream().filter(eye -> !eye.spell().isEmpty()).map(EyeBlockEntity::problem).filter(problem -> !problem.isEmpty()).distinct()
                .forEach(problem -> report.worsen(State.WARN, Component.translatable("message.sternweber." + problem)));
        return report;
    }
}
