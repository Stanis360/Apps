package io.github.stanis360.schleimlabor;

import io.github.stanis360.schleimlabor.work.Work;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

/** Vergibt Fortschritte. Auch das Questbuch von Himmelszucht hängt daran. */
public final class Awards {
    private Awards() {}

    public static void give(ServerPlayer player, String name) {
        AdvancementHolder advancement = player.server.getAdvancements().get(Schleimlabor.id(name));
        if (advancement != null) {
            player.getAdvancements().award(advancement, "done");
        }
    }

    /** Für alles, was ohne Zutun passiert: Es zählt für jeden, der in der Nähe ist. */
    public static void near(Level level, BlockPos pos, String name) {
        if (level instanceof ServerLevel serverLevel) {
            for (ServerPlayer player : serverLevel.players()) {
                if (player.blockPosition().distSqr(pos) < 48 * 48) {
                    give(player, name);
                }
            }
        }
    }

    public static void work(Level level, BlockPos pos, Work work) {
        if (work.spreads()) {
            near(level, pos, "garden");
        } else if (work.resultFluid().is(Content.LATEX.get())) {
            near(level, pos, "latex");
        } else if (work.result().is(Content.PLASTIC)) {
            near(level, pos, "plastic");
        } else if (work.result().is(Content.FERTILIZER)) {
            near(level, pos, "fertilizer");
        }
    }
}
