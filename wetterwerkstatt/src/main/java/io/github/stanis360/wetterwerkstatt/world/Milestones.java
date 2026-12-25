package io.github.stanis360.wetterwerkstatt.world;

import io.github.stanis360.wetterwerkstatt.Wetterwerkstatt;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** Vergibt Fortschritte an alle, die gerade in der Nähe sind. */
public final class Milestones {
    private static final double RANGE = 48;

    private Milestones() {}

    static void released(ServerLevel level, WeatherCell cell) {
        for (ServerPlayer player : level.players()) {
            if (cell.covers(player.getX(), player.getZ())) {
                award(player, "first_weather", "reached");
                award(player, "all_weathers", cell.weather().id());
                if (cell.weather().tier() >= 2) {
                    award(player, "mix", "reached");
                }
                if (cell.weather().tier() == 3) {
                    award(player, "master", "reached");
                    award(player, "all_masters", cell.weather().id());
                }
                if (cell.grade() == 3) {
                    award(player, "grade_3", "reached");
                }
            }
        }
    }

    public static void reach(ServerLevel level, BlockPos pos, String name) {
        for (ServerPlayer player : level.players()) {
            if (player.blockPosition().closerThan(pos, RANGE)) {
                award(player, name, "reached");
            }
        }
    }

    private static void award(ServerPlayer player, String name, String criterion) {
        AdvancementHolder advancement = player.server.getAdvancements().get(Wetterwerkstatt.id(name));
        if (advancement != null) {
            player.getAdvancements().award(advancement, criterion);
        }
    }
}
