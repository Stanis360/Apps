package io.github.stanis360.klangkraftwerk.world;

import io.github.stanis360.klangkraftwerk.Klangkraftwerk;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** Vergibt Fortschritte an alle, die gerade beim Klangherz stehen. */
public final class Milestones {
    private static final double RANGE = 48;

    private Milestones() {}

    public static void reach(ServerLevel level, BlockPos heart, String name) {
        AdvancementHolder advancement = level.getServer().getAdvancements().get(Klangkraftwerk.id(name));
        if (advancement == null) {
            return;
        }
        for (ServerPlayer player : level.players()) {
            if (player.blockPosition().closerThan(heart, RANGE)) {
                player.getAdvancements().award(advancement, "reached");
            }
        }
    }
}
