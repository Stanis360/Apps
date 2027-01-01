package io.github.stanis360.lebendeswerkzeug.tool;

import io.github.stanis360.lebendeswerkzeug.LebendesWerkzeug;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.util.FakePlayer;

/** Vergibt Fortschritte aus {@code data/lebendeswerkzeug/advancement}. */
public final class Goals {
    private Goals() {}

    public static void give(ServerPlayer player, String name) {
        if (player instanceof FakePlayer) {
            return;
        }
        var goal = player.server.getAdvancements().get(LebendesWerkzeug.id(name));
        if (goal != null && !player.getAdvancements().getOrStartProgress(goal).isDone()) {
            player.getAdvancements().award(goal, "done");
        }
    }
}
