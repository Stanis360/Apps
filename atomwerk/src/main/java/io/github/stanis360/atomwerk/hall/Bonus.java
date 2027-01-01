package io.github.stanis360.atomwerk.hall;

import io.github.stanis360.atomwerk.Atomwerk;
import java.util.Locale;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

/** Was ein leuchtendes Element dauerhaft bringt. shown ist die Zahl im Text, je Element. */
public enum Bonus {
    TEMPO(5), SPAREN(4), AUSBEUTE(2), LAUFEN(5), LEBEN(1), ABBAU(8), FALL(2), REICHWEITE(1), ATEM(1);

    public final int shown;

    Bonus(int shown) {
        this.shown = shown;
    }

    public MutableComponent text(int count) {
        return Component.translatable("bonus.atomwerk." + name().toLowerCase(Locale.ROOT), shown * count);
    }

    @Nullable
    private Holder<Attribute> attribute() {
        return switch (this) {
            case LAUFEN -> Attributes.MOVEMENT_SPEED;
            case LEBEN -> Attributes.MAX_HEALTH;
            case ABBAU -> Attributes.BLOCK_BREAK_SPEED;
            case FALL -> Attributes.SAFE_FALL_DISTANCE;
            case REICHWEITE -> Attributes.BLOCK_INTERACTION_RANGE;
            case ATEM -> Attributes.OXYGEN_BONUS;
            default -> null;
        };
    }

    /** Setzt den Wert beim Spieler. Er wird mit dem Spieler gespeichert, damit beim Einloggen keine Herzen fehlen. */
    void apply(Player player, int count) {
        Holder<Attribute> attribute = attribute();
        var instance = attribute == null ? null : player.getAttribute(attribute);
        if (instance == null) {
            return;
        }
        boolean percent = this == LAUFEN || this == ABBAU;
        double amount = count * (percent ? shown / 100.0 : this == LEBEN ? 2 : shown);
        var id = Atomwerk.id("tafel_" + name().toLowerCase(Locale.ROOT));
        AttributeModifier now = instance.getModifier(id);
        if (count == 0 && now != null) {
            instance.removeModifier(id);
        } else if (count > 0 && (now == null || now.amount() != amount)) {
            instance.addOrReplacePermanentModifier(new AttributeModifier(id, amount, percent ? AttributeModifier.Operation.ADD_MULTIPLIED_BASE : AttributeModifier.Operation.ADD_VALUE));
        }
    }
}
