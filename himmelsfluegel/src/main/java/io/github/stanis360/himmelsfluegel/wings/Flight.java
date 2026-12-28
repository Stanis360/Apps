package io.github.stanis360.himmelsfluegel.wings;

import io.github.stanis360.himmelsfluegel.Content;
import io.github.stanis360.himmelsfluegel.logic.Mode;
import io.github.stanis360.himmelsfluegel.logic.Trick;
import io.github.stanis360.himmelsfluegel.logic.WingMath;
import net.minecraft.core.GlobalPos;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForgeMod;
import org.jetbrains.annotations.Nullable;

/** Was sich beim Fliegen ständig ändert. Wird nicht gespeichert. Server und Client führen beide Buch, der Server hat recht. */
public final class Flight {
    private static final int FAST_AFTER = 20;

    public Mode mode = Mode.NONE;
    /** Vorrat für den Boost von 0 bis 1. */
    public float wind = 1;
    /** War ganz leer und muss sich erst etwas erholen. */
    public boolean spent;
    public int modeTicks;
    /** Ladungen für den Dash. Wie viele es höchstens sind, sagt die Stufe. */
    public float dashes = 99;
    public int dashCooldown;
    public int homeCooldown;
    /** So lange gilt man nach Boost oder Dash noch als schnell, denn Bewegungen kommen bei Rucklern gebündelt an. */
    private int fastTicks;
    double unsavedMetres;
    @Nullable Vec3 last;
    @Nullable GlobalPos safe;

    public static Flight of(Player player) {
        return player.getData(Content.FLIGHT);
    }

    private boolean fast() {
        return mode.usesWind() || mode.dashes();
    }

    /** Ob der Server große Sprünge in der Bewegung erwarten muss. */
    public boolean mayRush() {
        return fast() || fastTicks > 0;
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

    /** Ein Dash fängt an und kostet eine Ladung. */
    public void dash(Mode next) {
        dashes = Math.max(0, dashes - 1);
        dashCooldown = WingMath.DASH_COOLDOWN;
        change(next);
    }

    public boolean rolls(Wings wings) {
        return mode.sideways() && wings.knows(Trick.ROLL);
    }

    /** Der Teil, den Server und Client gleich rechnen. */
    public void tick(Player player, Wings wings) {
        modeTicks++;
        fastTicks = fast() ? FAST_AFTER : Math.max(0, fastTicks - 1);
        dashCooldown = Math.max(0, dashCooldown - 1);
        dashes = Math.min(WingMath.dashCharges(wings.stage()), dashes + WingMath.dashGain(wings.stage()));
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
