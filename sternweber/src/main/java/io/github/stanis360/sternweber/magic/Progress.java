package io.github.stanis360.sternweber.magic;

import io.github.stanis360.sternweber.Sternweber;
import io.github.stanis360.sternweber.logic.OwnSpell;
import java.util.UUID;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.util.FakePlayer;
import org.jetbrains.annotations.Nullable;

/** Fortschritte, die nur die Mod selbst vergibt. Questbücher können sie als Aufgabe abfragen. */
public final class Progress {
    private static final String DONE = "done";

    private Progress() {}

    public static void award(@Nullable ServerPlayer player, String name) {
        award(player, name, DONE);
    }

    /** @param part eine von mehreren Bedingungen des Fortschritts */
    public static void award(@Nullable ServerPlayer player, String name, String part) {
        if (player == null || player instanceof FakePlayer) {
            return;
        }
        AdvancementHolder advancement = player.server.getAdvancements().get(Sternweber.id(name));
        if (advancement != null) {
            player.getAdvancements().award(advancement, part);
        }
    }

    /** Für Arbeit, bei der niemand dabei sein muss. Wer nicht im Spiel ist, bekommt den Fortschritt beim nächsten Mal. */
    public static void award(MinecraftServer server, @Nullable UUID player, String name, String part) {
        award(player == null ? null : server.getPlayerList().getPlayer(player), name, part);
    }

    public static void award(MinecraftServer server, @Nullable UUID player, String name) {
        award(server, player, name, DONE);
    }

    public static void spell(ServerPlayer player, OwnSpell spell) {
        award(player, "own_spell");
        for (OwnSpell.Template template : OwnSpell.Template.values()) {
            if (template.spell.equals(spell)) {
                award(player, "spell/" + template.id());
            }
        }
    }

    public static void eye(ServerPlayer player, OwnSpell spell) {
        award(player, "eye");
        if (spell.equals(OwnSpell.Template.HARVEST.spell) || spell.equals(OwnSpell.Template.GROW.spell)) {
            award(player, "farm", spell.equals(OwnSpell.Template.HARVEST.spell) ? "harvest" : "grow");
        }
    }
}
