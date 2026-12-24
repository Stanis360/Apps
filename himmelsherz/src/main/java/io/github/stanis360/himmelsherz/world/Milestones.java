package io.github.stanis360.himmelsherz.world;

import io.github.stanis360.himmelsherz.Himmelsherz;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** Vergibt Fortschritte an alle, die gerade beim Sockel stehen. */
public final class Milestones {
    public static final double RANGE = 64;

    private Milestones() {}

    public static void reach(ServerLevel level, BlockPos pedestal, String name) {
        AdvancementHolder advancement = level.getServer().getAdvancements().get(Himmelsherz.id(name));
        if (advancement == null) {
            return;
        }
        for (ServerPlayer player : level.players()) {
            if (player.blockPosition().closerThan(pedestal, RANGE)) {
                player.getAdvancements().award(advancement, "reached");
            }
        }
    }
}
