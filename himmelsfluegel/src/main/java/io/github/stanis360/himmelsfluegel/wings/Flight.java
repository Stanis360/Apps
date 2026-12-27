package io.github.stanis360.himmelsfluegel.wings;

import io.github.stanis360.himmelsfluegel.Content;
import io.github.stanis360.himmelsfluegel.logic.Mode;
import io.github.stanis360.himmelsfluegel.logic.WingMath;
import net.minecraft.core.GlobalPos;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForgeMod;
import org.jetbrains.annotations.Nullable;

/** Was sich beim Fliegen ständig ändert. Wird nicht gespeichert. Server und Client führen beide Buch, der Server hat recht. */
public final class Flight {
    public Mode mode = Mode.NONE;
    /** Vorrat für den Boost von 0 bis 1. */
    public float wind = 1;
    /** War ganz leer und muss sich erst etwas erholen. */
    public boolean spent;
    public int modeTicks;
    public int rollCooldown;
    public int homeCooldown;
    double unsavedMetres;
    @Nullable Vec3 last;
    @Nullable GlobalPos safe;

    public static Flight of(Player player) {
        return player.getData(Content.FLIGHT);
    }

    public boolean windy() {
        return wind > 0 && !spent;
    }

    /** Ein Rüstungsteil, das selbst fliegen lässt, etwa der lebende Anzug, gibt Rückenwind. */
    public static boolean tailwind(Player player) {
        return player.getItemBySlot(EquipmentSlot.CHEST).getAttributeModifiers().modifiers().stream()
                .anyMatch(entry -> entry.attribute().equals(NeoForgeMod.CREATIVE_FLIGHT) && entry.modifier().amount() > 0);
    }

    public void change(Mode next) {
        if (mode != next) {
            mode = next;
            modeTicks = 0;
        }
    }

    /** Der Teil, den Server und Client gleich rechnen. */
    public void tick(Player player, Wings wings) {
        modeTicks++;
        rollCooldown = Math.max(0, rollCooldown - 1);
        homeCooldown = Math.max(0, homeCooldown - 1);
        if (mode.usesWind()) {
            wind -= WingMath.windUse(wings.stage(), tailwind(player));
            if (wind <= 0) {
                wind = 0;
                spent = true;
            }
        } else {
            wind = Math.min(1, wind + WingMath.windGain());
            if (wind >= WingMath.RESTART) {
                spent = false;
            }
        }
    }
}
