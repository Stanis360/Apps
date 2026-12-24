package io.github.stanis360.himmelszentrale.client;

import io.github.stanis360.himmelszentrale.Himmelszentrale;
import io.github.stanis360.himmelszentrale.hub.Gauge;
import io.github.stanis360.himmelszentrale.hub.StationView;
import io.github.stanis360.himmelszentrale.logic.Numbers;
import io.github.stanis360.himmelszentrale.logic.State;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.FastColor;
import org.jetbrains.annotations.Nullable;

/** Farben, Zeichen und Zahlen, damit Menü, Bildschirm und Meldung zusammenpassen. */
final class Style {
    static final int GOLD = 0xFFE7B75A;
    static final int BACKGROUND = 0xFF0D1122;
    static final int PANEL = 0xFF171D38;
    static final int PANEL_HOVER = 0xFF212951;
    static final int EDGE = 0xFF313B69;
    static final int TRACK = 0xFF090C18;
    static final int TEXT = 0xFFEDF0FF;
    static final int MUTED = 0xFFA3ACD6;
    static final int POWER = 0xFFFFD84D;

    private static final net.minecraft.network.chat.Style ICONS = net.minecraft.network.chat.Style.EMPTY.withFont(Himmelszentrale.id("icons"));
    static final Component BOLT = icon('\uE005');
    static final Component BELL_OFF = icon('\uE006');
    static final Component CLOCK = icon('\uE007');

    private Style() {}

    private static Component icon(char c) {
        return Component.literal(String.valueOf(c)).withStyle(ICONS);
    }

    static Component icon(State state) {
        return icon(switch (state) {
            case GOOD -> '\uE000';
            case WARN -> '\uE001';
            case ALARM -> '\uE002';
            case IDLE -> '\uE003';
            case ASLEEP -> '\uE004';
        });
    }

    static int color(State state) {
        return 0xFF000000 | state.color;
    }

    static int mix(int from, int to, float share) {
        return FastColor.ARGB32.lerp(share, from, to);
    }

    // ---------------------------------------------------------------- Zahlen

    static String number(long value) {
        return Numbers.shorten(value, Minecraft.getInstance().getLanguageManager().getSelected().startsWith("de"));
    }

    static MutableComponent rate(long fePerTick) {
        return Component.translatable("unit.himmelszentrale.energy_rate", number(fePerTick));
    }

    static Component value(Gauge gauge) {
        String value = number(gauge.value());
        String max = number(gauge.max());
        return switch (gauge.unit()) {
            case PERCENT -> Component.translatable("unit.himmelszentrale.percent", value);
            case ENERGY -> gauge.max() > 0 ? Component.translatable("unit.himmelszentrale.energy_of", value, max) : Component.translatable("unit.himmelszentrale.energy", value);
            case ENERGY_RATE -> rate(gauge.value());
            case PER_MINUTE -> Component.translatable("unit.himmelszentrale.per_minute", value);
            case MILLIBUCKET -> Component.translatable("unit.himmelszentrale.buckets_of", number(gauge.value() / 1000), number(gauge.max() / 1000));
            case NONE -> Component.literal(gauge.max() > 0 ? value + " / " + max : value);
        };
    }

    /** Wie lange ein Vorrat noch reicht, grob gerundet. */
    static Component duration(int seconds) {
        int minutes = Math.ceilDiv(Math.max(1, seconds), 60);
        return minutes < 100 ? Component.translatable("unit.himmelszentrale.minutes", minutes)
                : Component.translatable("unit.himmelszentrale.hours", number(Math.round(minutes / 60.0)));
    }

    /** Der eine Balken, der auf der Kachel Platz hat: der Vorrat, der zuerst leer ist, sonst der erste Balken. */
    @Nullable
    static Gauge mainGauge(StationView station) {
        Gauge best = null;
        for (Gauge gauge : station.gauges()) {
            if (gauge.share() < 0) {
                continue;
            }
            if (best == null || gauge.supply() && (!best.supply() || gauge.share() < best.share())) {
                best = gauge;
            }
        }
        return best;
    }

    /** Die kürzeste bekannte Restzeit, oder -1. */
    static int secondsLeft(StationView station) {
        return station.gauges().stream().mapToInt(Gauge::secondsLeft).filter(seconds -> seconds > 0).min().orElse(-1);
    }
}
