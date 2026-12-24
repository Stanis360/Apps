package io.github.stanis360.himmelszentrale.client;

import io.github.stanis360.himmelszentrale.hub.Gauge;
import io.github.stanis360.himmelszentrale.hub.StationView;
import io.github.stanis360.himmelszentrale.logic.State;
import net.minecraft.Util;
import net.minecraft.network.chat.Component;

/** Die Kachel für eine Anlage, im Menü und an der Wand dieselbe. */
final class Card {
    /** Ab dieser Höhe steht unter dem Zustand noch der wichtigste Messwert. */
    private static final int TALL = 38;
    /** Ab dieser Restzeit lohnt sich die Uhr auf der Kachel nicht mehr. */
    private static final int LONG_SECONDS = 6 * 3600;

    private Card() {}

    static void draw(Canvas canvas, StationView station, float x, float y, float width, float height, boolean lit) {
        State state = station.state();
        boolean quiet = station.muted() || state == State.ASLEEP;
        int color = station.muted() ? Style.MUTED : Style.color(state);
        int back = lit ? Style.PANEL_HOVER : Style.PANEL;
        if (station.isProblem()) {
            // Was stillsteht, atmet langsam rot. Knappes bleibt ruhig gelb.
            float strength = state == State.ALARM ? 0.2f + 0.1f * (float) Math.sin(Util.getMillis() % 2000 / 2000.0 * Math.PI * 2) : 0.1f;
            back = Style.mix(back, color, strength);
        }
        canvas.fill(x, y, width, height, back);
        canvas.raise();
        canvas.fill(x, y, 2, height, color);

        boolean tall = height >= TALL;
        canvas.item(station.icon(), x + 6, tall ? y + 5 : y + (height - 16) / 2, 16);
        float left = x + 27;
        float right = x + width - 4;
        canvas.text(station.muted() ? Style.BELL_OFF : Style.icon(state), right - 8, y + 4, 1, color);
        canvas.fitted(station.name(), left, y + 4, right - 11 - left, 1, quiet ? Style.MUTED : Style.TEXT);

        Component extra = extra(station);
        float extraWidth = extra == null ? 0 : canvas.font.width(extra) + 4;
        // Ein Problem ist wichtiger als die Zahl daneben.
        if (extra != null && !station.isProblem() && right - left - extraWidth > 24) {
            canvas.text(extra, right - extraWidth + 4, y + 14, 1, station.power() > 0 ? Style.POWER : Style.MUTED);
        } else {
            extraWidth = 0;
        }
        canvas.fitted(station.headline(), left, y + 14, right - left - extraWidth, 1, quiet ? Style.MUTED : color);

        Gauge gauge = Style.mainGauge(station);
        if (gauge != null) {
            if (tall) {
                Component value = Style.value(gauge);
                float valueWidth = canvas.font.width(value);
                float space = right - left - valueWidth - 4;
                if (space > 12) {
                    canvas.fitted(gauge.label(), left, y + 25, space, 1, Style.MUTED);
                }
                canvas.textRight(value, right, y + 25, 1, Style.MUTED);
            }
            canvas.bar(left, y + height - 5, right - left, 2, gauge.share(), gauge.color());
        }
        canvas.lower();
    }

    @org.jetbrains.annotations.Nullable
    private static Component extra(StationView station) {
        if (station.power() > 0) {
            return Style.rate(station.power());
        }
        int seconds = Style.secondsLeft(station);
        return seconds < 0 || seconds > LONG_SECONDS ? null : Style.duration(seconds);
    }
}
