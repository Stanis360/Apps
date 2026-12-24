package io.github.stanis360.himmelszentrale.world;

import io.github.stanis360.himmelszentrale.Himmelszentrale;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.server.level.ServerPlayer;

/** Fortschritte, auf die sich Quests beziehen können. */
public final class Milestones {
    /** Zum ersten Mal in die Zentrale geschaut. */
    public static final String ROOT = "root";
    /** Ein Bildschirm aus mindestens sechs Teilen. */
    public static final String BIG_SCREEN = "big_screen";
    /** Mindestens {@link #MANY} Anlagen laufen, und keine meldet ein Problem. */
    public static final String ALL_WELL = "all_well";
    public static final int MANY = 5;

    private Milestones() {}

    public static void award(ServerPlayer player, String name) {
        AdvancementHolder advancement = player.server.getAdvancements().get(Himmelszentrale.id(name));
        if (advancement != null && !player.getAdvancements().getOrStartProgress(advancement).isDone()) {
            player.getAdvancements().award(advancement, "done");
        }
    }
}
