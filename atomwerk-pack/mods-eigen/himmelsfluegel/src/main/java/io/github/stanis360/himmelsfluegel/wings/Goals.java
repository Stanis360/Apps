package io.github.stanis360.himmelsfluegel.wings;

import io.github.stanis360.himmelsfluegel.Himmelsfluegel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

public final class Goals {
    private Goals() {}

    public static void give(Player player, String name) {
        if (player instanceof ServerPlayer server && server.connection != null) {
            var goal = server.server.getAdvancements().get(Himmelsfluegel.id(name));
            if (goal != null) {
                server.getAdvancements().award(goal, "done");
            }
        }
    }
}
